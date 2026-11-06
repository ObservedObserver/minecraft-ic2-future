package dev.ic2.infrastructure.boring;

import dev.ic2.infrastructure.Infrastructure;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record BoringInput(int action) implements CustomPacketPayload {
  public static final Type<BoringInput> TYPE = new Type<>(Infrastructure.id("boring_input"));
  public static final StreamCodec<RegistryFriendlyByteBuf, BoringInput> CODEC =
      StreamCodec.of((buf, p) -> buf.writeByte(p.action), buf -> new BoringInput(buf.readByte()));

  @Override
  public Type<BoringInput> type() {
    return TYPE;
  }

  public static void handle(BoringInput packet, IPayloadContext ctx) {
    var p = ctx.player();
    if (p.getVehicle() instanceof BoringMachineEntity machine && machine.owns(p)) {
      if (packet.action == 2) machine.open(p);
      else if (packet.action == 3) machine.stopDriving();
      else if (packet.action == 4) machine.toggleAutomatic(p);
      else if (packet.action >= -1 && packet.action <= 1) machine.input(p, packet.action);
    }
  }
}
