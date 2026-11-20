package dev.firearms;

import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;

public final class FuelCanister extends Item {
    public static final int PER_CHARGE = 60;
    public static final int CAPACITY = 3 * PER_CHARGE;

    public FuelCanister(Properties properties) {
        super(properties.stacksTo(1));
    }

    public static int fuel(ItemStack canister) {
        return canister.getOrDefault(Firearms.FUEL.get(), 0);
    }

    public static ItemStack installed(ItemStack gun) {
        return gun.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyOne();
    }

    static void install(ItemStack gun, ItemStack canister) {
        if (canister.isEmpty()) gun.remove(DataComponents.CONTAINER);
        else gun.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(canister)));
    }

    private static int nextCharge(Player player, ItemStack canister) {
        if (fuel(canister) > CAPACITY - PER_CHARGE) return -1;
        for (int i = 0; i < 36; i++) {
            if (player.getInventory().getItem(i).is(Items.FIRE_CHARGE)) return i;
        }
        return -1;
    }

    @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || nextCharge(player, player.getMainHandItem()) < 0)
            return InteractionResult.FAIL;
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override public int getUseDuration(ItemStack stack, LivingEntity user) { return 72000; }

    @Override public void onUseTick(Level level, LivingEntity entity, ItemStack canister, int left) {
        if (level.isClientSide() || !(entity instanceof Player player)) return;
        int slot = nextCharge(player, canister);
        if (slot < 0 || player.getMainHandItem() != canister || player.containerMenu != player.inventoryMenu) {
            player.stopUsingItem();
            return;
        }
        int elapsed = getUseDuration(canister, entity) - left;
        if (elapsed == 0 || elapsed % MagazineItem.LOAD_TICKS != 0) return;
        player.getInventory().getItem(slot).shrink(1);
        canister.set(Firearms.FUEL.get(), fuel(canister) + PER_CHARGE);
        player.getInventory().setChanged();
        level.playSound(null, player.blockPosition(), Firearms.LOAD.get(), SoundSource.PLAYERS, .4f, .75f);
        if (nextCharge(player, canister) < 0) player.stopUsingItem();
    }

    @Override public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !oldStack.is(newStack.getItem());
    }

    @Override public boolean isBarVisible(ItemStack stack) { return true; }
    @Override public int getBarWidth(ItemStack stack) { return Math.round(13f * fuel(stack) / CAPACITY); }
    @Override public int getBarColor(ItemStack stack) { return 0xf09a50; }
}
