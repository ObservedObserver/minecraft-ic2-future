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

  @GameTest(template = EMPTY)
  public static void excludedDecorativePlantsAndShelfMushroomRemainUnsupported(GameTestHelper h) {
    for (Item item :
        new Item[] {Items.RED_SHRUB, Items.BUSH, Items.FIREFLY_BUSH, Items.SHELF_MUSHROOM}) {
      h.assertTrue(
          Crops.instance.getBaseSeed(new ItemStack(item)) == null,
          "excluded plant must not be enabled: " + item);
    }
    h.succeed();
  }
}
