package dev.ic2.fusion.test;

import dev.ic2.fusion.*;

import ic2.core.ref.Ic2Fluids;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

public final class ConsoleAssertions {
  public static void controls(
      GameTestHelper h, PlantMachine machine, PlantTanks hot, PlantTanks cold, PlantTanks gas) {
    var desk = machine.getBlockPos();
    var p = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(h.getLevel());
    p.setGameMode(GameType.SURVIVAL);
    p.setPos(Vec3.atCenterOf(desk.above()));
    // The full client tour opens the menu over the network. A FakePlayer has no client menu
    // channel.
    var menu = new ConsoleMenu(1, machine, p);
    menu.clickMenuButton(p, 0);
    h.assertValueEqual(gas.contents().getFluidAmount(), 100, "button pays for test once");
    menu.clickMenuButton(p, 0);
    h.assertValueEqual(gas.contents().getFluidAmount(), 100, "duplicate test while in progress");
    hot.take(10);
    cold.put(Ic2Fluids.COOLANT.still(), 10);
    for (int i = 0; i < 4; i++) machine.reactor.step();
    menu.clickMenuButton(p, 1);
    machine.reactor.step();
    h.assertTrue(
        machine.reactor.reading(1).phase() == 3
            && machine.reactor.reading(1).eu() == 81040
            && machine.reactor.reading(1).boxes() == 1,
        "live phase and full-width EU");
    h.assertFalse(menu.clickMenuButton(p, 1), "duplicate ignite does not toggle shutdown");
    menu.clickMenuButton(p, 2);
    h.assertTrue(
        machine
            .reactor
            .reading(1)
            .lastStop()
            .equals(net.minecraft.network.chat.Component.translatable("fusion.stopped")),
        "preserve the operator stop");
    var access = h.getLevel().registryAccess();
    var saved = machine.saveWithFullMetadata(access);
    machine.loadWithComponents(
        net.minecraft.world.level.storage.TagValueInput.create(
            net.minecraft.util.ProblemReporter.DISCARDING, access, saved));
    menu.clickMenuButton(p, 3);
    h.assertTrue(
        machine
                .reactor
                .reading(1)
                .lastStop()
                .equals(net.minecraft.network.chat.Component.translatable("fusion.stopped"))
            && machine.reactor.reading(1).percent() == 50,
        "last stop survives load and rate change");
    p.setPos(Vec3.atCenterOf(desk.above(20)));
    h.assertFalse(menu.clickMenuButton(p, 1), "out of reach");
    h.succeed();
  }
}
