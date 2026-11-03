package ic2.core.gametest;

import ic2.compat.GameTest;
import ic2.core.ref.Ic2Blocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

/** Temporary audit only. Successful assertions reproduce the missing heightmap entry. */
public class RainHeightmapAudit {
  @GameTest(template = "gametest/empty7x7x7", timeoutTicks = 240)
  public static void compareRoofHeightmapAndRain(GameTestHelper helper) {
    var level = helper.getLevel();
    level.getServer().setWeatherParameters(0, 10000, true, false);
    level.setRainLevel(1.0F);
    Block[] roofs = {Blocks.AIR, Blocks.STONE, Ic2Blocks.REACTOR_VESSEL,
        Ic2Blocks.REACTOR_ACCESS_HATCH, Ic2Blocks.REACTOR_FLUID_PORT,
        Ic2Blocks.REACTOR_REDSTONE_PORT};
    BlockPos sample = helper.absolutePos(new BlockPos(3, 24, 3));
    BlockPos roof = helper.absolutePos(new BlockPos(3, 26, 3));
    net.minecraft.server.commands.FillBiomeCommand.fill(level,
        sample.offset(-2, -2, -2), sample.offset(2, 2, 2),
        level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.BIOME)
            .getOrThrow(net.minecraft.world.level.biome.Biomes.PLAINS));
    for (int i = 0; i < roofs.length; i++) {
      Block block = roofs[i];
      int start = i * 30 + 1;
      helper.runAtTickTime(start, () -> {
        for (int x = 2; x <= 4; x++) {
          for (int z = 2; z <= 4; z++) {
            helper.setBlock(new BlockPos(x, 26, z), block);
          }
        }
      });
      helper.runAtTickTime(start + 20, () -> {
        var state = block.defaultBlockState();
        int height = level.getHeight(Heightmap.Types.MOTION_BLOCKING,
            sample.getX(), sample.getZ());
        boolean tagged = state.is(BlockTags.BLOCKS_MOTION_IN_HEIGHTMAP);
        boolean sky = level.canSeeSky(sample);
        boolean rain = level.isRainingAt(sample);
        System.out.println("RAIN_AUDIT block=" + BuiltInRegistries.BLOCK.getKey(block)
            + " height=" + height + " roofY=" + roof.getY()
            + " tagged=" + tagged + " sky=" + sky + " rainingAt=" + rain
            + " solidRender=" + state.isSolidRender());
        if (block == Blocks.AIR) {
          helper.assertTrue(sky && rain, "open air must actually receive rain");
        } else {
          helper.assertTrue(!sky && !rain, "opaque roof must prevent gameplay rain");
          if (block == Blocks.STONE) {
            helper.assertTrue(tagged && height == roof.getY() + 1,
                "vanilla stone must stop the rendered rain column at roof");
          } else {
            helper.assertTrue(!tagged && height < sample.getY(),
                "reproduce IC2 roof missing from weather heightmap");
          }
        }
      });
    }
    helper.runAtTickTime(185, helper::succeed);
  }
}
