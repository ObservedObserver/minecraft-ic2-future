package dev.firearms.client;

import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.rendertype.RenderTypes;

/** Immutable frame snapshots prevent deferred render submissions sharing mutable animation state. */
final class CarbineModel extends Model<CarbineModel.Frame> {
    record Frame(float reload,float duration,float recoil,boolean inserted,boolean flashPass) {}
    record Grip(float x,float y,float z) {}
    CarbineModel(){super(CarbineGeometry.bake(),RenderTypes::entityCutout);}
    static float smooth(float a,float b,float t){float v=Math.clamp((t-a)/(b-a),0,1);return v*v*(3-2*v);}
    static Grip supportGrip(Frame s) {
        float t=s.reload(),x=-.9f,y=-2.2f,z=-7.4f;
        if(t<0)return new Grip(x,y,z);
        float reach=smooth(1,6,t),extract=smooth(6,14,t),insert=smooth(20,30,t);
        float release=smooth(32,s.duration()>44?37:43,t);
        z+=5.5f*reach*(1-release);
        y+=(-1.8f*reach-7*extract+7*insert)*(1-release);
        x-=.6f*extract*(1-insert);
        if(s.duration()>44) {
            float rack=smooth(36,41,t)*(1-smooth(47,55,t));
            z+=9.6f*rack+.85f*smooth(41,44,t)*(1-smooth(45,47,t));
            y+=1.2f*rack;x-=1.2f*rack;
        }
        return new Grip(x,y,z);
    }
    @Override public void setupAnim(Frame s) {
        resetPose();
        for(String name:new String[]{"body","stock","magazine","bolt","flash"})root().getChild(name).visible=!s.flashPass();
        root().getChild("stock").visible=false;
        root().getChild("flash").visible=s.flashPass();
        if(s.flashPass())return;
        var mag=root().getChild("magazine");var bolt=root().getChild("bolt");
        bolt.z=s.recoil()*.35f;
        float t=s.reload();
        if(t<0){mag.visible=s.inserted();return;}
        float extract=smooth(6,14,t),insert=smooth(20,30,t);
        mag.visible=t<14?s.inserted():t>=20;
        mag.y=-7*(t<18?extract:1-insert);
        mag.z=t<18?extract*.5f:(1-insert)*.5f;
        if(s.duration()>44)bolt.z+=.85f*smooth(41,44,t)*(1-smooth(45,47,t));
    }
}
