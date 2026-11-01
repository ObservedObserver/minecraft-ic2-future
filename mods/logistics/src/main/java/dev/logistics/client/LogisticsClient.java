package dev.logistics.client;

import dev.logistics.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gizmos.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.phys.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

@Mod(value=Logistics.ID,dist=Dist.CLIENT)
public final class LogisticsClient {
    public LogisticsClient(IEventBus bus){
        bus.addListener((EntityRenderersEvent.RegisterRenderers e)->{e.registerBlockEntityRenderer(Logistics.BELT_ENTITY.get(),BeltRenderer::new);e.registerBlockEntityRenderer(Logistics.INSERTER_ENTITY.get(),InserterRenderer::new);});
        NeoForge.EVENT_BUS.addListener(LogisticsClient::scroll);
        NeoForge.EVENT_BUS.addListener(LogisticsClient::preview);
    }
    static void scroll(InputEvent.MouseScrollingEvent e){
        var mc=Minecraft.getInstance();
        // Key mappings update in the input callback; player input is sampled only once per tick.
        // Using the latter lets a quick Shift + wheel change the selected hotbar slot instead.
        int direction=Integer.signum(e.getAccumulatedScrollY()!=0?e.getAccumulatedScrollY():-e.getAccumulatedScrollX());
        if(mc.player!=null&&mc.gui.screen()==null&&mc.options.keyShift.isDown()&&mc.player.getMainHandItem().getItem() instanceof RouteItem&&direction!=0){
            ClientPacketDistributor.sendToServer(new RouteHeight(direction));e.setCanceled(true);
        }
    }
    static void preview(ExtractLevelRenderStateEvent e){
        var mc=Minecraft.getInstance();
        if(mc.player==null||mc.level==null||!(mc.player.getMainHandItem().getItem() instanceof RouteItem)||!(mc.hitResult instanceof BlockHitResult hit)||hit.getType()!=HitResult.Type.BLOCK)return;
        var data=mc.player.getMainHandItem().getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();
        if(data.contains("start")&&!data.getStringOr("dimension","").equals(mc.level.dimension().identifier().toString()))return;
        var end=RouteItem.endpoint(mc.level,hit.getBlockPos(),hit.getDirection(),Math.clamp(data.getIntOr("height",0),-16,16));
        var start=data.contains("start")?BlockPos.of(data.getLongOr("start",0)):end;
        var cells=RoutePlan.plan(start,end,mc.player.getDirection());
        boolean valid=!cells.isEmpty()&&cells.stream().allMatch(c->RoutePlan.clear(mc.level,c));
        int color=valid?0xff5deab5:0xffff645d;
        try(var ignored=e.getLevelExtractor().collectPerFrameMainThreadGizmos()){
            if(cells.isEmpty())Gizmos.cuboid(end,GizmoStyle.stroke(color));
            for(var c:cells){
                var p=c.pos();
                Gizmos.cuboid(new AABB(p.getX()+.04,p.getY()+.02,p.getZ()+.04,p.getX()+.96,p.getY()+.16,p.getZ()+.96),GizmoStyle.strokeAndFill(color,2,valid?0x235deab5:0x23ff645d));
                var d=c.facing();
                var a=Vec3.atCenterOf(p).add(-d.getStepX()*.35,c.shape().inputHeight()-.28,-d.getStepZ()*.35);
                var b=Vec3.atCenterOf(p).add(d.getStepX()*.35,c.shape().outputHeight()-.28,d.getStepZ()*.35);
                Gizmos.arrow(a,b,color,2);
            }
        }
    }
}
