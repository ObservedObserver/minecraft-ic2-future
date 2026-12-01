package ic2.core.crop;

import ic2.api.crops.ICropTile;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Conditions on the centre of the rack, including while it has no crop card. */
public enum CropRequirement {
  LIGHT_9,
  LIGHT_12,
  DARK_7,
  LOG_BED,
  NYLIUM_BED,
  END_STONE_BED,
  WATER,
  OPPOSITE_WATER;

  public boolean matches(ICropTile tile) {
    Level world = tile.getWorldObj();
    BlockPos rack = tile.getPosition();
    return switch (this) {
      case LIGHT_9 -> tile.getLightLevel() >= 9;
      case LIGHT_12 -> tile.getLightLevel() >= 12;
      case DARK_7 -> tile.getLightLevel() <= 7;
      case LOG_BED -> world.getBlockState(rack.below(2)).is(BlockTags.LOGS);
      case END_STONE_BED -> world.getBlockState(rack.below(2)).is(Blocks.END_STONE);
      case NYLIUM_BED -> world.getBlockState(rack.below(2)).is(BlockTags.NYLIUM);
      case WATER -> nearWater(world, rack);
      case OPPOSITE_WATER -> {
        BlockPos soil = rack.below();
        yield (source(world, soil.east()) && source(world, soil.west()))
            || (source(world, soil.north()) && source(world, soil.south()));
      }
    };
  }

  private static boolean nearWater(Level world, BlockPos rack) {
    for (int dx = -1; dx <= 1; dx++) {
      for (int dz = -1; dz <= 1; dz++) {
        if ((dx != 0 || dz != 0) && source(world, rack.offset(dx, -1, dz))) return true;
      }
    }
    return false;
  }

  public static int cardinalWater(Level world, BlockPos rack) {
    int count = 0;
    BlockPos soil = rack.below();
    for (var direction : net.minecraft.core.Direction.Plane.HORIZONTAL) {
      if (source(world, soil.relative(direction))) count++;
    }
    return count;
  }

  private static boolean source(Level world, BlockPos pos) {
    if (!world.hasChunkAt(pos)) return false;
    BlockState state = world.getBlockState(pos);
    return state.is(Blocks.WATER) && state.getFluidState().isSource();
  }
}
