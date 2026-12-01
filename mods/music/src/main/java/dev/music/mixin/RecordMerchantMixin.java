package dev.music.mixin;

import dev.music.RecordTrades;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MerchantMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Villager.class)
abstract class RecordMerchantMixin {
    // Demand already has a zero multiplier. Hero discounts are applied separately by vanilla.
    @Inject(method = "updateSpecialPrices(Lnet/minecraft/world/entity/player/Player;)V", at = @At("HEAD"), cancellable = true)
    private void music$fixedPrices(Player player, CallbackInfo ci) {
        Villager villager = (Villager)(Object)this;
        if (!RecordTrades.owns(villager)) return;
        var offers = villager.getOffers();
        offers.forEach(o -> o.resetSpecialPriceDiff());
        Player buyer = villager.getTradingPlayer();
        if (buyer != null && !offers.isEmpty()) {
            if (buyer.containerMenu instanceof MerchantMenu menu) menu.updateSellItem();
            buyer.sendMerchantOffers(buyer.containerMenu.containerId, offers, villager.getVillagerData().level(),
                villager.getVillagerXp(), villager.showProgressBar(), villager.canRestock());
        }
        ci.cancel();
    }
}
