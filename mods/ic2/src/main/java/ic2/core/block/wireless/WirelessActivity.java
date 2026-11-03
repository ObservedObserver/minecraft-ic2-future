package ic2.core.block.wireless;

/** Presentation only. Never used by energy accounting or saved to disk. */
public final class WirelessActivity {
  public static final int HOLD_TICKS = 40;
  public static final int FADE_TICKS = 10;
  private String connection = "";
  private long lastTransfer = Long.MIN_VALUE;

  public void clear() {
    connection = "";
    lastTransfer = Long.MIN_VALUE;
  }

  public static boolean available(String status) {
    return status.equals("transmitting") || status.equals("full") || status.equals("no_energy");
  }

  public void update(String connection, String status, boolean transferred, long now) {
    if (!this.connection.equals(connection) || !available(status)) lastTransfer = Long.MIN_VALUE;
    this.connection = connection;
    if (available(status) && transferred) lastTransfer = now;
  }

  public int age(long now) {
    return lastTransfer == Long.MIN_VALUE
        ? HOLD_TICKS + FADE_TICKS
        : (int) Math.clamp(now - lastTransfer, 0, HOLD_TICKS + FADE_TICKS);
  }

  public boolean active(long now) {
    return age(now) < HOLD_TICKS;
  }

  public String display(String rawStatus, long now) {
    return available(rawStatus) && active(now) ? "supplying" : rawStatus;
  }

  /** 1 for two seconds, then smoothstep to 0 over half a second. */
  public static float intensity(double age) {
    double t = Math.clamp((age - HOLD_TICKS) / FADE_TICKS, 0, 1);
    return (float) (1 - t * t * (3 - 2 * t));
  }
}
