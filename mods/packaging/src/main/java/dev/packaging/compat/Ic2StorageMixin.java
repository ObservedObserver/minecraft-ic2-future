package dev.packaging.compat;

import dev.packaging.SealedCrateItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

/** Optional, narrowly scoped guard for the pack's IC2 portable storage boxes. */
@Pseudo
@Mixin(targets = "ic2.core.block.invslot.InvSlot", remap = false)
public abstract class Ic2StorageMixin {
    @Unique private boolean packaging$portableStorage;
    @Inject(method = "<init>(Lic2/core/block/IInventorySlotHolder;Ljava/lang/String;Lic2/core/block/invslot/InvSlot$Access;ILic2/core/block/invslot/InvSlot$InvSide;)V", at = @At("RETURN"), require = 1)
    private void packaging$identify(@Coerce Object holder, String name, @Coerce Object access, int count, @Coerce Object side, CallbackInfo ci) {
        if (holder != null) for (Class<?> type = holder.getClass(); type != null; type = type.getSuperclass())
            if (type.getName().equals("ic2.core.block.storage.box.TileEntityStorageBox")) packaging$portableStorage = true;
    }
    @Inject(method = "accepts(Lnet/minecraft/world/item/ItemStack;)Z", at = @At("HEAD"), cancellable = true, require = 1)
    private void packaging$rejectNested(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (packaging$portableStorage && stack.getItem() instanceof SealedCrateItem) cir.setReturnValue(false);
    }
}
