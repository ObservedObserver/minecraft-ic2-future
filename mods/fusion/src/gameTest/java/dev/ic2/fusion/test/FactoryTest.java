package dev.ic2.fusion.test;

import dev.ic2.fusion.*;
import ic2.core.block.invslot.InvSlotUpgrade;
import ic2.core.block.kineticgenerator.tileentity.TileEntitySteamKineticGenerator;
import ic2.core.block.machine.tileentity.*;
import ic2.core.block.tileentity.Ic2TileEntityBlock;
import ic2.core.block.wiring.tileentity.TileEntityElectricMFSU;
import ic2.core.fluid.Ic2FluidStack;
import ic2.core.ref.*;
import ic2.core.util.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;

final class FactoryTest {
  static final BlockPos BOILER = new BlockPos(10, 4, 13);

  static void face(GameTestHelper h, BlockPos p, Block block, Direction dir) {
    h.setBlock(p, block.defaultBlockState().setValue(Ic2TileEntityBlock.anyFacingProperty, dir));
  }

  static void upgrade(InvSlotUpgrade slot, int n, Item item, Direction dir) {
    var stack = new ItemStack(item);
    var tag = new CompoundTag();
    tag.putByte("dir", (byte) (java.util.Arrays.asList(Util.ALL_DIRS).indexOf(dir) + 1));
    StackUtil.setTag(stack, tag);
    slot.put(n, stack);
  }

  static void eject(InvSlotUpgrade slot, Direction dir) {
    upgrade(slot, 0, Ic2Items.FLUID_EJECTOR_UPGRADE, dir);
  }

  static void exchanger(GameTestHelper h, BlockPos p, Direction face, Direction pull) {
    face(h, p, Ic2Blocks.LIQUID_HEAT_EXCHANGER, face);
    var ex = h.getBlockEntity(p, TileEntityLiquidHeatExchanger.class);
    for (int i = 0; i < 10; i++)
      ex.heatexchangerslots.put(i, new ItemStack(Ic2Items.HEAT_CONDUCTOR));
    eject(ex.upgradeSlot, Direction.UP);
    upgrade(ex.upgradeSlot, 1, Ic2Items.FLUID_PULLING_UPGRADE, pull);
  }

  static FusionTests.Rig base(GameTestHelper h) {
    var rig = FusionTests.rig(h, Direction.SOUTH);
    rig.m().setItem(0, new ItemStack(Fusion.FUEL.get(), 8));
    coldReturn(h);
    return rig;
  }

  static void coldReturn(GameTestHelper h) {
    exchanger(h, new BlockPos(10, 4, 12), Direction.SOUTH, Direction.WEST);
    for (int x = 5; x <= 10; x++) {
      var p = new BlockPos(x, 5, 12);
      h.setBlock(p, Ic2Blocks.TANK);
      eject(
          h.getBlockEntity(p, TileEntityTank.class).upgradeSlot,
          x == 5 ? Direction.DOWN : Direction.WEST);
    }
  }

  static TileEntityElectricMFSU[] steamTrain(GameTestHelper h) {
    exchanger(h, new BlockPos(9, 4, 13), Direction.EAST, Direction.NORTH);
    var returnPos = new BlockPos(9, 5, 13);
    h.setBlock(returnPos, Ic2Blocks.TANK);
    eject(h.getBlockEntity(returnPos, TileEntityTank.class).upgradeSlot, Direction.NORTH);
    h.setBlock(BOILER, Ic2Blocks.STEAM_GENERATOR);
    var boiler = h.getBlockEntity(BOILER, TileEntitySteamGenerator.class);
    boiler.onNetworkEvent(null, 1);
    boiler.onNetworkEvent(null, 2220);
    boiler.waterTank.fillMb(Ic2FluidStack.create(Ic2Fluids.DISTILLED_WATER.still(), 200), false);
    var loads = new TileEntityElectricMFSU[2];
    for (int i = 0; i < 2; i++) {
      var p = BOILER.below().east(i);
      face(h, p, Ic2Blocks.STEAM_KINETIC_GENERATOR, Direction.SOUTH);
      var turbine = h.getBlockEntity(p, TileEntitySteamKineticGenerator.class);
      turbine.turbineSlot.put(0, new ItemStack(Ic2Items.STEAM_TURBINE));
      eject(turbine.upgradeSlot, i == 0 ? Direction.UP : Direction.WEST);
      face(h, p.south(), Ic2Blocks.KINETIC_GENERATOR, Direction.NORTH);
      face(h, p.south(2), Ic2Blocks.MFSU, Direction.SOUTH);
      loads[i] = h.getBlockEntity(p.south(2), TileEntityElectricMFSU.class);
    }
    var condenser = BOILER.east();
    h.setBlock(condenser, Ic2Blocks.CONDENSER);
    eject(h.getBlockEntity(condenser, TileEntityCondenser.class).upgradeSlot, Direction.WEST);
    return loads;
  }

  static void steam(GameTestHelper h) {
    var rig = base(h);
    var loads = steamTrain(h);
    var boiler = h.getBlockEntity(BOILER, TileEntitySteamGenerator.class);
    rig.m().reactor.testRing();
    h.runAtTickTime(
        500,
        () -> {
          rig.m().reactor.toggle();
          h.assertTrue(
              rig.m().reactor.active(),
              "physical trial return followed by ignition: " + rig.m().reactor.readout());
        });
    // Independent coil supply; the turbine output batteries remain on isolated lines.
    var supplyPos = new BlockPos(6, 5, 13);
    h.setBlock(supplyPos, Ic2Blocks.MFSU);
    h.setBlock(supplyPos.below(), Ic2Blocks.GLASS_FIBRE_CABLE);
    h.setBlock(supplyPos.below().north(), Ic2Blocks.GLASS_FIBRE_CABLE);
    h.getBlockEntity(supplyPos, TileEntityElectricMFSU.class).energy.addEnergy(240000);
    for (int time : new int[] {4500, 8500, 12500, 16500})
      h.runAtTickTime(
          time,
          () -> {
            var tag = rig.m().saveWithFullMetadata(h.getLevel().registryAccess());
            System.out.println(
                "FUSION_SAMPLE tick="
                    + time
                    + " desk="
                    + tag.getDoubleOr("EU", 0)
                    + " supply="
                    + h.getBlockEntity(supplyPos, TileEntityElectricMFSU.class).energy.getEnergy()
                    + " active="
                    + rig.m().reactor.active()
                    + " heat="
                    + tag.getIntOr("Heat", 0)
                    + " cold="
                    + rig.cold().contents().getFluidAmount()
                    + " hot="
                    + rig.hot().contents().getFluidAmount()
                    + " water="
                    + boiler.waterTank.getFluidAmount()
                    + " heatInput="
                    + boiler.getHeatInput());
          });
    double[] baseline = {0};
    h.runAtTickTime(
        4500, () -> baseline[0] = loads[0].energy.getEnergy() + loads[1].energy.getEnergy());
    h.runAtTickTime(
        16500,
        () -> {
          double total = loads[0].energy.getEnergy() + loads[1].energy.getEnergy();
          h.assertTrue(
              loads[0].energy.getEnergy() > 0 && loads[1].energy.getEnergy() > 0,
              "both loads charged: " + total);
          h.assertTrue(
              total - baseline[0] > 1_750_000 && rig.m().reactor.active(),
              "sustained ten-minute EU delivery");
          System.out.println(
              "FUSION_STEAM first="
                  + loads[0].energy.getEnergy()
                  + " second="
                  + loads[1].energy.getEnergy()
                  + " EU; last12000ticks="
                  + (total - baseline[0])
                  + " EU");
          h.succeed();
        });
  }

  static void steel(GameTestHelper h) {
    var rig = base(h);
    face(h, BOILER, Ic2Blocks.BLAST_FURNACE, Direction.NORTH);
    var furnace = h.getBlockEntity(BOILER, TileEntityBlastFurnace.class);
    furnace.inputSlot.put(0, new ItemStack(Items.IRON_INGOT));
    furnace.fluidTank.fillMb(Ic2FluidStack.create(Ic2Fluids.OXYGEN.still(), 6000), false);
    rig.m().reactor.testRing();
    h.runAtTickTime(500, () -> rig.m().reactor.toggle());
    h.succeedWhen(
        () ->
            h.assertTrue(
                furnace.outputSlot.get(0).is(Ic2Items.STEEL_INGOT), "steel from supplied heat"));
  }
}
