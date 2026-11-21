package dev.ic2.infrastructure.quarry;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Plans seals on the fixed work area's outside faces before each adjacent cut. */
final class QuarryLining {
  private final QuarryEntity quarry;
  private final ServerLevel level;
  private final Map<BlockPos, BlockState> observed;
  private final ItemStack supply;
  final Map<BlockPos, BlockState> walls = new LinkedHashMap<>();

  QuarryLining(QuarryEntity quarry, ServerLevel level, Map<BlockPos, BlockState> observed,
      ItemStack supply) {
    this.quarry = quarry;
    this.level = level;
    this.observed = observed;
    this.supply = supply;
  }

  boolean plan(int startX, int startZ) {
    Direction right = quarry.controller ? quarry.right() : Direction.EAST;
    Direction forward = quarry.controller ? quarry.forward() : Direction.SOUTH;
    for (int x = startX; x < Math.min(startX + 3, quarry.width); x++)
      for (int z = startZ; z < Math.min(startZ + 3, quarry.depth); z++) {
        var cell = quarry.workPos(x, z);
        if (observed.get(cell).is(Blocks.BEDROCK)) continue;
        var above = cell.above();
        var roof = observe(above);
        if (roof.getFluidState().is(FluidTags.WATER) && canFlowOut(roof, above, Direction.DOWN))
          return quarry.fail("water_above", above, roof);
        if (x == 0 && !edge(cell, right.getOpposite())) return false;
        if (x == quarry.width - 1 && !edge(cell, right)) return false;
        if (z == 0 && !edge(cell, forward.getOpposite())) return false;
        if (z == quarry.depth - 1 && !edge(cell, forward)) return false;
      }
    return true;
  }

  private boolean edge(BlockPos cell, Direction outward) {
    var wall = cell.relative(outward);
    if (!level.hasChunkAt(wall)) return quarry.fail("unloaded", wall, null);
    var before = observe(wall);
    if (isSeal(before, wall)) return true;

    var fluid = before.getFluidState();
    if (!fluid.isEmpty() && !fluid.is(FluidTags.WATER))
      return quarry.fail("inflow", wall, before);
    boolean wet = fluid.is(FluidTags.WATER) && canFlowOut(before, wall, outward.getOpposite());
    if (!wet) {
      // A dry gap can begin taking water as soon as excavation opens the inner face.
      for (var fromWall : new Direction[] {outward, outward.getClockWise(), outward.getCounterClockWise(), Direction.UP}) {
        var source = wall.relative(fromWall);
        if (!level.hasChunkAt(source)) return quarry.fail("unloaded", source, null);
        var state = observe(source);
        if (state.getFluidState().isEmpty() || !canFlowOut(state, source, fromWall.getOpposite())) continue;
        if (!state.getFluidState().is(FluidTags.WATER)) return quarry.fail("inflow", source, state);
        wet = true;
        break;
      }
    }
    if (!wet) return true;
    if (!quarry.liningEnabled) return quarry.fail("inflow", wall, before);
    if (!before.isAir() && !before.is(Blocks.WATER)) return quarry.fail("lining_blocked", wall, before);
    if (walls.size() >= supply.getCount()) return quarry.fail("lining_material", wall, before);
    if (!(supply.getItem() instanceof BlockItem item)) return quarry.fail("lining_invalid", wall, before);
    var material = item.getBlock().defaultBlockState();
    if (material.hasBlockEntity() || !isSeal(material, wall) || !material.canSurvive(level, wall))
      return quarry.fail("lining_invalid", wall, before);
    if (!level.isInWorldBounds(wall) || !level.getWorldBorder().isWithinBounds(wall))
      return quarry.fail("lining_denied", wall, before);
    observe(wall.below());
    walls.put(wall, material);
    return true;
  }

  private boolean canFlowOut(BlockState state, BlockPos pos, Direction face) {
    return !state.isFaceSturdy(level, pos, face);
  }

  private boolean isSeal(BlockState state, BlockPos pos) {
    return state.getFluidState().isEmpty()
        && !(state.getBlock() instanceof FallingBlock)
        && state.isCollisionShapeFullBlock(level, pos);
  }

  private BlockState observe(BlockPos pos) {
    return observed.computeIfAbsent(pos, level::getBlockState);
  }
}
