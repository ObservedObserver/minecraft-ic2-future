package dev.ic2.infrastructure.quarry;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.shapes.*;

public final class QuarryTrack extends Block {
  public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;

  public QuarryTrack(Properties p) {
    super(p);
    registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X));
  }

  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
    b.add(AXIS);
  }

  public BlockState getStateForPlacement(BlockPlaceContext c) {
    Direction.Axis axis = c.getHorizontalDirection().getAxis();
    if (c.isSecondaryUseActive()) return defaultBlockState().setValue(AXIS, axis);

    // Extend a track from its end even when the player is looking across it.
    BlockPos pos = c.getClickedPos();
    boolean main = this == QuarryRegistry.RAIL.get();
    Direction.Axis connected = null;
    for (var direction : Direction.Plane.HORIZONTAL) {
      var neighborPos = pos.relative(direction);
      if (!c.getLevel().hasChunkAt(neighborPos)) continue;
      var neighbor = c.getLevel().getBlockState(neighborPos);
      var connection = direction.getAxis();
      boolean joins = neighbor.is(this) && neighbor.getValue(AXIS) == connection
          || main && neighbor.is(QuarryRegistry.CONTROLLER.get())
          || !main && neighbor.is(QuarryRegistry.RAIL.get()) && neighbor.getValue(AXIS) != connection;
      if (!joins) continue;
      if (connected != null && connected != connection)
        return defaultBlockState().setValue(AXIS, axis);
      connected = connection;
    }
    return defaultBlockState().setValue(AXIS, connected == null ? axis : connected);
  }

  @Override
  protected BlockState rotate(BlockState state, Rotation rotation) {
    var axis = state.getValue(AXIS);
    return state.setValue(AXIS, rotation.rotate(Direction.get(Direction.AxisDirection.POSITIVE, axis)).getAxis());
  }

  protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
    return s.getValue(AXIS) == Direction.Axis.X ? box(0, 0, 4, 16, 7, 12) : box(4, 0, 0, 12, 7, 16);
  }
}
