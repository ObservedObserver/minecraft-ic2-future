package dev.firearms;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;
public record GunFeedback(int kind, int ticks) implements CustomPacketPayload {
    public static final Type<GunFeedback> TYPE = new Type<>(Firearms.id("feedback"));
    public static final StreamCodec<RegistryFriendlyByteBuf,GunFeedback> CODEC = StreamCodec.of((b,p) -> {b.writeByte(p.kind); b.writeVarInt(p.ticks);},b -> new GunFeedback(b.readByte(),b.readVarInt()));
    public static java.util.function.Consumer<GunFeedback> receiver = p -> {};
    public Type<GunFeedback> type() { return TYPE; }
    public static void handle(GunFeedback p, IPayloadContext ctx) { receiver.accept(p); }
}
