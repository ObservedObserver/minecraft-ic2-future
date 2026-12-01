package dev.ic2.fusion;

import net.minecraft.world.level.storage.*;

/**
 * P was measured at 150 EU/t. A full segment earns 0.85 P for 200 ticks. Accrual precedes the
 * output window, so an uncollected pulse never becomes extra boiler heat.
 */
final class PulseBuffer {
  private static final int PER_WINDOW = 25500, MAX_PACKET = 2048;
  private int slices, units;
  private boolean stable = true, requested;
  private double stored, releasedRemaining;
  private long outputTick = Long.MIN_VALUE;
  private double usedThisTick;

  void record(int fuelUnits, int segments, boolean cool) {
    units += fuelUnits * segments;
    stable &= cool;
    if (++slices < 20) return;
    if (stable) {
      stored += Math.max(0, Math.min(segments * PER_WINDOW - stored, units * PER_WINDOW / 800.0));
      if (requested) {
        releasedRemaining = stored;
        requested = false;
      }
    }
    resetWindow();
  }

  void request() {
    requested = true;
  }

  int secondsLeft() {
    return (21 - slices) / 2;
  }

  double stored() {
    return stored;
  }

  double offered(long tick) {
    double budget = MAX_PACKET - (tick == outputTick ? usedThisTick : 0);
    return Math.max(0, Math.min(releasedRemaining, Math.min(stored, budget)));
  }

  void draw(double eu, long tick) {
    if (!Double.isFinite(eu) || eu <= 0) return;
    double paid = Math.min(offered(tick), eu);
    if (outputTick != tick) {
      outputTick = tick;
      usedThisTick = 0;
    }
    usedThisTick += paid;
    stored -= paid;
    releasedRemaining -= paid;
  }

  private void resetWindow() {
    slices = 0;
    units = 0;
    stable = true;
  }

  void interrupt() {
    resetWindow();
    requested = false;
    releasedRemaining = 0;
  }

  void save(ValueOutput out) {
    out.putDouble("PulseEU", stored);
  }

  void load(ValueInput in) {
    interrupt();
    stored = Math.clamp(in.getDoubleOr("PulseEU", 0), 0, 2 * PER_WINDOW);
  }
}
