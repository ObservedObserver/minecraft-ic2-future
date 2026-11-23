package dev.ic2.infrastructure.test;

import static dev.ic2.infrastructure.boring.BoringParts.HEAD;

import dev.ic2.infrastructure.Infrastructure;
import ic2.compat.GameTest;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class BoringCollisionGameTests {
  private static final String ROOM = "gametest/boring16x10x16";

  @GameTest(template = ROOM)
  public static void wideShieldLeavesChassisSidePassable(GameTestHelper h) {
    var rig = BoringMachineGameTests.rig(h, 3);
    var machine = rig.m();
    var player = rig.p();
    player.stopRiding();
    var origin = machine.position();
    var sideStart = origin.add(4.5, 0, 0);
    var sideTarget = origin.add(2.5, 0, 0);
    move(h, player, sideStart, sideTarget, sideTarget, "3x3 side clearance");

    player.setPos(sideStart);
    var shield = new ItemStack(Infrastructure.BORING_HEAD_7.get());
    h.assertTrue(machine.canChange(HEAD, shield), "space to install 7x7");
    machine.inventory.setItem(HEAD, shield);
    h.assertTrue(machine.position().equals(origin), "same anchor for odd-sized shields");
    move(h, player, sideStart, sideTarget, sideTarget, "7x7 side clearance");
    h.assertTrue(h.getLevel().noEntityCollision(player, box(origin.add(0, 3, 0))),
        "the space above the chassis is open");
    move(h, player, sideTarget, origin, origin.add(1.8, 0, 0), "chassis still solid");

    var frontStart = origin.add(2.5, 0, -2.5);
    var frontTarget = origin.add(2.5, 0, -1.4);
    move(h, player, frontStart, frontTarget, origin.add(2.5, 0, -2.05), "shield wing still solid");
    machine.inventory.setItem(HEAD, ItemStack.EMPTY);
    h.assertTrue(machine.headSize() == 7, "previous mount size stays aligned");
    move(h, player, sideStart, sideTarget, sideTarget, "side remains clear without shield");
    move(h, player, frontStart, frontTarget, frontTarget, "removed shield wing is clear");
    move(h, player, sideTarget, origin, origin.add(1.8, 0, 0), "bare chassis still solid");
    machine.discard();
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void shieldWingCollidesAcrossHorizontalAndVerticalSectionBoundaries(GameTestHelper h) {
    var rig = BoringMachineGameTests.rig(h, 7);
    var machine = rig.m();
    var origin = machine.position();
    double xBoundary = Math.floor(origin.x / 16) * 16;
    double yBoundary = Math.floor(origin.y / 16) * 16 + 16;
    machine.setPos(xBoundary + .25, yBoundary - 1, origin.z);
    var wing = box(machine.position().add(-3.25, 5.75, -1.5));
    var air = box(machine.position().add(-3.25, 5.75, 0));
    h.assertTrue(!h.getLevel().noEntityCollision(null, wing), "solid wing found beyond section");
    h.assertTrue(h.getLevel().noEntityCollision(null, air), "rear quarter stays open across section");
    machine.discard();
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void shieldCollisionFollowsYawAndFractionalPosition(GameTestHelper h) {
    var rig = BoringMachineGameTests.rig(h, 7);
    var machine = rig.m();
    var player = rig.p();
    var origin = machine.position();
    var originalWing = box(origin.add(2.5, 1, -1.5));
    var turnedWing = box(origin.add(1.5, 1, 2.5));
    h.assertTrue(!h.getLevel().noEntityCollision(null, originalWing), "north-facing shield");
    h.assertTrue(h.getLevel().noEntityCollision(player, originalWing), "own vehicle never blocks rider");

    machine.setYRot(Direction.EAST.toYRot());
    h.assertTrue(h.getLevel().noEntityCollision(null, originalWing), "old shield position cleared");
    h.assertTrue(!h.getLevel().noEntityCollision(null, turnedWing), "rotated shield found");

    machine.setPos(origin.add(.625, 0, 0));
    h.assertTrue(h.getLevel().noEntityCollision(null, turnedWing), "previous shield position cleared");
    h.assertTrue(!h.getLevel().noEntityCollision(null, turnedWing.move(.625, 0, 0)),
        "shield follows fractional position");
    machine.discard();
    h.succeed();
  }

  private static AABB box(Vec3 center) {
    return AABB.ofSize(center, .2, .2, .2);
  }

  private static void move(
      GameTestHelper h, ServerPlayer player, Vec3 start, Vec3 target, Vec3 expected, String scenario) {
    player.setPos(start);
    player.move(MoverType.PLAYER, target.subtract(start));
    h.assertTrue(player.position().distanceTo(expected) < 1e-6
            && player.horizontalCollision == !target.equals(expected),
        scenario + ": expected " + expected + ", got " + player.position());
  }
}
