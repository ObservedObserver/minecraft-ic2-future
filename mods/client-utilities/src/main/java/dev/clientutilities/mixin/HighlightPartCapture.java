package dev.clientutilities.mixin;

import dev.clientutilities.MobHighlight;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderer.class)
abstract class HighlightPartCapture<T extends Entity, S extends EntityRenderState> {
    @SuppressWarnings("unchecked")
    @Inject(method = "createRenderState(Lnet/minecraft/world/entity/Entity;F)Lnet/minecraft/client/renderer/entity/state/EntityRenderState;", at = @At("RETURN"))
    private void capturePart(T entity, float partial, CallbackInfoReturnable<S> callback) {
        MobHighlight.capturePart(entity, (EntityRenderer<T, S>) (Object) this, callback.getReturnValue());
    }
}
