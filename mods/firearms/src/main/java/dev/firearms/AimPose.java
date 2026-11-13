package dev.firearms;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Short-lived third-person pose, with no inventory or combat authority. */
public record AimPose(int entityId,boolean aiming) implements CustomPacketPayload {
    public static final Type<AimPose> TYPE=new Type<>(Firearms.id("aim_pose"));
    public static final StreamCodec<RegistryFriendlyByteBuf,AimPose> CODEC=StreamCodec.of((b,p)->{
        b.writeVarInt(p.entityId);b.writeBoolean(p.aiming);
    },b->new AimPose(b.readVarInt(),b.readBoolean()));
    public static java.util.function.Consumer<AimPose> receiver=p->{};
    @Override public Type<AimPose> type(){return TYPE;}
    public static void handle(AimPose p,IPayloadContext context){receiver.accept(p);}
}
