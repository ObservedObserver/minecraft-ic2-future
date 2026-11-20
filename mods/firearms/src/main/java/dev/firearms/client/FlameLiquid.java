package dev.firearms.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/** A closed octagonal volume with one shared surface height at each edge vertex. */
final class FlameLiquid {
    private static final int SIDES=8;
    private static final float[] X=new float[SIDES], Z=new float[SIDES];
    static {
        double radius=1.87/Math.cos(Math.PI/8);
        for(int i=0;i<SIDES;i++){
            double a=(i+.5)*Math.PI/4;
            X[i]=(float)(radius*Math.cos(a));Z[i]=(float)(radius*Math.sin(a));
        }
    }

    static void submit(PoseStack pose,SubmitNodeCollector collector,Identifier sheet,FlameModel.Frame frame,
                       boolean tankOnly,int light,int overlay) {
        if(frame.fill()<=0)return;
        pose.pushPose();
        pose.scale(1/16f,1/16f,1/16f);
        pose.translate(tankOnly?0:FlameModel.TANK_X,(tankOnly?-3.8f:FlameModel.TANK_Y)+FlameModel.LIQUID_BOTTOM,
                tankOnly?0:FlameModel.TANK_Z);
        collector.submitCustomGeometry(pose,RenderTypes.entityCutout(sheet),(matrix,buffer)->{
            float height=frame.fill()*FlameModel.LIQUID_HEIGHT;
            float amplitude=Math.min(.22f,height*.28f);
            float[] surface=new float[SIDES];
            for(int i=0;i<SIDES;i++)
                surface[i]=height+amplitude*(float)(.68*Math.sin(frame.time()*.12+X[i]*.65)
                        +.32*Math.cos(frame.time()*.17+Z[i]*.90));
            float scroll=(frame.time()*.11f)%12;
            for(int i=0;i<SIDES;i++){
                int j=(i+1)%SIDES;
                float nx=(X[i]+X[j])/(2*1.87f),nz=(Z[i]+Z[j])/(2*1.87f);
                // Each wall shares the lip's two vertices. Only the atlas coordinates drift.
                float u=65+i*2, v=68+scroll;
                vertex(buffer,matrix,X[i],0,Z[i],u,v+9,0xffc99785,light,overlay,nx,0,nz);
                vertex(buffer,matrix,X[i],surface[i],Z[i],u,v,-1,light,overlay,nx,0,nz);
                vertex(buffer,matrix,X[j],surface[j],Z[j],u+2,v,-1,light,overlay,nx,0,nz);
                vertex(buffer,matrix,X[j],0,Z[j],u+2,v+9,0xffc99785,light,overlay,nx,0,nz);
                // A triangle fan represented as quads with a repeated centre vertex.
                vertex(buffer,matrix,0,height,0,102,75,-1,light,overlay,0,1,0);
                vertex(buffer,matrix,X[j],surface[j],Z[j],102+X[j]*2,75+Z[j]*2,-1,light,overlay,0,1,0);
                vertex(buffer,matrix,X[i],surface[i],Z[i],102+X[i]*2,75+Z[i]*2,-1,light,overlay,0,1,0);
                vertex(buffer,matrix,0,height,0,102,75,-1,light,overlay,0,1,0);
            }
        });
        pose.popPose();
    }

    private static void vertex(VertexConsumer buffer,PoseStack.Pose pose,float x,float y,float z,
                               float u,float v,int color,int light,int overlay,float nx,float ny,float nz) {
        buffer.addVertex(pose,x,y,z).setColor(color).setUv(u/256f,v/128f).setLight(light)
                .setOverlay(overlay).setNormal(pose,nx,ny,nz);
    }
    private FlameLiquid(){}
}
