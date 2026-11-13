package dev.firearms.client;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.rendertype.RenderTypes;
final class RifleModel extends Model<RifleModel.Frame> {
 record Frame(float bolt,float reload,boolean scoped,boolean flash){}
 RifleModel(){super(RifleGeometry.bake(),RenderTypes::entityCutout);}
 static float bolt(float seconds,float reload){return reload>=0?1:CarbineModel.smooth(.12f,.35f,seconds)*(1-CarbineModel.smooth(.7f,1.1f,seconds));}
 @Override public void setupAnim(Frame f){
  resetPose();for(String n:new String[]{"body","stock","bolt","scope","round"})root().getChild(n).visible=!f.flash();
  root().getChild("flash").visible=f.flash();if(f.flash())return;
  root().getChild("scope").visible=f.scoped();var bolt=root().getChild("bolt");bolt.z=f.bolt()*2;bolt.zRot=-f.bolt()*.55f;
  var round=root().getChild("round");round.visible=f.reload()>=0;round.y=(1-Math.clamp(f.reload()/18,0,1))*3;
 }
}
