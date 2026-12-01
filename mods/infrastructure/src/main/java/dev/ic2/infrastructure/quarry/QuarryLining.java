package dev.ic2.infrastructure.quarry;

import static dev.ic2.infrastructure.quarry.QuarryStorage.*;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Finds water paths on the outside of the excavation and plans permanent seals. */
final class QuarryLining {
  private static final int FLOW_LOOKAHEAD = 7;
  record Seal(BlockState state, ItemStack material) {}
  private record Search(BlockPos pos, int distance) {}

  private final QuarryEntity quarry;
  private final ServerLevel level;
  private final Map<BlockPos, BlockState> observed;
  private final ItemStack[] supplies;
  final Map<BlockPos, Seal> walls = new LinkedHashMap<>();

  QuarryLining(QuarryEntity quarry, ServerLevel level, Map<BlockPos, BlockState> observed,
      ItemStack[] supplies) {
    this.quarry = quarry;
    this.level = level;
    this.observed = observed;
    this.supplies = supplies;
  }

  boolean plan(List<QuarryWork.Cell> cells, Set<BlockPos> mined) {
    Direction across = quarry.controller ? quarry.railDirection() : Direction.EAST;
    Direction forward = quarry.controller ? quarry.forward() : Direction.SOUTH;
    // Flow can have run out of the shaft while the upper source was still present.
    boolean drainingUpperWater = !cells.isEmpty() && cells.getFirst().pos().getY() > quarry.workY;
    for (var cell : cells) {
      var pos = cell.pos();
      if (observed.get(pos).is(Blocks.BEDROCK)) continue;
      var above = pos.above();
      var roof = observe(above);
      if (!mined.contains(above) && canDrainFromAbove(roof, level, above))
        return quarry.fail("water_above", above, roof);
      if (cell.x() == 0 && !edge(pos, across.getOpposite(), drainingUpperWater)) return false;
      if (cell.x() == quarry.width - 1 && !edge(pos, across, drainingUpperWater)) return false;
      if (cell.z() == 0 && !edge(pos, forward.getOpposite(), drainingUpperWater)) return false;
      if (cell.z() == quarry.depth - 1 && !edge(pos, forward, drainingUpperWater)) return false;
    }
    return true;
  }

  private boolean edge(BlockPos cell, Direction outward, boolean drainingUpperWater) {
    var wall = cell.relative(outward);
    if (!level.hasChunkAt(wall)) return quarry.fail("unloaded", wall, null);
    var before = observe(wall);
    if (isSeal(before, level, wall) || before.isFaceSturdy(level, wall, outward.getOpposite())) return true;
    var source = inlet(wall, outward, drainingUpperWater);
    if (source == null) return true;
    if (!level.hasChunkAt(source)) return quarry.fail("unloaded", source, null);
    var wet = observe(source);
    if (!wet.getFluidState().is(FluidTags.WATER)) return quarry.fail("inflow", source, wet);
    if (quarry.controller && wall.getY() >= quarry.getBlockPos().getY() - 1)
      return quarry.fail("water_above", source, wet);
    if (!quarry.liningEnabled) return quarry.fail("inflow", wall, before);
    if (!before.isAir() && !before.is(Blocks.WATER)) return quarry.fail("lining_blocked", wall, before);
    if (!level.isInWorldBounds(wall) || !level.getWorldBorder().isWithinBounds(wall))
      return quarry.fail("lining_denied", wall, before);
    boolean hasInvalid = false;
    for (int slot = LINING; slot < TNT_RESERVE; slot++) {
      var stack = supplies[slot];
      if (stack.isEmpty()) continue;
      if (stack.getItem() instanceof BlockItem item && !stack.is(Items.TNT)) {
        var material = item.getBlock().defaultBlockState();
        if (isSeal(material, level, wall) && material.canSurvive(level, wall)) {
          observe(wall.below());
          walls.put(wall, new Seal(material, stack.copyWithCount(1)));
          supplies[slot] = stack.copyWithCount(stack.getCount() - 1);
          return true;
        }
      }
      hasInvalid = true;
    }
    return quarry.fail(hasInvalid ? "lining_invalid" : "lining_material", wall, before);
  }

  /** Follow possible upstream flow through the exterior, stopping at sealed faces. */
  private BlockPos inlet(BlockPos wall, Direction outward, boolean drainingUpperWater) {
    var queue = new ArrayDeque<Search>();
    var seen = new HashSet<BlockPos>();
    var sides = new Direction[] {outward, outward.getClockWise(), outward.getCounterClockWise(), Direction.UP};
    queue.add(new Search(wall, 0));
    seen.add(wall);
    while (!queue.isEmpty()) {
      var step = queue.remove();
      var pos = step.pos;
      var state = future(pos);
      var fluid = state.getFluidState();
      if (!fluid.isEmpty() && (!drainingUpperWater || !state.is(Blocks.WATER) || fluid.isSource()))
        return pos;
      if (step.distance == FLOW_LOOKAHEAD) continue;
      for (var direction : sides) {
        if (state.isFaceSturdy(level, pos, direction)) continue;
        var next = pos.relative(direction);
        if (seen.contains(next)) continue;
        // A neighboring unloaded cell could feed the opening. Farther routes remain
        // unchecked until they approach a loaded edge.
        if (!level.hasChunkAt(next)) {
          if (step.distance == 0) return next;
          continue;
        }
        var upstream = future(next);
        if (upstream.isFaceSturdy(level, next, direction.getOpposite())) continue;
        seen.add(next);
        queue.add(new Search(next, step.distance + 1));
      }
    }
    return null;
  }

  private BlockState future(BlockPos pos) {
    var planned = walls.get(pos);
    return planned == null ? observe(pos) : planned.state();
  }

  static boolean canDrainFromAbove(BlockState state, BlockGetter level, BlockPos pos) {
    return state.getFluidState().is(FluidTags.WATER) && !state.isFaceSturdy(level, pos, Direction.DOWN);
  }

  static boolean isSeal(BlockState state, BlockGetter level, BlockPos pos) {
    return state.getFluidState().isEmpty()
        && !state.hasBlockEntity()
        && !(state.getBlock() instanceof FallingBlock)
        && state.isCollisionShapeFullBlock(level, pos);
  }

  private BlockState observe(BlockPos pos) {
    return observed.computeIfAbsent(pos, level::getBlockState);
  }
}
