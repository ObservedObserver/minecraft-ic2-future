package dev.firearms.client;

import dev.firearms.GunDefinitions;
import dev.firearms.GunnerSeat;
import dev.firearms.ShoulderAim;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

public final class VulcanCamera {
    // The lens sits above the controls and behind the breech, in the pitching head's frame.
    private static final Vec3 LENS = new Vec3(.22, .54, -1.22);

    private static GunnerSeat operatorSeat(Minecraft mc, Camera camera) {
        LocalPlayer player = mc.player;
        if (player == null || camera != mc.gameRenderer.mainCamera() || camera.entity() != player
                || !mc.options.getCameraType().isFirstPerson()) return null;
        return player.getVehicle() instanceof GunnerSeat seat && seat.isVulcan() ? seat : null;
    }

    public static void place(Camera camera, float partial) {
        var mc = Minecraft.getInstance();
        var seat = operatorSeat(mc, camera);
        if (seat == null) return;
        Vec3 eye = camera.position();
        Vec3 lens = HeavyMachineGunRenderer.modelToWorld(mc, seat, mc.player, partial, LENS);
        camera.setPosition(ShoulderAim.clipCameraOffset(mc.level, mc.player, eye, lens.subtract(eye)));
    }

    public static Vec3 projectedAim(float partial) {
        var mc = Minecraft.getInstance();
        var camera = mc.gameRenderer.mainCamera();
        if (operatorSeat(mc, camera) == null) return null;
        // Hits still originate at the player's eye. Keep the native crosshair on that ray's target.
        var player = mc.player;
        Vec3 eye = player.getEyePosition(partial);
        Vec3 forward = Vec3.directionFromRotation(player.getViewXRot(partial), player.getViewYRot(partial));
        Vec3 target = ShoulderAim.pickAimPoint(mc.level, player, eye, forward, GunDefinitions.VULCAN.range());
        return mc.gameRenderer.projectPointToScreen(target);
    }

    private VulcanCamera() {}
}
