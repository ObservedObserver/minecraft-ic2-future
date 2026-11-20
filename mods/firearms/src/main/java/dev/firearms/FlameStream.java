package dev.firearms;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/** The visible plume and the server contact volume share the same length, slope and cover rules. */
public final class FlameStream {
    public static final double RANGE = 8;
    public static final double RADIUS = 2;

    public static Vec3 clipped(Level level, Vec3 start, Vec3 end) {
        Vec3 loaded = ShoulderAim.loadedEnd(level, start, end);
        return level.clip(new ClipContext(start, loaded, ClipContext.Block.COLLIDER, ClipContext.Fluid.WATER,
                CollisionContext.empty())).getLocation();
    }

    private static boolean exposed(Level level, Vec3 start, Vec3 forward, Vec3 point) {
        Vec3 offset = point.subtract(start);
        double depth = offset.dot(forward);
        if (depth < 0 || depth > RANGE) return false;
        double radius = depth * RADIUS / RANGE;
        return offset.lengthSqr() - depth * depth <= radius * radius
                && clipped(level, start, point).distanceToSqr(point) < .000001;
    }

    static boolean touches(Entity target, Vec3 start, Vec3 forward) {
        AABB bounds = target.getBoundingBox().deflate(.001);
        if (bounds.contains(start)) return true;
        Vec3 center = bounds.getCenter();
        Vec3 axis = start.add(forward.scale(Math.clamp(center.subtract(start).dot(forward), 0, RANGE)));
        Vec3 nearest = new Vec3(Math.clamp(axis.x, bounds.minX, bounds.maxX),
                Math.clamp(axis.y, bounds.minY, bounds.maxY), Math.clamp(axis.z, bounds.minZ, bounds.maxZ));
        if (exposed(target.level(), start, forward, nearest)) return true;
        // Include the middle of each face as well as corners for mobs partially behind a doorway.
        for (double x : new double[]{bounds.minX, center.x, bounds.maxX})
            for (double y : new double[]{bounds.minY, center.y, bounds.maxY})
                for (double z : new double[]{bounds.minZ, center.z, bounds.maxZ})
                    if (exposed(target.level(), start, forward, new Vec3(x,y,z))) return true;
        return false;
    }

    private FlameStream() {}
}
