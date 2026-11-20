package dev.firearms.client;

import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.rendertype.RenderTypes;

/** Shared handheld, avatar and inventory geometry. Dimensions are in model pixels, Y points up. */
final class FlameModel extends Model<FlameModel.Frame> {
    record Frame(boolean installed, float fill, float time) {}
    // Texture cells in the order painted by art/flame_assets.py.
    private static final int IRON=0, GRAPHITE=1, EDGE=2, TEAL=3, LIGHT_TEAL=4, COPPER=5, BRASS=6,
            LEATHER=7, IVORY=8, RED=9, BUBBLE=12, GLASS=13, GASKET=14, EMBER=15;
    static final float TANK_X=-3.35f, TANK_Y=-1.60f, TANK_Z=-1.65f;
    static final float LIQUID_BOTTOM=1.0f, LIQUID_HEIGHT=5.0f;
    private final boolean glass;
    private final ModelPart tank, liquid;
    private final ModelPart[] bubbles;
    private static final int BUBBLES=8;

    FlameModel(boolean tankOnly, boolean glass) {
        super(bake(tankOnly,glass), glass ? RenderTypes::entityTranslucent : RenderTypes::entityCutout);
        this.glass=glass;
        tank=root().getChild("tank");
        liquid=glass ? null : tank.getChild("liquid");
        bubbles=new ModelPart[BUBBLES];
        if (!glass) {
            for(int i=0;i<BUBBLES;i++)bubbles[i]=liquid.getChild("bubble"+i);
        }
    }

    private static ModelPart bake(boolean tankOnly, boolean glass) {
        var mesh=new MeshDefinition();
        var root=mesh.getRoot();
        if(!tankOnly && !glass) housing(root);
        var tank=root.addOrReplaceChild("tank",CubeListBuilder.create(),
                tankOnly ? PartPose.offset(0,-3.8f,0) : PartPose.offset(TANK_X,TANK_Y,TANK_Z));
        if(glass) facets(tank,"pane",2.05f,.035f,.87f,5.38f,GLASS);
        else reservoir(tank);
        return LayerDefinition.create(mesh,256,128).bakeRoot();
    }

    private static CubeListBuilder box(CubeListBuilder cubes, int material, float x, float y, float z,
                                       float width, float height, float depth) {
        return cubes.texOffs(material%8*32, material/8*64).addBox(x-width/2,y,z-depth/2,width,height,depth);
    }

    private static PartDefinition group(PartDefinition parent,String name,float x,float y,float z) {
        return parent.addOrReplaceChild(name,CubeListBuilder.create(),PartPose.offset(x,y,z));
    }

    /** Eight tangential plates form a hollow sleeve; the bore and jar interior remain open. */
    private static void facets(PartDefinition parent,String name,float radius,float thickness,float y,float height,int material) {
        float width=(float)(2*radius*Math.tan(Math.PI/8));
        for(int i=0;i<8;i++) {
            var plate=box(CubeListBuilder.create(),material,0,y,radius-thickness/2,width,height,thickness);
            parent.addOrReplaceChild(name+i,plate,PartPose.rotation(0,i*(float)Math.PI/4,0));
        }
    }

    private static void disk(CubeListBuilder cubes,int material,float y,float height,float radius) {
        // Stepped caps meet the eight flat sides, with no faces occupying the same plane.
        for(int i=-2;i<=2;i++){
            float width=radius*.4f;
            float depth=2*radius*(1-Math.max(0,Math.abs(i)*.4f-.39f));
            box(cubes,material,i*width,y,0,width,height,depth);
        }
    }

    private static void housing(PartDefinition root) {
        var body=CubeListBuilder.create();
        box(body,GRAPHITE,0,-1.55f,0,3,3.1f,9.5f);
        box(body,TEAL,0,-1.15f,.6f,3.48f,2.38f,8.7f);
        box(body,LIGHT_TEAL,0,1.23f,.7f,3.16f,.48f,8.1f);
        box(body,IRON,0,-1.70f,-1.1f,3.22f,.47f,6.45f);
        box(body,GRAPHITE,0,-1.09f,5.1f,2.65f,2.42f,2.3f);
        box(body,TEAL,0,-.68f,6.2f,2.38f,1.60f,1.48f);
        box(body,GASKET,0,-1.32f,7.2f,2.75f,2.75f,.65f);
        // Carry handle with a visible gap above the receiver.
        for(float z:new float[]{.7f,4.7f}) box(body,IRON,.36f,1.60f,z,.72f,1.37f,.63f);
        box(body,LEATHER,.36f,2.86f,2.7f,.94f,.66f,4.65f);
        for(float z:new float[]{1.13f,4.25f})box(body,BRASS,.36f,2.79f,z,1,.82f,.29f);
        // Rear grip, finger guard and under-barrel handhold.
        box(body,GRAPHITE,0,-4.3f,3.5f,1.55f,3f,1.86f);
        for(int i=0;i<4;i++)box(body,LEATHER,0,-4.65f+i*.68f,3.7f-i*.16f,1.80f,.56f,1.97f);
        box(body,COPPER,0,-4.3f,1.35f,.42f,.39f,2.9f);
        box(body,COPPER,0,-4.15f,.05f,.42f,2.62f,.39f);
        box(body,RED,0,-2.60f,2.0f,.46f,1.15f,.55f);
        box(body,GRAPHITE,0,-2.0f,-6.7f,2.05f,1.30f,4.63f);
        for(int i=0;i<5;i++)box(body,LEATHER,0,-2.28f,-8.35f+i*.83f,2.14f,1.27f,.66f);
        // An enamel saddle and two copper latches stay on the gun when the tank comes out.
        box(body,IRON,-1.95f,-.95f,TANK_Z,1.65f,1.53f,2.86f);
        for(float z:new float[]{-3.22f,-.12f})box(body,COPPER,-2.18f,-1.60f,z,1.38f,.72f,.70f);
        for(int sign:new int[]{-1,1}){
            float x=sign*1.77f;
            box(body,GRAPHITE,x,-.61f,2.45f,.16f,1.41f,3.56f);
            box(body,TEAL,x+sign*.10f,-.48f,2.45f,.14f,1.10f,3.24f);
            for(float z:new float[]{.98f,3.97f})box(body,BRASS,x+sign*.20f,.05f,z,.15f,.36f,.36f);
            for(int j=0;j<3;j++)box(body,IVORY,x+sign*.19f,-.21f,1.79f+j*.44f,.17f,.59f,.18f);
        }
        box(body,COPPER,1.72f,.65f,-4.80f,.50f,.55f,7.42f);
        for(float z:new float[]{-8.35f,-5.3f,-1.25f})box(body,BRASS,1.72f,.53f,z,.78f,.82f,.47f);
        root.addOrReplaceChild("housing",body,PartPose.ZERO);

        var nose=root.addOrReplaceChild("nozzle",CubeListBuilder.create(),
                PartPose.offsetAndRotation(0,.27f,-15.6f,(float)Math.PI/2,0,0));
        var barrel=CubeListBuilder.create();
        disk(barrel,GRAPHITE,.70f,.32f,1.32f);
        disk(barrel,EMBER,.68f,.10f,.52f);
        disk(barrel,GRAPHITE,1.32f,10.22f,1.05f);
        for(float y:new float[]{3.15f,4.75f,6.35f,7.95f})disk(barrel,IRON,y,.52f,1.67f);
        for(int i=0;i<4;i++) {
            float y=2.17f+i*1.63f;
            box(barrel,COPPER,0,y,1.18f,.57f,1.48f,.27f);
        }
        nose.addOrReplaceChild("core",barrel,PartPose.ZERO);
        facets(nose,"rim",1.54f,.25f,0,.54f,BRASS);
        facets(nose,"ceramic",1.43f,.31f,.54f,1.01f,IVORY);
        facets(nose,"band",1.61f,.32f,1.55f,.53f,COPPER);
        facets(nose,"mount",1.55f,.34f,9.05f,2.15f,TEAL);
    }

    private static void reservoir(PartDefinition tank) {
        var metal=CubeListBuilder.create();
        disk(metal,GRAPHITE,0,.46f,1.90f);
        disk(metal,COPPER,.43f,.43f,2.16f);
        disk(metal,IRON,.86f,.26f,2.12f);
        disk(metal,COPPER,6.17f,.46f,2.17f);
        disk(metal,IRON,6.62f,.32f,2.02f);
        disk(metal,TEAL,6.93f,.45f,1.72f);
        disk(metal,BRASS,7.38f,.35f,.94f);
        box(metal,RED,0,7.72f,0,2.13f,.35f,.54f);
        // Brass graduations on the dark rear edge leave the wide glass window unobstructed.
        for(int s:new int[]{-1,1}){
            box(metal,IRON,s*1.44f,.94f,1.51f,.30f,5.44f,.38f);
            box(metal,EDGE,s*1.44f,.94f,-1.50f,.28f,5.44f,.32f);
        }
        for(int i=0;i<5;i++)box(metal,IVORY,.97f,1.53f+i*.87f,1.84f,i%2==0?.70f:.42f,.12f,.13f);
        tank.addOrReplaceChild("cage",metal,PartPose.ZERO);
        var liquid=group(tank,"liquid",0,LIQUID_BOTTOM,0);
        for(int i=0;i<BUBBLES;i++){
            float size=i%3==0?.26f:.17f;
            liquid.addOrReplaceChild("bubble"+i,box(CubeListBuilder.create(),BUBBLE,0,0,0,size,size,size),PartPose.ZERO);
        }
    }

    @Override public void setupAnim(Frame f) {
        tank.visible=f.installed();
        if(glass || !tank.visible)return;
        liquid.visible=f.fill()>0;
        if(!liquid.visible)return;
        float height=LIQUID_HEIGHT*f.fill();
        for(int i=0;i<BUBBLES;i++){
            float rise=(f.time()*(.022f+i%3*.003f)+i*.381966f)%1f;
            var bubble=bubbles[i];
            bubble.visible=height>.55f && rise>.06f && rise<.91f;
            double angle=i*2.39996+Math.sin(rise*5+i)*.16;
            double x=Math.cos(angle),z=Math.sin(angle);
            // Bubbles skim the visible liquid boundary with a different phase on each flank.
            double extent=1.88/Math.max(Math.abs(x),Math.abs(z));
            extent=Math.min(extent,2.64/(Math.abs(x)+Math.abs(z)));
            bubble.x=(float)(x*extent);bubble.z=(float)(z*extent);
            bubble.y=rise*(height-.20f);
        }
    }
}
