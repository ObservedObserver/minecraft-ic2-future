package dev.firearms.test;

import dev.firearms.Firearms;
import dev.firearms.HeavyMachineGunStation;
import dev.firearms.MountedGunTarget;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import static dev.firearms.test.CarbineTests.check;
import static dev.firearms.test.CarbineTests.player;

final class MountedGunTargetTests {
    static void install(Map<String, Consumer<GameTestHelper>> tests) {
        tests.put("heavy_target_overhanging_barrel", h -> barrelAndCover(h, false));
        tests.put("vulcan_target_overhanging_barrel", h -> barrelAndCover(h, true));
        tests.put("heavy_target_follows_aim", h -> followsAim(h, false));
        tests.put("vulcan_target_follows_aim", h -> followsAim(h, true));
        tests.put("mounted_target_nearest_and_removed", MountedGunTargetTests::nearestAndRemoved);
    }

    private static BlockPos position(GameTestHelper h) {
        return h.absolutePos(new BlockPos(2, 2, 2)).atY(232);
    }

    private static HeavyMachineGunStation place(GameTestHelper h, BlockPos pos, boolean vulcan) {
        var gun = vulcan ? Firearms.VULCAN_GUN.get() : Firearms.HEAVY_GUN.get();
        h.getLevel().setBlockAndUpdate(pos, gun.defaultBlockState());
        return (HeavyMachineGunStation) h.getLevel().getBlockEntity(pos);
    }

    private static void look(ServerPlayer player, Vec3 eye, float yaw) {
        player.setPos(eye.add(0, -player.getEyeHeight(), 0));
        player.setXRot(0);
        player.setYRot(yaw);
    }

    private static BlockHitResult target(ServerPlayer player) {
        return MountedGunTarget.pick(player, 1);
    }

    private static void expectOwner(ServerPlayer player, BlockPos pos) {
        var hit = target(player);
        check(hit != null && hit.getBlockPos().equals(pos), "expected station at " + pos + ", got " + hit
                + ", eye=" + player.getEyePosition() + ", yaw=" + player.getYRot() + ", head=" + player.getYHeadRot());
    }

    private static void barrelAndCover(GameTestHelper h, boolean vulcan) {
        var pos = position(h);
        place(h, pos, vulcan);
        var observer = player(h);
        // The ray crosses the barrel one block above and one block south of the station.
        var eye = Vec3.atLowerCornerOf(pos).add(-2, 1.28, 1.65);
        look(observer, eye, -90);
        expectOwner(observer, pos);
        check(BlockPos.containing(target(observer).getLocation()).equals(pos.above().south()), "contact is outside the base cell");
        var wall = pos.west().above().south();
        h.getLevel().setBlockAndUpdate(wall, Blocks.GLASS.defaultBlockState());
        check(target(observer) == null, "glass in front takes the click");
        h.getLevel().removeBlock(wall, false);
        var cow = EntityTypes.COW.create(h.getLevel(), EntitySpawnReason.COMMAND);
        cow.setNoAi(true);
        cow.setPos(eye.add(1, -.6, 0));
        h.getLevel().addFreshEntity(cow);
        check(target(observer) == null, "an entity in front takes the click");
        cow.discard();
        look(observer, eye.add(0, 1.25, 0), -90);
        check(target(observer) == null, "air above the barrel stays selectable as air");
        look(observer, eye.add(-6, 0, 0), -90);
        check(target(observer) == null, "barrel is out of reach");
        h.getLevel().removeBlock(pos, false);
        h.succeed();
    }

    private static void followsAim(GameTestHelper h, boolean vulcan) {
        var pos = position(h);
        var station = place(h, pos, vulcan);
        var gunner = player(h);
        gunner.setYRot(90);
        gunner.setYHeadRot(90);
        gunner.setXRot(-35);
        check(station.mount(gunner), "operator mounted");
        var observer = player(h);
        // Yaw 90 turns the muzzle west. Pitch -35 raises it above the receiver.
        var origin = Vec3.atLowerCornerOf(pos);
        look(observer, origin.add(-.37, 1.9, -2), 0);
        expectOwner(observer, pos);
        look(observer, origin.add(-2, 1.28, 1.65), -90);
        check(target(observer) == null, "old south-facing barrel no longer accepts clicks");
        gunner.stopRiding();
        h.getLevel().removeBlock(pos, false);
        h.succeed();
    }

    private static void nearestAndRemoved(GameTestHelper h) {
        var near = position(h);
        var far = near.east();
        place(h, near, false);
        place(h, far, true);
        var observer = player(h);
        look(observer, Vec3.atLowerCornerOf(near).add(-2,1.28,1.65), -90);
        expectOwner(observer, near);
        h.getLevel().removeBlock(near, false);
        expectOwner(observer, far);
        h.getLevel().removeBlock(far, false);
        check(target(observer) == null, "removed stations have no remaining interaction shape");
        h.succeed();
    }
}
