package ic2.core.gametest;

import ic2.api.crops.Crops;
import ic2.compat.GameTest;
import ic2.core.IC2;
import ic2.core.block.machine.tileentity.TileEntitySolarDistiller;
import ic2.core.block.tileentity.Ic2TileEntityBlock;
import ic2.core.crop.Ic2Crops;
import ic2.core.crop.TileEntityCrop;
import ic2.core.proxy.EnvProxy.BiomeType;
import ic2.core.ref.Ic2Blocks;
import ic2.core.util.BiomeUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmlandBlock;

public class BiomeTypeGameTests {
  private static final String EMPTY = "gametest/empty3x3x3";
  private static final BlockPos POS = new BlockPos(1, 2, 1);

  @GameTest(template = EMPTY)
  public static void modernVanillaBiomesExposeLegacyTypes(GameTestHelper h) {
    has(h, Biomes.SWAMP, BiomeType.SWAMP, BiomeType.WET);
    has(h, Biomes.MANGROVE_SWAMP, BiomeType.SWAMP, BiomeType.WET);
    has(h, Biomes.JUNGLE, BiomeType.JUNGLE, BiomeType.WET);
    has(h, Biomes.FOREST, BiomeType.FOREST);
    has(h, Biomes.MUSHROOM_FIELDS, BiomeType.MUSHROOM);
    has(h, Biomes.RIVER, BiomeType.RIVER, BiomeType.WATER);
    has(h, Biomes.OCEAN, BiomeType.OCEAN, BiomeType.WATER);
    has(h, Biomes.DESERT, BiomeType.HOT, BiomeType.DRY, BiomeType.SANDY);
    has(h, Biomes.SNOWY_PLAINS, BiomeType.COLD, BiomeType.SNOWY);
    has(h, Biomes.TAIGA, BiomeType.CONIFEROUS);
    has(h, Biomes.BADLANDS, BiomeType.MESA);
    has(h, Biomes.NETHER_WASTES, BiomeType.NETHER);
    has(h, Biomes.THE_END, BiomeType.END);
    h.succeed();
  }

  @GameTest(template = EMPTY)
  public static void membershipAndEnumerationAgreeAndUnknownBiomesStayUnclassified(GameTestHelper h) {
    var registry = h.getLevel().registryAccess().lookupOrThrow(Registries.BIOME);
    registry.listElements().forEach(biome -> {
      var types = IC2.envProxy.getBiomeTypes(biome);
      for (BiomeType type : BiomeType.values()) {
        h.assertTrue(types.contains(type) == IC2.envProxy.biomeHasType(biome, type), "query consistency " + type);
      }
    });
    h.assertTrue(IC2.envProxy.getBiomeTypes(Holder.direct(biome(h, Biomes.JUNGLE).value())).isEmpty(),
        "an untagged direct holder must not acquire types through name or temperature guessing");
    h.succeed();
  }

  @GameTest(template = EMPTY)
  public static void cropBiomeBonusesKeepMaximumNonnegativeRule(GameTestHelper h) {
    bonus(h, Biomes.SWAMP, 10, 10);
    bonus(h, Biomes.MANGROVE_SWAMP, 10, 10);
    bonus(h, Biomes.JUNGLE, 10, 10);
    bonus(h, Biomes.FOREST, 0, 5);
    bonus(h, Biomes.MUSHROOM_FIELDS, 0, 5);
    bonus(h, Biomes.RIVER, 10, 2);
    bonus(h, Biomes.DESERT, 0, 0);
    bonus(h, Biomes.SAVANNA, 0, 0);
    bonus(h, Biomes.NETHER_WASTES, 0, 0);
    bonus(h, Biomes.THE_END, 0, 0);
    h.succeed();
  }

  @GameTest(template = EMPTY)
  public static void realCropReceivesBiomeAndStorageContributions(GameTestHelper h) {
    setBiome(h, Biomes.SWAMP);
    h.setBlock(POS.below(), Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, 7));
    h.setBlock(POS, Ic2Blocks.CROP_STICK.defaultBlockState().setValue(Ic2TileEntityBlock.CROSSING_BASE, false));
    TileEntityCrop crop = h.getBlockEntity(POS, TileEntityCrop.class);
    crop.setStorageWater(200);
    crop.setStorageNutrients(100);
    crop.updateTerrainHumidity();
    crop.updateTerrainNutrients();
    h.assertValueEqual(crop.getTerrainHumidity(), 22, "swamp 10 + farmland 2 + stored water 10");
    h.assertValueEqual(crop.getTerrainNutrients(), 15, "swamp 10 + stored fertilizer 5");
    setBiome(h, Biomes.FOREST);
    crop.updateTerrainHumidity();
    crop.updateTerrainNutrients();
    h.assertValueEqual(crop.getTerrainHumidity(), 12, "forest keeps independent moisture contributions");
    h.assertValueEqual(crop.getTerrainNutrients(), 10, "forest 5 + fertilizer 5");
    h.succeed();
  }

  @GameTest(template = EMPTY)
  public static void solarDistillerAndSteamEnvironmentUseHotColdAndTemperateBiomes(GameTestHelper h) {
    h.setBlock(POS, Ic2Blocks.SOLAR_DISTILLER);
    TileEntitySolarDistiller distiller = h.getBlockEntity(POS, TileEntitySolarDistiller.class);
    for (var row : new Object[][] {{Biomes.DESERT, 36, 45}, {Biomes.SNOWY_PLAINS, 144, 0}, {Biomes.PLAINS, 72, 25}}) {
      @SuppressWarnings("unchecked") ResourceKey<Biome> key = (ResourceKey<Biome>) row[0];
      setBiome(h, key);
      h.assertValueEqual(distiller.getTickRate(), row[1], "distiller period " + key);
      h.assertValueEqual(BiomeUtil.getBiomeTemperature(h.getLevel(), h.absolutePos(POS)), row[2], "steam ambient " + key);
    }
    h.succeed();
  }

  @GameTest(template = EMPTY)
  public static void eatingCropRegainsSwampAndMountainGrowthModifier(GameTestHelper h) {
    h.setBlock(POS.below(), Blocks.FARMLAND);
    h.setBlock(POS, Ic2Blocks.CROP_STICK.defaultBlockState().setValue(Ic2TileEntityBlock.CROSSING_BASE, false));
    TileEntityCrop crop = h.getBlockEntity(POS, TileEntityCrop.class);
    crop.setTerrainAirQuality(0);
    setBiome(h, Biomes.PLAINS);
    int normal = Ic2Crops.cropEatingPlant.getGrowthDuration(crop);
    setBiome(h, Biomes.SWAMP);
    h.assertValueEqual(Ic2Crops.cropEatingPlant.getGrowthDuration(crop), (int) (normal / 1.5F), "swamp growth duration");
    setBiome(h, Biomes.JAGGED_PEAKS);
    h.assertValueEqual(Ic2Crops.cropEatingPlant.getGrowthDuration(crop), (int) (normal / 1.5F), "mountain growth duration");
    h.succeed();
  }

  private static Holder<Biome> biome(GameTestHelper h, ResourceKey<Biome> key) {
    return h.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(key);
  }

  private static void has(GameTestHelper h, ResourceKey<Biome> key, BiomeType... types) {
    for (BiomeType type : types) {
      h.assertTrue(IC2.envProxy.biomeHasType(biome(h, key), type), key + " must be " + type);
    }
  }

  private static void bonus(GameTestHelper h, ResourceKey<Biome> key, int humidity, int nutrients) {
    h.assertValueEqual(Crops.instance.getHumidityBiomeBonus(biome(h, key)), humidity, "humidity " + key);
    h.assertValueEqual(Crops.instance.getNutrientBiomeBonus(biome(h, key)), nutrients, "nutrients " + key);
  }

  private static void setBiome(GameTestHelper h, ResourceKey<Biome> key) {
    BlockPos p = h.absolutePos(POS);
    String command = "fillbiome " + (p.getX() - 8) + " " + (p.getY() - 8) + " " + (p.getZ() - 8)
        + " " + (p.getX() + 8) + " " + (p.getY() + 8) + " " + (p.getZ() + 8) + " " + key.identifier();
    var server = h.getLevel().getServer();
    server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withLevel(h.getLevel()).withSuppressedOutput(), command);
    h.assertTrue(h.getLevel().getBiome(h.absolutePos(POS)).is(key), "test must actually change the queried biome");
  }
}
