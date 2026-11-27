package dev.firearms.client;

import dev.firearms.Firearms;
import dev.firearms.GunnerSeat;
import dev.firearms.MountedGunTarget;
import java.util.IdentityHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;

/** A trigger burst is a stream of server confirmations. Sample the rotor between them at render time. */
final class VulcanMotion {
    private static final IdentityHashMap<GunnerSeat, VulcanMotion> seats = new IdentityHashMap<>();
    private static final double RUN_UP = 5, HOLD = 1.5, RUN_DOWN = 11;
    private static final float DEGREES_PER_TICK = 43;

    private double lastShot, initialAngle, initialSpeed;
    private double initialFeed, nextFeed;
    private int barrel;
    private Loop fire, motor;

    private VulcanMotion(double now) { lastShot = now; }

    static VulcanMotion forSeat(GunnerSeat seat) { return seats.get(seat); }

    static VulcanMotion confirm(GunnerSeat seat, float partial, int rounds) {
        double now = seat.tickCount + (double) partial;
        var motion = seats.computeIfAbsent(seat, ignored -> new VulcanMotion(now));
        motion.initialAngle = motion.angle(now);
        motion.initialSpeed = motion.speed(now);
        motion.initialFeed = motion.feed(now);
        motion.nextFeed++;
        motion.lastShot = now;
        motion.barrel = (motion.barrel + rounds) % 6;

        var camera = Minecraft.getInstance().getCameraEntity();
        if (camera != null && seat.distanceToSqr(camera) <= 64 * 64) {
            motion.motor = motion.playLayer(seat, motion.motor, false);
            motion.fire = motion.playLayer(seat, motion.fire, true);
        }
        return motion;
    }

    static void tick() {
        var level = Minecraft.getInstance().level;
        seats.entrySet().removeIf(entry -> {
            var seat = entry.getKey();
            if (seat.level() == level && !seat.isRemoved() && seat.isVehicle()) return false;
            entry.getValue().stopSounds();
            return true;
        });
    }

    static void clear() {
        seats.values().forEach(VulcanMotion::stopSounds);
        seats.clear();
    }

    private void stopSounds() {
        var sounds = Minecraft.getInstance().getSoundManager();
        if (fire != null) sounds.stop(fire);
        if (motor != null) sounds.stop(motor);
    }

    private double drivenSpeed(double ticks) {
        return Math.min(1, initialSpeed + ticks / RUN_UP);
    }

    double speed(double now) {
        double age = Math.max(0, now - lastShot);
        return Math.max(0, drivenSpeed(Math.min(age, HOLD)) - Math.max(0, age - HOLD) / RUN_DOWN);
    }

    float angle(double now) {
        double age = Math.max(0, now - lastShot);
        double driven = Math.min(age, HOLD);
        double accelerating = Math.min(driven, (1 - initialSpeed) * RUN_UP);
        double peak = drivenSpeed(driven);
        double travel = accelerating * (initialSpeed + peak) * .5 + (driven - accelerating);
        double coast = Math.min(Math.max(0, age - HOLD), peak * RUN_DOWN);
        travel += coast * (peak - .5 * coast / RUN_DOWN);
        return (float) ((initialAngle + DEGREES_PER_TICK * travel) % 360);
    }

    float barrelOffset() { return barrel * 60; }

    // Show one link passing per audible burst sample. Overlapping confirmations continue from the displayed span.
    double feed(double now) {
        double t = Math.clamp((now - lastShot) / .95, 0, 1);
        return initialFeed + (nextFeed - initialFeed) * t * t * (3 - 2 * t);
    }

    float flashScale(double now) {
        return (float)Math.clamp(1 - (now - lastShot) / .85, 0, 1);
    }

    private float fireGain(double now) {
        return (float)Math.clamp(1 - (now - lastShot - 1.25) / 1.5, 0, 1);
    }

    private Loop playLayer(GunnerSeat seat, Loop previous, boolean firing) {
        var sounds = Minecraft.getInstance().getSoundManager();
        if (previous != null && !previous.isStopped()
                && (seat.tickCount - previous.started < 10 || sounds.isActive(previous))) return previous;
        var loop = new Loop(seat, this, firing);
        sounds.play(loop);
        return loop;
    }

    /** One looping voice per layer and station. The motor winds down after the shots have stopped. */
    private static final class Loop extends AbstractTickableSoundInstance {
        private final GunnerSeat seat;
        private final VulcanMotion motion;
        private final boolean firing;
        private final int started;

        Loop(GunnerSeat seat, VulcanMotion motion, boolean firing) {
            super((firing ? Firearms.VULCAN_FIRE_LOOP : Firearms.VULCAN_MOTOR_LOOP).get(),
                    SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
            this.seat = seat;
            this.motion = motion;
            this.firing = firing;
            started = seat.tickCount;
            x = seat.getX();
            y = seat.blockPosition().getY() + MountedGunTarget.PIVOT_HEIGHT;
            z = seat.getZ();
            looping = true;
            tick();
        }

        @Override public void tick() {
            double now = seat.tickCount;
            float speed = (float) motion.speed(now);
            float gain = motion.fireGain(now);
            if (seat.isRemoved() || !seat.isVehicle() || seat.level() != Minecraft.getInstance().level
                    || (firing ? gain == 0 : gain == 0 && speed == 0)) {
                stop();
                return;
            }
            volume = firing ? .82f * gain : .08f * gain + .31f * speed;
            pitch = firing ? .93f + .07f * speed : .63f + .49f * speed;
        }
    }
}
