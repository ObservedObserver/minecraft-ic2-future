package dev.firearms.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import dev.firearms.Firearms;
import dev.firearms.FuelCanister;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

/** The special item renderer also draws the held gun in the native two-arm grip. */
final class FlameItemRenderer implements SpecialModelRenderer<Integer> {
    private static final Identifier SHEET=Firearms.id("textures/item/flame_enamel.png");
    private final boolean tankOnly;
    private final FlameModel metal,glass;
    private static FlameItemRenderer held;

    private FlameItemRenderer(boolean tankOnly) {
        this.tankOnly=tankOnly;
        metal=new FlameModel(tankOnly,false);
        glass=new FlameModel(tankOnly,true);
    }

    record Unbaked(boolean tankOnly) implements SpecialModelRenderer.Unbaked<Integer> {
        static final MapCodec<Unbaked> CODEC=Codec.BOOL.optionalFieldOf("tank_only",false)
                .xmap(Unbaked::new,Unbaked::tankOnly);
        @Override public MapCodec<Unbaked> type(){return CODEC;}
        @Override public FlameItemRenderer bake(BakingContext context){return new FlameItemRenderer(tankOnly);}
    }

    @Override public Integer extractArgument(ItemStack stack) {
        ItemStack tank=tankOnly ? stack : FuelCanister.installed(stack);
        return tank.is(Firearms.FUEL_CANISTER.get()) ? FuelCanister.fuel(tank) : -1;
    }

    private static float time() {
        var mc=Minecraft.getInstance();
        if(mc.level==null)return 0;
        return mc.level.getGameTime()%24000 + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
    }

    @Override public void submit(@Nullable Integer fuel,PoseStack pose,SubmitNodeCollector collector,
                                 int light,int overlay,boolean foil,int outline) {
        pose.pushPose();
        // Special item bases, like vanilla baked items, use a [0,1] origin.
        pose.translate(.5f,.5f,.5f);
        draw(fuel,pose,collector,light,overlay,foil,outline);
        pose.popPose();
    }

    private void draw(Integer fuel,PoseStack pose,SubmitNodeCollector collector,int light,int overlay,boolean foil,int outline) {
        int ticks=fuel==null ? -1 : fuel;
        var frame=new FlameModel.Frame(ticks>=0,Math.clamp(ticks/(float)FuelCanister.CAPACITY,0,1),time());
        collector.submitModel(metal,frame,pose,SHEET,light,overlay,outline);
        if(foil)collector.submitModel(metal,frame,pose,RenderTypes.entitySolidGlint(SHEET),light,overlay,-1,null,outline);
        FlameLiquid.submit(pose,collector,SHEET,frame,tankOnly,light,overlay);
        if(frame.installed())collector.order(1).submitModel(glass,frame,pose,SHEET,light,overlay,outline);
    }

    @Override public void getExtents(Consumer<Vector3fc> output) {
        var pose=new PoseStack();
        pose.translate(.5f,.5f,.5f);
        metal.root().getExtentsForGui(pose,output);
    }

    private static void placeInHand(PoseStack pose,float side) {
        pose.translate(.485f*side,-.315f,-1.03f);
        pose.rotateDegrees(Axis.YP,27*side);
        pose.rotateDegrees(Axis.ZP,-3.5f*side);
        pose.scale(.79f*side,.79f,.79f);
    }

    static Vec3 visibleMuzzle(float side) {
        var mc=Minecraft.getInstance();
        var camera=mc.gameRenderer.mainCamera();
        var pose=new PoseStack();
        placeInHand(pose,side);
        var tip=pose.last().pose().transformPosition(0,.27f/16,-15.6f/16,new Vector3f());
        float handFov=mc.gameRenderer.gameRenderState().levelRenderState.cameraRenderState.hudFov;
        double ratio=handFov>0 ? Math.tan(Math.toRadians(camera.getFov())*.5)/Math.tan(Math.toRadians(handFov)*.5) : 1;
        return camera.position().add(new Vec3(camera.leftVector()).scale(-tip.x*ratio))
                .add(new Vec3(camera.upVector()).scale(tip.y*ratio))
                .add(new Vec3(camera.forwardVector()).scale(-tip.z));
    }

    static void firstPerson(RenderHandEvent event) {
        var player=Minecraft.getInstance().player;
        if(player==null || Minecraft.getInstance().getCameraEntity()!=player || player.getVehicle() instanceof dev.firearms.GunnerSeat
                || !player.getMainHandItem().is(Firearms.FLAMETHROWER.get()))return;
        if(event.getHand()!=InteractionHand.MAIN_HAND)return;
        event.setCanceled(true);
        if(held==null)held=new FlameItemRenderer(false);
        var stack=player.getMainHandItem();
        float side=player.getMainArm()==HumanoidArm.RIGHT ? 1 : -1;
        var pose=event.getPoseStack();
        pose.pushPose();
        placeInHand(pose,side);
        held.draw(held.extractArgument(stack),pose,event.getSubmitNodeCollector(),event.getPackedLight(),
                OverlayTexture.NO_OVERLAY,stack.hasFoil(),0);
        CarbineArms.renderFlame(event,side);
        pose.popPose();
    }
}
