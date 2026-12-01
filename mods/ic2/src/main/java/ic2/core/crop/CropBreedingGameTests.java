package ic2.core.crop;

import ic2.api.crops.CropCard;
import ic2.api.crops.Crops;
import ic2.compat.GameTest;
import ic2.core.block.tileentity.Ic2TileEntityBlock;
import ic2.core.item.ItemCropSeed;
import ic2.core.ref.Ic2Blocks;
import ic2.core.ref.Ic2Items;
import ic2.core.util.StackUtil;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class CropBreedingGameTests {
  private static final String EMPTY = "gametest/empty7x7x7";
  private static final BlockPos CENTER = new BlockPos(3, 2, 3);

  private static CropCard card(String id) {
    return Crops.instance.getCropCard("ic2", id);
  }

  private static TileEntityCrop stick(GameTestHelper h, BlockPos pos, boolean cross) {
    h.setBlock(
        pos.below(), Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, 7));
    h.setBlock(
        pos,
        Ic2Blocks.CROP_STICK.defaultBlockState().setValue(Ic2TileEntityBlock.CROSSING_BASE, cross));
    return tile(h, pos);
  }

  private static TileEntityCrop tile(GameTestHelper h, BlockPos pos) {
    return h.getBlockEntity(pos, TileEntityCrop.class);
  }

  private static TileEntityCrop plant(GameTestHelper h, BlockPos pos, String id) {
    CropCard crop = card(id);
    h.assertTrue(crop != null, "Missing registered card " + id);
    return stick(h, pos, false).transformCropBlock(crop, crop.getMaxAge());
  }

  // Supply the exact measured light directly so tests cover the light thresholds independent of
  // sky time and the asynchronous light-engine queue. Water, beds, crop blocks and neighbors are
  // checked against the server level. Successful crossing still transforms the real centre block.
  private static TileEntityCrop center(GameTestHelper h, int light) {
    var state = stick(h, CENTER, true).getBlockState();
    TileEntityCrop center =
        new TileEntityCrop(h.absolutePos(CENTER), state) {
          @Override
          public int getLightLevel() {
            return light;
          }
        };
    center.setLevel(h.getLevel());
    center.setStorageWater(1);
    center.setStorageNutrients(3);
    return center;
  }

  @GameTest(template = EMPTY)
  public static void classicWeightsMatchThe1275PairReference(GameTestHelper h)
      throws NoSuchAlgorithmException {
    var center = center(h, 15);
    List<CropCard> classic =
        Crops.instance.getCrops().stream()
            .filter(CropBreeding::isClassic)
            .sorted(Comparator.comparing(CropCard::getId))
            .toList();
    h.assertValueEqual(classic.size(), 52, "number of classic cards");
    var parents =
        classic.stream()
            .filter(card -> !card.getId().equals("weed") && card.canGrow(center))
            .toList();
    h.assertValueEqual(
        parents.size(), 50, "eligible classic species in the bright reference field");
    MessageDigest hash = MessageDigest.getInstance("SHA-256");
    for (int i = 0; i < parents.size(); i++) {
      var first = parents.get(i);
      for (int j = i; j < parents.size(); j++) {
        var second = parents.get(j);
        for (CropCard target : classic) {
          int weight =
              target.canGrow(center)
                  ? CropBreeding.ratio(target, first) + CropBreeding.ratio(target, second)
                  : 0;
          String row =
              first.getId() + "," + second.getId() + "," + target.getId() + "," + weight + "\n";
          hash.update(row.getBytes(StandardCharsets.UTF_8));
        }
      }
    }
    h.assertValueEqual(
        HexFormat.of().formatHex(hash.digest()),
        "97ba3c8e8038ce5fd96623509d5497cb285a0bc3c257f95b7ec0dfda2a47a649",
        "IDs and every weight of 1,275 bright-field pairs against the independently computed old"
            + " table");
    for (var parent : List.of("dandelion", "reed")) {
      int total =
          classic.stream()
              .filter(c -> c.canGrow(center))
              .mapToInt(c -> CropBreeding.ratio(c, card(parent)))
              .sum();
      h.assertValueEqual(
          total, parent.equals("dandelion") ? 614 : 558, parent + " reference denominator");
    }
    h.assertValueEqual(
        CropBreeding.ratio(card("blackthorn"), card("dandelion")), 15, "blackthorn weight");
    h.assertValueEqual(
        CropBreeding.ratio(card("sticky_reed"), card("reed")), 8, "sticky reed weight");
    h.succeed();
  }

  @GameTest(template = EMPTY)
  public static void classicLotteryGivesEveryTicketToTheRightSpecies(GameTestHelper h) {
    var center = center(h, 15);
    for (String parentId : List.of("reed", "dandelion")) {
      var parents = List.of(plant(h, CENTER.north(), parentId), plant(h, CENTER.south(), parentId));
      int bound = 2 * (parentId.equals("reed") ? 558 : 614);
      var counts = new java.util.HashMap<CropCard, Integer>();
      for (int i = 0; i < bound; i++) {
        final int ticket = i;
        var random =
            new LegacyRandomSource(0) {
              @Override
              public int nextInt(int actualBound) {
                h.assertValueEqual(
                    actualBound, bound, "the actual draw must use the classic denominator");
                return ticket;
              }
            };
        var result = CropBreeding.choose(center, parents, parents, random);
        h.assertTrue(
            result != null && !result.recipe() && CropBreeding.isClassic(result.card()),
            "every classic ticket should produce a classic card");
        counts.merge(result.card(), 1, Integer::sum);
      }
      for (CropCard target : Crops.instance.getCrops()) {
        int expected =
            CropBreeding.isClassic(target) && target.canGrow(center)
                ? 2 * CropBreeding.ratio(target, card(parentId))
                : 0;
        h.assertValueEqual(
            counts.getOrDefault(target, 0).intValue(),
            expected,
            parentId + " lottery tickets for " + target.getId());
      }
    }
    h.succeed();
  }

  @GameTest(template = EMPTY)
  public static void oldCenterLightWaterAndNutrientGates(GameTestHelper h) {
    for (int light : new int[] {4, 5, 10, 11, 15}) {
      var center = center(h, light);
      h.assertValueEqual(
          card("red_wheat").canGrow(center), light >= 5 && light <= 10, "red wheat at " + light);
      for (int nutrient : new int[] {2, 3}) {
        center.setStorageNutrients(nutrient);
        h.assertValueEqual(
            card("cocoa").canGrow(center), nutrient == 3, "cocoa at nutrient " + nutrient);
      }
      for (int water : new int[] {0, 1}) {
        center.setStorageWater(water);
        h.assertTrue(
            card("red_mushroom").canGrow(center) && card("brown_mushroom").canGrow(center),
            "the port's mushroom behavior at stored water " + water);
      }
    }
    h.succeed();
  }

  @GameTest(template = EMPTY)
  public static void allSevenRecipesProduceTheAssignedSeedling(GameTestHelper h) {
    for (BreedingRecipe recipe : BreedingRecipe.values()) {
      var center = center(h, recipe == BreedingRecipe.FUNGUS ? 7 : 15);
      plant(h, CENTER.north(), recipe.first());
      plant(h, CENTER.south(), recipe.second());
      var bed =
          switch (recipe) {
            case FUNGUS -> Blocks.WARPED_NYLIUM;
            case CHORUS -> Blocks.END_STONE;
            case SHELF, AUTUMN -> Blocks.OAK_LOG;
            default -> Blocks.DIRT;
          };
      h.setBlock(CENTER.below(2), bed);
      if (recipe == BreedingRecipe.ALGAE || recipe == BreedingRecipe.CHORUS) {
        h.setBlock(CENTER.east().below(), Blocks.WATER);
        h.setBlock(CENTER.west().below(), Blocks.WATER);
      }
      var random = RandomSource.create(22516L + recipe.ordinal());
      int attempts = 0;
      while (!center.attemptCrossing(random) && attempts++ < 6000) {
        h.assertTrue(
            tile(h, CENTER).getCrop() == null,
            "non-target seedling on reserved " + recipe + " rack");
      }
      var offspring = tile(h, CENTER);
      h.assertTrue(
          offspring.getCrop() == card(recipe.result()) && offspring.wasBredByRecipe(),
          "actual successful crossing of " + recipe.first() + " and " + recipe.second());
    }
    h.succeed();
  }

  @GameTest(template = EMPTY)
  public static void fourParentTeachingWaitAndNoUnwantedSeedlings(GameTestHelper h) {
    plant(h, CENTER.north(), "azalea");
    plant(h, CENTER.south(), "azalea");
    plant(h, CENTER.west(), "peony");
    plant(h, CENTER.east(), "peony");
    int[] waits = new int[1000];
    var seeds = new java.util.Random(411212L);
    for (int i = 0; i < waits.length; i++) {
      var center = center(h, 12);
      var random = RandomSource.create(seeds.nextLong());
      do {
        h.assertTrue(++waits[i] <= 1000, "teaching field never completed");
      } while (!center.attemptCrossing(random));
      h.assertTrue(
          tile(h, CENTER).getCrop() == card("flowering_azalea"), "wrong teaching offspring");
    }
    Arrays.sort(waits);
    int p90 = waits[899];
    System.out.printf(
        "IC2 teaching field, 1000 seeded trials: P90 %d crop ticks (%.2f minutes)%n",
        p90, p90 * TileEntityCrop.tickRate / 1200.0);
    h.assertTrue(p90 * TileEntityCrop.tickRate <= 12 * 1200, "teaching P90 above twelve minutes");
    h.succeed();
  }

  @GameTest(template = EMPTY)
  public static void failedReservedCrossesAndMixedRacks(GameTestHelper h) {
    var dark = center(h, 11);
    var a = plant(h, CENTER.north(), "azalea");
    var a2 = plant(h, CENTER.south(), "azalea");
    var b = plant(h, CENTER.east(), "peony");
    var planted = List.of(a, a2, b);
    var rng = RandomSource.create(9001);
    for (int i = 0; i < 200; i++) {
      h.assertTrue(
          CropBreeding.choose(dark, planted, planted, rng) == null,
          "dark teaching rack must remain empty");
    }
    var bright = center(h, 15);
    h.assertTrue(
        CropBreeding.choose(bright, planted, List.of(a, a2), rng) == null,
        "both distinct parents must be admitted");
    var modern = plant(h, CENTER.east(), "bamboo");
    var old = plant(h, CENTER.west(), "wheat");
    for (int i = 0; i < 200; i++) {
      var chosen = CropBreeding.choose(bright, List.of(old, modern), List.of(old, modern), rng);
      h.assertTrue(
          chosen != null
              && (chosen.card() == old.getCrop() || chosen.card() == modern.getCrop())
              && !chosen.recipe(),
          "mixed rack must draw only admitted species");
    }
    h.succeed();
  }

  @GameTest(template = EMPTY)
  public static void multiRecipeCapEnumeratesEveryTicket(GameTestHelper h) {
    int shelf = 0, bamboo = 0;
    for (int i = 0; i < 3600; i++) {
      final int ticket = i;
      var random =
          new LegacyRandomSource(0) {
            @Override
            public int nextInt(int bound) {
              h.assertValueEqual(bound, 3600, "36 shares per one percent");
              return ticket;
            }
          };
      var result = CropBreeding.roll(List.of(BreedingRecipe.SHELF, BreedingRecipe.BAMBOO), random);
      if (result == BreedingRecipe.SHELF) shelf++;
      if (result == BreedingRecipe.BAMBOO) bamboo++;
    }
    h.assertValueEqual(shelf, 400, "shelf share of 3600 tickets");
    h.assertValueEqual(bamboo, 320, "bamboo share of 3600 tickets");
    h.succeed();
  }

  @GameTest(template = EMPTY)
  public static void bedAndWaterGeometryOnEmptyRack(GameTestHelper h) {
    var center = center(h, 10);
    BlockPos soil = CENTER.below();
    h.setBlock(
        soil.east(),
        Blocks.OAK_SLAB.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true));
    h.setBlock(soil.west(), Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 3));
    h.assertTrue(
        !CropRequirement.WATER.matches(center), "waterlogged blocks and flowing water excluded");
    h.setBlock(soil.north().east(), Blocks.WATER);
    h.assertTrue(
        CropRequirement.WATER.matches(center) && !CropRequirement.OPPOSITE_WATER.matches(center),
        "diagonal source");
    h.setBlock(soil.west(), Blocks.WATER);
    h.setBlock(soil.north(), Blocks.WATER);
    h.assertTrue(
        !CropRequirement.OPPOSITE_WATER.matches(center),
        "adjacent cardinal sources cannot satisfy opposite pair");
    h.setBlock(soil.south(), Blocks.WATER);
    h.assertTrue(CropRequirement.OPPOSITE_WATER.matches(center), "opposite NS sources");
    h.assertValueEqual(
        CropRequirement.cardinalWater(h.getLevel(), h.absolutePos(CENTER)),
        3,
        "only three cardinal sources");
    h.setBlock(CENTER.below(2), Blocks.END_STONE);
    h.assertTrue(
        CropRequirement.END_STONE_BED.matches(center) && !CropRequirement.LOG_BED.matches(center),
        "end stone beneath farmland");
    h.succeed();
  }

  @GameTest(template = EMPTY)
  public static void pickedTeachingBagCarriesOnlyTheBredFlowerLineage(GameTestHelper h) {
    var center = center(h, 15);
    plant(h, CENTER.north(), "azalea");
    plant(h, CENTER.south(), "peony");
    var rng = RandomSource.create(424242L);
    for (int i = 0; i < 6000 && !tile(h, CENTER).wasBredByRecipe(); i++)
      center.attemptCrossing(rng);
    var bred = tile(h, CENTER);
    h.assertTrue(bred.wasBredByRecipe(), "teaching cross must produce the flower");
    bred.setCurrentAge(bred.getCrop().getMaxAge());
    bred.setStatResistance(31); // guarantee the first seed drop
    h.assertTrue(bred.pick(), "uproot the mature bred specimen");
    var bags =
        h.getLevel()
            .getEntitiesOfClass(
                ItemEntity.class,
                new AABB(h.absolutePos(CENTER)).inflate(1),
                entity -> entity.getItem().is(Ic2Items.CROP_SEED_BACK));
    h.assertTrue(!bags.isEmpty(), "the bred parent dropped a seed bag");
    var bag = bags.getFirst().getItem().copyWithCount(1);
    h.assertTrue(
        StackUtil.getTag(bag).getBooleanOr("bredByRecipe", false),
        "the actual dropped seed carries the marker");
    var player = h.makeMockPlayer(GameType.SURVIVAL);
    var pos = CENTER.east();
    var wildPos = CENTER.west();
    stick(h, pos, false);
    stick(h, wildPos, false);
    h.setBlock(pos.above(), Blocks.GLOWSTONE);
    h.setBlock(wildPos.above(), Blocks.GLOWSTONE);
    h.runAtTickTime(
        5,
        () -> {
          for (var target : List.of(pos, wildPos)) {
            boolean expected = pos.equals(target);
            ItemStack seed =
                expected
                    ? bag
                    : ItemCropSeed.generateItemStackFromValues(
                        card("flowering_azalea"), 1, 1, 1, 0);
            if (!expected)
              h.assertFalse(
                  StackUtil.getTag(seed).contains("bredByRecipe"),
                  "legacy and wild seeds use the old components");
            var absolute = h.absolutePos(target);
            player.setItemInHand(InteractionHand.MAIN_HAND, seed);
            var context =
                new UseOnContext(
                    player,
                    InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false));
            h.assertTrue(
                seed.getItem().useOn(context) == InteractionResult.SUCCESS,
                "ordinary rack accepts the flower bag");
            h.assertValueEqual(
                tile(h, target).wasBredByRecipe(), expected, "flower provenance after replanting");
          }
          h.succeed();
        });
  }

  @GameTest(template = EMPTY)
  public static void weedOccupancyWithEightCyclePatrolAndWeedExControl(GameTestHelper h) {
    for (Direction side : Direction.Plane.HORIZONTAL) {
      var parent =
          plant(h, CENTER.relative(side), side.getAxis() == Direction.Axis.X ? "azalea" : "peony");
      parent.setStorageWeedEX(150);
    }
    h.setBlock(CENTER.above(), Blocks.GLOWSTONE);
    var player = h.makeMockPlayer(GameType.SURVIVAL);
    var trowel = new ItemStack(Ic2Items.WEEDING_TROWEL);
    player.setItemInHand(InteractionHand.MAIN_HAND, trowel);
    var absolute = h.absolutePos(CENTER);
    var context =
        new UseOnContext(
            player,
            InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false));
    h.runAtTickTime(
        5,
        () -> {
          for (boolean treated : new boolean[] {false, true}) {
            int weeds = 0, occupied = 0, wrongSeedlings = 0, totalCycles = 0;
            for (int field = 0; field < 300; field++) {
              stick(h, CENTER, true).setStorageWeedEX(treated ? 100 : 0);
              for (int cycle = 1; ; cycle++) {
                h.assertTrue(cycle < 1000, "no teaching seedling in supervised field");
                totalCycles++;
                var current = tile(h, CENTER);
                CropCard before = current.getCrop();
                if (before == Crops.weed) occupied++;
                current.performTick();
                current = tile(h, CENTER);
                if (current.getCrop() == card("flowering_azalea")) break;
                if (current.getCrop() == Crops.weed) {
                  if (before != Crops.weed) weeds++;
                  if (cycle % 8 == 0) {
                    h.assertTrue(
                        Ic2Items.WEEDING_TROWEL.onItemUseFirst(trowel, context)
                            == InteractionResult.SUCCESS,
                        "eight-cycle patrol clears the weed with its trowel");
                  }
                } else if (current.getCrop() != null) {
                  wrongSeedlings++;
                  current.reset();
                }
              }
            }
            System.out.printf(
                "IC2 weed patrol: fields=300 interval=8 weedEx=%s cycles=%d weedEvents=%d"
                    + " occupiedCycles=%d occupiedSeconds=%.1f unwantedClears=%d%n",
                treated,
                totalCycles,
                weeds,
                occupied,
                occupied * TileEntityCrop.tickRate / 20.0,
                wrongSeedlings);
            h.assertValueEqual(
                wrongSeedlings, 0, "no unwanted seedlings to remove from a reserved bed");
            h.assertTrue(
                treated ? weeds == 0 && occupied == 0 : weeds > 0 && occupied > 0,
                "weed events and time occupied must reflect the treatment");
          }
          h.succeed();
        });
  }

  @GameTest(template = EMPTY)
  public static void preserveMotherWhileGrowingAndUprootingCopies(GameTestHelper h) {
    BlockPos clonePos = CENTER.east();
    h.setBlock(CENTER.above(), Blocks.GLOWSTONE);
    h.setBlock(clonePos.above(), Blocks.GLOWSTONE);
    h.runAtTickTime(
        5,
        () -> {
          var parents = card("flowering_azalea");
          int lost = 0, noBag = 0, earlyNoBag = 0;
          var random = RandomSource.create(987014L);
          for (int trial = 0; trial < 100; trial++) {
            h.setBlock(clonePos, Blocks.AIR);
            var empty = stick(h, CENTER, true);
            plant(h, CENTER.north(), "azalea");
            plant(h, CENTER.south(), "peony");
            for (int i = 0; i < 6000 && tile(h, CENTER).getCrop() == null; i++)
              empty.attemptCrossing(random);
            h.assertTrue(tile(h, CENTER).wasBredByRecipe(), "begin with first home-bred specimen");
            h.setBlock(CENTER.north(), Blocks.AIR);
            h.setBlock(CENTER.south(), Blocks.AIR);
            var mother = tile(h, CENTER);
            mother.setStorageWeedEX(150);
            var clone = stick(h, clonePos, true);
            clone.setStorageWeedEX(150);
            boolean triedEarlyCopy = false;
            for (int i = 0; i < 4000; i++) {
              if (mother.getCrop() != parents) break;
              if (mother.getCurrentAge() < parents.getMaxAge()) mother.performTick();
              if (mother.getCurrentAge() < parents.getMaxAge()) continue;
              clone = tile(h, clonePos);
              if (!triedEarlyCopy && clone.getCrop() == parents && clone.getCurrentAge() == 0) {
                // Mistake control: uproot the newly sprouted copy, then wait for another.
                if (!pickReturnsBag(h, clone)) earlyNoBag++;
                triedEarlyCopy = true;
                tile(h, clonePos).setStorageWeedEX(150);
                continue;
              }
              if (clone.getCrop() == parents && clone.getCurrentAge() == parents.getMaxAge()) break;
              clone.performTick();
            }
            if (mother.getCrop() != parents) {
              lost++;
              continue;
            }
            h.assertTrue(
                clone.getCrop() == parents
                    && clone.getCurrentAge() == parents.getMaxAge()
                    && clone.wasBredByRecipe(),
                "protected copy reached maturity");
            if (!pickReturnsBag(h, clone)) noBag++;
            if (tile(h, CENTER).getCrop() != parents) lost++;
          }
          System.out.printf(
              "IC2 propagation: trials=100 firstMotherLosses=%d matureCopyPicksWithoutBag=%d"
                  + " earlyCopyPicksWithoutBag=%d%n",
              lost, noBag, earlyNoBag);
          h.assertTrue(earlyNoBag > 0, "mother can produce another copy after a failed early pick");
          h.assertValueEqual(lost, 0, "mothers remain available after uprooting only a copy");
          h.succeed();
        });
  }

  private static boolean pickReturnsBag(GameTestHelper h, TileEntityCrop plant) {
    var species = plant.getCrop();
    var region = new AABB(plant.getPosition()).inflate(1);
    for (var item : h.getLevel().getEntitiesOfClass(ItemEntity.class, region)) item.discard();
    plant.pick();
    return h.getLevel().getEntitiesOfClass(ItemEntity.class, region).stream()
        .anyMatch(entity -> Crops.instance.getCropCard(entity.getItem()) == species);
  }

  @GameTest(template = EMPTY)
  public static void provenancePersistsThroughReloadAndSingleSpread(GameTestHelper h) {
    var parent = plant(h, CENTER.north(), "flowering_azalea");
    h.assertTrue(!parent.wasBredByRecipe(), "direct planting does not mark discovery");
    var registries = h.getLevel().registryAccess();
    var saved = parent.saveWithFullMetadata(registries);
    saved.putBoolean("bredByRecipe", true);
    parent.loadWithComponents(saved, registries);
    h.assertTrue(parent.wasBredByRecipe(), "reload original discovery");
    var center = center(h, 15);
    center.setStorageWeedEX(150);
    for (int i = 0; i < 200 && tile(h, CENTER).getCrop() == null; i++) center.performTick();
    var offspring = tile(h, CENTER);
    h.assertTrue(
        offspring.getCrop() == parent.getCrop() && offspring.wasBredByRecipe(),
        "single spread should retain provenance");
    h.assertTrue(
        offspring.saveWithFullMetadata(registries).getBooleanOr("bredByRecipe", false),
        "saved clone marker");
    saved.remove("bredByRecipe");
    parent.loadWithComponents(saved, registries);
    h.assertTrue(!parent.wasBredByRecipe(), "old NBT defaults to unbred");
    offspring.reset();
    h.assertTrue(!tile(h, CENTER).wasBredByRecipe(), "cleared rack loses discovery");
    h.succeed();
  }
}
