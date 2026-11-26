package dev.firearms;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server-confirmed presentation only; never accepts a target or creates inventory. */
public record ShotVisual(int shooter, Vec3 start, Vec3 end, BlockPos block, int face, int blockState, boolean leftHand, boolean boltAction, int sequence, int seatId, int roundsFired) implements CustomPacketPayload {
    public static final Type<ShotVisual> TYPE=new Type<>(Firearms.id("shot_visual"));
    public static final StreamCodec<RegistryFriendlyByteBuf,ShotVisual> CODEC=StreamCodec.of((b,p)->{
        b.writeVarInt(p.shooter);writeVec(b,p.start);writeVec(b,p.end);b.writeBlockPos(p.block);b.writeByte(p.face);b.writeVarInt(p.blockState);b.writeBoolean(p.leftHand);b.writeBoolean(p.boltAction);b.writeVarInt(p.sequence);b.writeVarInt(p.seatId);b.writeByte(p.roundsFired);
    },b->new ShotVisual(b.readVarInt(),readVec(b),readVec(b),b.readBlockPos(),b.readByte(),b.readVarInt(),b.readBoolean(),b.readBoolean(),b.readVarInt(),b.readVarInt(),b.readUnsignedByte()));
    private static void writeVec(RegistryFriendlyByteBuf b,Vec3 v){b.writeDouble(v.x);b.writeDouble(v.y);b.writeDouble(v.z);}
    private static Vec3 readVec(RegistryFriendlyByteBuf b){return new Vec3(b.readDouble(),b.readDouble(),b.readDouble());}
    public static java.util.function.Consumer<ShotVisual> receiver=p->{};
    @Override public Type<ShotVisual> type(){return TYPE;}
    public static void handle(ShotVisual p,IPayloadContext context){receiver.accept(p);}
}
