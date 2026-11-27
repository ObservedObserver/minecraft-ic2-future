package dev.firearms.client.mixin;

import dev.firearms.client.VulcanCamera;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
abstract class VulcanCameraMixin {
    @Inject(method="alignWithEntity", at=@At("RETURN"))
    private void firearms$placeVulcanCamera(float partial, CallbackInfo ci) {
        VulcanCamera.place((Camera)(Object)this, partial);
    }
}
