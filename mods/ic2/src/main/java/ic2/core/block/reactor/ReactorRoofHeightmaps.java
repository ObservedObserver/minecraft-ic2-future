package ic2.core.block.reactor;

import ic2.core.ref.Ic2Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;

/** Raises legacy weather heights for existing reactor roofs without changing any blocks. */
public final class ReactorRoofHeightmaps {
  private ReactorRoofHeightmaps() {}

  public static void repairLoadedChunk(LevelChunk chunk) {
    if (chunk.getLevel().isClientSide()) return;
    var sections = chunk.getSections();
    Heightmap heightmap = null;
    boolean changed = false;
    for (int index = sections.length - 1; index >= 0; index--) {
      var section = sections[index];
      if (!section.maybeHas(ReactorRoofHeightmaps::isReactorRoof)) continue;
      if (heightmap == null) {
        heightmap = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.MOTION_BLOCKING);
      }
      int bottom = chunk.getSectionYFromSectionIndex(index) * 16;
      for (int x = 0; x < 16; x++) {
        for (int z = 0; z < 16; z++) {
          for (int y = 15; y >= 0 && bottom + y >= heightmap.getFirstAvailable(x, z); y--) {
            BlockState state = section.getBlockState(x, y, z);
            if (isReactorRoof(state)) {
              changed |= heightmap.update(x, bottom + y, z, state);
              break;
            }
          }
        }
      }
    }
    if (changed) chunk.markUnsaved();
  }

  private static boolean isReactorRoof(BlockState state) {
    return state.is(Ic2Blocks.REACTOR_VESSEL)
        || state.is(Ic2Blocks.REACTOR_ACCESS_HATCH)
        || state.is(Ic2Blocks.REACTOR_FLUID_PORT)
        || state.is(Ic2Blocks.REACTOR_REDSTONE_PORT);
  }
}
