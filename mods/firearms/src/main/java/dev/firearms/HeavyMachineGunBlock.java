package dev.firearms;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

public final class HeavyMachineGunBlock extends BaseEntityBlock {
    private static final VoxelShape BASE = Shapes.or(box(1,0,1,15,3,15), box(6,3,6,10,16,10));

    public HeavyMachineGunBlock(Properties properties) { super(properties); }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return BASE; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new HeavyMachineGunStation(pos,state); }

    @Override protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!(player instanceof ServerPlayer server)) return InteractionResult.SUCCESS;
        if (!level.mayInteract(player,pos) || player.isSpectator() || player.isPassenger()
                || !(level.getBlockEntity(pos) instanceof HeavyMachineGunStation station)) return InteractionResult.FAIL;
        if (stack.is(Firearms.AMMO_BELT.get()) || stack.isEmpty() && player.isSecondaryUseActive()) station.swapBelt(server, hand);
        else if (Ammunition.cartridge(stack)!=null || Ammunition.magazine(stack)!=null)
            server.sendSystemMessage(Component.translatable("message.firearms.belt_only"),true);
        else station.mount(server);
        return InteractionResult.SUCCESS;
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return useItemOn(player.getMainHandItem(),state,level,pos,player,InteractionHand.MAIN_HAND,hit);
    }

    @Override protected List<ItemStack> getDrops(BlockState state,LootParams.Builder params) {
        return List.of(new ItemStack(Firearms.HEAVY_GUN_ITEM.get()));
    }
}
