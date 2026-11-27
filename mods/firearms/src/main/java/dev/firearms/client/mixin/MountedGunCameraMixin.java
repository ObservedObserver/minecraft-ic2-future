package dev.firearms.client.mixin;

import dev.firearms.client.MountedGunCamera;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
abstract class MountedGunCameraMixin {
    @Inject(method="alignWithEntity", at=@At("RETURN"))
    private void firearms$placeMountedGunCamera(float partial, CallbackInfo ci) {
        MountedGunCamera.place((Camera)(Object)this, partial);
    }
}
