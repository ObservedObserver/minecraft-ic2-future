package ic2.core.uu;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.item.ItemStack;

/** Client tooltip data for the current connection, separate from the replication graph. */
public final class UuClientValues {
  private static Map<LeanItemStack, Double> values = Map.of();

  private UuClientValues() {}

  public static void receive(UuValuesPayload payload) {
    Map<LeanItemStack, Double> received = new HashMap<>();
    for (var value : payload.values()) {
      received.put(new LeanItemStack(value.pattern(), 1), value.buckets());
    }
    values = received;
  }

  public static double getInBuckets(ItemStack pattern) {
    return values.getOrDefault(new LeanItemStack(pattern, 1), Double.NaN);
  }

  public static void clear() {
    values = Map.of();
  }
}
