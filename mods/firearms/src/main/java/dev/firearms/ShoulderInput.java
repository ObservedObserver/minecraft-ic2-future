package dev.firearms;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Camera intent only. The server reconstructs the origin, obstruction and target. */
public record ShoulderInput(int sequence,boolean aiming,float blend,float yaw,float pitch) implements CustomPacketPayload {
    public static final Type<ShoulderInput> TYPE=new Type<>(Firearms.id("shoulder_input"));
    public static final StreamCodec<RegistryFriendlyByteBuf,ShoulderInput> CODEC=StreamCodec.of((b,p)->{
        b.writeVarInt(p.sequence);b.writeBoolean(p.aiming);b.writeFloat(p.blend);b.writeFloat(p.yaw);b.writeFloat(p.pitch);
    },b->new ShoulderInput(b.readVarInt(),b.readBoolean(),b.readFloat(),b.readFloat(),b.readFloat()));
    @Override public Type<ShoulderInput> type(){return TYPE;}
    public static void handle(ShoulderInput p,IPayloadContext context) {
        if(context.player() instanceof ServerPlayer player) GunService.fireShoulder(player,p);
    }
}
