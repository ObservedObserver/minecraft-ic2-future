package dev.music.mixin;

import dev.music.RecordTrades;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.trading.MerchantOffers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractVillager.class)
abstract class MerchantCatalogMixin {
    @Inject(method = "getOffers()Lnet/minecraft/world/item/trading/MerchantOffers;", at = @At("RETURN"))
    private void music$catalog(CallbackInfoReturnable<MerchantOffers> ci) {
        if ((Object)this instanceof Villager villager && RecordTrades.owns(villager))
            RecordTrades.reconcile(villager, ci.getReturnValue());
    }
}
