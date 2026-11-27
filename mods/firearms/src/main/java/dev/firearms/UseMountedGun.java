package dev.firearms;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record UseMountedGun(BlockPos pos) implements CustomPacketPayload {
    public static final Type<UseMountedGun> TYPE = new Type<>(Firearms.id("use_mounted_gun"));
    public static final StreamCodec<RegistryFriendlyByteBuf, UseMountedGun> CODEC =
            StreamCodec.composite(BlockPos.STREAM_CODEC, UseMountedGun::pos, UseMountedGun::new);

    @Override public Type<UseMountedGun> type() { return TYPE; }

    public static void handle(UseMountedGun request, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator()
                || player.isPassenger() || player.containerMenu != player.inventoryMenu) return;
        var level = player.level();
        if (!level.hasChunkAt(request.pos()) || !level.mayInteract(player, request.pos())) return;
        var stack = player.getMainHandItem();
        if (!stack.isItemEnabled(level.enabledFeatures())) return;
        // Vanilla's block-use packet rejects a hit more than one block from the
        // base centre. Reconstruct the actual hit here, then run normal block use
        // (including NeoForge's RightClickBlock event) on the owning station.
        var hit = MountedGunTarget.pick(player, 1);
        if (hit == null || !request.pos().equals(hit.getBlockPos())) return;
        player.resetLastActionTime();
        player.gameMode.useItemOn(player, level, stack, InteractionHand.MAIN_HAND, hit);
    }
}
