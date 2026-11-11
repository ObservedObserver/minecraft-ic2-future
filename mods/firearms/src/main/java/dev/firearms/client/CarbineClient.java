package dev.firearms.client;

import dev.firearms.*;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.math.Axis;
import net.minecraft.client.*;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.world.InteractionHand;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

@Mod(value=Firearms.ID,dist=Dist.CLIENT)
public final class CarbineClient {
    public static final KeyMapping RELOAD=new KeyMapping("key.firearms.reload",InputConstants.KEY_R,KeyMapping.Category.MISC);
    private static int nextShot,clock,reloadUntil,reloadLength,hitUntil,hitKind,flashUntil;
    private static float aim,kick,oldAim,oldKick;
    private static boolean equipped,triggerArmed;
    public CarbineClient(IEventBus bus) {
        bus.addListener((RegisterKeyMappingsEvent e)->e.register(RELOAD));
        bus.addListener((RegisterGuiLayersEvent e)->e.registerAboveAll(Firearms.id("carbine_hud"),(g,dt)-> {
            var mc=Minecraft.getInstance();if(mc.player==null||mc.gui.screen()!=null||mc.gui.hud.isHidden())return;
            var stack=mc.player.getMainHandItem();boolean gun=stack.is(Firearms.CARBINE.get());
            if(!gun&&!stack.is(Firearms.MAGAZINE.get()))return;
            int x=g.guiWidth()/2,y=g.guiHeight()/2;
            String text=gun?"制式卡宾  "+Firearms.rounds(stack)+" / 30   [R] 换弹":"弹匣  "+Firearms.rounds(stack)+" / 30   按住右键装填";
            g.text(mc.font,text,g.guiWidth()-mc.font.width(text)-14,g.guiHeight()-48,0xffded6c6);
            if(gun&&reloadUntil>clock) {
                int left=g.guiWidth()/2-45;g.fill(left,g.guiHeight()-62,left+90,g.guiHeight()-59,0x88454545);
                g.fill(left,g.guiHeight()-62,left+(int)(90f*(1-(reloadUntil-clock)/(float)reloadLength)),g.guiHeight()-59,0xffd8bc83);
                g.centeredText(mc.font,"装填中",x,g.guiHeight()-76,0xffded6c6);
            }
            if(gun&&hitUntil>clock) {
                int c=hitKind==2?0xffffc75c:hitKind==7?0xffff7669:0xffeeeeee;
                for(int i=4;i<8;i++){g.fill(x+i,y+i,x+i+1,y+i+1,c);g.fill(x-i,y+i,x-i+1,y+i+1,c);g.fill(x+i,y-i,x+i+1,y-i+1,c);g.fill(x-i,y-i,x-i+1,y-i+1,c);}
            }
            if(gun&&clock<flashUntil) g.fill(x-1,y-1,x+2,y+2,0xffffd395);
        }));
        NeoForge.EVENT_BUS.addListener((InputEvent.InteractionKeyMappingTriggered e)-> {
            var p=Minecraft.getInstance().player;
            if(p!=null&&p.getMainHandItem().is(Firearms.CARBINE.get())&&(e.isAttack()||e.isUseItem())) {e.setCanceled(true);e.setSwingHand(false);}
        });
        NeoForge.EVENT_BUS.addListener((ComputeFovModifierEvent e)->{if(equipped)e.setNewFovModifier(e.getNewFovModifier()*(1-.22f*aim));});
        NeoForge.EVENT_BUS.addListener((RenderHandEvent e)-> {
            var mc=Minecraft.getInstance();if(mc.player==null||!mc.player.getMainHandItem().is(Firearms.CARBINE.get()))return;
            if(e.getHand()==InteractionHand.OFF_HAND){e.setCanceled(true);return;}
            float side=mc.player.getMainArm()==net.minecraft.world.entity.HumanoidArm.RIGHT?1:-1;
            float a=net.minecraft.util.Mth.lerp(e.getPartialTick(),oldAim,aim);
            float k=net.minecraft.util.Mth.lerp(e.getPartialTick(),oldKick,kick);
            e.getPoseStack().translate(-.56*a*side,.2575*a,.18*a+.06*k);
            e.getPoseStack().rotateDegrees(Axis.XP,-3*k);
            if(reloadUntil>clock) {
                float t=1-(reloadUntil-clock)/(float)reloadLength;
                float dip=(float)Math.sin(Math.PI*t);
                e.getPoseStack().translate(.05*dip*side,-.22*dip,.08*dip);
                e.getPoseStack().rotateDegrees(Axis.ZP,-24*dip*side);
            }
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Pre e)->tick());
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e)->reset());
        GunFeedback.receiver=CarbineClient::feedback;
    }
    private static void reset(){equipped=false;triggerArmed=false;aim=kick=0;reloadUntil=hitUntil=flashUntil=nextShot=clock=0;}
    public static void tick() {
        oldAim=aim;oldKick=kick;clock++;var mc=Minecraft.getInstance();var p=mc.player;
        boolean valid=p!=null&&mc.level!=null&&p.isAlive()&&!p.isSpectator()&&!p.isPassenger()&&mc.gui.screen()==null&&mc.isWindowActive()&&p.getMainHandItem().is(Firearms.CARBINE.get());
        if(!valid){if(equipped&&p!=null)ClientPacketDistributor.sendToServer(new GunInput(2,false));equipped=false;triggerArmed=false;aim=kick=0;reloadUntil=0;RELOAD.consumeClick();return;}
        equipped=true;if(!mc.options.keyAttack.isDown())triggerArmed=true;boolean ads=mc.options.keyUse.isDown();aim+=(ads?1-aim:-aim)*.35f;kick*=.55f;
        if(RELOAD.consumeClick()&&clock>=reloadUntil) ClientPacketDistributor.sendToServer(new GunInput(1,ads));
        if(triggerArmed&&mc.options.keyAttack.isDown()&&clock>=nextShot&&clock>=reloadUntil) {
            nextShot=clock+GunService.INTERVAL;ClientPacketDistributor.sendToServer(new GunInput(0,ads));
        }
    }
    public static void feedback(GunFeedback p) {
        var mc=Minecraft.getInstance();if(mc.player==null)return;
        if(p.kind()==4){reloadLength=p.ticks();reloadUntil=clock+p.ticks();return;}
        if(p.kind()==5){reloadUntil=0;return;}
        if(p.kind()==6){mc.gui.hud.setOverlayMessage(net.minecraft.network.chat.Component.literal("需要预装好的备用弹匣"),true);return;}
        if(p.kind()==3){mc.getSoundManager().play(SimpleSoundInstance.forUI(Firearms.EMPTY.get(),1,.45f));return;}
        if(!mc.player.getMainHandItem().is(Firearms.CARBINE.get()))return;
        kick=Math.min(2,kick+1);flashUntil=clock+1;
        mc.player.setXRot(Math.max(-90,mc.player.getXRot()-(aim>.5f?.38f:.7f)));
        if(p.kind()>0){hitKind=p.kind();hitUntil=clock+5;mc.getSoundManager().play(SimpleSoundInstance.forUI((p.kind()==2||p.kind()==7?Firearms.HEAD:Firearms.HIT).get(),1,.45f));}
    }
}
