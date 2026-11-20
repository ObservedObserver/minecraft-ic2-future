package dev.firearms;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class Flamethrower extends Item {
    public Flamethrower(Properties properties) { super(properties.stacksTo(1)); }

    @Override public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !oldStack.is(newStack.getItem());
    }

    private static final ResourceKey<DamageType> FIRE = ResourceKey.create(Registries.DAMAGE_TYPE, Firearms.id("flame_stream"));
    private static final class Spray {
        final ItemStack gun;
        final ServerLevel level;
        final int slot;
        int expires, elapsed;

        Spray(ServerPlayer player) {
            gun = player.getMainHandItem();
            level = player.level();
            slot = player.getInventory().getSelectedSlot();
        }

        boolean stillHeld(ServerPlayer player) {
            return gun == player.getMainHandItem() && level == player.level() && slot == player.getInventory().getSelectedSlot();
        }
    }
    private static final Map<UUID, Spray> spraying = new HashMap<>();

    private static boolean ready(ServerPlayer player) {
        return player.getMainHandItem().is(Firearms.FLAMETHROWER.get()) && player.isAlive()
                && !player.isSpectator() && !player.isPassenger() && !player.isUsingItem()
                && player.containerMenu == player.inventoryMenu
                && !player.getCooldowns().isOnCooldown(player.getMainHandItem());
    }

    public static void stop(ServerPlayer player) { spraying.remove(player.getUUID()); }

    public static void trigger(ServerPlayer player, boolean down) {
        if (!down || !ready(player) || player.isUnderWater()) { stop(player); return; }
        var spray = spraying.get(player.getUUID());
        if (spray == null || !spray.stillHeld(player)) {
            spray = new Spray(player);
            spraying.put(player.getUUID(), spray);
        }
        spray.expires = player.tickCount + 12;
    }

    public static boolean swap(ServerPlayer player, boolean unload) {
        if (!ready(player)) return false;
        stop(player);
        var inv = player.getInventory();
        var gun = player.getMainHandItem();
        var previous = FuelCanister.installed(gun);
        int slot = -1;
        int best = FuelCanister.fuel(previous);
        if (unload) {
            if (previous.isEmpty()) return false;
            slot = inv.getFreeSlot();
        } else {
            for (int i = 0; i < 36; i++) {
                var candidate = inv.getItem(i);
                if (candidate.is(Firearms.FUEL_CANISTER.get()) && FuelCanister.fuel(candidate) > best) {
                    best = FuelCanister.fuel(candidate);
                    slot = i;
                }
            }
        }
        if (slot < 0) {
            player.sendOverlayMessage(Component.translatable(unload ? "hud.firearms.canister_no_space" : "hud.firearms.need_canister"));
            return false;
        }
        FuelCanister.install(gun, unload ? ItemStack.EMPTY : inv.getItem(slot));
        inv.setItem(slot, previous);
        inv.setChanged();
        player.getCooldowns().addCooldown(gun, 20);
        player.level().playSound(null, player.blockPosition(), Firearms.MAG_IN.get(), SoundSource.PLAYERS, .65f, .8f);
        return true;
    }

    public static void tick(ServerPlayer player) {
        Spray spray = spraying.get(player.getUUID());
        if (spray == null) return;
        if (!ready(player) || !spray.stillHeld(player) || player.isUnderWater() || player.tickCount >= spray.expires) {
            stop(player);
            return;
        }
        var canister = FuelCanister.installed(spray.gun);
        int remaining = FuelCanister.fuel(canister);
        if (!canister.is(Firearms.FUEL_CANISTER.get()) || remaining <= 0) { stop(player); return; }
        canister.set(Firearms.FUEL.get(), remaining - 1);
        FuelCanister.install(spray.gun, canister);
        player.getInventory().setChanged();
        if (spray.elapsed % 2 == 0) pulse(player);
        if (spray.elapsed % 8 == 0)
            player.level().playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, .42f, .72f);
        spray.elapsed++;
        if (remaining == 1) stop(player);
    }

    private static void pulse(ServerPlayer player) {
        var level = player.level();
        Vec3 eye = player.getEyePosition(), forward = player.getLookAngle();
        double side = player.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
        Vec3 muzzle = eye.add(Vec3.directionFromRotation(0, player.getYRot() + 90).scale(.23 * side))
                .add(0, -.15, 0).add(forward.scale(.58));
        // A nozzle pressed against a wall cannot begin a plume on the other side.
        if (FlameStream.clipped(level, eye, muzzle).distanceToSqr(muzzle) > .000001) return;
        level.sendParticles(Firearms.FLAME_STREAM.get(), muzzle.x, muzzle.y, muzzle.z, 0,
                forward.x, forward.y, forward.z, 1);
        Vec3 end = muzzle.add(forward.scale(FlameStream.RANGE));
        var source = new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(FIRE), player);
        for (var target : level.getEntitiesOfClass(LivingEntity.class, new AABB(muzzle, end).inflate(FlameStream.RADIUS))) {
            if (target == player || !target.isAlive() || target.isSpectator() || target.fireImmune()
                    || target.isInWater() || target instanceof Player victim && !player.canHarmPlayer(victim)) continue;
            if (FlameStream.touches(target, muzzle, forward) && target.hurtServer(level, source, 2f))
                target.igniteForSeconds(2);
        }
    }

}
