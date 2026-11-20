package dev.firearms.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelType;
import net.neoforged.neoforge.client.ClientHooks;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Pose the vanilla player arms. Skin, slim geometry, sleeves and arm hooks remain vanilla-owned. */
final class CarbineArms {
    static void render(RenderHandEvent event,CarbineModel.Frame frame,float mirror) {
        var avatar=event.getPlayerState().avatarRenderState;
        if(avatar==null||avatar.isInvisible||avatar.isSpectator)return;
        AvatarRenderer<?> renderer=Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(avatar);
        var main=Minecraft.getInstance().player.getMainArm();
        var support=main==HumanoidArm.RIGHT?HumanoidArm.LEFT:HumanoidArm.RIGHT;
        var grip=CarbineModel.supportGrip(frame);
        // Targets use the gun's local coordinates. Forearms extend down toward the player.
        arm(event,renderer,main,mirror,.4f,-2.6f,2.4f,new Vector3f(.35f,-.9f,.55f));
        float rack=frame.duration()>44&&frame.reload()>=0
                ?CarbineModel.smooth(32,40,frame.reload())*(1-CarbineModel.smooth(47,54,frame.reload())):0;
        // Turn the native forearm outward at the charging handle instead of sweeping it
        // toward the lens. The wrist still follows the handle; no mesh stretching.
        arm(event,renderer,support,mirror,grip.x(),grip.y(),grip.z(),new Vector3f(-.35f-.2f*rack,-1.3f,.5f-1.5f*rack));
        // Vanilla renderHand assigns BOTH sleeve flags. Its queued model-part draws share the
        // native model, so restore the two independent flags after submitting both hands.
        renderer.getModel().leftSleeve.visible=avatar.showLeftSleeve;
        renderer.getModel().rightSleeve.visible=avatar.showRightSleeve;
    }
    static void renderRifle(RenderHandEvent event,float mirror,dev.firearms.RifleCycle.Pose action,float reload) {
        var avatar=event.getPlayerState().avatarRenderState;if(avatar==null||avatar.isInvisible||avatar.isSpectator)return;
        AvatarRenderer<?> renderer=Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(avatar);
        var main=Minecraft.getInstance().player.getMainArm();var support=main==HumanoidArm.RIGHT?HumanoidArm.LEFT:HumanoidArm.RIGHT;
        float pressing=reload<0?0:(float)Math.sin(Math.PI*Math.clamp(reload/18,0,1));
        float angle=action.lift()*(float)Math.toRadians(60),grip=action.grip();
        // Same pivot and knob center as RifleGeometry. The hand follows the lifted, sliding bolt.
        float knobX=1.35f*(float)Math.cos(angle)+.85f*(float)Math.sin(angle);
        float knobY=.6f+1.35f*(float)Math.sin(angle)-.85f*(float)Math.cos(angle);
        arm(event,renderer,main,mirror,.4f+(knobX+.45f-.4f)*grip,-1.4f+(knobY+1.4f)*grip,
                3.5f+(2.15f+action.travel()*2.2f-3.5f)*grip,new Vector3f(.4f+.35f*grip,-1,.5f));
        arm(event,renderer,support,mirror,-.5f,-1.1f+pressing*3,-7+pressing*7,new Vector3f(-.35f,-1.3f,.5f));
        renderer.getModel().leftSleeve.visible=avatar.showLeftSleeve;renderer.getModel().rightSleeve.visible=avatar.showRightSleeve;
    }
    static void renderFlame(RenderHandEvent event,float mirror) {
        var avatar=event.getPlayerState().avatarRenderState;
        if(avatar==null||avatar.isInvisible||avatar.isSpectator)return;
        AvatarRenderer<?> renderer=Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(avatar);
        var main=Minecraft.getInstance().player.getMainArm();
        var support=main==HumanoidArm.RIGHT?HumanoidArm.LEFT:HumanoidArm.RIGHT;
        arm(event,renderer,main,mirror,.35f,-3.45f,3.55f,new Vector3f(.5f,-1,1.4f));
        arm(event,renderer,support,mirror,-.70f,-2.72f,-6.7f,new Vector3f(-.80f,-1.25f,.8f));
        renderer.getModel().leftSleeve.visible=avatar.showLeftSleeve;
        renderer.getModel().rightSleeve.visible=avatar.showRightSleeve;
    }

    static void renderLoading(RenderHandEvent event,float phase,boolean loading,float mirror) {
        var avatar=event.getPlayerState().avatarRenderState;if(avatar==null||avatar.isInvisible||avatar.isSpectator)return;
        AvatarRenderer<?> renderer=Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(avatar);
        var main=Minecraft.getInstance().player.getMainArm();var support=main==HumanoidArm.RIGHT?HumanoidArm.LEFT:HumanoidArm.RIGHT;
        var tip=MagazineLoadingModel.round(phase);
        arm(event,renderer,support,mirror,-4.2f,-2.5f,.3f,new Vector3f(-.45f,-1.4f,.3f));
        arm(event,renderer,main,mirror,loading?tip.x()+1.3f:2.6f,loading?tip.y()-1.35f:-2.2f,.3f,new Vector3f(.7f,-1.3f,.3f));
        renderer.getModel().leftSleeve.visible=avatar.showLeftSleeve;renderer.getModel().rightSleeve.visible=avatar.showRightSleeve;
    }
    private static void arm(RenderHandEvent event,AvatarRenderer<?> renderer,HumanoidArm side,float mirror,
                            float x,float y,float z,Vector3f elbowDirection) {
        var avatar=event.getPlayerState().avatarRenderState;
        var pose=event.getPoseStack();pose.pushPose();
        pose.translate(x/16f,y/16f,z/16f);
        // Undo the weapon's reflection: a left-handed gun must not mirror either skin's UVs.
        pose.scale(mirror,1,1);
        elbowDirection.x*=mirror;
        pose.rotate(new Quaternionf().rotationTo(new Vector3f(0,-1,0),elbowDirection.normalize()));
        // Uniform first-person framing scale; the native arm mesh and skin UVs are unchanged.
        pose.scale(.78f,.78f,.78f);
        boolean right=side==HumanoidArm.RIGHT;
        float sign=right?-1:1;
        float localX=sign*(avatar.skin.model()==PlayerModelType.SLIM?.5f:1f);
        // Vanilla renderHand resets the arm to its model pivot and adds +/- 0.1 radians of roll.
        // Anchor the center of its last four pixels at the grip, without changing the mesh.
        float roll=right?.1f:-.1f;
        float wristX=sign*5+(float)Math.cos(roll)*localX-(float)Math.sin(roll)*8;
        float wristY=2+(float)Math.sin(roll)*localX+(float)Math.cos(roll)*8;
        pose.translate(-wristX/16f,-wristY/16f,0);
        var texture=avatar.skin.body().texturePath();
        boolean sleeve=right?avatar.showRightSleeve:avatar.showLeftSleeve;
        var part=right?renderer.getModel().rightArm:renderer.getModel().leftArm;
        if(!ClientHooks.renderSpecificFirstPersonArm(pose,event.getSubmitNodeCollector(),event.getPackedLight(),texture,sleeve,event.getPlayerState(),side,part)) {
            if(right)renderer.renderRightHand(pose,event.getSubmitNodeCollector(),event.getPackedLight(),texture,sleeve);
            else renderer.renderLeftHand(pose,event.getSubmitNodeCollector(),event.getPackedLight(),texture,sleeve);
        }
        pose.popPose();
    }
}
