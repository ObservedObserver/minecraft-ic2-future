package ic2.core.gametest;

import ic2.compat.GameTest;
import ic2.core.block.reactor.ReactorRoofHeightmaps;
import ic2.core.ref.Ic2Blocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

/** Weather uses the loaded MOTION_BLOCKING heightmap, independently of collision shape. */
public final class ReactorRoofGameTests {
  @GameTest(template = "gametest/empty3x3x3")
  public static void pressureVesselStopsRainHeightmap(GameTestHelper helper) {
    checkRoof(helper, Ic2Blocks.REACTOR_VESSEL);
  }

  @GameTest(template = "gametest/empty3x3x3")
  public static void accessHatchStopsRainHeightmap(GameTestHelper helper) {
    checkRoof(helper, Ic2Blocks.REACTOR_ACCESS_HATCH);
  }

  @GameTest(template = "gametest/empty3x3x3")
  public static void fluidPortStopsRainHeightmap(GameTestHelper helper) {
    checkRoof(helper, Ic2Blocks.REACTOR_FLUID_PORT);
  }

  @GameTest(template = "gametest/empty3x3x3")
  public static void redstonePortStopsRainHeightmap(GameTestHelper helper) {
    checkRoof(helper, Ic2Blocks.REACTOR_REDSTONE_PORT);
  }

  private static void checkRoof(GameTestHelper helper, Block block) {
    var level = helper.getLevel();
    // Stay above the GameTest template and its framework ceiling.
    BlockPos roof = helper.absolutePos(new BlockPos(1, 24, 1));
    int baseline = level.getHeight(Heightmap.Types.MOTION_BLOCKING, roof.getX(), roof.getZ());
    helper.assertTrue(baseline < roof.getY(), "roof column must start unobstructed");
    var chunk = level.getChunkAt(roof);
    var heightmap = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.MOTION_BLOCKING);
    long[] legacyHeights = heightmap.getRawData().clone();
    try {
      level.setBlockAndUpdate(roof, Blocks.STONE.defaultBlockState());
      helper.assertValueEqual(
          level.getHeight(Heightmap.Types.MOTION_BLOCKING, roof.getX(), roof.getZ()),
          roof.getY() + 1,
          "stone control stops rain above the roof");
      level.setBlockAndUpdate(roof, block.defaultBlockState());
      helper.assertValueEqual(
          level.getHeight(Heightmap.Types.MOTION_BLOCKING, roof.getX(), roof.getZ()),
          roof.getY() + 1,
          "replacing stone with reactor shell preserves the rain boundary");
      // A pre-fix save contains the roof blocks but retains the original lower height.
      heightmap.setRawData(chunk, Heightmap.Types.MOTION_BLOCKING, legacyHeights);
      helper.assertValueEqual(
          level.getHeight(Heightmap.Types.MOTION_BLOCKING, roof.getX(), roof.getZ()),
          baseline,
          "legacy heightmap fixture ignores the existing roof");
      ReactorRoofHeightmaps.repairLoadedChunk(chunk);
      helper.assertValueEqual(
          level.getHeight(Heightmap.Types.MOTION_BLOCKING, roof.getX(), roof.getZ()),
          roof.getY() + 1,
          "loading a legacy chunk raises the rain boundary to the existing roof");
      ReactorRoofHeightmaps.repairLoadedChunk(chunk);
      helper.assertValueEqual(
          level.getHeight(Heightmap.Types.MOTION_BLOCKING, roof.getX(), roof.getZ()),
          roof.getY() + 1,
          "repeated legacy repair preserves the correct height");
      level.setBlockAndUpdate(roof.above(2), Blocks.STONE.defaultBlockState());
      ReactorRoofHeightmaps.repairLoadedChunk(chunk);
      helper.assertValueEqual(
          level.getHeight(Heightmap.Types.MOTION_BLOCKING, roof.getX(), roof.getZ()),
          roof.getY() + 3,
          "repair preserves a higher existing vanilla roof");
    } finally {
      level.setBlockAndUpdate(roof.above(2), Blocks.AIR.defaultBlockState());
      level.setBlockAndUpdate(roof, Blocks.AIR.defaultBlockState());
    }
    helper.assertValueEqual(
        level.getHeight(Heightmap.Types.MOTION_BLOCKING, roof.getX(), roof.getZ()),
        baseline,
        "removing roof restores the original rain boundary");
    helper.succeed();
  }
}
