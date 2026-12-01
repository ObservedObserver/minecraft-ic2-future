package dev.ic2.infrastructure.quarry;

import net.minecraft.core.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.BlockHitResult;

public final class QuarryBlock extends BaseEntityBlock {
  public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
  public final boolean controller;

  public QuarryBlock(Properties p, boolean controller) {
    super(p);
    this.controller = controller;
    registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
  }

  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
    b.add(FACING);
  }

  public BlockState getStateForPlacement(BlockPlaceContext c) {
    return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite());
  }

  protected RenderShape getRenderShape(BlockState s) {
    return RenderShape.MODEL;
  }

  public BlockEntity newBlockEntity(BlockPos p, BlockState s) {
    return new QuarryEntity(p, s);
  }

  public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
      Level l, BlockState s, BlockEntityType<T> t) {
    if (l.isClientSide())
      return controller
          ? createTickerHelper(t, QuarryRegistry.TILE.get(), (world, pos, state, q) -> q.tickClient())
          : null;
    return createTickerHelper(t, QuarryRegistry.TILE.get(), (world, pos, state, q) -> q.tick());
  }

  @Override
  public void setPlacedBy(Level l, BlockPos p, BlockState s, LivingEntity placer, ItemStack stack) {
    super.setPlacedBy(l, p, s, placer, stack);
    if (!l.isClientSide()
        && placer instanceof Player player
        && l.getBlockEntity(p) instanceof QuarryEntity q) {
      q.owner = player.getUUID();
      q.stopY = l.getMinY();
      q.workY = p.getY() - 1;
      q.changed();
    }
  }

  protected InteractionResult useItemOn(
      ItemStack i,
      BlockState s,
      Level l,
      BlockPos p,
      Player player,
      InteractionHand hand,
      BlockHitResult hit) {
    return player.isSecondaryUseActive() ? InteractionResult.PASS : open(l, p, player);
  }

  protected InteractionResult useWithoutItem(
      BlockState s, Level l, BlockPos p, Player player, BlockHitResult hit) {
    return open(l, p, player);
  }

  private InteractionResult open(Level l, BlockPos p, Player player) {
    if (l.getBlockEntity(p) instanceof QuarryEntity q) {
      if (!q.allowed(player)) return InteractionResult.FAIL;
      if (!l.isClientSide()) QuarryMenu.open(player, q);
      return InteractionResult.SUCCESS;
    }
    return InteractionResult.PASS;
  }
}
