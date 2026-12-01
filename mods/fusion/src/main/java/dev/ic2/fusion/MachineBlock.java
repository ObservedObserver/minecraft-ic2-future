package dev.ic2.fusion;

import net.minecraft.core.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.BlockHitResult;

public final class MachineBlock extends BaseEntityBlock {
  public static final EnumProperty<Direction> FRONT = BlockStateProperties.HORIZONTAL_FACING;

  MachineBlock(Properties props) {
    super(props);
    registerDefaultState(defaultBlockState().setValue(FRONT, Direction.NORTH));
  }

  @Override
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> states) {
    states.add(FRONT);
  }

  @Override
  public BlockState getStateForPlacement(BlockPlaceContext ctx) {
    return defaultBlockState().setValue(FRONT, ctx.getHorizontalDirection().getOpposite());
  }

  @Override
  protected BlockState rotate(BlockState state, Rotation rotation) {
    return state.setValue(FRONT, rotation.rotate(state.getValue(FRONT)));
  }

  @Override
  protected BlockState mirror(BlockState state, Mirror mirror) {
    return rotate(state, mirror.getRotation(state.getValue(FRONT)));
  }

  @Override
  protected RenderShape getRenderShape(BlockState state) {
    return RenderShape.MODEL;
  }

  @Override
  public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
    return PlantMachine.create(pos, state);
  }

  @Override
  public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
      Level level, BlockState state, BlockEntityType<T> type) {
    return level.isClientSide()
        ? null
        : createTickerHelper(type, Fusion.TILE.get(), (l, p, s, m) -> m.tick());
  }

  @Override
  protected InteractionResult useItemOn(
      ItemStack held,
      BlockState state,
      Level level,
      BlockPos pos,
      Player player,
      InteractionHand hand,
      BlockHitResult hit) {
    if (!held.isEmpty()
        && held.getItem() instanceof net.minecraft.world.item.BlockItem
        && !held.is(net.minecraft.world.item.Items.REDSTONE_TORCH)) return InteractionResult.PASS;
    return use(level, pos, player, held);
  }

  @Override
  protected InteractionResult useWithoutItem(
      BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
    return use(level, pos, player, ItemStack.EMPTY);
  }

  private InteractionResult use(Level level, BlockPos pos, Player player, ItemStack held) {
    if (!player.mayBuild() || !level.mayInteract(player, pos)) return InteractionResult.FAIL;
    if (!level.isClientSide() && level.getBlockEntity(pos) instanceof PlantMachine machine)
      machine.use(player, held);
    return InteractionResult.SUCCESS;
  }
}
