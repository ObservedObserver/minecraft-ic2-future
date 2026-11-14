package dev.firearms;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;
/** Sequence and rounds acknowledge presentation prediction, never client-owned damage. */
public record GunFeedback(int kind, int ticks, int sequence, int rounds, int magazineCapacity) implements CustomPacketPayload {
    public GunFeedback(int kind,int ticks,int sequence,int rounds){this(kind,ticks,sequence,rounds,0);}
    public GunFeedback(int kind,int ticks){this(kind,ticks,-1,-1);}
    public static final Type<GunFeedback> TYPE = new Type<>(Firearms.id("feedback"));
    public static final StreamCodec<RegistryFriendlyByteBuf,GunFeedback> CODEC = StreamCodec.of((b,p) -> {b.writeByte(p.kind);b.writeVarInt(p.ticks);b.writeVarInt(p.sequence);b.writeVarInt(p.rounds);b.writeVarInt(p.magazineCapacity);},b -> new GunFeedback(b.readByte(),b.readVarInt(),b.readVarInt(),b.readVarInt(),b.readVarInt()));
    public static java.util.function.Consumer<GunFeedback> receiver = p -> {};
    public Type<GunFeedback> type() { return TYPE; }
    public static void handle(GunFeedback p, IPayloadContext ctx) { receiver.accept(p); }
}
