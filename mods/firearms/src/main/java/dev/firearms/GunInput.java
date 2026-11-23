package dev.firearms;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;
public record GunInput(int action, boolean aiming, int sequence) implements CustomPacketPayload {
    public static final int FLAME_TRIGGER = 4, SWAP_CANISTER = 5, SWAP_BELT = 6;
    public GunInput(int action, boolean aiming){this(action,aiming,-1);}
    public static final Type<GunInput> TYPE = new Type<>(Firearms.id("input"));
    public static final StreamCodec<RegistryFriendlyByteBuf,GunInput> CODEC = StreamCodec.of((b,p) -> { b.writeByte(p.action); b.writeBoolean(p.aiming); b.writeVarInt(p.sequence); }, b -> new GunInput(b.readByte(),b.readBoolean(),b.readVarInt()));
    public Type<GunInput> type() { return TYPE; }
    public static void handle(GunInput p, IPayloadContext ctx) {
        if(ctx.player() instanceof net.minecraft.server.level.ServerPlayer player) {
            if(p.action==0) GunService.fire(player,p.aiming,p.sequence);
            else if(p.action==1) GunService.reload(player);
            else if(p.action==2) GunService.cancel(player);
            else if(p.action==3) GunService.setAimPose(player,p.aiming);
            else if(p.action==SWAP_BELT && player.getVehicle() instanceof GunnerSeat seat && seat.getId()==p.sequence)
                seat.reload(player);
            else if(p.action==FLAME_TRIGGER) Flamethrower.trigger(player,p.aiming);
            else if(p.action==SWAP_CANISTER) Flamethrower.swap(player,p.aiming);
        }
    }
}
