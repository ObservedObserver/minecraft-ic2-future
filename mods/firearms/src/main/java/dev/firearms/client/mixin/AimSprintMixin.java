package dev.firearms.client.mixin;
import dev.firearms.client.CarbineClient;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(LocalPlayer.class)
public abstract class AimSprintMixin {
 @Inject(method="canStartSprinting",at=@At("HEAD"),cancellable=true)
 private void firearms$aimPreventsSprint(CallbackInfoReturnable<Boolean> result){if(CarbineClient.isAiming())result.setReturnValue(false);}
}
