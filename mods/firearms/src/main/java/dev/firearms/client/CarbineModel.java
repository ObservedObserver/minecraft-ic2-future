package dev.firearms.client;

import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.rendertype.RenderTypes;

/** Immutable frame snapshots prevent deferred render submissions sharing mutable animation state. */
final class CarbineModel extends Model<CarbineModel.Frame> {
    record Frame(float reload,float duration,float recoil,boolean inserted,boolean flashPass) {}
    CarbineModel(){super(CarbineGeometry.bake(),RenderTypes::entityCutout);}
    static float smooth(float a,float b,float t){float v=Math.clamp((t-a)/(b-a),0,1);return v*v*(3-2*v);}
    @Override public void setupAnim(Frame s) {
        resetPose();
        for(String name:new String[]{"body","stock","magazine","bolt","left_hand","left_arm","right_hand","flash"})root().getChild(name).visible=!s.flashPass();
        root().getChild("stock").visible=false;
        root().getChild("flash").visible=s.flashPass();
        if(s.flashPass())return;
        var mag=root().getChild("magazine");var hand=root().getChild("left_hand");var arm=root().getChild("left_arm");var bolt=root().getChild("bolt");
        bolt.z=s.recoil()*.35f;
        float t=s.reload();
        if(t<0){mag.visible=s.inserted();return;}
        float reach=smooth(1,6,t), extract=smooth(6,14,t), insert=smooth(20,30,t);
        float release=smooth(32,s.duration()>44?37:43,t);
        // Move to the magazine, pull down, stow, bring the replacement up, seat, return.
        hand.z=5.5f*reach*(1-release);
        hand.y=(-1.8f*reach-7*extract+7*insert)*(1-release);
        hand.x=-.6f*extract*(1-insert);
        mag.visible=t<14?s.inserted():t>=20;
        mag.y=-7*(t<18?extract:1-insert);
        mag.z=t<18?extract*.5f:(1-insert)*.5f;
        if(s.duration()>44) {
            float rack=smooth(36,41,t)*(1-smooth(47,55,t));
            hand.z+=9.6f*rack;hand.y+=1.2f*rack;hand.x-=1.2f*rack;
            float pull=.85f*smooth(41,44,t)*(1-smooth(45,47,t));
            bolt.z+=pull;hand.z+=pull;
            // Flex the elbow instead of carrying the entire sleeve through the near plane.
            arm.zScale=1-.5f*rack;
            arm.z=-4.2f*rack;
        }
        arm.x+=hand.x;arm.y+=hand.y;arm.z+=hand.z;
    }
}
