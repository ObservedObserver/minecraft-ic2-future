package dev.ic2.fusion;

import ic2.core.block.comp.Fluids;
import ic2.core.block.machine.tileentity.TileEntityTank;
import ic2.core.fluid.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;

/**
 * A standard IC2 tank is the buffer on each side of the process. Only these local, passive
 * inventories participate, so checking all ports before committing is atomic on the server tick.
 */
public record PlantTanks(TileEntityTank owner, Ic2FluidTank contents) {
  public static PlantTanks at(Level level, BlockPos pos) {
    if (!level.hasChunkAt(pos) || !(level.getBlockEntity(pos) instanceof TileEntityTank tank))
      return null;
    return new PlantTanks(tank, tank.getComponent(Fluids.class).getFluidTank("fluid"));
  }

  static boolean supplies(PlantTanks tank, Fluid fluid, int amount) {
    return tank != null
        && tank.contents.hasExactFluid(fluid)
        && tank.contents.getFluidAmount() >= amount;
  }

  static boolean accepts(PlantTanks tank, Fluid fluid, int amount) {
    return tank != null
        && (tank.contents.isEmpty() || tank.contents.hasExactFluid(fluid))
        && tank.contents.getCapacity() - tank.contents.getFluidAmount() >= amount;
  }

  public void take(int amount) {
    contents.drainMbUnchecked(amount, false);
    owner.setChanged();
  }

  public void put(Fluid fluid, int amount) {
    contents.fillMbUnchecked(Ic2FluidStack.create(fluid, amount), false);
    owner.setChanged();
  }
}
