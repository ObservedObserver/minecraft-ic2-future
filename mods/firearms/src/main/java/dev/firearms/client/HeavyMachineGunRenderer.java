package dev.firearms.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.firearms.*;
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
import net.minecraft.world.item.*;
import net.minecraft.world.phys.*;

public final class HeavyMachineGunRenderer implements BlockEntityRenderer<HeavyMachineGunStation,HeavyMachineGunRenderer.State> {
    private static final Identifier UPPER = Firearms.id("heavy_machine_gun_upper");
    private static final Identifier RECEIVER = Firearms.id("heavy_machine_gun_receiver");
    private static final Identifier SADDLE = Firearms.id("heavy_machine_gun_saddle");
    private static final Identifier LINK = Firearms.id("heavy_machine_gun_link");
    // Endpoints are hidden inside the tin and receiver. Interior points match the idle model.
    private static final float[] LINK_HEIGHT = {8.24f, 8.95f, 9.22f, 9.45f, 9.55f, 9.5f, 9.4f, 9.3f};

    static final double WORLD_PIVOT = 1.25;
    static final Vec3 EYE_OFFSET = new Vec3(0, -.30, .98);
    private static final Vec3 BLOCK_PIVOT = new Vec3(.5, WORLD_PIVOT, .5);

    static final class State extends BlockEntityRenderState {
        final ItemStackRenderState gun = new ItemStackRenderState();
        final ItemStackRenderState saddle = new ItemStackRenderState();
        final ItemStackRenderState link = new ItemStackRenderState();
        boolean cycling;
        float kick, feed;
        float yaw,pitch;
        boolean operatorView;
        Vec3 pivot;
    }

    private final ItemModelResolver resolver;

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
        var mc=Minecraft.getInstance();
        state.operatorView=rider!=null && rider==mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson();
        state.pivot=state.operatorView?camera.subtract(Vec3.atLowerCornerOf(station.getBlockPos())):BLOCK_PIVOT;
        double now=seat==null?0:(double)seat.tickCount+partial;
        var cycle=seat==null?null:MountedGunMotion.active(seat,now);
        state.cycling=cycle!=null;
        resolve(station,state.gun,state.cycling?RECEIVER:UPPER);
        if (cycle!=null) {
            state.kick=state.operatorView?cycle.kick(now):cycle.observerKick(now);
            double link=cycle.link(now);
            state.feed=(float)(link-Math.floor(link));
            resolve(station,state.saddle,SADDLE);
            resolve(station,state.link,LINK);
        }
    }
    private void resolve(HeavyMachineGunStation station, ItemStackRenderState target, Identifier model) {
        var stack=new ItemStack(Items.PAPER);
        stack.set(DataComponents.ITEM_MODEL,model);
        resolver.updateForTopItem(target,stack,ItemDisplayContext.NONE,station.getLevel(),null,0);
    }

    @Override public void submit(State state,PoseStack pose,SubmitNodeCollector collector,CameraRenderState camera) {
        pose.pushPose();
        pose.translate(state.pivot.x,state.pivot.y,state.pivot.z);
        pose.rotateDegrees(Axis.YP,-state.yaw);
        pose.rotateDegrees(Axis.XP,state.pitch);
        if (state.operatorView) pose.translate(EYE_OFFSET.x,EYE_OFFSET.y,EYE_OFFSET.z);
        if (state.cycling) {
            float travel=(state.operatorView?.049f:.098f)*state.kick;
            float rise=(state.operatorView?1.65f:2.8f)*state.kick;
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
        pose.popPose();
    }
    @Override public AABB getRenderBoundingBox(HeavyMachineGunStation station) {return new AABB(station.getBlockPos()).inflate(1.5);}
}
