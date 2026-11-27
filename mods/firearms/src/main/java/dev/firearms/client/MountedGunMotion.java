package dev.firearms.client;

import dev.firearms.GunnerSeat;
import java.util.WeakHashMap;
import net.minecraft.util.Mth;

/** Client-only visual cycle owned by the seat that fired. Time is in fractional game ticks. */
final class MountedGunMotion {
    private static final WeakHashMap<GunnerSeat, MountedGunMotion> seats = new WeakHashMap<>();
    private static final float RETURN_TICKS = 1.85f;
    private double start = Double.NEGATIVE_INFINITY;
    private float initialKick;
    private double initialLink, nextLink;

    static MountedGunMotion confirm(GunnerSeat seat, float partialTick) {
        double now = (double) seat.tickCount + partialTick;
        var cycle = seats.computeIfAbsent(seat, ignored -> new MountedGunMotion());
        // A late packet can overlap a return stroke. Continue from the displayed pose.
        cycle.initialKick = cycle.kick(now);
        cycle.initialLink = cycle.link(now);
        cycle.nextLink++;
        cycle.start = now;
        return cycle;
    }

    static MountedGunMotion active(GunnerSeat seat, double now) {
        var cycle = seats.get(seat);
        return cycle != null && now - cycle.start < RETURN_TICKS ? cycle : null;
    }

    private static float ease(double fraction) {
        float t = (float) Mth.clamp(fraction, 0, 1);
        return t*t*(3-2*t);
    }

    float kick(double now) {
        double age = now - start;
        if (age < .35) return Mth.lerp(ease(age/.35), initialKick, 1);
        return 1 - ease((age-.35)/(RETURN_TICKS-.35));
    }

    float displayKick(double now) {
        // Keep the turn-around visible when a distant viewer samples only 2–3 frames per shot.
        float remaining = 1 - kick(now);
        return 1 - remaining * remaining;
    }

    double link(double now) {
        return Mth.lerp(ease((now-start)/1.55), initialLink, nextLink);
    }
}
