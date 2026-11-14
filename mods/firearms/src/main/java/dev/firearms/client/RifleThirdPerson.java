package dev.firearms.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.firearms.*;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.HumanoidArm;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.common.NeoForge;

/** One animated rifle, held independently of the native hand that operates its bolt. */
final class RifleThirdPerson extends RenderLayer<AvatarRenderState,PlayerModel> {
    private final RifleModel rifle=new RifleModel();
    RifleThirdPerson(RenderLayerParent<AvatarRenderState,PlayerModel> parent){super(parent);}
    static void install(IEventBus bus) {
        bus.addListener((EntityRenderersEvent.AddLayers e)->{
            for(var skin:e.getSkins()){var renderer=e.getPlayerRenderer(skin);renderer.addLayer(new RifleThirdPerson(renderer));}
        });
        NeoForge.EVENT_BUS.addListener((RenderPlayerEvent.Pre<?> e)->{
            var state=e.getRenderState();
            if(GunDefinitions.isRifle(state.getMainHandItemStack()))state.getMainHandItemState().clear();
        });
    }
    static void pose(HumanoidModel<?> model,AvatarRenderState state,HumanoidArm arm) {
        var action=RifleCycle.pose(RifleActions.age(state.id,state.partialTick));
        var hand=arm==HumanoidArm.RIGHT?model.rightArm:model.leftArm;
        var support=arm==HumanoidArm.RIGHT?model.leftArm:model.rightArm;
        float side=arm==HumanoidArm.RIGHT?1:-1;
        support.yRot=model.head.yRot+side*.7f;support.z=-6.5f;
        // The original skin, sleeve and armor follow this small shoulder/forearm movement.
        hand.xRot+=.10f*action.grip()-.16f*action.lift();
        hand.yRot+=side*.12f*action.grip();
        hand.zRot=-side*.12f*action.lift();
        hand.z+=1.87f*action.travel();
        hand.y-=.65f*action.lift();
    }
    @Override public void submit(PoseStack pose,SubmitNodeCollector collector,int light,AvatarRenderState state,float yaw,float pitch) {
        var stack=state.getMainHandItemStack();if(!GunDefinitions.isRifle(stack))return;
        var model=getParentModel();boolean right=state.mainArm==HumanoidArm.RIGHT;
        var hand=right?model.rightArm:model.leftArm;
        var saved=hand.storePose();
        float age=RifleActions.age(state.id,state.partialTick);
        var action=RifleCycle.pose(age);
        pose.pushPose();
        // Reconstruct the unchanged grip for the gun only. Restore the operating arm
        // before leaving this layer, including its independently controlled sleeve.
        if(age>=0) {
            hand.xRot=-(float)Math.PI/2+model.head.xRot;hand.yRot=model.head.yRot;hand.zRot=0;
            hand.z-=1.87f*action.travel();hand.y+=.65f*action.lift();
        }
        model.translateToHand(state,state.mainArm,pose);
        hand.loadPose(saved);
        pose.rotateDegrees(Axis.XP,-90);pose.rotateDegrees(Axis.YP,180);
        pose.translate((right?1:-1)/16f,1/16f,-9/16f);
        pose.scale(right?.85f:-.85f,.85f,.85f);pose.translate(0,1/16f,-4/16f);
        collector.submitModel(rifle,new RifleModel.Frame(action,-1,Attachments.optic(stack)!=null,false),pose,
                Firearms.id("textures/item/kar98k.png"),light,OverlayTexture.NO_OVERLAY,state.outlineColor);
        pose.popPose();
    }
}
