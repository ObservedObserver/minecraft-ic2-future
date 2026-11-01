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
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.*;

public final class BeltRenderer implements BlockEntityRenderer<ConveyorEntity,BeltRenderer.State> {
    public static final class State extends BlockEntityRenderState {
        final ItemStackRenderState[] items={new ItemStackRenderState(),new ItemStackRenderState(),new ItemStackRenderState(),new ItemStackRenderState()};
        Direction direction=Direction.NORTH;
        ConveyorBlock.Shape shape=ConveyorBlock.Shape.STRAIGHT;
    }
    private final ItemModelResolver resolver;
    public BeltRenderer(BlockEntityRendererProvider.Context context){resolver=context.itemModelResolver();}
    public State createRenderState(){return new State();}
    public void extractRenderState(ConveyorEntity b,State s,float partial,Vec3 camera,ModelFeatureRenderer.CrumblingOverlay overlay){
        BlockEntityRenderer.super.extractRenderState(b,s,partial,camera,overlay);
        s.direction=b.direction();s.shape=b.shape();
        for(int i=0;i<4;i++)resolver.updateForTopItem(s.items[i],b.inventory.getResource(i).toStack((int)b.inventory.getAmountAsLong(i)),ItemDisplayContext.FIXED,b.getLevel(),null,i);
    }
    public void submit(State s,PoseStack pose,SubmitNodeCollector collector,CameraRenderState camera){
        for(int i=0;i<4;i++)if(!s.items[i].isEmpty()){
            double progress=(i+.5)/4.;
            double y=.25+(s.shape==ConveyorBlock.Shape.ASCENDING?progress:s.shape==ConveyorBlock.Shape.DESCENDING?1-progress:0);
            double x=.5+s.direction.getStepX()*(progress-.5),z=.5+s.direction.getStepZ()*(progress-.5);
            pose.pushPose();pose.translate(x,y,z);pose.rotateDegrees(Axis.YP,-s.direction.toYRot());pose.scale(.25f,.25f,.25f);
            s.items[i].submit(pose,collector,s.lightCoords,OverlayTexture.NO_OVERLAY,0);pose.popPose();
        }
    }
    public AABB getRenderBoundingBox(ConveyorEntity b){return new AABB(b.getBlockPos()).expandTowards(0,1,0);}
}
