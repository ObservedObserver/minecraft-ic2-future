package dev.ic2.infrastructure.test;

import static dev.ic2.infrastructure.boring.BoringParts.HEAD;

import dev.ic2.infrastructure.Infrastructure;
import ic2.compat.GameTest;
import java.util.Locale;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class BoringCollisionProbe {
  @GameTest(template = "gametest/boring16x10x16")
  public static void sevenWideHeadBlocksEmptySpaceBesideChassis(GameTestHelper h) {
    var rig = BoringMachineGameTests.rig(h, 3);
    var machine = rig.m();
    var player = rig.p();
    player.stopRiding();
    // The stationary machine faces north, with east to the driver's right.
    var origin = machine.position();
    var sideStart = origin.add(4.5, 0, 0);
    var sideTarget = origin.add(2.5, 0, 0);
    move(h, player, "3x3, along chassis side", sideStart, sideTarget, sideTarget, false);
    move(h, player, "3x3, into solid chassis", sideTarget, origin, origin.add(1.8, 0, 0), true);

    var head = new ItemStack(Infrastructure.BORING_HEAD_7.get());
    player.setPos(sideStart);
    h.assertTrue(machine.canChange(HEAD, head), "room for upgraded head");
    machine.inventory.setItem(HEAD, head);
    h.assertTrue(machine.headSize() == 7 && machine.position().equals(origin), "same machine and anchor");
    move(h, player, "7x7, along chassis side", sideStart, sideTarget, origin.add(3.8, 0, 0), true);
    move(h, player, "7x7, into solid shield", origin.add(2.5, 0, -2.5),
        origin.add(2.5, 0, -1.4), origin.add(2.5, 0, -2.05), true);

    machine.inventory.setItem(HEAD, ItemStack.EMPTY);
    h.assertTrue(!machine.has(HEAD) && (machine.parts() & 1) == 0, "shield absent");
    move(h, player, "7x7 removed, along chassis side", sideStart, sideTarget, origin.add(3.8, 0, 0), true);
    machine.discard();
    h.succeed();
  }

  private static void move(
      GameTestHelper h, ServerPlayer player, String scenario, Vec3 start, Vec3 target,
      Vec3 expected, boolean blocked) {
    player.setPos(start);
    player.move(MoverType.PLAYER, target.subtract(start));
    Vec3 actual = player.position();
    double requested = target.distanceTo(start);
    double moved = actual.distanceTo(start);
    System.out.printf(
        Locale.ROOT, "BORING_COLLISION %s | requested %.3f | moved %.3f | horizontalCollision %s%n",
        scenario, requested, moved, player.horizontalCollision);
    h.assertTrue(actual.distanceTo(expected) < 1e-6 && player.horizontalCollision == blocked,
        scenario + ": expected " + expected + ", got " + actual);
  }
}
