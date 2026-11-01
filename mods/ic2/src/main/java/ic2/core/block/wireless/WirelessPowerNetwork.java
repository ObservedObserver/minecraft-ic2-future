package ic2.core.block.wireless;

import java.util.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/** Runs after the local energy grid. Wireless receipts cannot re-enter that grid this tick. */
public final class WirelessPowerNetwork {
  private static final Map<Level, Set<TileEntityWirelessPower>> nodes = new WeakHashMap<>();

  private WirelessPowerNetwork() {}

  public static void add(TileEntityWirelessPower node) {
    nodes
        .computeIfAbsent(node.getLevel(), l -> Collections.newSetFromMap(new WeakHashMap<>()))
        .add(node);
  }

  public static void remove(TileEntityWirelessPower node) {
    var set = nodes.get(node.getLevel());
    if (set != null) {
      set.remove(node);
      if (set.isEmpty()) nodes.remove(node.getLevel());
    }
  }

  public static void tick(Level level) {
    if (!(level instanceof ServerLevel server)) return;
    var set = nodes.get(level);
    if (set == null) return;
    var live = new ArrayList<>(set);
    for (var node : live) node.beginWirelessTick();
    // TX and RX roles are disjoint and each endpoint has exactly one reciprocal partner.
    for (var node : live) if (!node.receiver && node.isTicking(server)) node.transfer();
    for (var node : live) node.finishWirelessTick();
  }
}
