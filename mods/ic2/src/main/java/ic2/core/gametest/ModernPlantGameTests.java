package ic2.core.gametest;

import ic2.api.crops.CropCard;
import ic2.api.crops.Crops;
import ic2.compat.GameTest;
import ic2.core.block.tileentity.Ic2TileEntityBlock;
import ic2.core.crop.Ic2Crops;
import ic2.core.crop.TileEntityCrop;
import ic2.core.item.ItemCropSeed;
import ic2.core.ref.Ic2Blocks;
import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class ModernPlantGameTests {
  private static final String EMPTY = "gametest/empty3x3x3";
  private static final BlockPos POS = new BlockPos(1, 2, 1);
  // Independent item expectations, deliberately not read back from the crop definitions.
  private static final Item[][] ADDITIONS = {
    {Items.POPLAR_SAPLING, Items.POPLAR_LOG},
    {Items.MANGROVE_PROPAGULE, Items.MANGROVE_LOG},
    {Items.AZALEA, Items.OAK_LOG},
    {Items.FLOWERING_AZALEA, Items.OAK_LOG},
    {Items.BAMBOO, Items.BAMBOO},
    {Items.SWEET_BERRIES, Items.SWEET_BERRIES},
    {Items.GLOW_BERRIES, Items.GLOW_BERRIES},
    {Items.CRIMSON_FUNGUS, Items.CRIMSON_STEM},
    {Items.WARPED_FUNGUS, Items.WARPED_STEM},
    {Items.OPEN_EYEBLOSSOM, Items.OPEN_EYEBLOSSOM},
    {Items.CLOSED_EYEBLOSSOM, Items.CLOSED_EYEBLOSSOM},
    {Items.GOLDEN_DANDELION, Items.GOLDEN_DANDELION},
    {Items.SUNFLOWER, Items.SUNFLOWER},
    {Items.LILAC, Items.LILAC},
    {Items.PEONY, Items.PEONY},
    {Items.ROSE_BUSH, Items.ROSE_BUSH},
    {Items.PINK_PETALS, Items.PINK_PETALS},
    {Items.WILDFLOWERS, Items.WILDFLOWERS},
    {Items.CACTUS_FLOWER, Items.CACTUS_FLOWER}
  };

  private static TileEntityCrop crop(GameTestHelper h) {
    return (TileEntityCrop)
        h.getBlockEntity(POS, net.minecraft.world.level.block.entity.BlockEntity.class);
  }

  private static TileEntityCrop empty(GameTestHelper h) {
    // Fixture replacement must not invoke crop picking and recursively reset the old block.
    h.getLevel().removeBlockEntity(h.absolutePos(POS));
    h.setBlock(POS, Blocks.AIR);
    h.setBlock(
        POS.below(), Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, 7));
    h.setBlock(
        POS,
        Ic2Blocks.CROP_STICK.defaultBlockState().setValue(Ic2TileEntityBlock.CROSSING_BASE, false));
    return crop(h);
  }

  private static CropCard card(Item seed) {
    return Crops.instance.getCropCard("ic2", BuiltInRegistries.ITEM.getKey(seed).getPath());
  }

  @GameTest(template = EMPTY)
  public static void everyVanillaSaplingHasPlantingAndCropIdentity(GameTestHelper h) {
    int saplings = 0;
    for (Item item : BuiltInRegistries.ITEM) {
      ItemStack stack = new ItemStack(item);
      if (BuiltInRegistries.ITEM.getKey(item).getNamespace().equals("minecraft")
          && stack.is(ItemTags.SAPLINGS)) {
        saplings++;
        h.assertTrue(
            Crops.instance.getBaseSeed(stack) != null, "missing sapling planting: " + item);
        h.assertTrue(
            card(item) != null && Crops.instance.getCropCard(stack) == card(item),
            "sapling item identity: " + item);
      }
    }
    h.assertTrue(saplings >= 12, "26.3 sapling inventory must actually be loaded");
    h.succeed();
  }

  @GameTest(template = EMPTY)
  public static void allAdditionsPlantThroughBlockInteractionAndConsumeOne(GameTestHelper h) {
    Player player = h.makeMockPlayer(GameType.SURVIVAL);
    for (Item[] entry : ADDITIONS) {
      empty(h);
      player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(entry[0], 2));
      InteractionResult result =
          ((Ic2TileEntityBlock) h.getBlockState(POS).getBlock())
              .useWithoutItem(
                  h.getBlockState(POS),
                  h.getLevel(),
                  h.absolutePos(POS),
                  player,
                  new BlockHitResult(
                      Vec3.atCenterOf(h.absolutePos(POS)),
                      Direction.UP,
                      h.absolutePos(POS),
                      false));
      h.assertTrue(result.consumesAction(), "block planting consumes action: " + entry[0]);
      h.assertTrue(crop(h).getCrop() == card(entry[0]), "planted identity: " + entry[0]);
      h.assertValueEqual(player.getMainHandItem().getCount(), 1, "one seed consumed: " + entry[0]);
      h.assertValueEqual(crop(h).getCurrentAge(), 0, "new crop starts immature: " + entry[0]);
      h.assertFalse(
          crop(h).getCrop().canBeHarvested(crop(h)), "new crop cannot harvest: " + entry[0]);
    }
    h.succeed();
  }

  @GameTest(template = EMPTY)
  public static void allAdditionsRetainIdentityAgeAndStatsAfterSaveLoad(GameTestHelper h) {
    for (Item[] entry : ADDITIONS) {
      CropCard card = card(entry[0]);
      h.assertTrue(card != null, "missing card: " + entry[0]);
      TileEntityCrop planted = empty(h).transformCropBlock(card, card.getMaxAge());
      planted.setStatGrowth(7);
      planted.setStatGain(11);
      planted.setStatResistance(13);
      net.minecraft.world.level.block.state.BlockState savedState = planted.getBlockState();
      CompoundTag saved = planted.saveWithFullMetadata(h.getLevel().registryAccess());
      h.getLevel().removeBlockEntity(h.absolutePos(POS));
      h.setBlock(POS, Blocks.AIR);
      h.setBlock(POS, savedState);
      TileEntityCrop restored = crop(h);
      restored.loadWithComponents(saved, h.getLevel().registryAccess());
      h.assertTrue(restored.getCrop() == card, "saved crop identity: " + entry[0]);
      h.assertValueEqual(restored.getCurrentAge(), card.getMaxAge(), "saved mature age");
      h.assertValueEqual(restored.getStatGrowth(), 7, "saved growth");
      h.assertValueEqual(restored.getStatGain(), 11, "saved gain");
      h.assertValueEqual(restored.getStatResistance(), 13, "saved resistance");
      ItemStack bag = ItemCropSeed.generateItemStackFromValues(card, 7, 11, 13, 4);
      h.assertTrue(Crops.instance.getCropCard(bag) == card, "seed bag identity: " + entry[0]);
    }
    h.succeed();
  }

  @GameTest(template = EMPTY)
  public static void additionsHarvestExpectedItemsAndRegrowWithoutImmediateSecondHarvest(
      GameTestHelper h) {
    Player player = h.makeMockPlayer(GameType.SURVIVAL);
    for (Item[] entry : ADDITIONS) {
      CropCard card = card(entry[0]);
      TileEntityCrop planted = empty(h).transformCropBlock(card, card.getMaxAge());
      planted.setStatGain(31);
      ItemStack[] expectedGains = card.getGains(planted);
      h.assertTrue(
          expectedGains.length > 0
              && expectedGains[0].is(entry[1])
              && expectedGains[0].getCount() == 1,
          "independent base yield: " + entry[0]);
      boolean harvested = false;
      for (int attempt = 0; attempt < 100 && !harvested; attempt++) {
        // The existing crop system can roll zero drops and still reset its harvest age.
        crop(h).setCurrentAge(card.getMaxAge());
        harvested = crop(h).rightClick(player, InteractionHand.MAIN_HAND);
      }
      h.assertTrue(harvested, "manual harvest succeeded: " + entry[0]);
      h.assertItemEntityPresent(entry[1], POS, 2.0);
      h.assertTrue(crop(h).getCrop() == card, "harvest preserves crop: " + entry[0]);
      h.assertValueEqual(crop(h).getCurrentAge(), card.getMaxAge() - 1, "regrowth age");
      h.assertFalse(
          crop(h).rightClick(player, InteractionHand.MAIN_HAND), "no immediate double harvest");
    }
    h.succeed();
  }

  @GameTest(template = EMPTY)
  public static void additionsReachMaturityThroughGrowthTicks(GameTestHelper h) {
    h.setBlock(POS.above(), Blocks.SEA_LANTERN);
    h.runAfterDelay(
        5,
        () -> {
          for (Item[] entry : ADDITIONS) {
            CropCard card = card(entry[0]);
            TileEntityCrop tile = empty(h).transformCropBlock(card, card.getMaxAge() - 1);
            tile.setStatGrowth(31);
            tile.setStatResistance(31);
            tile.setTerrainHumidity(10);
            tile.setTerrainNutrients(10);
            tile.setTerrainAirQuality(5);
            tile.setStorageWater(10);
            tile.setStorageNutrients(10);
            tile.setGrowthPoints(card.getGrowthDuration(tile) - 1);
            tile.performTick();
            h.assertValueEqual(
                crop(h).getCurrentAge(),
                card.getMaxAge(),
                "growth tick reaches mature stage: " + entry[0]);
            h.assertTrue(card.canBeHarvested(crop(h)), "grown plant is harvestable: " + entry[0]);
          }
          h.succeed();
        });
  }

  @GameTest(template = EMPTY)
  public static void naturalFlowersYieldFlowersAndSpecialIc2DyeCropsStayUnchanged(
      GameTestHelper h) {
    Item[] flowers = {
      Items.DANDELION,
      Items.POPPY,
      Items.CORNFLOWER,
      Items.LILY_OF_THE_VALLEY,
      Items.WITHER_ROSE,
      Items.BLUE_ORCHID,
      Items.ALLIUM,
      Items.AZURE_BLUET,
      Items.OXEYE_DAISY,
      Items.RED_TULIP,
      Items.ORANGE_TULIP,
      Items.WHITE_TULIP,
      Items.PINK_TULIP
    };
    for (Item flower : flowers) {
      CropCard card = card(flower);
      TileEntityCrop tile = empty(h).transformCropBlock(card, card.getMaxAge());
      ItemStack[] gains = card.getGains(tile);
      h.assertTrue(
          gains.length == 1 && gains[0].is(flower) && gains[0].getCount() == 1,
          "natural flower yields its plant: " + flower);
      gains[0].setCount(42);
      h.assertValueEqual(
          card.getGains(tile)[0].getCount(), 1, "yield does not share mutable stacks");
    }
    TileEntityCrop special = empty(h).transformCropBlock(Ic2Crops.cropBlackFlower, 3);
    h.assertTrue(
        Ic2Crops.cropBlackFlower
            .getGain(special)
            .is(Items.DYE.pick(net.minecraft.world.item.DyeColor.BLACK)),
        "fictional blackthorn retains dye output");
    h.succeed();
  }

  @GameTest(template = EMPTY)
  public static void netherFungiYieldOnlyTheirStemFungusAndShroomlight(GameTestHelper h) {
    for (Item[] entry :
        new Item[][] {
          {Items.CRIMSON_FUNGUS, Items.CRIMSON_STEM}, {Items.WARPED_FUNGUS, Items.WARPED_STEM}
        }) {
      CropCard card = card(entry[0]);
      TileEntityCrop tile = empty(h).transformCropBlock(card, 4);
      int fungi = 0;
      int lights = 0;
      for (int attempt = 0; attempt < 4096; attempt++) {
        ItemStack[] gains = card.getGains(tile);
        h.assertTrue(gains[0].is(entry[1]) && gains[0].getCount() == 1, "one correct stem");
        for (int i = 1; i < gains.length; i++) {
          h.assertTrue(gains[i].getCount() == 1, "one item per byproduct");
          if (gains[i].is(entry[0])) fungi++;
          else if (gains[i].is(Items.SHROOMLIGHT)) lights++;
          else h.assertTrue(false, "unexpected nether fungus output: " + Arrays.toString(gains));
        }
      }
      h.assertTrue(fungi > 500 && fungi < 1600, "fungus byproduct frequency");
      h.assertTrue(lights > 150 && lights < 700, "shroomlight byproduct frequency");
    }
    h.succeed();
  }

  private static final String[] SPECIMENS =
      ("""
      shelf_mushroom red_shrub bush firefly_bush chorus_flower vine weeping_vines twisting_vines
      glow_lichen spore_blossom lily_pad kelp seagrass sea_pickle small_dripleaf big_dripleaf
      moss_block pale_moss_block moss_carpet pale_moss_carpet pale_hanging_moss hanging_roots
      crimson_roots warped_roots nether_sprouts short_grass tall_grass fern large_fern short_dry_grass
      tall_dry_grass dead_bush leaf_litter tube_coral tube_coral_fan tube_coral_block brain_coral
      brain_coral_fan brain_coral_block bubble_coral bubble_coral_fan bubble_coral_block fire_coral
      fire_coral_fan fire_coral_block horn_coral horn_coral_fan horn_coral_block\
      """)
          .split("\\s+");

  private static CropCard named(String id) {
    return Crops.instance.getCropCard("ic2", id);
  }

  private static void advanceOneStage(TileEntityCrop plant) {
    plant.setTerrainHumidity(10);
    plant.setTerrainNutrients(10);
    plant.setTerrainAirQuality(10);
    plant.setGrowthPoints(plant.getCrop().getGrowthDuration(plant) - 1);
    plant.performTick();
  }

  private static void plantMaturePoplar(GameTestHelper h) {
    h.setBlock(POS.east().below(), Blocks.FARMLAND);
    h.setBlock(POS.east(), Ic2Blocks.CROP_STICK);
    ((TileEntityCrop) h.getLevel().getBlockEntity(h.absolutePos(POS.east())))
        .transformCropBlock(named("poplar_sapling"), 4);
  }

  @GameTest(template = EMPTY)
  public static void gardenSpecimensPlantGrowHarvestAndRetainForm(GameTestHelper h) {
    Player player = h.makeMockPlayer(GameType.SURVIVAL);
    h.setBlock(POS.west().below(), Blocks.WATER);
    plantMaturePoplar(h);
    h.assertValueEqual(SPECIMENS.length, 48, "audited wild specimens");
    for (String id : SPECIMENS) {
      Item item =
          BuiltInRegistries.ITEM.getValue(
              net.minecraft.resources.Identifier.withDefaultNamespace(id));
      h.assertFalse(item == Items.AIR, "real vanilla item " + id);
      h.setBlock(POS.below(2), id.equals("chorus_flower") ? Blocks.END_STONE : Blocks.OAK_LOG);
      empty(h);
      player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, 2));
      h.assertTrue(crop(h).rightClick(player, InteractionHand.MAIN_HAND), "plant specimen " + id);
      h.assertValueEqual(player.getMainHandItem().getCount(), 1, "consumes one " + id);
      TileEntityCrop tile = crop(h);
      CropCard card = named(id);
      h.assertTrue(tile.getCrop() == card, "species identity " + id);
      h.assertValueEqual(tile.getCurrentAge(), 0, "new specimen " + id);
      for (int i = 1; i <= card.getMaxAge(); i++) {
        advanceOneStage(tile);
        h.assertValueEqual(tile.getCurrentAge(), i, "growth stage " + id);
      }
      Item expected = id.equals("chorus_flower") ? Items.CHORUS_FRUIT : item;
      ItemStack[] gains = card.getGains(tile);
      h.assertTrue(
          gains.length == 1 && gains[0].is(expected) && gains[0].getCount() == 1,
          "one base drop " + id);
      boolean collected = false;
      for (int attempt = 0; attempt < 32 && !collected; attempt++) {
        tile.setCurrentAge(card.getMaxAge());
        var harvest = tile.performHarvest();
        h.assertTrue(
            harvest != null && harvest.stream().allMatch(stack -> stack.is(expected)),
            "harvest form " + id);
        collected = !harvest.isEmpty();
      }
      h.assertTrue(collected && tile.performHarvest() == null, "regrow after collecting " + id);
      if (id.endsWith("_coral_block")) {
        h.assertTrue(
            card.getGrowthDuration(tile) > named(id.replace("_block", "")).getGrowthDuration(tile),
            "block cycle cost " + id);
      }
    }
    for (Item processed :
        new Item[] {Items.CHORUS_FRUIT, Items.POPPED_CHORUS_FRUIT, Items.DRIED_KELP}) {
      h.assertTrue(
          Crops.instance.getBaseSeed(new ItemStack(processed)) == null,
          "processed item is not a specimen");
    }
    h.succeed();
  }

  @GameTest(template = EMPTY)
  public static void gardenLeafBedRequiresMaturePoplarAndYieldsOneWithoutSeeds(GameTestHelper h) {
    TileEntityCrop bed = empty(h).transformCropBlock(named("leaf_litter"), 2);
    advanceOneStage(bed);
    h.assertValueEqual(bed.getCurrentAge(), 2, "no poplar");
    plantMaturePoplar(h);
    TileEntityCrop poplar = (TileEntityCrop) h.getLevel().getBlockEntity(h.absolutePos(POS.east()));
    poplar.setCurrentAge(3);
    advanceOneStage(bed);
    h.assertValueEqual(bed.getCurrentAge(), 2, "young poplar");
    poplar.setCurrentAge(4);
    advanceOneStage(bed);
    h.assertValueEqual(bed.getCurrentAge(), 3, "mature poplar");
    bed.setStatGain(31);
    h.assertFalse(bed.getCrop().canCross(bed), "bed cannot serve as a parent");
    h.assertTrue(
        ItemCropSeed.generateItemStackFromValues(bed.getCrop(), 1, 1, 1, 4).isEmpty(),
        "no seed bag");
    var drops = bed.performHarvest();
    h.assertTrue(
        drops.size() == 1 && drops.get(0).is(Items.LEAF_LITTER) && drops.get(0).getCount() == 1,
        "one litter");
    h.assertTrue(bed.pick() && crop(h).getCrop() == null, "lift bed");
    h.assertItemEntityPresent(Items.LEAF_LITTER, POS, 2);
    h.succeed();
  }

  @GameTest(template = EMPTY, timeoutTicks = 100)
  public static void gardenAlgaeLightRespondsToEachWaterSourceAndHarvest(GameTestHelper h) {
    for (Direction side : Direction.Plane.HORIZONTAL)
      h.setBlock(POS.below().relative(side), Blocks.STONE);
    TileEntityCrop algae = empty(h).transformCropBlock(named("tidal_lantern_algae"), 2);
    advanceOneStage(algae);
    h.assertValueEqual(algae.getCurrentAge(), 2, "dry immature algae");
    Direction[] sides = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
    for (int n = 1; n <= 4; n++) {
      final int sources = n;
      h.runAfterDelay(
          1 + (n - 1) * 4,
          () -> {
            h.setBlock(POS.below().relative(sides[sources - 1]), Blocks.WATER);
            if (sources == 1) {
              h.assertValueEqual(
                  algae.getBlockState().getLightEmission(), 0, "immature algae emits no light");
              advanceOneStage(algae);
            }
          });
      h.runAfterDelay(
          4 + (n - 1) * 4,
          () -> {
            h.assertValueEqual(
                algae.getBlockState().getLightEmission(),
                3 + sources * 3,
                "source-dependent light " + sources);
            h.assertValueEqual(
                algae.getCrop().getGains(algae)[0].getCount(),
                sources >= 3 ? 2 : 1,
                "source-dependent harvest");
          });
    }
    h.runAfterDelay(
        17,
        () -> {
          for (Direction side : sides) h.setBlock(POS.below().relative(side), Blocks.STONE);
        });
    h.runAfterDelay(
        20,
        () -> {
          h.assertValueEqual(
              algae.getBlockState().getLightEmission(), 0, "drained algae stops emitting");
          h.assertTrue(algae.performHarvest() == null, "drained algae cannot be harvested");
          h.setBlock(POS.below().north(), Blocks.WATER);
        });
    h.runAfterDelay(
        23,
        () -> {
          h.assertValueEqual(
              algae.getBlockState().getLightEmission(), 6, "restored water relights mature algae");
          h.assertTrue(algae.performHarvest() != null, "harvest restored algae");
          h.assertValueEqual(
              algae.getBlockState().getLightEmission(), 0, "harvest extinguishes it immediately");
          h.succeed();
        });
  }

  @GameTest(template = EMPTY)
  public static void gardenAutumnShrubShearsAndHarvesterChooseDifferentStages(GameTestHelper h) {
    BlockPos machinePos = POS.east();
    h.setBlock(machinePos, Ic2Blocks.CROP_HARVESTER);
    var machine =
        (ic2.core.block.machine.tileentity.TileEntityCropHarvester)
            h.getLevel().getBlockEntity(h.absolutePos(machinePos));
    TileEntityCrop shrub = empty(h).transformCropBlock(named("autumn_carpet_bush"), 3);
    Player player = h.makeMockPlayer(GameType.SURVIVAL);
    h.assertFalse(
        shrub.rightClick(player, InteractionHand.MAIN_HAND), "bare hand leaves red leaves");
    machine.scanX = -2;
    machine.scanY = machine.scanZ = 0;
    machine.scan();
    h.assertValueEqual(shrub.getCurrentAge(), 3, "harvester waits");
    player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHEARS));
    h.assertTrue(shrub.getCrop().getGains(shrub)[0].is(Items.RED_SHRUB), "early product");
    var hit =
        new BlockHitResult(
            Vec3.atCenterOf(h.absolutePos(POS)), Direction.UP, h.absolutePos(POS), false);
    h.assertTrue(
        ((Ic2TileEntityBlock) h.getBlockState(POS).getBlock())
            .useWithoutItem(h.getBlockState(POS), h.getLevel(), h.absolutePos(POS), player, hit)
            .consumesAction(),
        "block interaction uses offhand shears when the main hand is empty");
    h.assertValueEqual(player.getOffhandItem().getDamageValue(), 1, "shears wear");
    h.assertValueEqual(shrub.getCurrentAge(), 2, "after early harvest");
    h.assertTrue(shrub.performHarvest() == null, "cannot take leaves immediately after shearing");
    shrub.setStatGain(31);
    for (int attempt = 0; attempt < 32 && machine.contentSlot.isEmpty(); attempt++) {
      shrub.setCurrentAge(4);
      h.assertValueEqual(shrub.getCrop().getGains(shrub)[0].getCount(), 3, "late base yield");
      machine.scanX = -2;
      machine.scanY = machine.scanZ = 0;
      machine.scan();
    }
    h.assertTrue(machine.contentSlot.get(0).is(Items.LEAF_LITTER), "machine stored litter");
    h.assertValueEqual(shrub.getCurrentAge(), 2, "after late harvest");
    h.succeed();
  }

  @GameTest(template = EMPTY)
  public static void gardenBedsAndCanalsGateRegrowthAndPreserveTheChorusCycle(GameTestHelper h) {
    h.setBlock(POS.above(), Blocks.SEA_LANTERN);
    h.runAfterDelay(
        5,
        () -> {
          h.setBlock(POS.below(2), Blocks.DIRT);
          TileEntityCrop layered = empty(h).transformCropBlock(named("layered_shelf_mushroom"), 2);
          advanceOneStage(layered);
          h.assertValueEqual(layered.getCurrentAge(), 2, "missing logs");
          h.setBlock(POS.below(2), Blocks.POPLAR_LOG);
          advanceOneStage(layered);
          h.assertValueEqual(layered.getCurrentAge(), 3, "log bed restores growth");
          ItemStack cap = layered.getCrop().getGains(layered)[0];
          h.assertTrue(cap.is(Items.SHELF_MUSHROOM) && cap.getCount() == 2, "two shelf mushrooms");
          h.assertValueEqual(
              layered.getCrop().getGrowthDuration(layered),
              named("shelf_mushroom").getGrowthDuration(layered) * 3 / 2,
              "layered regrowth");
          TileEntityCrop bamboo = empty(h).transformCropBlock(named("fiber_bamboo"), 2);
          advanceOneStage(bamboo);
          h.assertValueEqual(bamboo.getCurrentAge(), 3, "fiber bamboo in light");
          ItemStack[] stalks = bamboo.getCrop().getGains(bamboo);
          h.assertTrue(
              stalks.length == 2
                  && stalks[0].is(Items.BAMBOO)
                  && stalks[0].getCount() == 3
                  && stalks[1].is(Items.STRING)
                  && stalks[1].getCount() == 1,
              "three bamboo and one string");
          for (String id : new String[] {"chorus_flower", "bell_chorus"}) {
            CropCard card = named(id);
            TileEntityCrop chorus = empty(h).transformCropBlock(card, 2);
            h.setBlock(POS.below(2), Blocks.DIRT);
            advanceOneStage(chorus);
            h.assertValueEqual(chorus.getCurrentAge(), 2, "missing end stone " + id);
            h.setBlock(POS.below(2), Blocks.END_STONE);
            if (id.equals("bell_chorus")) {
              advanceOneStage(chorus);
              h.assertValueEqual(chorus.getCurrentAge(), 2, "missing irrigation");
              h.setBlock(POS.west().below().north(), Blocks.WATER);
            }
            int workload = 0;
            for (int stage = 2; stage < card.getMaxAge(); stage++) {
              workload += card.getGrowthDuration(chorus);
              advanceOneStage(chorus);
              h.assertValueEqual(chorus.getCurrentAge(), stage + 1, "restored habitat " + id);
            }
            ItemStack[] fruit = card.getGains(chorus);
            h.assertTrue(
                Arrays.stream(fruit).allMatch(stack -> stack.is(Items.CHORUS_FRUIT)),
                "ordinary fruit");
            int fruitCount = Arrays.stream(fruit).mapToInt(ItemStack::getCount).sum();
            h.assertValueEqual(
                fruitCount, id.equals("bell_chorus") ? 3 : 1, "base fruit per cycle");
            h.assertValueEqual(workload, 800 * fruitCount, "regrowth points per fruit");
            h.assertTrue(
                chorus.performHarvest() != null && chorus.getCurrentAge() == 2,
                "harvest resets to two");
          }
          h.succeed();
        });
  }

  @GameTest(template = EMPTY, timeoutTicks = 200)
  public static void gardenUndergroundFungusNeedsBothShadeAndNylium(GameTestHelper h) {
    TileEntityCrop fungus = empty(h).transformCropBlock(named("shroomlight_fungus"), 2);
    h.setBlock(POS.below(2), Blocks.CRIMSON_NYLIUM);
    for (Direction side : Direction.Plane.HORIZONTAL) h.setBlock(POS.relative(side), Blocks.STONE);
    h.setBlock(POS.above(), Blocks.SEA_LANTERN);
    h.runAfterDelay(
        5,
        () -> {
          h.assertTrue(fungus.getLightLevel() > 7, "bright test bed");
          advanceOneStage(fungus);
          h.assertValueEqual(fungus.getCurrentAge(), 2, "bright nylium insufficient");
          h.setBlock(POS.above(), Blocks.STONE);
          // Enclose the farmland too so sideways skylight cannot enter below the rack.
          for (Direction side : Direction.Plane.HORIZONTAL)
            h.setBlock(POS.below().relative(side), Blocks.STONE);
          h.setBlock(POS.below(2), Blocks.NETHERRACK);
        });
    h.succeedWhen(
        () -> {
          h.assertTrue(
              h.getTick() > 5 && fungus.getLightLevel() <= 7,
              "shaded test bed, actual light " + fungus.getLightLevel());
          advanceOneStage(fungus);
          h.assertValueEqual(fungus.getCurrentAge(), 2, "netherrack insufficient");
          h.setBlock(POS.below(2), Blocks.WARPED_NYLIUM);
          advanceOneStage(fungus);
          h.assertValueEqual(fungus.getCurrentAge(), 3, "shaded nylium works");
          h.assertTrue(
              fungus.getCrop().getGains(fungus)[0].is(Items.SHROOMLIGHT), "one light block");
          h.assertValueEqual(
              fungus.getBlockState().getLightEmission(), 0, "spots do not light up the bed");
        });
  }

  @GameTest(template = EMPTY)
  public static void gardenBellChorusBonusesStayInOneMachineStackPerBatch(GameTestHelper h) {
    BlockPos machinePos = POS.east();
    h.setBlock(machinePos, Ic2Blocks.CROP_HARVESTER);
    var machine =
        (ic2.core.block.machine.tileentity.TileEntityCropHarvester)
            h.getLevel().getBlockEntity(h.absolutePos(machinePos));
    var energy = machine.getComponent(ic2.core.block.comp.Energy.class);
    CropCard card = named("bell_chorus");
    TileEntityCrop plant = empty(h).transformCropBlock(card, 5);
    plant.setStatGain(31);
    boolean sawMultiFruitBonus = false;
    int machineFruit = 0;
    for (int attempt = 0; attempt < 50; attempt++) {
      plant.setCurrentAge(5);
      for (var stack : plant.performHarvest()) {
        h.assertTrue(
            stack.is(Items.CHORUS_FRUIT) && stack.getCount() >= 3 && stack.getCount() <= 6,
            "one stack per base batch, independent bonus for each fruit");
        sawMultiFruitBonus |= stack.getCount() >= 5;
      }
      plant.setCurrentAge(5);
      machine.contentSlot.clear();
      energy.addEnergy(1000);
      double before = energy.getEnergy();
      machine.scanX = -2;
      machine.scanY = machine.scanZ = 0;
      machine.scan();
      int spent = (int) (before - energy.getEnergy()) - 1;
      int fruit = 0;
      for (var stack : machine.contentSlot) {
        if (stack.isEmpty()) continue;
        h.assertTrue(stack.is(Items.CHORUS_FRUIT), "stored fruit");
        fruit += stack.getCount();
      }
      int batches = spent / 20;
      h.assertTrue(
          spent % 20 == 0 && fruit >= batches * 3 && fruit <= batches * 6,
          "unchanged EU per batch");
      machineFruit += fruit;
    }
    h.assertTrue(
        sawMultiFruitBonus && machineFruit > 0, "multi-fruit bonuses and automatic collection");
    h.succeed();
  }

  @GameTest(template = EMPTY)
  public static void gardenNyliumSurvivesRandomTicksOnlyUnderFarmlandWithCropRack(
      GameTestHelper h) {
    var bedPos = POS.below(2);
    var random = net.minecraft.util.RandomSource.create(810L);
    for (var nylium :
        new net.minecraft.world.level.block.Block[] {Blocks.CRIMSON_NYLIUM, Blocks.WARPED_NYLIUM}) {
      var rack = empty(h);
      h.setBlock(bedPos, nylium);
      h.getBlockState(bedPos).randomTick(h.getLevel(), h.absolutePos(bedPos), random);
      h.assertTrue(h.getBlockState(bedPos).is(nylium), "empty rack protects " + nylium);
      rack.setCrossingBase(true);
      h.getBlockState(bedPos).randomTick(h.getLevel(), h.absolutePos(bedPos), random);
      h.assertTrue(h.getBlockState(bedPos).is(nylium), "breeding rack protects " + nylium);
      rack.transformCropBlock(named("shroomlight_fungus"), 1);
      h.getBlockState(bedPos).randomTick(h.getLevel(), h.absolutePos(bedPos), random);
      h.assertTrue(h.getBlockState(bedPos).is(nylium), "planted rack protects " + nylium);

      h.setBlock(bedPos, Blocks.NETHERRACK);
      h.assertFalse(
          ic2.core.crop.CropRequirement.NYLIUM_BED.matches(crop(h)), "removed bed stays removed");
      h.setBlock(bedPos, nylium);
      h.getLevel().removeBlockEntity(h.absolutePos(POS));
      h.setBlock(POS, Blocks.AIR);
      h.getBlockState(bedPos).randomTick(h.getLevel(), h.absolutePos(bedPos), random);
      h.assertTrue(
          h.getBlockState(bedPos).is(Blocks.NETHERRACK), "unracked farmland reverts " + nylium);

      empty(h);
      // Sand supports IC2 racks but does not constitute this cultivation bed.
      h.setBlock(POS.below(), Blocks.SAND);
      h.setBlock(bedPos, nylium);
      h.getBlockState(bedPos).randomTick(h.getLevel(), h.absolutePos(bedPos), random);
      h.assertTrue(
          h.getBlockState(bedPos).is(Blocks.NETHERRACK), "unrelated cover reverts " + nylium);
    }
    h.succeed();
  }
}
