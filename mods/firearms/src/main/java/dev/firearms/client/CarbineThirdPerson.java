package dev.firearms.client;

import dev.firearms.Firearms;
import dev.firearms.GunDefinitions;
import dev.firearms.AimPose;
import java.util.LinkedHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Vanilla two-handed skin/armor pose; shot timestamps are cosmetic client state only. */
public final class CarbineThirdPerson {
    private static final LinkedHashMap<Integer,Long> SHOTS = new LinkedHashMap<>();
    private static final LinkedHashMap<Integer,Long> AIMS = new LinkedHashMap<>();
    private static Object level;
    private CarbineThirdPerson() {}

    public static void install(IEventBus bus) {
        bus.addListener((RegisterClientExtensionsEvent event) -> event.registerItem(new IClientItemExtensions() {
            @Override public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
                return hand == InteractionHand.MAIN_HAND && (stack.is(Firearms.FLAMETHROWER.get()) || raised(entity))
                    ? HumanoidModel.ArmPose.valueOf("FIREARMS_CARBINE_AIM") : null;
            }
        }, Firearms.CARBINE.get(),Firearms.KAR98K.get(),Firearms.FLAMETHROWER.get()));
        RifleThirdPerson.install(bus);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> clear());
        AimPose.receiver=packet->{
            var mc=Minecraft.getInstance();if(mc.level==null)return;
            checkLevel(mc.level);
            long now=mc.level.getGameTime();
            AIMS.values().removeIf(until->until<now);
            if(packet.aiming())AIMS.put(packet.entityId(),now+15);else AIMS.remove(packet.entityId());
            while(AIMS.size()>128)AIMS.remove(AIMS.keySet().iterator().next());
        };
    }

    /** NeoForge's enum-extension parameters; evaluated only when the client arm-pose enum loads. */
    public static Object armPoseParameter(int index, Class<?> type) {
        return switch (index) {
            case 0, 1 -> true;
            case 2 -> (net.neoforged.neoforge.client.IArmPoseTransformer) CarbineThirdPerson::pose;
            default -> throw new IllegalArgumentException("Unexpected carbine arm-pose parameter " + index);
        };
    }

    private static void pose(HumanoidModel<?> model, net.minecraft.client.renderer.entity.state.HumanoidRenderState state,
                             net.minecraft.world.entity.HumanoidArm arm) {
        boolean right = arm == net.minecraft.world.entity.HumanoidArm.RIGHT;
        var trigger = right ? model.rightArm : model.leftArm;
        var support = right ? model.leftArm : model.rightArm;
        // The vanilla crossbow's inward yaw and upward pitch turn a long rifle off target.
        trigger.yRot = model.head.yRot;
        trigger.xRot = -(float)Math.PI / 2 + model.head.xRot;
        trigger.zRot = 0;
        support.yRot = model.head.yRot + (right ? 1.0f : -1.0f);
        support.xRot = -1.5f + model.head.xRot;
        support.zRot = 0;
        // Move the supporting elbow forward so its unscaled native hand meets the fore-end.
        // AvatarRenderer.renderHand resets ModelPart pose before first-person submission.
        support.z = -5;
        if(state.getMainHandItemStack().is(Firearms.FLAMETHROWER.get())) {
            trigger.xRot+=.16f;
            support.xRot=-1.36f+model.head.xRot;
            support.yRot=model.head.yRot+(right?.82f:-.82f);
            support.z=-4.3f;
        }
        if (state instanceof net.minecraft.client.renderer.entity.state.AvatarRenderState avatar
                && GunDefinitions.isRifle(state.getMainHandItemStack())) {
            RifleThirdPerson.pose(model, avatar, arm);
        }
    }

    /** Called for accepted shots, including other players visible to this client. */
    public static void shot(int entityId) {
        var mc = Minecraft.getInstance();
        if (mc.level == null) return;
        checkLevel(mc.level);
        long now = mc.level.getGameTime();
        SHOTS.values().removeIf(until -> until < now);
        SHOTS.put(entityId, now + 10);
        while (SHOTS.size() > 128) SHOTS.remove(SHOTS.keySet().iterator().next());
    }

    static boolean raised(LivingEntity entity) {
        var mc = Minecraft.getInstance();
        if (mc.level == null || !GunDefinitions.isGun(entity.getMainHandItem()) || !entity.isAlive()) return false;
        checkLevel(mc.level);
        if(GunDefinitions.isRifle(entity.getMainHandItem())&&RifleActions.age(entity.getId(),0)>=0)return true;
        if (entity == mc.player && mc.gui.screen() == null && mc.isWindowActive()
            && (CarbineClient.isAiming() || mc.options.keyAttack.isDown()&&!CarbineClient.isReloading())) return true;
        return SHOTS.getOrDefault(entity.getId(), Long.MIN_VALUE) >= mc.level.getGameTime()
            ||entity!=mc.player&&AIMS.getOrDefault(entity.getId(),Long.MIN_VALUE)>=mc.level.getGameTime();
    }

    private static void checkLevel(Object current) { if (level != current) { clear(); level = current; } }
    private static void clear() { SHOTS.clear(); AIMS.clear(); level = null; }
}
