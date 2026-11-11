package dev.clientutilities;

import java.util.LinkedHashSet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Selects one reachable point; the same point is used for visibility, distance and rotation. */
public final class AttackAim {
    private static final double[] HEIGHTS = { .5, .01, .06, .125, .25, .75, .875, .94, .99 };
    private static final double[] WIDTHS = { .5, .01, .99 };
    private AttackAim() {}

    /** Null means no permitted aim point. All calls run on the client thread. */
    public static Vec3 find(Player player, LivingEntity target, ClientConfig config) {
        var eye = player.getEyePosition();
        // Keep endpoints inside the real hitbox, avoiding block-boundary ray ambiguity.
        var bounds = target.getBoundingBox();
        var box = bounds.deflate(Math.min(.001, Math.min(bounds.getXsize(), Math.min(bounds.getYsize(), bounds.getZsize())) / 4));
        var points = new LinkedHashSet<Vec3>();
        // Honour an already aimed narrow opening even if it lies between sample heights.
        box.clip(eye, eye.add(player.getViewVector(1).scale(config.range))).ifPresent(points::add);
        var closest = new Vec3(Mth.clamp(eye.x, box.minX, box.maxX), Mth.clamp(eye.y, box.minY, box.maxY), Mth.clamp(eye.z, box.minZ, box.maxZ));
        points.add(closest);
        for (double y : HEIGHTS) for (double x : WIDTHS) for (double z : WIDTHS) {
            points.add(new Vec3(Mth.lerp(x, box.minX, box.maxX), Mth.lerp(y, box.minY, box.maxY), Mth.lerp(z, box.minZ, box.maxZ)));
        }
        var itemRange = player.getMainHandItem().get(DataComponents.ATTACK_RANGE);
        Vec3 wallPoint = null;
        double wallDistance = Math.min(config.range, config.wallsRange);
        for (var point : points) {
            double distance = eye.distanceToSqr(point);
            if (distance > config.range * config.range || (itemRange != null && !itemRange.isInRange(player, point))) continue;
            // Collision shapes, not whole-block occupancy: slabs and trapdoors keep their openings.
            if (player.level().clip(new ClipContext(eye, point, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS) return point;
            if (config.throughWalls && distance <= wallDistance * wallDistance
                && (wallPoint == null || distance < eye.distanceToSqr(wallPoint))) wallPoint = point;
        }
        return wallPoint;
    }
}
