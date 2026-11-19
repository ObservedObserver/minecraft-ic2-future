package dev.ic2.infrastructure.hopper;

import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import java.util.function.Function;

public final class AdvancedHopperBlock extends HopperBlock {
  final boolean smart;
  private final Function<BlockState, VoxelShape> smartOutline;

  AdvancedHopperBlock(Properties p, boolean smart) {
    super(p);
    this.smart = smart;
    var panel = Block.box(12, 4, 5, 16, 10, 11);
    var panels = Shapes.rotateHorizontal(panel);
    smartOutline = smart ? getShapeForEachState(state -> {
      var facing = state.getValue(FACING);
      var box = facing == Direction.DOWN ? panel : panels.get(facing);
      return Shapes.or(super.getShape(state, EmptyBlockGetter.INSTANCE, BlockPos.ZERO, CollisionContext.empty()), box);
    }, ENABLED) : null;
  }

  @Override
  protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
    return smart ? smartOutline.apply(state) : super.getShape(state, world, pos, context);
  }

  @Override
  public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
    return new AdvancedHopper(pos, state);
  }

  @Override
  public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state, BlockEntityType<T> type) {
    return null;
  }

  @Override
  protected void tick(BlockState state, ServerLevel world, BlockPos pos, RandomSource random) {
    if (state.getValue(ENABLED) && world.getBlockEntity(pos) instanceof AdvancedHopper hopper)
      hopper.work(world);
  }

  @Override
  protected void neighborChanged(BlockState state, Level world, BlockPos pos, Block block,
      Orientation orientation, boolean piston) {
    super.neighborChanged(state, world, pos, block, orientation, piston);
    if (world instanceof ServerLevel && world.getBlockEntity(pos) instanceof AdvancedHopper hopper)
      hopper.wake();
  }

  @Override
  protected void entityInside(BlockState state, Level world, BlockPos pos, Entity entity,
      InsideBlockEffectApplier effects, boolean precise) {
    collectAtMouth(state, world, pos, entity);
  }

  @Override
  public void stepOn(Level world, BlockPos pos, BlockState state, Entity entity) {
    // An item resting on the upper rim may never intersect the block interior.
    collectAtMouth(state, world, pos, entity);
  }

  private void collectAtMouth(BlockState state, Level world, BlockPos pos, Entity entity) {
    if (world instanceof ServerLevel && entity instanceof ItemEntity item && item.isAlive()
        && state.getValue(ENABLED) && item.getBoundingBox().maxY > pos.getY() + 11 / 16.0
        && world.getBlockEntity(pos) instanceof AdvancedHopper hopper)
      hopper.collect(item);
  }

  @Override
  protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player, BlockHitResult hit) {
    if (player instanceof ServerPlayer server && world.getBlockEntity(pos) instanceof AdvancedHopper hopper)
      server.openMenu(hopper, buf -> buf.writeBoolean(smart));
    return InteractionResult.SUCCESS;
  }

  @Override
  protected int getAnalogOutputSignal(BlockState state, Level world, BlockPos pos, Direction side) {
    return world.getBlockEntity(pos) instanceof AdvancedHopper hopper ? hopper.signal() : 0;
  }
}
