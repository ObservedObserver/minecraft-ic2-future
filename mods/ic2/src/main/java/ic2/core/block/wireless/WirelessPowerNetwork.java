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
    var live = set == null ? List.<TileEntityWirelessPower>of() : new ArrayList<>(set);
    tickNodes(server, live);
  }

  public static void tickNodes(ServerLevel server, List<TileEntityWirelessPower> nodes) {
    var live = nodes.stream().filter(n -> n.isTicking(server)).toList();
    var snapshots = new IdentityHashMap<TileEntityWirelessPower, Double>();
    for (var node : live) {
      node.beginWirelessTick();
      snapshots.put(node, node.stored);
    }
    // Unique reciprocal input/output edges make the snapshot reservations independent.
    for (var node : live) node.transfer(snapshots);
    for (var node : live) node.finishWirelessTick();
    WirelessBeamSync.publish(server, live);
  }
}
