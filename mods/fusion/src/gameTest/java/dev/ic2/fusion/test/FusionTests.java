package dev.ic2.fusion.test;

import dev.ic2.fusion.*;
import ic2.core.block.comp.Energy;
import ic2.core.block.machine.tileentity.TileEntityElectrolyzer;
import ic2.core.ref.*;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

@Mod("ic2_fusion_tests")
public final class FusionTests {
  public FusionTests(IEventBus bus) {
    register(bus, "interactive_console_and_stop_memory", PanelTest::console);
    register(bus, "breeding_to_metered_grid", FullCycleTest::run);
    register(bus, "fuel_works", FusionTests::fuelWorks);
    register(bus, "trial_requires_return_and_intact_vessel", FusionTests::trial);
    register(bus, "burn_and_recover_empty_box", FusionTests::burn);
    register(bus, "blocked_outlet_trips", FusionTests::trip);
    register(bus, "cold_start_steam_to_grid", FactoryTest::steam);
    register(bus, "fusion_heat_to_steel", FactoryTest::steel);
    register(bus, "mixed_pulse_to_grid", PanelTest::pulse);
    register(bus, "reload_requires_new_start", PanelTest::reload);
    register(bus, "redstone_stop_preserves_partial_box", PanelTest::permit);
    register(bus, "backpressure_limits_one_requested_pulse", PanelTest::backpressure);
    register(bus, "manual_crafting_and_lithium_canning", PanelTest::recipes);
  }

  static void register(IEventBus bus, String name, Consumer<GameTestHelper> test) {
    var id = Identifier.fromNamespaceAndPath(Fusion.ID, name);
    bus.addListener(
        (RegisterEvent e) -> {
          if (e.getRegistryKey() == Registries.TEST_FUNCTION)
            e.register(Registries.TEST_FUNCTION, id, () -> test);
        });
    bus.addListener(
        (RegisterGameTestsEvent e) -> {
          var env = e.registerEnvironment(id, new TestEnvironmentDefinition.AllOf(List.of()));
          e.registerTest(
              id,
              new FunctionGameTestInstance(
                  ResourceKey.create(Registries.TEST_FUNCTION, id),
                  new TestData<>(
                      env,
                      Identifier.parse("ic2_fusion:test_hall"),
                      name.equals("breeding_to_metered_grid") ? 240000 : 18000,
                      0,
                      true)));
        });
  }

  static PlantMachine machine(GameTestHelper h, BlockPos p, Block block, Direction dir) {
    h.setBlock(p, block.defaultBlockState().setValue(MachineBlock.FRONT, dir));
    return (PlantMachine) h.getLevel().getBlockEntity(h.absolutePos(p));
  }

  static PlantTanks tank(GameTestHelper h, BlockPos absolute) {
    h.getLevel().setBlockAndUpdate(absolute, Ic2Blocks.TANK.defaultBlockState());
    return PlantTanks.at(h.getLevel(), absolute);
  }

  private static void fuelWorks(GameTestHelper h) {
    var base = new BlockPos(4, 4, 4);
    var tower = machine(h, base, Fusion.TOWER.get(), Direction.SOUTH);
    var p = tower.getBlockPos();
    var water = tank(h, p.below());
    var heavy = tank(h, p.above());
    water.put(Ic2Fluids.DISTILLED_WATER.still(), 1000);
    tower.injectEnergy(null, 8000, 32);
    var electroPos = base.offset(3, 0, 0);
    h.setBlock(electroPos, Ic2Blocks.ELECTROLYZER);
    var electro = (TileEntityElectrolyzer) h.getLevel().getBlockEntity(h.absolutePos(electroPos));
    var oxygen = tank(h, electro.getBlockPos().above());
    var gas = tank(h, electro.getBlockPos().below());
    var bench = machine(h, electroPos.below().south(), Fusion.BENCH.get(), Direction.SOUTH);
    bench.injectEnergy(null, 2000, 32);
    bench.setItem(0, new ItemStack(Ic2Items.TRITIUM_FUEL_ROD));
    bench.setItem(1, new ItemStack(Fusion.EMPTY.get(), 2));
    h.runAtTickTime(
        530,
        () -> {
          h.assertValueEqual(heavy.contents().getFluidAmount(), 100, "tower heavy water");
          h.assertValueEqual(water.contents().getFluidAmount(), 0, "distilled water cost");
          heavy.take(100);
          electro
              .getComponent(ic2.core.block.comp.Fluids.class)
              .getFluidTank("input")
              .fillMbUnchecked(
                  ic2.core.fluid.Ic2FluidStack.create(Ic2Fluids.HEAVY_WATER.still(), 100), false);
          electro.getComponent(Energy.class).addEnergy(10000);
        });
    h.runAtTickTime(
        780,
        () -> {
          h.assertValueEqual(oxygen.contents().getFluidAmount(), 50, "oxygen coproduct");
          h.assertValueEqual(gas.contents().getFluidAmount(), 0, "bench used deuterium");
          h.assertTrue(bench.getItem(2).is(Fusion.FUEL.get()), "survival fuel produced");
          h.assertTrue(bench.getItem(3).is(Ic2Items.FUEL_ROD), "empty rod returned");
          h.assertValueEqual(bench.getItem(1).getCount(), 1, "spare box retained");
          h.succeed();
        });
  }

  record Rig(PlantMachine m, PlantTanks cold, PlantTanks hot, PlantTanks gas) {}

  static Rig rig(GameTestHelper h, Direction dir) {
    var rig = emptyRig(h, dir);
    rig.gas.put(Ic2Fluids.HYDROGEN.still(), 200);
    rig.m.injectEnergy(null, 262144, 2048);
    rig.m.setItem(0, new ItemStack(Fusion.FUEL.get(), 2));
    return rig;
  }

  static Rig emptyRig(GameTestHelper h, Direction dir) {
    var pos =
        switch (dir) {
          case EAST -> new BlockPos(12, 4, 7);
          case NORTH -> new BlockPos(7, 4, 2);
          case WEST -> new BlockPos(2, 4, 7);
          default -> new BlockPos(7, 4, 12);
        };
    var m = machine(h, pos, Fusion.DESK.get(), dir);
    var desk = m.getBlockPos();
    for (var c : Ring.CELLS)
      h.getLevel()
          .setBlockAndUpdate(
              Ring.at(desk, dir, c.column(), c.height(), c.row()), c.block().defaultBlockState());
    var cold = tank(h, Ring.at(desk, dir, 2, 2, 9));
    var hot = tank(h, Ring.at(desk, dir, 6, 2, 9));
    var gas = tank(h, Ring.at(desk, dir, 4, 2, 10));
    cold.put(Ic2Fluids.COOLANT.still(), 16000);
    return new Rig(m, cold, hot, gas);
  }

  static void tested(Rig r) {
    r.m.reactor.testRing();
    r.hot.take(10);
    r.cold.put(Ic2Fluids.COOLANT.still(), 10);
    for (int i = 0; i < 4; i++) r.m.reactor.step();
  }

  private static void trial(GameTestHelper h) {
    var r = rig(h, Direction.WEST);
    var missing = Ring.at(r.m.getBlockPos(), Direction.WEST, 4, 4, 0);
    h.getLevel().setBlockAndUpdate(missing, Blocks.AIR.defaultBlockState());
    r.m.reactor.testRing();
    h.assertValueEqual(r.gas.contents().getFluidAmount(), 200, "failed structure is free");
    h.getLevel().setBlockAndUpdate(missing, Fusion.COIL.get().defaultBlockState());
    r.m.reactor.testRing();
    for (int i = 0; i < 121; i++) r.m.reactor.step();
    r.m.reactor.toggle();
    h.assertFalse(r.m.reactor.active(), "without cold return ignition stays interlocked");
    h.assertValueEqual(r.m.getItem(0).getCount(), 2, "no fuel taken");
    h.succeed();
  }

  private static void burn(GameTestHelper h) {
    var r = rig(h, Direction.NORTH);
    tested(r);
    r.m.reactor.toggle();
    r.m.reactor.setNextRate();
    r.m.reactor.setNextRate();
    for (int i = 0; i < 60; i++) {
      r.m.reactor.step();
      int batch = r.hot.contents().getFluidAmount();
      h.assertValueEqual(batch, 400, "800 HU/t liquid equivalent");
      r.hot.take(batch);
      r.cold.put(Ic2Fluids.COOLANT.still(), batch);
    }
    r.m.reactor.toggle();
    r.m.reactor.step();
    h.assertValueEqual(r.m.getItem(0).getCount(), 1, "one box consumed");
    h.assertValueEqual(r.m.getItem(2).getCount(), 1, "one shell returned");
    h.succeed();
  }

  private static void trip(GameTestHelper h) {
    var r = rig(h, Direction.EAST);
    tested(r);
    r.m.reactor.toggle();
    r.hot.put(Ic2Fluids.HOT_COOLANT.still(), 24000);
    for (int i = 0; i < 25; i++) r.m.reactor.step();
    h.assertFalse(r.m.reactor.active(), "stopped after thermal trip");
    h.assertValueEqual(r.m.getItem(0).getCount(), 1, "queued box survives trip");
    h.assertValueEqual(r.m.getItem(2).getCount(), 1, "spent shell returned once");
    h.assertValueEqual(
        r.cold.contents().getFluidAmount(), 16000, "blocked outlet preserves coolant");
    h.succeed();
  }
}
