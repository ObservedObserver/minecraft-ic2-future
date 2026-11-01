package dev.logistics.client;

import dev.logistics.*;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.*;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.*;

public final class InserterRenderer implements BlockEntityRenderer<InserterEntity,InserterRenderer.State> {
    public static final class State extends BlockEntityRenderState {final ItemStackRenderState arm=new ItemStackRenderState();float angle;}
    private final ItemModelResolver resolver;
    public InserterRenderer(BlockEntityRendererProvider.Context context){resolver=context.itemModelResolver();}
    public State createRenderState(){return new State();}
    static double angle(BlockPos center,BlockPos end){return Math.atan2(-(end.getX()-center.getX()),-(end.getZ()-center.getZ()))*180/Math.PI;}
    public void extractRenderState(InserterEntity b,State s,float partial,Vec3 camera,ModelFeatureRenderer.CrumblingOverlay overlay){
        BlockEntityRenderer.super.extractRenderState(b,s,partial,camera,overlay);
        var tier=((InserterBlock)b.getBlockState().getBlock()).tier;
        var stack=new ItemStack(Items.PAPER);stack.set(DataComponents.ITEM_MODEL,Logistics.id(tier.id+"_inserter_arm"));
        resolver.updateForTopItem(s.arm,stack,ItemDisplayContext.NONE,b.getLevel(),null,0);
        double source=angle(b.getBlockPos(),b.source),target=angle(b.getBlockPos(),b.target);
        double delta=((target-source+540)%360)-180;
        double elapsed=b.getLevel().getGameTime()-b.lastTransfer+partial;
        // The inventory move is atomic; this short sweep only acknowledges a completed move.
        double phase=elapsed>=0&&elapsed<5?Math.sin(elapsed/5*Math.PI):0;
        s.angle=(float)(source+delta*phase);
    }
    public void submit(State s,PoseStack pose,SubmitNodeCollector collector,CameraRenderState camera){
        pose.pushPose();pose.translate(.5,.5,.5);pose.rotateDegrees(Axis.YP,s.angle);
        s.arm.submit(pose,collector,s.lightCoords,OverlayTexture.NO_OVERLAY,0);pose.popPose();
    }
    public AABB getRenderBoundingBox(InserterEntity b){return new AABB(b.getBlockPos()).inflate(.5);}
}
