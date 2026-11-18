package dev.firearms;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record MountedShot(int seatId) implements CustomPacketPayload {
    public static final Type<MountedShot> TYPE = new Type<>(Firearms.id("mounted_shot"));
    public static final StreamCodec<RegistryFriendlyByteBuf,MountedShot> CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT,MountedShot::seatId,MountedShot::new);
    @Override public Type<MountedShot> type() { return TYPE; }
    public static void handle(MountedShot shot, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && player.getVehicle() instanceof GunnerSeat seat
                && seat.getId()==shot.seatId) seat.shoot(player);
    }
}
