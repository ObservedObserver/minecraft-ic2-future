package dev.firearms.client;

import dev.firearms.*;
import net.minecraft.client.CameraType;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.neoforged.neoforge.client.renderstate.AvatarRenderStateModifier;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.NeoForge;

final class MountedGunClient {
    private static GunnerSeat active;
    private static CameraType previousView;
    private static boolean armed;
    private static int nextShot;

    static void install(IEventBus bus) {
        bus.addListener((RegisterRenderStateModifiersEvent e)->e.registerAvatarEntityModifier(new AvatarRenderStateModifier() {
            @Override public <T extends Avatar & ClientAvatarEntity> void accept(T rider, AvatarRenderState state) {
                poseOperator(rider,state);
            }
        }));
        bus.addListener((EntityRenderersEvent.RegisterRenderers e)->{
            e.registerEntityRenderer(Firearms.GUNNER_SEAT.get(),NoopRenderer::new);
            e.registerBlockEntityRenderer(Firearms.HEAVY_STATION.get(),HeavyMachineGunRenderer::new);
        });
        bus.addListener((RegisterGuiLayersEvent e)->e.registerAboveAll(Firearms.id("mounted_gun"),(g,dt)->{
            var mc=Minecraft.getInstance();
            if (mc.player==null || !(mc.player.getVehicle() instanceof GunnerSeat seat)
                    || mc.gui.screen()!=null || mc.gui.hud.isHidden()) return;
            long ticksLeft = Math.max(0, seat.reloadEnd() - mc.level.getGameTime());
            Component hint;
            if (ticksLeft > 0) {
                hint = Component.translatable("hud.firearms.belt_reload", (ticksLeft + 19) / 20);
            } else if (seat.boxRounds() == 0 && seat.rounds() == 0) {
                hint = Component.translatable("hud.firearms.linked_empty", CarbineClient.RELOAD.getTranslatedKeyMessage(),
                        mc.options.keyShift.getTranslatedKeyMessage());
            } else if (seat.boxRounds() >= 0) {
                hint = Component.translatable("hud.firearms.linked", seat.availableRounds(), seat.rounds(),
                        seat.boxRounds(), mc.options.keyShift.getTranslatedKeyMessage());
            } else {
                int spares = 0;
                for (int slot = 0; slot < net.minecraft.world.entity.player.Inventory.INVENTORY_SIZE; slot++) {
                    var stack = mc.player.getInventory().getItem(slot);
                    if (stack.is(Firearms.AMMO_BELT.get()) && Firearms.rounds(stack) > 0) spares++;
                }
                hint = Component.translatable("hud.firearms.mounted", seat.rounds(), Ammunition.BELT_CAPACITY,
                        spares, CarbineClient.RELOAD.getTranslatedKeyMessage(), mc.options.keyShift.getTranslatedKeyMessage());
            }
            g.text(mc.font,hint,(g.guiWidth()-mc.font.width(hint))/2,g.guiHeight()-64,0xffe9dbba);
        }));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Pre e)->tick());
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e)->leave());
        NeoForge.EVENT_BUS.addListener((InputEvent.InteractionKeyMappingTriggered e)->{
            var mc = Minecraft.getInstance();
            var p = mc.player;
            if (p!=null && p.getVehicle() instanceof GunnerSeat && (e.isAttack()||e.isUseItem())) {
                e.setSwingHand(false);
                e.setCanceled(true);
            } else if (p != null && e.isUseItem() && e.getHand() == net.minecraft.world.InteractionHand.MAIN_HAND
                    && mc.getCameraEntity() == p && !p.isSpectator() && !p.isPassenger()) {
                var hit = MountedGunTarget.pick(p, 1);
                if (hit != null) {
                    p.connection.send(new ServerboundMovePlayerPacket.Rot(p.getYRot(), p.getXRot(), p.onGround(), p.horizontalCollision));
                    ClientPacketDistributor.sendToServer(new UseMountedGun(hit.getBlockPos()));
                    e.setCanceled(true);
                }
            }
        });
    }

    private static void poseOperator(Avatar rider, AvatarRenderState state) {
        if (!(rider.getVehicle() instanceof GunnerSeat)) return;
        state.bodyRot=rider.getViewYRot(state.partialTick);
        state.yRot=0;
        state.isPassenger=false;
        state.rightArmPose=HumanoidModel.ArmPose.BLOCK;
        state.leftArmPose=HumanoidModel.ArmPose.BLOCK;
    }

    private static void leave() {
        if (previousView!=null) Minecraft.getInstance().options.setCameraType(previousView);
        previousView=null;
        active=null;
        armed=false;
    }

    private static void tick() {
        var mc=Minecraft.getInstance();
        var p=mc.player;
        if (p==null || !(p.getVehicle() instanceof GunnerSeat seat) || !p.isAlive()) { leave(); return; }
        if (seat!=active) {
            leave();
            previousView=mc.options.getCameraType();
            active=seat;
            nextShot=p.tickCount;
            mc.options.setCameraType(CameraType.FIRST_PERSON);
        }
        boolean vulcan=seat.isVulcan();
        if (mc.gui.screen()!=null || !mc.isWindowActive()) { armed=false; return; }
        if (!mc.options.keyAttack.isDown()) { armed=true; return; }
        if (!armed || p.tickCount<nextShot || seat.availableRounds()==0 || seat.reloadEnd()!=0) return;
        nextShot=p.tickCount+(vulcan?GunDefinitions.VULCAN:GunDefinitions.HEAVY_MACHINE_GUN).interval();
        mc.getConnection().send(new ServerboundMovePlayerPacket.Rot(p.getYRot(),p.getXRot(),p.onGround(),p.horizontalCollision));
        ClientPacketDistributor.sendToServer(new MountedShot(seat.getId()));
    }
}
