package dev.firearms.client;

import dev.firearms.*;
import java.util.LinkedHashMap;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.math.Axis;
import net.minecraft.client.*;
import net.minecraft.client.resources.sounds.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.sounds.*;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.util.Mth;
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
    private static int reloadCapacity=30;
    private static int clock,nextShot,reloadRequestUntil,reloadStart=-1,reloadLength,hitUntil,hitKind,sequence,localRounds=-1,observedRounds=-1,slot=-1;
    private static boolean equipped,triggerArmed,wantsAim,poseAiming;
    private static int nextPose;
    private static float aim,recoil,camera,swayX,swayY,lookX,lookY,lastYaw,lastPitch;
    private static long lastFrame,shotTime;
    private static final LinkedHashMap<Integer,Integer> pending=new LinkedHashMap<>();
    private static CarbineModel model;
    private static RifleModel rifleModel;
    private static RedDotModel redDotModel;
    private static net.minecraft.world.item.Item heldType;
    private static MagazineLoadingModel loadingModel;
    // First-person eye relief. Pull the receiver toward the eye for shouldered ADS;
    // the buttstock then lies below/behind the view instead of filling its centre.
    // A taller reflex sight needs less pullback than the low iron sight line.
    private static final float HIP_DEPTH=-.77f, IRON_AIM_DEPTH=-.27f, REFLEX_AIM_DEPTH=-.32f;
    private static final CarbineMotion motion=new CarbineMotion();
    private static final ScopeMotion scopeMotion=new ScopeMotion();
    private static float movement,walkPhase;
    public CarbineClient(IEventBus bus) {
        CarbineThirdPerson.install(bus);
        ShoulderCamera.install();
        MountedGunClient.install(bus);
        FlameClient.install(bus);
        ShotEffects.install(bus);
        bus.addListener((net.neoforged.neoforge.client.event.RegisterMenuScreensEvent e)->e.register(Firearms.WORKSHOP_MENU.get(),WorkshopScreen::new));
        bus.addListener((net.neoforged.neoforge.client.event.RegisterMenuScreensEvent e)->{
            e.register(Firearms.AMMO_BOX_MENU.get(), net.minecraft.client.gui.screens.inventory.ContainerScreen::new);
            e.register(Firearms.LARGE_AMMO_BOX_MENU.get(), net.minecraft.client.gui.screens.inventory.ContainerScreen::new);
        });
        bus.addListener((RegisterKeyMappingsEvent e)->e.register(RELOAD));
        bus.addListener((RegisterGuiLayersEvent e)->e.registerBelowAll(Firearms.id("scope_view"),(g,dt)->{
            var mc=Minecraft.getInstance();
            if(mc.player!=null&&mc.gui.screen()==null&&mc.options.getCameraType().isFirstPerson()
                    &&Attachments.magnified(mc.player.getMainHandItem()))ScopeOverlay.render(g,aim);
        }));
        bus.addListener((RegisterGuiLayersEvent e)->e.registerAboveAll(Firearms.id("carbine_hud"),(g,dt)-> {
            var mc=Minecraft.getInstance();if(mc.player==null||mc.gui.screen()!=null||mc.gui.hud.isHidden())return;
            if(mc.player.getVehicle() instanceof GunnerSeat)return;
            var stack=mc.player.getMainHandItem();boolean gun=GunDefinitions.isGun(stack);
            if(!gun&&Ammunition.magazine(stack)==null)return;
            int x=g.guiWidth()/2,y=g.guiHeight()/2;
            if(gun&&reloadStart<0) {
                boolean blocked=ShoulderCamera.blocked();
                if(Attachments.redDot(stack)&&mc.options.getCameraType().isFirstPerson())ReflexSight.reticle(g,aim,blocked);
                else {g.fill(x-2,y-2,x+2,y+2,blocked?0xffed8d72:0x88303030);g.fill(x-1,y-1,x+1,y+1,0xffeeeeee);}
                if(blocked)g.text(mc.font,"射线受阻",x-mc.font.width("射线受阻")/2,y+13,0xffed8d72);
            }
            int count=gun&&localRounds>=0?localRounds:Firearms.rounds(stack);
            String text=gun?String.format("%02d / %d   [R] 补弹",count,Firearms.capacity(stack)):"弹匣  "+count+" / "+Ammunition.magazineCapacity(stack)+"   按住右键装填";
            g.text(mc.font,text,g.guiWidth()-mc.font.width(text)-18,g.guiHeight()-48,0xffded6c6);
            if(gun&&reloadStart<0)g.text(mc.font,CarbineItem.worn(stack)?"需要维修":"耐久 "+(CarbineItem.LIFE-CarbineItem.wear(stack))+" / "+CarbineItem.LIFE,g.guiWidth()-160,g.guiHeight()-61,CarbineItem.worn(stack)?0xffed8d72:0xffb9c4bb);
            else if(!gun)g.text(mc.font,"按住右键逐发装弹 · 0.6秒 / 发",g.guiWidth()-190,g.guiHeight()-61,0xffb9c4bb);
            if(gun&&reloadStart>=0) {
                float t=clock-reloadStart;
                int left=x-35;g.fill(left,g.guiHeight()-61,left+70,g.guiHeight()-59,0x66343434);
                g.fill(left,g.guiHeight()-61,left+(int)(70*Math.clamp(t/reloadLength,0,1)),g.guiHeight()-59,0xffc6bc9d);
            }
            if(gun&&hitUntil>clock) {
                int c=hitKind==2?0xffffc75c:hitKind==7?0xffff7669:0xffeeeeee;
                for(int i=4;i<8;i++){g.fill(x+i,y+i,x+i+1,y+i+1,c);g.fill(x-i,y+i,x-i+1,y+i+1,c);g.fill(x+i,y-i,x+i+1,y-i+1,c);g.fill(x-i,y-i,x-i+1,y-i+1,c);}
            }
        }));
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.ItemTooltipEvent e)->{
            var stack=e.getItemStack();
            var caliber=Ammunition.caliber(stack);
            if(caliber!=null)e.getToolTip().add(net.minecraft.network.chat.Component.translatable("tooltip.firearms.caliber",net.minecraft.network.chat.Component.translatable("caliber."+caliber.getNamespace()+"."+caliber.getPath())));
            if(stack.is(Firearms.HEAVY_GUN_ITEM.get()) || stack.is(Firearms.VULCAN_GUN_ITEM.get()))
                e.getToolTip().add(net.minecraft.network.chat.Component.translatable("tooltip.firearms.heavy_machine_gun"));
            if(stack.is(Firearms.POWDER.get()))e.getToolTip().add(net.minecraft.network.chat.Component.translatable("tooltip.firearms.powder_portion"));
            if(GunDefinitions.isGun(stack))e.getToolTip().add(net.minecraft.network.chat.Component.literal("耐久 "+(CarbineItem.LIFE-CarbineItem.wear(stack))+" / "+CarbineItem.LIFE+(CarbineItem.worn(stack)?" · 需要维修":"")));
            if(GunDefinitions.isRifle(stack))e.getToolTip().add(net.minecraft.network.chat.Component.literal("5 发内置弹仓 · R 逐发补弹 · 单击开火"));
            var optic=Attachments.optic(stack);
            if(optic!=null)e.getToolTip().add(net.minecraft.network.chat.Component.translatable("tooltip.firearms.optic_installed",new net.minecraft.world.item.ItemStack(Attachments.item(optic)).getHoverName()));
            if(stack.is(Firearms.RED_DOT.get()))e.getToolTip().add(net.minecraft.network.chat.Component.translatable("tooltip.firearms.red_dot"));
            if(Ammunition.magazine(stack)!=null)e.getToolTip().add(net.minecraft.network.chat.Component.literal("预装弹药 "+Firearms.rounds(stack)+" / "+Ammunition.magazineCapacity(stack)+" · 主手按住右键逐发补弹"));
            if(stack.is(Firearms.REPAIR_KIT.get()))e.getToolTip().add(net.minecraft.network.chat.Component.literal("在枪械工作台恢复 500 耐久，保留枪内弹药"));
        });
        NeoForge.EVENT_BUS.addListener((InputEvent.InteractionKeyMappingTriggered e)-> {
            var p=Minecraft.getInstance().player;
            if(p!=null && ((GunDefinitions.isGun(p.getMainHandItem()) && (e.isAttack()||e.isUseItem()))
                    || (p.getMainHandItem().is(Firearms.FLAMETHROWER.get()) && e.isAttack()))) {e.setCanceled(true);e.setSwingHand(false);}
        });
        NeoForge.EVENT_BUS.addListener((RenderGuiLayerEvent.Pre e)-> {
            var p=Minecraft.getInstance().player;
            if(p!=null&&!(p.getVehicle() instanceof GunnerSeat)&&GunDefinitions.isGun(p.getMainHandItem())&&e.getName().equals(net.neoforged.neoforge.client.gui.VanillaGuiLayers.CROSSHAIR))e.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((ComputeFovModifierEvent e)->{if(equipped)e.setNewFovModifier(e.getNewFovModifier()*(1-(Attachments.magnified(e.getPlayer().getMainHandItem())&&Minecraft.getInstance().options.getCameraType().isFirstPerson()?1-1/ScopeZoom.magnification():.20f)*aim));});
        NeoForge.EVENT_BUS.addListener((ViewportEvent.ComputeCameraAngles e)-> {
            if(!equipped||Minecraft.getInstance().options.getCameraType().isFirstPerson())return;animate();
            float pitch=e.getPitch()-camera;
            e.setPitch(ShoulderCamera.active()?Math.clamp(pitch,-90,90):pitch);
            e.setYaw(e.getYaw()+motion.lateral.value*.12f);
        });
        NeoForge.EVENT_BUS.addListener(ScopeZoom::scroll);
        NeoForge.EVENT_BUS.addListener(CarbineClient::render);
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Pre e)->tick());
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e)->reset());
        GunFeedback.receiver=CarbineClient::feedback;
    }
    private static void sound(SoundEvent sound,float volume,float pitch) {
        Minecraft.getInstance().getSoundManager().play(new SimpleSoundInstance(sound.location(),SoundSource.PLAYERS,volume,pitch,SoundInstance.createUnseededRandom(),false,0,SoundInstance.Attenuation.NONE,0,0,0,true));
    }
    private static void reset(){equipped=false;triggerArmed=false;wantsAim=poseAiming=false;nextPose=0;aim=recoil=camera=swayX=swayY=lookX=lookY=movement=walkPhase=0;motion.clear();scopeMotion.clear();ScopeZoom.clear();RifleActions.cancelLocal();reloadStart=-1;localRounds=observedRounds=-1;slot=-1;hitUntil=nextShot=reloadRequestUntil=0;lastFrame=shotTime=0;pending.clear();}
    static boolean isReloading(){return reloadStart>=0;}
    public static float aimBlend(){return equipped?aim:0;}
    public static boolean isAiming(){return equipped&&wantsAim&&reloadStart<0;}
    private static void pose(boolean aiming) {
        if(aiming!=poseAiming||aiming&&clock>=nextPose) {
            ClientPacketDistributor.sendToServer(new GunInput(3,aiming));
            poseAiming=aiming;nextPose=clock+5;
        }
    }
    /** Exact critically damped spring steps, independent of frame rate. */
    private static void animate() {
        long now=System.nanoTime();float dt=lastFrame==0?0:Math.min(.25f,(now-lastFrame)/1e9f);lastFrame=now;
        var mc=Minecraft.getInstance();if(mc.isPaused())return;
        if(mc.player!=null&&GunDefinitions.isRifle(mc.player.getMainHandItem())) {
            scopeMotion.step(dt,wantsAim&&reloadStart<0&&!RifleCycle.lowersSight(RifleActions.localAge(0)));
            aim=scopeMotion.value;
        } else aim+=((wantsAim&&reloadStart<0?1:0)-aim)*(1-(float)Math.exp(-dt*18));
        ScopeZoom.step(dt);motion.step(dt);recoil=motion.gun.value;camera=motion.camera.value;
        float speed=mc.player==null?0:(float)Math.min(1,mc.player.getDeltaMovement().horizontalDistance()*5);
        movement+=(speed-movement)*(1-(float)Math.exp(-dt*10));
        walkPhase+=dt*13.6f*movement;
        swayX+=(lookX-swayX)*(1-(float)Math.exp(-dt*12));swayY+=(lookY-swayY)*(1-(float)Math.exp(-dt*12));
    }
    private static void render(RenderHandEvent e) {
        var mc=Minecraft.getInstance();var p=mc.player;
        if(p!=null&&p.getVehicle() instanceof GunnerSeat){e.setCanceled(true);return;}
        if(p!=null&&p.getMainHandItem().is(Firearms.AMMO_BELT.get()))return;
        if(p!=null&&Ammunition.magazine(p.getMainHandItem())!=null) {renderMagazine(e);return;}
        if(p==null||!GunDefinitions.isGun(p.getMainHandItem()))return;
        e.setCanceled(true);if(e.getHand()==InteractionHand.OFF_HAND)return;
        animate();if(GunDefinitions.isRifle(p.getMainHandItem())){renderRifle(e);return;}if(model==null)model=new CarbineModel();
        float side=p.getMainArm()==net.minecraft.world.entity.HumanoidArm.RIGHT?1:-1;
        float time=clock+e.getPartialTick(),r=reloadStart<0?-1:Math.min(reloadLength,time-reloadStart);
        float animation=ReloadTimeline.animation(r,reloadLength==0?44:reloadLength);
        float raise=CarbineReloadPose.raise(animation,ReloadTimeline.empty(reloadLength)?56:44),seat=CarbineReloadPose.seat(animation);
        float breath=(float)Math.sin(time*.075)*.0012f*(1-aim);
        float walk=(float)Math.sin(walkPhase)*movement*.007f*(1-.98f*aim);
        float swayScale=1-.98f*aim;
        boolean redDot=Attachments.redDot(p.getMainHandItem());
        var pose=e.getPoseStack();pose.pushPose();
        pose.translate((.3f*(1-aim)+swayX*swayScale-.085f*raise)*side,-.25f+(.1625f-(redDot?ReflexSight.AIM_DROP:0))*aim+breath+walk+.085f*raise+swayY*swayScale+.004f*seat,HIP_DEPTH+((redDot?REFLEX_AIM_DEPTH:IRON_AIM_DEPTH)-HIP_DEPTH)*aim+.046f*motion.back.value+.025f*raise);
        pose.rotateDegrees(Axis.YP,(10*(1-aim)+swayX*25*swayScale+motion.lateral.value*.65f*(1-aim))*side);
        pose.rotateDegrees(Axis.XP,2.1f*recoil*(1-.85f*aim)-5*raise-.65f*seat);
        pose.rotateDegrees(Axis.ZP,(-18*raise+swayX*35*swayScale+motion.lateral.value*.8f*(1-aim)+walk*20)*side);
        // Mirror geometry for the vanilla left-hand preference, keeping the sight centered.
        pose.scale(.85f*side,.85f,.85f);
        var frame=new CarbineModel.Frame(animation,ReloadTimeline.empty(reloadLength)?56:44,recoil,p.getMainHandItem().getOrDefault(Firearms.INSERTED.get(),false),false,redDot,animation>=22&&reloadStart>=0?reloadCapacity:Firearms.magazineType(p.getMainHandItem()));
        e.getSubmitNodeCollector().submitModel(model,frame,pose,Firearms.id("textures/item/carbine.png"),e.getPackedLight(),OverlayTexture.NO_OVERLAY,0);
        if(redDot){
            if(redDotModel==null)redDotModel=new RedDotModel();
            e.getSubmitNodeCollector().submitModel(redDotModel,Boolean.TRUE,pose,Firearms.id("textures/item/red_dot_sight.png"),e.getPackedLight(),OverlayTexture.NO_OVERLAY,0);
        }
        if(System.nanoTime()-shotTime<42_000_000L&&reloadStart<0) {
            e.getSubmitNodeCollector().submitModel(model,new CarbineModel.Frame(animation,ReloadTimeline.empty(reloadLength)?56:44,recoil,true,true,redDot,Firearms.magazineType(p.getMainHandItem())),pose,Firearms.id("textures/item/carbine.png"),15728880,OverlayTexture.NO_OVERLAY,0);
        }
        if(redDot&&aim>.8f&&reloadStart<0)ReflexSight.render(e,aim);
        CarbineArms.render(e,frame,side);
        pose.popPose();
    }
    private static void renderRifle(RenderHandEvent e) {
        var p=Minecraft.getInstance().player;if(rifleModel==null)rifleModel=new RifleModel();
        float side=p.getMainArm()==net.minecraft.world.entity.HumanoidArm.RIGHT?1:-1;
        float r=reloadStart<0?-1:clock+e.getPartialTick()-reloadStart;
        boolean scoped=Attachments.optic(p.getMainHandItem())!=null;
        var action=r>=0?new RifleCycle.Pose(1,1,1,1):RifleCycle.pose(RifleActions.localAge(e.getPartialTick()));
        var pose=e.getPoseStack();pose.pushPose();
        pose.translate((.28f*(1-aim)+swayX*.2f-.035f*action.lower())*side,-.27f+.17f*aim-.055f*action.lower()-(scoped?.42f*RifleCycle.smooth(.65f,.94f,aim):0),-.82f+.055f*motion.back.value);
        pose.rotateDegrees(Axis.YP,8*(1-aim)*side);pose.rotateDegrees(Axis.ZP,-9*action.lower()*side);pose.rotateDegrees(Axis.XP,3*recoil-(r>=0?8:0));pose.scale(.85f*side,.85f,.85f);
        if(scoped&&aim>.96f){pose.popPose();return;}
        e.getSubmitNodeCollector().submitModel(rifleModel,new RifleModel.Frame(action,r,scoped,false),pose,Firearms.id("textures/item/kar98k.png"),e.getPackedLight(),OverlayTexture.NO_OVERLAY,0);
        if(System.nanoTime()-shotTime<60_000_000L)e.getSubmitNodeCollector().submitModel(rifleModel,new RifleModel.Frame(action,r,scoped,true),pose,Firearms.id("textures/item/kar98k.png"),15728880,OverlayTexture.NO_OVERLAY,0);
        CarbineArms.renderRifle(e,side,action,r);pose.popPose();
    }
    private static void renderMagazine(RenderHandEvent e) {
        e.setCanceled(true);if(e.getHand()==InteractionHand.OFF_HAND)return;
        var p=Minecraft.getInstance().player;
        boolean loading=p.isUsingItem()&&p.getUsedItemHand()==InteractionHand.MAIN_HAND;
        float phase=loading?(p.getTicksUsingItem()+e.getPartialTick())%MagazineItem.LOAD_TICKS:0;
        float side=p.getMainArm()==net.minecraft.world.entity.HumanoidArm.RIGHT?1:-1;
        if(loadingModel==null)loadingModel=new MagazineLoadingModel();
        var pose=e.getPoseStack();pose.pushPose();pose.translate(.12f*side,-.19f,-.62f);pose.rotateDegrees(Axis.YP,-30*side);pose.scale(.75f*side,.75f,.75f);
        e.getSubmitNodeCollector().submitModel(loadingModel,new MagazineLoadingModel.Frame(phase,loading,Ammunition.magazineCapacity(p.getMainHandItem())),pose,Firearms.id("textures/item/magazine_loading.png"),e.getPackedLight(),OverlayTexture.NO_OVERLAY,0);
        CarbineArms.renderLoading(e,phase,loading,side);pose.popPose();
    }
    public static void tick() {
        clock++;var mc=Minecraft.getInstance();var p=mc.player;
        FlameClient.tick(mc);
        boolean valid=p!=null&&mc.level!=null&&p.isAlive()&&!p.isSpectator()&&!p.isPassenger()&&mc.gui.screen()==null&&mc.isWindowActive()&&GunDefinitions.isGun(p.getMainHandItem());
        if(!valid){if(p!=null)AimMovement.apply(p,false);if(equipped&&p!=null){pose(false);ClientPacketDistributor.sendToServer(new GunInput(2,false));}reset();
            boolean mounted = p != null && p.isAlive() && !p.isSpectator() && mc.gui.screen()==null && mc.isWindowActive()
                    && p.getVehicle() instanceof GunnerSeat;
            while (RELOAD.consumeClick()) {
                if (mounted) ClientPacketDistributor.sendToServer(new GunInput(GunInput.SWAP_BELT, false, p.getVehicle().getId()));
            }
            return;}
        if(!equipped||slot!=p.getInventory().getSelectedSlot()||heldType!=p.getMainHandItem().getItem()) {
            if(equipped){pose(false);ClientPacketDistributor.sendToServer(new GunInput(2,false));}
            reset();heldType=p.getMainHandItem().getItem();slot=p.getInventory().getSelectedSlot();lastYaw=p.getYRot();lastPitch=p.getXRot();localRounds=observedRounds=Firearms.rounds(p.getMainHandItem());
        }
        int synced=Firearms.rounds(p.getMainHandItem());
        if(synced!=observedRounds){if(pending.isEmpty()&&reloadStart<0)localRounds=synced;observedRounds=synced;}
        equipped=true;
        lookX=Math.clamp(-Mth.wrapDegrees(p.getYRot()-lastYaw)*.002f,-.035f,.035f);
        lookY=Math.clamp((p.getXRot()-lastPitch)*.002f,-.025f,.025f);lastYaw=p.getYRot();lastPitch=p.getXRot();
        if(!mc.options.keyAttack.isDown())triggerArmed=true;
        wantsAim=mc.options.keyUse.isDown();
        AimMovement.apply(p,isAiming());
        pose(isAiming());
        if(!pending.isEmpty()&&clock-pending.values().iterator().next()>40){pending.clear();localRounds=Firearms.rounds(p.getMainHandItem());}
        if(reloadStart>=0) {
            var cue=GunDefinitions.isRifle(p.getMainHandItem())?null:ReloadTimeline.cue(clock-reloadStart,reloadLength);
            if(cue!=null)sound(cue,.65f,1);
        }
        if(RELOAD.consumeClick()&&reloadStart<0){pose(false);reloadRequestUntil=clock+60;ClientPacketDistributor.sendToServer(new GunInput(1,wantsAim));return;}
        if(triggerArmed&&mc.options.keyAttack.isDown()&&clock>=nextShot&&reloadStart<0&&clock>=reloadRequestUntil) {
            if(CarbineItem.worn(p.getMainHandItem())){triggerArmed=false;mc.gui.hud.setOverlayMessage(net.minecraft.network.chat.Component.literal("枪械需要维修"),true);return;}
            nextShot=clock+GunDefinitions.of(p.getMainHandItem()).interval();
            if(localRounds==0){sound(Firearms.EMPTY.get(),.5f,1);triggerArmed=false;return;}
            int id=++sequence;pending.put(id,clock);localRounds=Math.max(0,localRounds-1);
            boolean shoulder=ShoulderCamera.active();
            if(shoulder) {
                // Publish this input rotation before the shot; the normal movement packet
                // follows later in the tick, after persistent recoil has raised the view.
                var shot=ShoulderCamera.shot(id,wantsAim);
                mc.getConnection().send(new ServerboundMovePlayerPacket.Rot(p.getYRot(),p.getXRot(),p.onGround(),p.horizontalCollision));
                ClientPacketDistributor.sendToServer(shot);
            }
            if(!shoulder){
                mc.getConnection().send(new ServerboundMovePlayerPacket.Rot(p.getYRot(),p.getXRot(),p.onGround(),p.horizontalCollision));
                ClientPacketDistributor.sendToServer(new GunInput(0,wantsAim,id));
            }
            // Presentation starts with input; only the server can spend ammo or confirm a hit.
            sound(GunDefinitions.shot(p.getMainHandItem()),.85f,.985f+p.getRandom().nextFloat()*.03f);
            if(GunDefinitions.isRifle(p.getMainHandItem())){triggerArmed=false;RifleActions.predict(id);}
            animate();motion.fire(aim);if(GunDefinitions.isRifle(p.getMainHandItem()))motion.fire(aim);recoil=motion.gun.value;camera=motion.camera.value;shotTime=System.nanoTime();
            p.setXRot(Math.max(-90,p.getXRot()-CarbineMotion.aimKick(wantsAim)*(GunDefinitions.isRifle(p.getMainHandItem())?2.5f:1)));
            lastPitch=p.getXRot(); // Do not feed our own recoil back into mouse sway.

        }
    }
    public static void feedback(GunFeedback packet) {
        var mc=Minecraft.getInstance();if(mc.player==null||!equipped)return;
        if(packet.sequence()>=0) {
            if(!pending.containsKey(packet.sequence()))return;
            pending.keySet().removeIf(id->id<=packet.sequence());
            localRounds=Math.max(0,packet.rounds()-pending.size());
        }
        if(packet.kind()>=4&&packet.kind()<=6||packet.kind()==9)reloadRequestUntil=0;
        if(packet.kind()==9)return;
        if(packet.kind()==4){reloadCapacity=packet.magazineCapacity()>0?packet.magazineCapacity():30;reloadLength=packet.ticks();reloadStart=clock;wantsAim=false;return;}
        if(packet.kind()==5){reloadStart=-1;localRounds=packet.ticks();pending.clear();return;}
        if(packet.kind()==6){mc.gui.hud.setOverlayMessage(net.minecraft.network.chat.Component.literal(GunDefinitions.isRifle(mc.player.getMainHandItem())?"需要 7.92×57 mm 子弹":"需要预装好的备用弹匣"),true);return;}
        if(packet.kind()==3||packet.kind()==8){RifleActions.reject(packet.sequence());return;}
        if(packet.kind()==1||packet.kind()==2||packet.kind()==7){hitKind=packet.kind();hitUntil=clock+4;sound((packet.kind()==2||packet.kind()==7?Firearms.HEAD:Firearms.HIT).get(),.24f,1);}
    }
}
