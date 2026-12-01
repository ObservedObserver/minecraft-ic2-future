package dev.ic2.fusion;

import ic2.api.recipe.Recipes;
import ic2.core.ref.Ic2Fluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.storage.*;

public final class Reactor {
  static final int START_EU = 180000, TEST_EU = 1024, REDLINE = 32000, BOX_UNITS = 2400;
  private final PlantMachine machine;
  private int rate = 1, fuel, heat, trial, trialWater;
  private boolean tested, burning, owesBox;
  private long delivered;
  private Component lastStop = PlantMachine.msg("no_stop");
  double receivedEU;
  private int inputPerSecond, returnPerSecond, drawnCold, lastCold, sampleTicks;
  private ic2.core.block.machine.tileentity.TileEntityTank lastTank;

  void sampleMeters() {
    if (++sampleTicks < 20) return;
    sampleTicks = 0;
    inputPerSecond = (int) Math.round(receivedEU);
    receivedEU = 0;
    var cold = tank(2, 9);
    int level =
        cold != null && PlantTanks.supplies(cold, Ic2Fluids.COOLANT.still(), 1)
            ? cold.contents().getFluidAmount()
            : 0;
    returnPerSecond =
        cold == null || cold.owner() != lastTank ? 0 : Math.max(0, level - lastCold + drawnCold);
    lastTank = cold == null ? null : cold.owner();
    lastCold = level;
    drawnCold = 0;
  }

  public ConsoleReading reading(int id) {
    int phase = burning ? 3 : trial > 0 ? 1 : heat >= REDLINE / 2 ? 4 : tested ? 2 : 0;
    return new ConsoleReading(
        id,
        phase,
        machine.storedEU(),
        inputPerSecond,
        returnPerSecond,
        heat,
        rate * 25,
        fuel,
        machine.getItem(PlantMachine.IN).getCount(),
        Integer.bitCount(mask),
        (int) pulse.stored(),
        machine.status,
        lastStop);
  }

  void inspect() {
    if (!active()) {
      var problem = Ring.problem(machine.world(), machine.getBlockPos(), machine.front());
      machine.status =
          problem != null
              ? problem
              : PlantMachine.msg(
                  heat >= REDLINE / 2 ? "cool_down" : tested ? "ready" : "need_test");
    }
  }

  private final PulseBuffer pulse = new PulseBuffer();
  private int mask;
  private boolean signalKnown, lastSignal, lastPermit, stopRequested;

  void sampleSignal() {
    var pos = machine.getBlockPos();
    var left = machine.front().getClockWise();
    boolean permit = machine.world().hasSignal(pos.relative(left), left);
    boolean signal = false;
    if (mask != 0) {
      for (var side : net.minecraft.core.Direction.values()) {
        if (side != left && machine.world().hasSignal(pos.relative(side), side)) {
          signal = true;
          break;
        }
      }
    }
    if (signalKnown) {
      if (signal && !lastSignal) requestPulse();
      if (permit && !lastPermit && !active()) toggle();
      if (!permit && lastPermit && burning) stopRequested = true;
    }
    lastPermit = permit;
    lastSignal = signal;
    signalKnown = true;
  }

  void requestPulse() {
    if (mask == 0) return;
    pulse.request();
    status("armed");
    machine.setChanged();
  }

  double offered() {
    return pulse.offered(machine.world().getGameTime());
  }

  void draw(double eu) {
    pulse.draw(eu, machine.world().getGameTime());
    machine.setChanged();
  }

  Reactor(PlantMachine machine) {
    this.machine = machine;
  }

  private BlockPos at(int col, int height, int row) {
    return Ring.at(machine.getBlockPos(), machine.front(), col, height, row);
  }

  private PlantTanks tank(int col, int row) {
    return PlantTanks.at(machine.world(), at(col, 2, row));
  }

  boolean burning() {
    return burning;
  }

  public boolean active() {
    return burning || trial > 0;
  }

  void unloaded() {
    if (active()) lastStop = PlantMachine.msg("reloaded");
    pause();
  }

  void pause() {
    burning = false;
    trial = 0;
    pulse.interrupt();
    signalKnown = false;
    stopRequested = false;
  }

  private void status(String key, Object... args) {
    machine.status = PlantMachine.msg(key, args);
  }

  private boolean validRing() {
    var issue = Ring.problem(machine.world(), machine.getBlockPos(), machine.front());
    if (issue == null) {
      int next = Ring.recoveryMask(machine.world(), machine.getBlockPos(), machine.front());
      if (next == mask) return true;
      if (active()) lastStop = PlantMachine.msg("modified");
      mask = next;
      pause();
      tested = false;
      status("modified");
      machine.setChanged();
      return heat == 0;
    }
    if (active()) lastStop = issue;
    machine.status = issue;
    pause();
    tested = false;
    machine.setChanged();
    return false;
  }

  public void setNextRate() {
    rate = rate == 4 ? 1 : rate * 2;
    status("rate", rate * 25);
    machine.setChanged();
  }

  public void testRing() {
    if (active() || !validRing()) return;
    if (heat >= Math.max(1, huPerMb())) {
      status("cool_down");
      return;
    }
    if (!machine.powered(TEST_EU)) {
      status("power", TEST_EU);
      return;
    }
    var cold = tank(2, 9);
    var hot = tank(6, 9);
    var gas = tank(4, 10);
    if (!PlantTanks.supplies(gas, Ic2Fluids.HYDROGEN.still(), 100)) {
      status("hydrogen");
      return;
    }
    if (!PlantTanks.supplies(cold, Ic2Fluids.COOLANT.still(), 10)) {
      status("coolant");
      return;
    }
    if (!PlantTanks.accepts(hot, Ic2Fluids.HOT_COOLANT.still(), 10)) {
      status("return");
      return;
    }
    gas.take(100);
    cold.take(10);
    drawnCold += 10;
    hot.put(Ic2Fluids.HOT_COOLANT.still(), 10);
    machine.spend(TEST_EU);
    trialWater = cold.contents().getFluidAmount();
    trial = 1;
    tested = false;
    status("testing");
  }

  public void toggle() {
    if (burning) {
      pause();
      status("stopped");
      lastStop = machine.status;
      machine.setChanged();
      return;
    }
    if (trial > 0 || !validRing()) return;
    if (!tested) {
      status("need_test");
      return;
    }
    if (heat >= REDLINE / 2) {
      status("cool_down");
      return;
    }
    if (!canFeed()) return;
    if (!machine.powered(START_EU + 80)) {
      status("power", START_EU + 80);
      return;
    }
    if (!PlantTanks.supplies(tank(2, 9), Ic2Fluids.COOLANT.still(), 1)) {
      status("coolant");
      return;
    }
    if (!PlantTanks.accepts(tank(6, 9), Ic2Fluids.HOT_COOLANT.still(), 1)) {
      status("return");
      return;
    }
    machine.spend(START_EU);
    burning = true;
    status("started");
  }

  private boolean canFeed() {
    if (fuel > 0) return true;
    if (owesBox || !machine.room(PlantMachine.OUT, Fusion.EMPTY.get())) {
      status("outputs");
      return false;
    }
    if (!machine.getItem(PlantMachine.IN).is(Fusion.FUEL.get())) {
      status("fuel");
      return false;
    }
    return true;
  }

  public void step() {
    if (owesBox && machine.room(PlantMachine.OUT, Fusion.EMPTY.get())) {
      machine.add(PlantMachine.OUT, Fusion.EMPTY.get());
      owesBox = false;
      machine.setChanged();
    }
    if (!active() && heat == 0) return;
    if (!active() && heat < huPerMb()) {
      heat = 0;
      machine.setChanged();
      return;
    }
    if (!validRing()) return;
    if (trial > 0) {
      if (trial <= 4) glow(trial - 1);
      var cold = tank(2, 9);
      if (trial >= 4 && PlantTanks.supplies(cold, Ic2Fluids.COOLANT.still(), trialWater + 10)) {
        tested = true;
        trial = 0;
        status("ready");
      } else if (++trial > 120) {
        trial = 0;
        status("no_return");
        lastStop = machine.status;
      }
      machine.setChanged();
      return;
    }

    int pulseUnits = 0;
    if (burning) {
      if (!canFeed()) {
        burning = false;
        lastStop = machine.status;
      } else if (!machine.powered(80)) {
        burning = false;
        status("power", 80);
        lastStop = machine.status;
      } else {
        if (fuel == 0) {
          machine.removeItem(PlantMachine.IN, 1);
          fuel = BOX_UNITS;
        }
        int actualRate = heat >= REDLINE / 2 ? 1 : rate;
        int spent = Math.min(fuel, 10 * actualRate);
        fuel -= spent;
        int segments = Integer.bitCount(mask);
        heat += spent * 50 * (4 - segments);
        pulseUnits = spent;
        if (fuel == 0) owesBox = true;
        machine.spend(80);
        glow((int) ((machine.world().getGameTime() / 10) % 4));
        status(actualRate < rate ? "derated" : "running");
      }
    }
    removeHeat();
    if (mask != 0 && pulseUnits > 0)
      pulse.record(pulseUnits, Integer.bitCount(mask), heat < huPerMb());
    if (!burning) pulse.interrupt();
    if (heat >= REDLINE && burning) {
      burning = false;
      if (fuel > 0) owesBox = true;
      fuel = 0;
      pulse.interrupt();
      status("tripped");
      lastStop =
          PlantMachine.msg(
              PlantTanks.supplies(tank(2, 9), Ic2Fluids.COOLANT.still(), 1)
                  ? "trip_hot"
                  : "trip_cold");
    } else if (burning && stopRequested) {
      pause();
      status("permit_off");
      lastStop = machine.status;
    }
    stopRequested = false;
    machine.setChanged();
  }

  private int huPerMb() {
    var recipe =
        Recipes.liquidCooldownManager.getHeatExchangeProperty(Ic2Fluids.HOT_COOLANT.still());
    return recipe == null ? 0 : recipe.huPerMB();
  }

  private void removeHeat() {
    var cold = tank(2, 9);
    var hot = tank(6, 9);
    var coolant = Ic2Fluids.COOLANT.still();
    var product = Ic2Fluids.HOT_COOLANT.still();
    if (!PlantTanks.supplies(cold, coolant, 1) || !PlantTanks.accepts(hot, product, 1)) return;
    int hu = huPerMb();
    if (hu <= 0) return;
    int amount = Math.min(Math.min(heat, 8000) / hu, cold.contents().getFluidAmount());
    amount = Math.min(amount, hot.contents().getCapacity() - hot.contents().getFluidAmount());
    if (amount == 0) return;
    cold.take(amount);
    drawnCold += amount;
    hot.put(product, amount);
    heat -= amount * hu;
    delivered += amount;
  }

  private void glow(int index) {
    var p =
        switch (index) {
          case 0 -> at(4, 2, 1);
          case 1 -> at(7, 2, 4);
          case 2 -> at(4, 2, 7);
          default -> at(1, 2, 4);
        };
    machine
        .world()
        .sendParticles(
            ParticleTypes.END_ROD,
            p.getX() + 0.5,
            p.getY() + 0.5,
            p.getZ() + 0.5,
            7,
            0.28,
            0.13,
            0.28,
            0.01);
  }

  public Component readout() {
    return PlantMachine.msg(
            "readout",
            rate * 25,
            machine.getItem(PlantMachine.IN).getCount(),
            fuel / (20 * rate),
            heat,
            delivered)
        .append(
            mask == 0
                ? Component.empty()
                : PlantMachine.msg(
                    "pulse", Integer.bitCount(mask), (int) pulse.stored(), pulse.secondsLeft()));
  }

  void save(ValueOutput out) {
    pulse.save(out);
    out.store("LastStop", net.minecraft.network.chat.ComponentSerialization.CODEC, lastStop);
    out.putBoolean("WasActive", active());
    out.putInt("Mask", mask);
    out.putInt("Rate", rate);
    out.putInt("Fuel", fuel);
    out.putInt("Heat", heat);
    out.putBoolean("OwesBox", owesBox);
    out.putBoolean("Tested", tested);
    out.putLong("Delivered", delivered);
  }

  void load(ValueInput in) {
    lastStop =
        in.getBooleanOr("WasActive", false)
            ? PlantMachine.msg("reloaded")
            : in.read("LastStop", net.minecraft.network.chat.ComponentSerialization.CODEC)
                .orElse(PlantMachine.msg("no_stop"));
    receivedEU = 0;
    lastTank = null;
    inputPerSecond = returnPerSecond = drawnCold = sampleTicks = 0;
    int savedRate = in.getIntOr("Rate", 1);
    rate = savedRate == 2 || savedRate == 4 ? savedRate : 1;
    fuel = Math.clamp(in.getIntOr("Fuel", 0), 0, BOX_UNITS);
    heat = Math.clamp(in.getIntOr("Heat", 0), 0, REDLINE + 8000);
    owesBox = in.getBooleanOr("OwesBox", false);
    tested = in.getBooleanOr("Tested", false);
    delivered = Math.max(0, in.getLongOr("Delivered", 0));
    pause();
    mask = in.getIntOr("Mask", 0) & 15;
    pulse.load(in);
  }
}
