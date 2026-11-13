package dev.firearms.client;

import dev.firearms.ShoulderAim;
import dev.firearms.ShoulderInput;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Rear camera only; native perspective selection, first-person arms and avatar skins stay native. */
public final class ShoulderCamera {
    private static final float BLEND_RATE=18, COSMETIC_LIMIT=2, SNAP=.0001f;
    private static Object level;
    private static Entity cameraEntity;
    private static CameraType perspective;
    private static long lastFrame;
    private static float blend, partialTick, yawOffset, pitchOffset;
    private static Vec3 renderedEye;
    private static boolean installed;

    private ShoulderCamera() {}

    public static void install() {
        if(installed) return;
        installed=true;
        NeoForge.EVENT_BUS.addListener(ShoulderCamera::frame);
        NeoForge.EVENT_BUS.addListener(ShoulderCamera::position);
        NeoForge.EVENT_BUS.addListener((RenderPlayerEvent.Pre<?> event)->{
            var player=Minecraft.getInstance().player;
            // Suppress only the local world avatar when a wall pushes the lens inside it.
            // Cancelling its native submission also covers armor and held items without
            // replacing the skin/model or changing the player's selected perspective.
            if(player!=null&&event.getRenderState().id==player.getId()&&hidesLocalAvatar()) event.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event)->clear());
    }

    /** Also refreshes lifecycle state when queried between rendered frames. */
    public static boolean active() {
        var mc=Minecraft.getInstance();
        var entity=mc.getCameraEntity();
        var view=mc.options.getCameraType();
        if(level!=mc.level||cameraEntity!=entity||perspective!=view) {
            clearMotion();
            level=mc.level;
            cameraEntity=entity;
            perspective=view;
        }
        boolean valid=mc.level!=null&&mc.player!=null&&entity==mc.player
                &&view==CameraType.THIRD_PERSON_BACK&&mc.gui.screen()==null&&mc.isWindowActive()
                &&ShoulderAim.eligible(mc.player);
        if(!valid) clearMotion();
        return valid;
    }

    public static float blend() { return active()?blend:0; }

    /** Current input rotation plus only the bounded cosmetic offset from the rendered frame. */
    public static float viewYaw() {
        var player=Minecraft.getInstance().player;
        return active()?Mth.wrapDegrees(player.getYRot()+yawOffset):0;
    }

    public static float viewPitch() {
        var player=Minecraft.getInstance().player;
        return active()?Math.clamp(player.getXRot()+pitchOffset,-90,90):0;
    }

    public static ShoulderInput shot(int sequence,boolean aiming) {
        return new ShoulderInput(sequence,aiming,blend(),viewYaw(),viewPitch());
    }

    /** Same eye origin, camera reconstruction and angles as the next outgoing shot. */
    public static boolean blocked() {
        if(!active()) return false;
        var mc=Minecraft.getInstance();
        return ShoulderAim.solve(mc.level,mc.player,mc.player.getEyePosition(),viewYaw(),viewPitch(),blend).blocked();
    }

    public static boolean hidesLocalAvatar() {
        if(!active()||renderedEye==null||blend<=.05f) return false;
        var mc=Minecraft.getInstance();
        var camera=mc.gameRenderer.mainCamera();
        Vec3 position=camera.position(), forward=Vec3.directionFromRotation(camera.xRot(),camera.yRot());
        double yaw=Math.toRadians(camera.yRot());
        Vec3 expected=forward.scale(-(ShoulderAim.IDLE_DISTANCE+(ShoulderAim.AIM_DISTANCE-ShoulderAim.IDLE_DISTANCE)*blend))
                .add(-Math.cos(yaw)*ShoulderAim.SHOULDER*blend,ShoulderAim.HEIGHT*blend,-Math.sin(yaw)*ShoulderAim.SHOULDER*blend);
        double distance=position.distanceTo(renderedEye);
        // Do not hide the body during an unobstructed transition or ordinary idle view.
        if(distance>=expected.length()-.05) return false;
        if(distance<=1.2) return true;
        // At intermediate compression the shoulder offset can already put the helmet
        // across the centre ray even though the lens is still outside the near radius.
        var player=mc.player;
        var avatar=player.getBoundingBox().move(player.getPosition(partialTick).subtract(player.position())).inflate(.12);
        return avatar.contains(position)||avatar.clip(position,position.add(forward.scale(distance+2))).isPresent();
    }

    private static void frame(ViewportEvent.ComputeCameraAngles event) {
        if(!active()||event.getCamera()!=Minecraft.getInstance().gameRenderer.mainCamera()) return;
        partialTick=event.getPartialTick();
        long now=System.nanoTime();
        float dt=lastFrame==0?0:Math.clamp((now-lastFrame)/1e9f,0,.25f);
        lastFrame=now;
        var mc=Minecraft.getInstance();
        if(mc.isPaused()) return;
        float target=mc.options.keyUse.isDown()&&!CarbineClient.isReloading()?1:0;
        blend+=(target-blend)*(1-(float)Math.exp(-BLEND_RATE*dt));
        if(Math.abs(blend-target)<SNAP) blend=target;
    }

    private static void position(CalculateDetachedCameraDistanceEvent event) {
        if(!active()||event.isCameraFlipped()) return;
        var mc=Minecraft.getInstance();
        var camera=event.getCamera();
        if(camera!=mc.gameRenderer.mainCamera()||camera.entity()!=mc.player) return;
        // This hook runs after all camera-angle listeners and the vanilla interpolated
        // eye placement, but before backward movement and frustum/shader extraction.
        renderedEye=camera.position();
        yawOffset=Math.clamp(Mth.wrapDegrees(camera.yRot()-mc.player.getViewYRot(partialTick)),-COSMETIC_LIMIT,COSMETIC_LIMIT);
        pitchOffset=Math.clamp(camera.xRot()-mc.player.getViewXRot(partialTick),-COSMETIC_LIMIT,COSMETIC_LIMIT);
        if(blend<=0) return; // Keep vanilla distance attributes and its collision at rest.
        camera.setPosition(ShoulderAim.cameraPosition(mc.level,mc.player,renderedEye,camera.yRot(),camera.xRot(),blend));
        // The shared sweep already checks all eight lens corners, including lateral movement.
        event.setDistance(0);
    }

    private static void clearMotion() {
        blend=partialTick=yawOffset=pitchOffset=0;
        lastFrame=0;
        renderedEye=null;
    }

    private static void clear() {
        clearMotion();
        level=null;
        cameraEntity=null;
        perspective=null;
    }
}
