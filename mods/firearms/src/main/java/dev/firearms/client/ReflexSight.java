package dev.firearms.client;

import dev.firearms.Firearms;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** The aiming ray intersects a physical lens plane; no red dot is painted outside that aperture. */
final class ReflexSight {
    static final float AIM_DROP=RedDotGeometry.APERTURE_Y*.85f/16-.0875f;
    private static Dot model;
    static void reticle(GuiGraphicsExtractor g,float aim,boolean blocked){
        // The ordinary hip-fire aid fades out before the lens reticle appears.
        if(aim>.65f)return;
        int x=g.guiWidth()/2,y=g.guiHeight()/2;
        g.fill(x-1,y-1,x+1,y+1,blocked?0xffed8d72:0xffeeeeee);
    }
    static void render(RenderHandEvent event,float aim){
        var player=Minecraft.getInstance().player;if(player==null)return;
        var inverse=new Matrix4f(event.getPoseStack().last().pose()).invert();
        Vector3f origin=inverse.transformPosition(new Vector3f()).mul(16);
        var look=player.getLookAngle();
        Vector3f direction=inverse.transformDirection(new Vector3f((float)look.x,(float)look.y,(float)look.z));
        float z=2.62f;if(Math.abs(direction.z)<1e-5f)return;
        float t=(z-origin.z)/direction.z;if(t<=0)return;
        float x=origin.x+direction.x*t,y=origin.y+direction.y*t;
        float dy=y-RedDotGeometry.APERTURE_Y;
        // Inset ellipse is wholly inside the bevelled lens, including the dot's radius.
        if(x*x/(.48f*.48f)+dy*dy/(.32f*.32f)>1)return;
        if(model==null)model=new Dot();
        event.getSubmitNodeCollector().submitModel(model,new Vector3f(x,y,z),event.getPoseStack(),Firearms.id("textures/item/red_dot_sight.png"),15728880,OverlayTexture.NO_OVERLAY,0);
    }
    private static final class Dot extends Model<Vector3f> {
        Dot(){super(bake(),RenderTypes::entityTranslucentEmissive);}
        private static ModelPart bake(){var mesh=new MeshDefinition();mesh.getRoot().addOrReplaceChild("dot",CubeListBuilder.create().texOffs(128,64).addBox(-.022f,-.022f,-.008f,.044f,.044f,.016f),PartPose.ZERO);return LayerDefinition.create(mesh,256,128).bakeRoot();}
        @Override public void setupAnim(Vector3f p){resetPose();var dot=root().getChild("dot");dot.x=p.x;dot.y=p.y;dot.z=p.z;}
    }
}
