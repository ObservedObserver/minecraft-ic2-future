package dev.firearms.client;

import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.rendertype.RenderTypes;

/** Immutable frame snapshots prevent deferred render submissions sharing mutable animation state. */
final class CarbineModel extends Model<CarbineModel.Frame> {
    record Frame(float reload,float duration,float recoil,boolean inserted,boolean flashPass,boolean optic,int capacity) {}
    record Grip(float x,float y,float z) {}
    CarbineModel(){super(CarbineGeometry.bake(),RenderTypes::entityCutout);}
    static float smooth(float a,float b,float t){return CarbineReloadPose.smooth(a,b,t);}
    static Grip supportGrip(Frame s) {
        var p=CarbineReloadPose.support(s.reload(),s.duration()>44);
        return new Grip(p.x(),p.y(),p.z());
    }
    @Override public void setupAnim(Frame s) {
        resetPose();
        for(String name:new String[]{"body","stock","magazine","bolt","flash"})root().getChild(name).visible=!s.flashPass();
        root().getChild("flash").visible=s.flashPass();
        root().getChild("rear_sight").visible=!s.flashPass()&&!s.optic();
        if(s.flashPass()){root().getChild("magazine45").visible=false;root().getChild("magazine100").visible=false;return;}
        for(String n:new String[]{"magazine","magazine45","magazine100"})root().getChild(n).visible=false;
        var mag=root().getChild(s.capacity()==100?"magazine100":s.capacity()==45?"magazine45":"magazine");var bolt=root().getChild("bolt");
        bolt.z=s.recoil()*.35f;
        var pose=CarbineReloadPose.magazine(s.reload(),s.inserted());
        mag.visible=pose.visible();mag.x=pose.x();mag.y=pose.y();mag.z=pose.z();mag.zRot=pose.roll();
        bolt.z+=CarbineReloadPose.bolt(s.reload(),s.duration()>44);
    }
}
