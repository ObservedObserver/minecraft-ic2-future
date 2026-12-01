package dev.ic2.fusion;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.*;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** A single server sample, including both translated messages and their format arguments. */
public record ConsoleReading(
    int menuId,
    int phase,
    int eu,
    int received,
    int returned,
    int heat,
    int percent,
    int fuel,
    int boxes,
    int segments,
    int pulse,
    Component status,
    Component lastStop)
    implements CustomPacketPayload {
  static final Type<ConsoleReading> TYPE =
      new Type<>(Identifier.fromNamespaceAndPath(Fusion.ID, "panel"));
  static final StreamCodec<RegistryFriendlyByteBuf, ConsoleReading> CODEC =
      StreamCodec.of(
          (b, r) -> {
            for (int n :
                new int[] {
                  r.menuId,
                  r.phase,
                  r.eu,
                  r.received,
                  r.returned,
                  r.heat,
                  r.percent,
                  r.fuel,
                  r.boxes,
                  r.segments,
                  r.pulse
                }) b.writeVarInt(n);
            ComponentSerialization.STREAM_CODEC.encode(b, r.status);
            ComponentSerialization.STREAM_CODEC.encode(b, r.lastStop);
          },
          b ->
              new ConsoleReading(
                  b.readVarInt(),
                  b.readVarInt(),
                  b.readVarInt(),
                  b.readVarInt(),
                  b.readVarInt(),
                  b.readVarInt(),
                  b.readVarInt(),
                  b.readVarInt(),
                  b.readVarInt(),
                  b.readVarInt(),
                  b.readVarInt(),
                  ComponentSerialization.STREAM_CODEC.decode(b),
                  ComponentSerialization.STREAM_CODEC.decode(b)));

  public Type<ConsoleReading> type() {
    return TYPE;
  }
}
