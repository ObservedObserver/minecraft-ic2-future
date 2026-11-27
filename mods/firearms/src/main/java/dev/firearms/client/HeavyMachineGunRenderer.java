package dev.firearms.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.firearms.*;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.*;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.*;

public final class HeavyMachineGunRenderer implements BlockEntityRenderer<HeavyMachineGunStation,HeavyMachineGunRenderer.State> {
    private static final Identifier UPPER = Firearms.id("heavy_machine_gun_upper");
    private static final Identifier RECEIVER = Firearms.id("heavy_machine_gun_receiver");
    private static final Identifier SADDLE = Firearms.id("heavy_machine_gun_saddle");
    private static final Identifier LINK = Firearms.id("heavy_machine_gun_link");
    private static final Identifier VULCAN_CRADLE = Firearms.id("vulcan_machine_gun_cradle");
    private static final Identifier VULCAN_UPPER = Firearms.id("vulcan_machine_gun_upper");
    private static final Identifier VULCAN_ROTOR = Firearms.id("vulcan_machine_gun_rotor");
    private static final Identifier VULCAN_FLASH = Firearms.id("vulcan_machine_gun_flash");
    private static final Identifier VULCAN_LINK = Firearms.id("vulcan_machine_gun_link");
    // Endpoints are hidden inside the tin and receiver. Interior points match the idle model.
    private static final float[] LINK_HEIGHT = {8.24f, 8.95f, 9.22f, 9.45f, 9.55f, 9.5f, 9.4f, 9.3f};
    private static final float[] VULCAN_LINK_HEIGHT = {9.14f, 9.44f, 9.61f, 9.58f, 9.43f, 9.22f, 9.02f};

    static final double WORLD_PIVOT = 1.25;
    static final Vec3 EYE_OFFSET = new Vec3(0, -.30, .98);
    // The cradle bolts share an X axis through (Y=7.28, Z=8.005) in the 16-unit item model.
    private static final float VULCAN_HINGE_Y = (7.28f - 8f) / 16f;
    private static final float VULCAN_HINGE_Z = (8.005f - 8f) / 16f;
    private static final Vec3 BLOCK_PIVOT = new Vec3(.5, WORLD_PIVOT, .5);
    // Centre of one barrel mouth, in blocks from the rotor's item-model centre.
    private static final Vec3 VULCAN_TIP = new Vec3(0, 2.05/16, 23.5/16);
    static final Vec3 VULCAN_PORT = new Vec3(4.1/16, .35/16, -1./16);

    static final class State extends BlockEntityRenderState {
        final ItemStackRenderState gun = new ItemStackRenderState();
        final ItemStackRenderState saddle = new ItemStackRenderState();
        final ItemStackRenderState link = new ItemStackRenderState();
        final ItemStackRenderState rotor = new ItemStackRenderState();
        final ItemStackRenderState flash = new ItemStackRenderState();
        boolean cycling;
        float kick, feed;
        boolean vulcan;
        int visibleLinks;
        float rotorAngle, barrelOffset, flashScale;
        float yaw,pitch;
        boolean eyeRelative;
        Vec3 pivot;
    }

    private final ItemModelResolver resolver;
    private final Map<Identifier, ItemStack> modelStacks = new HashMap<>();

    public HeavyMachineGunRenderer(BlockEntityRendererProvider.Context context) {
        resolver=context.itemModelResolver();
    }
    @Override public State createRenderState() { return new State(); }
    @Override public void extractRenderState(HeavyMachineGunStation station,State state,float partial,Vec3 camera,ModelFeatureRenderer.CrumblingOverlay overlay) {
        BlockEntityRenderer.super.extractRenderState(station,state,partial,camera,overlay);
        var seat=station.seat();
        var rider=seat==null?null:seat.getFirstPassenger();
        state.yaw=rider==null?0:rider.getViewYRot(partial);
        state.pitch=rider==null?0:rider.getViewXRot(partial);
        state.vulcan=station.isVulcan();
        state.eyeRelative=usesEyeOrigin(Minecraft.getInstance(), state.vulcan, rider);
        state.pivot=state.eyeRelative?camera.subtract(Vec3.atLowerCornerOf(station.getBlockPos())):BLOCK_PIVOT;
        double now=seat==null?0:(double)seat.tickCount+partial;
        if (state.vulcan) {
            var spin=VulcanMotion.forSeat(seat);
            state.cycling=false;
            state.rotorAngle=spin==null?0:spin.angle(now);
            state.barrelOffset=spin==null?0:spin.barrelOffset();
            state.flashScale=spin==null?0:spin.flashScale(now);
            state.visibleLinks=Math.clamp(seat==null?station.visibleRounds():seat.availableRounds(),0,VULCAN_LINK_HEIGHT.length-1);
            state.feed=spin==null?0:(float)Mth.frac(spin.feed(now));
            resolve(station,state.saddle,VULCAN_CRADLE);
            resolve(station,state.gun,VULCAN_UPPER);
            resolve(station,state.rotor,VULCAN_ROTOR);
            if (state.visibleLinks>0) resolve(station,state.link,VULCAN_LINK);
            if (state.flashScale>0) resolve(station,state.flash,VULCAN_FLASH);
            return;
        }
        var cycle=seat==null?null:MountedGunMotion.active(seat,now);
        state.cycling=cycle!=null;
        resolve(station,state.gun,state.cycling?RECEIVER:UPPER);
        if (cycle!=null) {
            state.kick=state.eyeRelative?cycle.kick(now):cycle.observerKick(now);
            double link=cycle.link(now);
            state.feed=(float)(link-Math.floor(link));
            resolve(station,state.saddle,SADDLE);
            resolve(station,state.link,LINK);
        }
    }
    private void resolve(HeavyMachineGunStation station, ItemStackRenderState target, Identifier model) {
        var stack=modelStacks.computeIfAbsent(model, id->{
            var part=new ItemStack(Items.PAPER);
            part.set(DataComponents.ITEM_MODEL,id);
            return part;
        });
        resolver.updateForTopItem(target,stack,ItemDisplayContext.NONE,station.getLevel(),null,0);
    }

    @Override public void submit(State state,PoseStack pose,SubmitNodeCollector collector,CameraRenderState camera) {
        pose.pushPose();
        pose.translate(state.pivot.x,state.pivot.y,state.pivot.z);
        pose.rotateDegrees(Axis.YP,-state.yaw);
        if (state.vulcan) state.saddle.submit(pose,collector,state.lightCoords,OverlayTexture.NO_OVERLAY,0);
        pitchHead(pose,state.pitch,state.vulcan,state.eyeRelative);
        if (state.cycling) {
            float travel=(state.eyeRelative?.049f:.098f)*state.kick;
            float rise=(state.eyeRelative?1.65f:2.8f)*state.kick;
            state.saddle.submit(pose,collector,state.lightCoords,OverlayTexture.NO_OVERLAY,0);
            for (int i=0; i<LINK_HEIGHT.length-1; i++) {
                float t=i+state.feed;
                float x=.29f+.86f*t;
                float y=Mth.lerp(state.feed,LINK_HEIGHT[i],LINK_HEIGHT[i+1]);
                pose.pushPose();
                // The free span follows the recoiling end progressively; the box end stays put.
                float follow=Mth.clamp((x-2)/3.4f,0,1);
                pose.translate((x-8)/16,(y-8)/16,-travel*follow);
                state.link.submit(pose,collector,state.lightCoords,OverlayTexture.NO_OVERLAY,0);
                pose.popPose();
            }
            pose.translate(0,.006f*state.kick,-travel);
            pose.rotateDegrees(Axis.XP,-rise);
        }
        state.gun.submit(pose,collector,state.lightCoords,OverlayTexture.NO_OVERLAY,0);
        if (state.vulcan) {
            int slots=VULCAN_LINK_HEIGHT.length-1;
            for (int i=slots-state.visibleLinks; i<slots; i++) {
                float x=-.37f+.86f*(i+state.feed);
                float y=Mth.lerp(state.feed,VULCAN_LINK_HEIGHT[i],VULCAN_LINK_HEIGHT[i+1]);
                pose.pushPose();
                pose.translate((x-8)/16,(y-8)/16,0);
                state.link.submit(pose,collector,state.lightCoords,OverlayTexture.NO_OVERLAY,0);
                pose.popPose();
            }
            pose.rotateDegrees(Axis.ZP,state.rotorAngle);
            state.rotor.submit(pose,collector,state.lightCoords,OverlayTexture.NO_OVERLAY,0);
            if (state.flashScale>0) {
                pose.rotateDegrees(Axis.ZP,state.barrelOffset);
                pose.translate(VULCAN_TIP.x,VULCAN_TIP.y,VULCAN_TIP.z);
                pose.scale(state.flashScale,state.flashScale,state.flashScale);
                state.flash.submit(pose,collector,15728880,OverlayTexture.NO_OVERLAY,0);
            }
        }
        pose.popPose();
    }

    static Vec3 vulcanTip(float angle) {
        return VULCAN_TIP.zRot((float)Math.toRadians(-angle));
    }

    private static boolean usesEyeOrigin(Minecraft mc, boolean vulcan, Entity rider) {
        return !vulcan && rider != null && rider == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson();
    }

    private static void pitchHead(PoseStack pose, float pitch, boolean vulcan, boolean eyeRelative) {
        if (vulcan) {
            pose.rotateAround(Axis.XP.rotationDegrees(pitch), 0, VULCAN_HINGE_Y, VULCAN_HINGE_Z);
        } else {
            pose.rotateDegrees(Axis.XP,pitch);
            if (eyeRelative) pose.translate(EYE_OFFSET.x,EYE_OFFSET.y,EYE_OFFSET.z);
        }
    }

    static Vec3 modelToWorld(Minecraft mc, GunnerSeat seat, Entity shooter, float partial, Vec3 point) {
        boolean vulcan = seat.isVulcan();
        boolean eyeRelative = usesEyeOrigin(mc, vulcan, shooter);
        Vec3 origin = eyeRelative ? mc.gameRenderer.mainCamera().position() : Vec3.atLowerCornerOf(seat.blockPosition()).add(BLOCK_PIVOT);
        var pose = new PoseStack();
        pose.rotateDegrees(Axis.YP,-shooter.getViewYRot(partial));
        pitchHead(pose,shooter.getViewXRot(partial),vulcan,eyeRelative);
        return origin.add(new Vec3(pose.last().pose().transformPosition(point.toVector3f())));
    }
    @Override public AABB getRenderBoundingBox(HeavyMachineGunStation station) {return new AABB(station.getBlockPos()).inflate(1.5);}
}
