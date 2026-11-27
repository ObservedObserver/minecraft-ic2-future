package dev.firearms.client.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.firearms.client.MountedGunCamera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(Hud.class)
abstract class MountedGunCrosshairMixin {
    @WrapMethod(method="extractCrosshair")
    private void firearms$placeMountedGunCrosshair(GuiGraphicsExtractor gui, DeltaTracker time, Operation<Void> original) {
        var aim = MountedGunCamera.projectedAim();
        if (aim == null) {
            original.call(gui, time);
            return;
        }
        var pose = gui.pose();
        pose.pushMatrix();
        try {
            pose.translate((float)(aim.x * gui.guiWidth() * .5), (float)(-aim.y * gui.guiHeight() * .5));
            original.call(gui, time);
        } finally {
            pose.popMatrix();
        }
    }
}
