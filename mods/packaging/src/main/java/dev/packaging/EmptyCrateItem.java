package dev.packaging;

import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

public final class EmptyCrateItem extends Item {
    public final Tier tier;
    public EmptyCrateItem(Properties p, Tier tier) { super(p); this.tier = tier; }
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide()) CrateMenu.openItem(player, hand, tier, false);
        return InteractionResult.SUCCESS;
    }
    public boolean canFitInsideContainerItems() { return false; }
    public boolean canFitInsideContainerItems(ItemStack stack) { return false; }
}
