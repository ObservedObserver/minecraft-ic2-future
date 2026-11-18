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
import net.minecraft.world.item.*;
import net.minecraft.world.phys.*;

public final class HeavyMachineGunRenderer implements BlockEntityRenderer<HeavyMachineGunStation,HeavyMachineGunRenderer.State> {
    static final class State extends BlockEntityRenderState {
        final ItemStackRenderState gun = new ItemStackRenderState();
        float yaw,pitch;
        boolean operatorView;
        double pivotY;
    }

    private final ItemModelResolver resolver;

    public HeavyMachineGunRenderer(BlockEntityRendererProvider.Context context) {
        resolver=context.itemModelResolver();
    }
    @Override public State createRenderState() { return new State(); }
    @Override public void extractRenderState(HeavyMachineGunStation station,State state,float partial,Vec3 camera,ModelFeatureRenderer.CrumblingOverlay overlay) {
        BlockEntityRenderer.super.extractRenderState(station,state,partial,camera,overlay);
        var upper = new ItemStack(Items.PAPER);
        upper.set(DataComponents.ITEM_MODEL,Firearms.id("heavy_machine_gun_upper"));
        resolver.updateForTopItem(state.gun,upper,ItemDisplayContext.NONE,station.getLevel(),null,0);
        var seat=station.seat();
        var rider=seat==null?null:seat.getFirstPassenger();
        state.yaw=rider==null?0:rider.getViewYRot(partial);
        state.pitch=rider==null?0:rider.getViewXRot(partial);
        var mc=Minecraft.getInstance();
        state.operatorView=rider!=null && rider==mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson();
        state.pivotY=state.operatorView?camera.y-station.getBlockPos().getY():1.25;
    }
    @Override public void submit(State state,PoseStack pose,SubmitNodeCollector collector,CameraRenderState camera) {
        pose.pushPose();
        pose.translate(.5,state.pivotY,.5);
        pose.rotateDegrees(Axis.YP,-state.yaw);
        pose.rotateDegrees(Axis.XP,state.pitch);
        if (state.operatorView) pose.translate(0,-.30,.98);
        state.gun.submit(pose,collector,state.lightCoords,OverlayTexture.NO_OVERLAY,0);
        pose.popPose();
    }
    @Override public AABB getRenderBoundingBox(HeavyMachineGunStation station) {return new AABB(station.getBlockPos()).inflate(1.5);}
}
