package ic2.core.uu;

import ic2.core.IC2;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

/** The server's finite UU values, in the units used by the tooltip. */
public record UuValuesPayload(List<Value> values) implements CustomPacketPayload {
  public static final Type<UuValuesPayload> TYPE = new Type<>(IC2.getIdentifier("uu_values"));
  public static final StreamCodec<RegistryFriendlyByteBuf, UuValuesPayload> CODEC =
      Value.CODEC.apply(ByteBufCodecs.list()).map(UuValuesPayload::new, UuValuesPayload::values);

  public UuValuesPayload {
    values = List.copyOf(values);
  }

  public static UuValuesPayload snapshot() {
    List<Value> values = new ArrayList<>();
    var entries = UuGraph.iterator();
    while (entries.hasNext()) {
      var entry = entries.next();
      double buckets = UuIndex.toBuckets(entry.getValue());
      if (Double.isFinite(buckets) && !entry.getKey().isEmpty()) {
        values.add(new Value(entry.getKey(), buckets));
      }
    }
    return new UuValuesPayload(values);
  }

  @Override
  public Type<UuValuesPayload> type() {
    return TYPE;
  }

  public record Value(ItemStack pattern, double buckets) {
    static final StreamCodec<RegistryFriendlyByteBuf, Value> CODEC =
        StreamCodec.composite(
            ItemStack.STREAM_CODEC,
            Value::pattern,
            ByteBufCodecs.DOUBLE,
            Value::buckets,
            Value::new);
  }
}
