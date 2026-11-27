package dev.firearms;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Selection of rendered emplacement parts that extend beyond their owning block. */
public final class MountedGunTarget {
    public static final double PIVOT_HEIGHT = 1.25;
    private static final Vec3 HEAVY_HINGE = new Vec3(0, (7.05 - 8) / 16, 0);
    private static final Vec3 VULCAN_HINGE = new Vec3(0, (7.28 - 8) / 16, (8.005 - 8) / 16);

    // Bounds in the same 16-unit item coordinates as the rendered parts. Keep the
    // space below the barrel and between the grips and side box available to other blocks.
    private static final List<AABB> HEAVY_HEAD = List.of(
            box(5.1,5.5,1.7, 10.9,11.4,14.9),
            box(6.6,11.2,2.9, 7.2,12.05,3.8), box(8.8,11.2,2.9, 9.4,12.05,3.8), box(6.3,7.0,14.5, 9.7,9.9,25.4),
            box(7.1,9.6,24.2, 8.9,11.4,25.4), box(7.2,7.7,25.3, 8.8,9.3,27.7),
            box(6.7,7.2,27.6, 9.3,9.8,30.55), box(-1,3.2,3.8, 3.7,9.1,11.6),
            box(2.6,5.2,4.6, 5.9,6.2,9.9), box(.9,8.9,5.4, 6.3,10.2,9.2),
            box(3.9,7,-.2, 12.1,8.1,1.8), box(3.9,5,-1.6, 5.5,9,.3), box(10.6,5,-1.6, 12.2,9,.3));
    private static final List<AABB> HEAVY_CRADLE = List.of(
            box(5.5,3.5,5.9, 10.5,6.5,10.1), box(4.9,4.8,6.4, 5.9,7.5,9.7), box(10.1,4.8,6.4, 11.1,7.5,9.7));
    private static final List<AABB> VULCAN_HEAD = List.of(
            box(4.2,5,.1, 11.8,11.4,13.9), box(4,4.6,12.9, 12.3,11.4,16.5),
            box(5.2,5.2,15.8, 10.8,10.8,31.5), box(-2.36,2.66,1.99, 2.04,9.27,10.94),
            box(0,4.2,3.2, 5,5,10), box(-.4,8.9,5.6, 5.3,10.3,9.3), box(2.8,7,-1.4, 13.2,8.7,.4),
            box(2.9,5,-2.4, 4.3,8.8,-.6), box(11.7,5,-2.4, 13.2,8.8,-.6),
            box(11.5,7.6,5.1, 12.3,9.6,8.9),
            box(4.45,4.45,16.45, 11.55,11.55,17.55), box(4.55,4.55,22.1, 11.45,11.45,23),
            box(4.55,4.55,28.85, 11.45,11.45,29.72));
    private static final List<AABB> VULCAN_CRADLE = List.of(
            box(3.75,3.95,6.35, 12.25,5.35,9.65), box(3.5,4.9,6.4, 4.9,8.9,9.6),
            box(11.1,4.9,6.4, 12.5,8.9,9.6));

    private MountedGunTarget() {}

    private static AABB box(double x, double y, double z, double xx, double yy, double zz) {
        return new AABB((x-8)/16, (y-8)/16, (z-8)/16, (xx-8)/16, (yy-8)/16, (zz-8)/16);
    }

    public static Vec3 hinge(boolean vulcan) { return vulcan ? VULCAN_HINGE : HEAVY_HINGE; }

    public static @Nullable BlockHitResult pick(Player player, float partialTick) {
        var level = player.level();
        Vec3 eye = player.getEyePosition(partialTick);
        // LocalPlayer uses eye yaw. On the server getViewYRot() follows the separately
        // synchronized head, which can still point the previous way on the click tick.
        Vec3 direction = Entity.calculateViewVector(player.getXRot(partialTick), player.getYRot(partialTick));
        Vec3 end = ShoulderAim.loadedEnd(level, eye, eye.add(direction.scale(player.blockInteractionRange())));
        var obstacle = level.clipIncludingBorder(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        if (obstacle.getType() != HitResult.Type.MISS) end = obstacle.getLocation();

        // Query the loaded chunks' block-entity positions once per use, including
        // saved entities awaiting first access. Never load an adjacent chunk to pick a barrel.
        AABB search = new AABB(eye, end).inflate(1.6);
        BlockHitResult nearest = null;
        for (int x = Mth.floor(search.minX) >> 4; x <= Mth.floor(search.maxX) >> 4; x++) {
            for (int z = Mth.floor(search.minZ) >> 4; z <= Mth.floor(search.maxZ) >> 4; z++) {
                var chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) continue;
                for (BlockPos pos : chunk.getBlockEntitiesPos()) {
                    Vec3 pivot = Vec3.atBottomCenterOf(pos).add(0, PIVOT_HEIGHT, 0);
                    if (!search.contains(pivot) || !(chunk.getBlockState(pos).getBlock() instanceof HeavyMachineGunBlock)
                            || !(chunk.getBlockEntity(pos) instanceof HeavyMachineGunStation station)) continue;
                    var hit = clip(station, pivot, eye, end, partialTick);
                    if (hit != null) {
                        nearest = hit;
                        end = hit.getLocation();
                    }
                }
            }
        }
        if (nearest == null) return null;
        var entity = ProjectileUtil.getEntityHitResult(player, eye, end, new AABB(eye, end).inflate(1),
                EntitySelector.CAN_BE_PICKED, eye.distanceToSqr(end));
        return entity == null ? nearest : null;
    }

    private static @Nullable BlockHitResult clip(HeavyMachineGunStation station, Vec3 pivot, Vec3 start, Vec3 end, float partial) {
        var seat = station.seat();
        var rider = seat == null ? null : seat.getFirstPassenger();
        float yaw = rider == null ? 0 : rider.getViewYRot(partial) * Mth.DEG_TO_RAD;
        float pitch = rider == null ? 0 : rider.getViewXRot(partial) * Mth.DEG_TO_RAD;
        Vec3 from = start.subtract(pivot).yRot(yaw);
        Vec3 to = end.subtract(pivot).yRot(yaw);
        boolean vulcan = station.isVulcan();
        var cradle = clipBoxes(vulcan ? VULCAN_CRADLE : HEAVY_CRADLE, from, to);
        if (cradle != null) to = cradle.getLocation();
        Vec3 hinge = hinge(vulcan);
        var head = clipBoxes(vulcan ? VULCAN_HEAD : HEAVY_HEAD,
                from.subtract(hinge).xRot(pitch).add(hinge), to.subtract(hinge).xRot(pitch).add(hinge));
        var hit = head != null ? head : cradle;
        if (hit == null) return null;
        Vec3 point = hit.getLocation();
        Vec3 normal = Vec3.atLowerCornerOf(hit.getDirection().getUnitVec3i());
        if (head != null) {
            point = point.subtract(hinge).xRot(-pitch).add(hinge);
            normal = normal.xRot(-pitch);
        }
        return new BlockHitResult(point.yRot(-yaw).add(pivot), Direction.getApproximateNearest(normal.yRot(-yaw)),
                station.getBlockPos(), hit.isInside());
    }

    private static @Nullable BlockHitResult clipBoxes(List<AABB> boxes, Vec3 from, Vec3 to) {
        for (var box : boxes) {
            if (box.contains(from)) return new BlockHitResult(from, Direction.getApproximateNearest(from.subtract(to)), BlockPos.ZERO, true);
        }
        return AABB.clip(boxes, from, to, BlockPos.ZERO);
    }
}
