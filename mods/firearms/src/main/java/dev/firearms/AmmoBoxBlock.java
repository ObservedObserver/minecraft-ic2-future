package dev.firearms;

import java.util.List;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class AmmoBoxBlock extends BaseEntityBlock {
    private static final VoxelShape SMALL_SHAPE = box(0, 0, 0, 16, 13, 16);

    private static final VoxelShape LARGE_SHAPE = box(0, 0, 0, 16, 16, 16);
    private final int slots;

    public AmmoBoxBlock(Properties properties, int slots) {
        super(properties);
        this.slots = slots;
    }

    int slots() { return slots; }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AmmoBoxEntity(pos, state);
    }

    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return slots == AmmoBoxEntity.LARGE_SLOTS ? LARGE_SHAPE : SMALL_SHAPE;
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.mayInteract(player, pos)) return InteractionResult.FAIL;
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof AmmoBoxEntity box) player.openMenu(box);
        return InteractionResult.SUCCESS;
    }

    @Override protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        return List.of(new ItemStack(this));
    }
}
