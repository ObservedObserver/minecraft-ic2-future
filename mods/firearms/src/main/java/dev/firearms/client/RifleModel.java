package dev.firearms.client;

import dev.firearms.RifleCycle;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.rendertype.RenderTypes;

final class RifleModel extends Model<RifleModel.Frame> {
    record Frame(RifleCycle.Pose action,float reload,boolean scoped,boolean flash) {}
    RifleModel(){super(RifleGeometry.bake(),RenderTypes::entityCutout);}
    @Override public void setupAnim(Frame f) {
        resetPose();
        for(String n:new String[]{"body","stock","bolt","scope","round"})root().getChild(n).visible=!f.flash();
        root().getChild("flash").visible=f.flash();if(f.flash())return;
        root().getChild("scope").visible=f.scoped();
        var bolt=root().getChild("bolt");bolt.z=f.action().travel()*2.2f;bolt.zRot=f.action().lift()*(float)Math.toRadians(60);
        var round=root().getChild("round");round.visible=f.reload()>=0;round.y=(1-Math.clamp(f.reload()/18,0,1))*3;
    }
}
