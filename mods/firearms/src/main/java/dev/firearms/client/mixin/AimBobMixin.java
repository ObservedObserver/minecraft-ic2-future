package dev.firearms.client.mixin;
import dev.firearms.client.CarbineClient;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
/** Scale the native bob amplitude for both the world view and hand pass, preserving user settings. */
@Mixin(GameRenderer.class)
public abstract class AimBobMixin {
 @ModifyVariable(method="bobView",at=@At("STORE"),ordinal=1)
 private float firearms$stableAim(float bob){return bob*(1-.98f*CarbineClient.aimBlend());}
}
