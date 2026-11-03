package ic2.core.block.wireless;

import java.util.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/** Read-only observer after wireless settlement. No chunk queries or energy mutations. */
final class WirelessBeamSync {
  private static final Map<ServerPlayer, WirelessBeamPayload> previous = new WeakHashMap<>();

  static void publish(ServerLevel level, List<TileEntityWirelessPower> nodes) {
    var edges =
        nodes.stream().map(TileEntityWirelessPower::visualBeam).filter(Objects::nonNull).toList();
    for (var player : level.players()) {
      if (!player.connection.hasChannel(WirelessBeamPayload.TYPE)) continue;
      var nearby =
          edges.stream()
              .filter(
                  b ->
                      b.distanceSquared(player.position())
                          <= Math.pow(WirelessBeamPayload.VIEW_DISTANCE + 16, 2))
              .sorted(Comparator.comparingDouble(b -> b.distanceSquared(player.position())))
              .limit(WirelessBeamPayload.MAX_BEAMS)
              .toList();
      // Stable order: player movement must not turn the periodic refresh into a per-tick send.
      nearby = nearby.stream().sorted(Comparator.comparingLong(b -> b.source().asLong())).toList();
      var topology =
          new WirelessBeamPayload(
              level.dimension().identifier(),
              nearby.stream().map(WirelessBeamPayload.Beam::topology).toList());
      var old = previous.put(player, topology);
      if (!topology.equals(old) || (!nearby.isEmpty() && level.getGameTime() % 5 == 0))
        PacketDistributor.sendToPlayer(
            player, new WirelessBeamPayload(level.dimension().identifier(), nearby));
    }
  }
}
