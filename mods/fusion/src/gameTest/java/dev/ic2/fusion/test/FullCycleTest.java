package dev.ic2.fusion.test;

import dev.ic2.fusion.*;
import ic2.core.block.comp.*;
import ic2.core.block.machine.tileentity.*;
import ic2.core.block.reactor.tileentity.TileEntityNuclearReactorElectric;
import ic2.core.block.wiring.tileentity.*;
import ic2.core.fluid.Ic2FluidStack;
import ic2.core.item.reactor.AbstractDamageableReactorComponent;
import ic2.core.ref.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * One cold start, one new lithium rod, all forty boxes, two metered turbine loads. The second
 * fission reactor supplies a separate reference load over the same interval.
 */
final class FullCycleTest {
  static final BlockPos BREEDER = new BlockPos(3, 8, 3),
      CONTROL = new BlockPos(11, 8, 3),
      CANNER = new BlockPos(7, 8, 2),
      TOWER = new BlockPos(3, 8, 10),
      CELL = new BlockPos(4, 9, 10),
      SUPPLY = new BlockPos(6, 5, 13);
  final GameTestHelper h;
  final FusionTests.Rig ring;
  final TileEntityElectricMFSU[] loads;
  final TileEntityNuclearReactorElectric breeder, control;
  final TileEntityElectrolyzer cell;
  final TileEntityCanner canner;
  final PlantMachine tower, bench;
  final PlantTanks water, heavy, gas, oxygen;
  final Energy canPower, cellPower;
  final TileEntityElectricMFSU supply;
  long started = -1, bred = -1, ignition = -1, endBurn = -1;
  int feedWater, boxes;
  final TileEntityElectricBlock canBank, cellBank, towerBank, benchBank;
  double fissionEU, controlEU;
  boolean cooling, fedHydrogen, trialStarted;

  static void run(GameTestHelper h) {
    new FullCycleTest(h).step();
  }

  FullCycleTest(GameTestHelper h) {
    this.h = h;
    ring = FusionTests.emptyRig(h, Direction.SOUTH);
    FactoryTest.coldReturn(h);
    loads = FactoryTest.steamTrain(h);
    h.setBlock(SUPPLY, Ic2Blocks.MFSU);
    h.setBlock(SUPPLY.below(), Ic2Blocks.GLASS_FIBRE_CABLE);
    h.setBlock(SUPPLY.below().north(), Ic2Blocks.GLASS_FIBRE_CABLE);
    supply = h.getBlockEntity(SUPPLY, TileEntityElectricMFSU.class);
    supply.energy.addEnergy(1500000);
    breeder = reactor(BREEDER);
    control = reactor(CONTROL);
    h.setBlock(CANNER, Ic2Blocks.CANNER);
    canner = h.getBlockEntity(CANNER, TileEntityCanner.class);
    canner.setMode(TileEntityCanner.Mode.BottleSolid);
    canner.canInputSlot.put(0, new ItemStack(Ic2Items.FUEL_ROD));
    canner.inputSlot.put(0, new ItemStack(Ic2Items.LITHIUM_DUST));
    canPower = canner.getComponent(Energy.class);
    canBank = bank(CANNER.west(), Ic2Blocks.BATBOX, 10000);
    tower = FusionTests.machine(h, TOWER, Fusion.TOWER.get(), Direction.SOUTH);
    towerBank = bank(TOWER.west(), Ic2Blocks.MFSU, 700000);
    water = FusionTests.tank(h, tower.getBlockPos().below());
    heavy = FusionTests.tank(h, tower.getBlockPos().above());
    FactoryTest.eject(heavy.owner().upgradeSlot, Direction.EAST);
    h.setBlock(CELL, Ic2Blocks.ELECTROLYZER);
    cell = h.getBlockEntity(CELL, TileEntityElectrolyzer.class);
    gas = FusionTests.tank(h, cell.getBlockPos().below());
    oxygen = FusionTests.tank(h, cell.getBlockPos().above());
    cellPower = cell.getComponent(Energy.class);
    cellBank = bank(CELL.east(), Ic2Blocks.CESU, 300000);
    cell.getComponent(Fluids.class)
        .getFluidTank("input")
        .fillMbUnchecked(
            Ic2FluidStack.create(net.minecraft.world.level.material.Fluids.WATER, 160), false);
    bench = FusionTests.machine(h, CELL.below().south(), Fusion.BENCH.get(), Direction.SOUTH);
    benchBank = bank(CELL.below().south(2), Ic2Blocks.BATBOX, 30000);
    bench.setItem(1, new ItemStack(Fusion.EMPTY.get(), 40));
  }

  TileEntityElectricBlock bank(BlockPos wire, Block block, int charge) {
    h.setBlock(wire, Ic2Blocks.GLASS_FIBRE_CABLE);
    h.setBlock(wire.above(), block);
    var bank = h.getBlockEntity(wire.above(), TileEntityElectricBlock.class);
    bank.energy.addEnergy(charge);
    return bank;
  }

  TileEntityNuclearReactorElectric reactor(BlockPos pos) {
    h.setBlock(pos, Ic2Blocks.NUCLEAR_REACTOR);
    h.setBlock(pos.below(), Ic2Blocks.MFSU);
    return h.getBlockEntity(pos, TileEntityNuclearReactorElectric.class);
  }

  double battery(BlockPos reactor) {
    return h.getBlockEntity(reactor.below(), TileEntityElectricMFSU.class).energy.getEnergy();
  }

  void rod(TileEntityNuclearReactorElectric r, int x, int y, Item item) {
    r.reactorSlot.put(x, y, new ItemStack(item));
  }

  void step() {
    long t = h.getTick();
    if (t % 10000 < 10)
      System.out.println(
          "CYCLE_PROGRESS "
              + t
              + " start="
              + started
              + " heat="
              + breeder.getHeat()
              + " bred="
              + bred
              + " boxes="
              + boxes
              + " ignition="
              + ignition
              + " empty="
              + ring.m().getItem(2).getCount()
              + " water="
              + water.contents().getFluidAmount());
    if (started < 0 && canner.outputSlot.get(0).is(Ic2Items.LITHIUM_FUEL_ROD)) {
      var lithium = canner.outputSlot.get(0).split(1);
      h.assertValueEqual(
          ((AbstractDamageableReactorComponent) lithium.getItem()).getUse(lithium),
          0,
          "newly canned rod");
      // IC2 staggers new reactors randomly. Match their tick phase for a fuel-for-fuel comparison.
      control.updateTicker = breeder.updateTicker;
      breeder.reactorSlot.put(1, 0, lithium);
      rod(breeder, 0, 0, Ic2Items.URANIUM_FUEL_ROD);
      rod(breeder, 2, 0, Ic2Items.URANIUM_FUEL_ROD);
      rod(control, 0, 0, Ic2Items.URANIUM_FUEL_ROD);
      rod(control, 1, 0, Ic2Items.URANIUM_FUEL_ROD);
      rod(control, 0, 1, Ic2Items.ADVANCED_HEAT_VENT);
      rod(control, 1, 1, Ic2Items.ADVANCED_HEAT_VENT);
      h.setBlock(BREEDER.above(), Blocks.REDSTONE_BLOCK);
      h.setBlock(CONTROL.above(), Blocks.REDSTONE_BLOCK);
      started = t;
    }
    if (!cooling && breeder.getHeat() >= 3000) {
      rod(breeder, 0, 1, Ic2Items.ADVANCED_HEAT_VENT);
      rod(breeder, 2, 1, Ic2Items.ADVANCED_HEAT_VENT);
      cooling = true;
    }
    if (started >= 0 && bred < 0 && breeder.getItemAt(1, 0).is(Ic2Items.TRITIUM_FUEL_ROD)) {
      bred = t;
      var uranium = (AbstractDamageableReactorComponent) Ic2Items.URANIUM_FUEL_ROD;
      int wear = uranium.getUse(breeder.getItemAt(0, 0));
      h.assertValueEqual(uranium.getUse(control.getItemAt(0, 0)), wear, "equal first rod wear");
      h.assertValueEqual(uranium.getUse(control.getItemAt(1, 0)), wear, "equal second rod wear");
      bench.setItem(0, breeder.getItemAt(1, 0).split(1));
      h.setBlock(BREEDER.above(), Blocks.AIR);
      h.setBlock(CONTROL.above(), Blocks.AIR);
      System.out.println(
          "CYCLE_BRED tick="
              + bred
              + " started="
              + started
              + " hull="
              + breeder.getHeat()
              + " uraniumWear="
              + ((AbstractDamageableReactorComponent) Ic2Items.URANIUM_FUEL_ROD)
                  .getUse(breeder.getItemAt(0, 0)));
    }
    if (bred >= 0 && t >= bred + 40 && fissionEU == 0) {
      fissionEU = battery(BREEDER);
      controlEU = battery(CONTROL);
    }
    if (feedWater < 40000 && water.contents().getFluidAmount() < 1000) {
      water.put(Ic2Fluids.DISTILLED_WATER.still(), 1000);
      feedWater += 1000;
    }
    if (!fedHydrogen && gas.contents().getFluidAmount() == 104) {
      gas.take(104);
      ring.gas().put(Ic2Fluids.HYDROGEN.still(), 104);
      fedHydrogen = true;
    }
    if (boxes == 0 && bench.getItem(2).getCount() == 40) {
      var batch = bench.removeItem(2, 40);
      boxes = batch.getCount();
      ring.m().setItem(0, batch);
      h.assertTrue(bench.getItem(3).is(Ic2Items.FUEL_ROD), "rod shell recovered");
      ring.m().reactor.testRing();
      trialStarted = true;
    }
    if (trialStarted && ignition < 0 && !ring.m().reactor.active()) {
      ring.m().reactor.toggle();
      h.assertTrue(ring.m().reactor.active(), "physical return, ignition");
      ignition = t;
    }
    if (ignition >= 0
        && endBurn < 0
        && ring.m().getItem(2).getCount() == 40
        && !ring.m().reactor.active()) endBurn = t;
    if (endBurn >= 0 && t >= endBurn + 800) {
      double gross = loads[0].energy.getEnergy() + loads[1].energy.getEnergy();
      double desk = 1500000 - supply.energy.getEnergy() - (262144 - ring.m().getDemandedEnergy());
      double concentration = 700000 - towerBank.energy.getEnergy() - (262144 - tower.getDemandedEnergy());
      double prepare = 30000 - benchBank.energy.getEnergy() - (262144 - bench.getDemandedEnergy());
      double can = 10000 - canBank.energy.getEnergy() - canPower.getEnergy();
      double electro = 300000 - cellBank.energy.getEnergy() - cellPower.getEnergy();
      for (int i = 0; i < 2; i++) {
        var turbine =
            h.getBlockEntity(
                FactoryTest.BOILER.below().east(i),
                ic2.core.block.kineticgenerator.tileentity.TileEntitySteamKineticGenerator.class);
        var rotor = turbine.turbineSlot.get(0);
        System.out.println(
            "CYCLE_TURBINE stage="
                + (i + 1)
                + " damage="
                + rotor.getDamageValue()
                + " max="
                + rotor.getMaxDamage());
      }
      h.assertTrue(
          gross > 12000000
              && desk == 949024
              && can > 0
              && electro > 256000
              && concentration == 320000
              && prepare == 13440
              && fissionEU > 0
              && controlEU > fissionEU,
          "full delivery and metered costs: "
              + gross
              + " desk="
              + desk
              + " fission="
              + fissionEU
              + " control="
              + controlEU);
      System.out.println(
          "CYCLE_ACCOUNT tick="
              + t
              + " cannerEU="
              + can
              + " towerEU="
              + concentration
              + " electroEU="
              + electro
              + " benchEU="
              + prepare
              + " consoleEU="
              + desk
              + " load1="
              + loads[0].energy.getEnergy()
              + " load2="
              + loads[1].energy.getEnergy()
              + " fissionEU="
              + fissionEU
              + " referenceEU="
              + controlEU
              + " oxygenMb="
              + oxygen.contents().getFluidAmount()
              + " hydrogenLeft="
              + ring.gas().contents().getFluidAmount()
              + " boxes="
              + boxes
              + " ignition="
              + ignition
              + " endBurn="
              + endBurn
              + " distilledMb="
              + feedWater
              + " netEU="
              + (gross - desk - can - electro - prepare - concentration));
      h.succeed();
      return;
    }
    h.runAfterDelay(10, this::step);
  }
}
