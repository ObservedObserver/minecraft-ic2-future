package dev.ic2.fusion;

import ic2.api.energy.tile.*;
import net.minecraft.core.*;
import net.minecraft.world.level.block.state.BlockState;

/** Only the panel's right-hand face exports EU. Its other faces take coil/startup power. */
public final class FusionConsole extends PlantMachine implements IEnergySource {
  FusionConsole(BlockPos pos, BlockState state) {
    super(pos, state);
  }

  public boolean acceptsEnergyFrom(IEnergyEmitter source, Direction side) {
    return side != front().getCounterClockWise();
  }

  public boolean emitsEnergyTo(IEnergyAcceptor sink, Direction side) {
    return side == front().getCounterClockWise();
  }

  public int getSourceTier() {
    return 4;
  }

  public double getOfferedEnergy() {
    return level != null && !level.isClientSide() ? reactor.offered() : 0;
  }

  public void drawEnergy(double amount) {
    reactor.draw(amount);
  }
}
