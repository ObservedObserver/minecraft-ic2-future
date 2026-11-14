package dev.firearms.client;
import dev.firearms.MagazineItem;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.rendertype.RenderTypes;
/** A single round visibly moves to the feed lips, presses down, then disappears at commit. */
final class MagazineLoadingModel extends Model<MagazineLoadingModel.Frame> {
    record Frame(float phase,boolean loading,int capacity) {}
    MagazineLoadingModel(){super(bake(),RenderTypes::entityCutout);}
    static ModelPart bake(){
        var mesh=new MeshDefinition();var r=mesh.getRoot();
        r.addOrReplaceChild("magazine",MagazineGeometry.loading(),PartPose.ZERO);
        r.addOrReplaceChild("magazine45",MagazineGeometry.loading45(),PartPose.ZERO);
        r.addOrReplaceChild("magazine100",MagazineGeometry.loading100(),PartPose.ZERO);
        r.addOrReplaceChild("round",CubeListBuilder.create().texOffs(192,152).addBox(-.34f,-.34f,-1.1f,.68f,.68f,.12f).texOffs(216,152).addBox(-.24f,-.24f,-.98f,.48f,.48f,.12f).texOffs(192,128).addBox(-.3f,-.3f,-.86f,.6f,.6f,1.18f).texOffs(192,152).addBox(-.25f,-.25f,.32f,.5f,.5f,.16f).texOffs(216,128).addBox(-.19f,-.19f,.48f,.38f,.38f,.38f).texOffs(216,128).addBox(-.13f,-.13f,.86f,.26f,.26f,.18f).texOffs(192,152).addBox(-.07f,-.07f,1.04f,.14f,.14f,.14f),PartPose.ZERO);
        return LayerDefinition.create(mesh,256,256).bakeRoot();
    }
    static CarbineReloadPose.Point round(float phase){
        if(phase<4){float back=CarbineReloadPose.smooth(0,4,phase);return new CarbineReloadPose.Point(-1.5f+3.5f*back,.85f+2.15f*back,.1f);}
        float move=CarbineReloadPose.smooth(4,9,phase),press=CarbineReloadPose.smooth(9,MagazineItem.LOAD_TICKS,phase);
        return new CarbineReloadPose.Point(2-3.5f*move,3-1.5f*move-.65f*press,.1f);
    }
    @Override public void setupAnim(Frame s){resetPose();root().getChild("magazine").visible=s.capacity()==30;root().getChild("magazine45").visible=s.capacity()==45;root().getChild("magazine100").visible=s.capacity()==100;var part=root().getChild("round");part.visible=s.loading()&&s.phase()>=4;var p=round(s.phase());part.x=p.x();part.y=p.y();part.z=p.z();}
}
