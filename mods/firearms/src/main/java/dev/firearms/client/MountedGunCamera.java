package dev.firearms.client;

import dev.firearms.GunDefinitions;
import dev.firearms.GunnerSeat;
import dev.firearms.ShoulderAim;
import java.lang.ref.WeakReference;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

public final class MountedGunCamera {
    // The lens sits above the controls and behind the breech, in the pitching head's frame.
    private static final Vec3 LENS = new Vec3(.22, .54, -1.22);
    private static WeakReference<GunnerSeat> aimSeat = new WeakReference<>(null);
    private static Vec3 aimPoint;

    private static GunnerSeat operatorSeat(Minecraft mc, Camera camera) {
        LocalPlayer player = mc.player;
        if (player == null || camera.entity() != player
                || !mc.options.getCameraType().isFirstPerson()) return null;
        return player.getVehicle() instanceof GunnerSeat seat ? seat : null;
    }

    public static void place(Camera camera, float partial) {
        var mc = Minecraft.getInstance();
        if (camera != mc.gameRenderer.mainCamera()) return;
        var seat = operatorSeat(mc, camera);
        if (seat == null) {
            aimSeat.clear();
            aimPoint = null;
            return;
        }
        var player = mc.player;
        Vec3 eye = player.getEyePosition(partial);
        Vec3 forward = Vec3.directionFromRotation(player.getViewXRot(partial), player.getViewYRot(partial));
        var profile = seat.isVulcan() ? GunDefinitions.VULCAN : GunDefinitions.HEAVY_MACHINE_GUN;
        aimPoint = ShoulderAim.pickAimPoint(mc.level, player, eye, forward, profile.range());
        if (aimSeat.get() != seat) aimSeat = new WeakReference<>(seat);

        Vec3 lens = HeavyMachineGunRenderer.modelToWorld(seat, player, partial, LENS);
        Vec3 offset = lens.subtract(eye);
        // Keep the true hit point in frame at short ranges, including narrow FOVs.
        // From the lens its axial distance is distance - t*along, its lateral displacement t*side.
        double along = offset.dot(forward);
        double side = offset.subtract(forward.scale(along)).length();
        double fov = mc.options.fov().get();
        if (camera.getFov() > 0) fov = Math.min(fov, camera.getFov());
        var window = mc.getWindow();
        double aspect = (double) Math.max(1, window.getWidth()) / Math.max(1, window.getHeight());
        double slope = .8 * Math.min(aspect, 1) * Math.tan(Math.toRadians(fov * .5));
        double required = along + side / slope;
        double distance = eye.distanceTo(aimPoint);
        if (required > distance) offset = offset.scale(distance / required);
        camera.setPosition(ShoulderAim.clipCameraOffset(mc.level, player, eye, offset));
    }

    public static Vec3 projectedAim() {
        var mc = Minecraft.getInstance();
        var camera = mc.gameRenderer.mainCamera();
        var seat = operatorSeat(mc, camera);
        if (seat == null || seat != aimSeat.get() || aimPoint == null) return null;
        // The main camera sampled this frame's unspread eye ray before frustum extraction.
        if (aimPoint.subtract(camera.position()).dot(new Vec3(camera.forwardVector())) < .05) return Vec3.ZERO;
        var projected = mc.gameRenderer.projectPointToScreen(aimPoint);
        return Double.isFinite(projected.x) && Double.isFinite(projected.y) ? projected : Vec3.ZERO;
    }

    private MountedGunCamera() {}
}
