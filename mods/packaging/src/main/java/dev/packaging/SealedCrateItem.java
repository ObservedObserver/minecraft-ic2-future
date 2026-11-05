package dev.packaging;

import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;

public final class SealedCrateItem extends BlockItem {
    public final Tier tier;
    public SealedCrateItem(CrateBlock block, Properties p) { super(block, p); tier = block.tier; }
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide()) CrateMenu.openItem(player, hand, tier, true);
        return InteractionResult.SUCCESS;
    }
    public InteractionResult place(BlockPlaceContext context) {
        Cargo cargo = context.getItemInHand().get(Packaging.CARGO.get());
        return cargo != null && cargo.valid(tier) ? super.place(context) : InteractionResult.FAIL;
    }
    public boolean canFitInsideContainerItems() { return false; }
    public boolean canFitInsideContainerItems(ItemStack stack) { return false; }
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        Cargo cargo = stack.get(Packaging.CARGO.get());
        if (cargo != null) lines.accept(Component.translatable("packaging.contents", cargo.sample().getHoverName(), cargo.count()));
        lines.accept(Component.translatable("packaging.single_use"));
    }
}
