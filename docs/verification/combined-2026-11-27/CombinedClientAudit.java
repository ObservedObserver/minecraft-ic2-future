package audit;
import com.google.gson.Gson;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@Mod("combined_qa")
public class CombinedClientAudit {
    private volatile boolean loaded;
    private int worldTicks;
    private net.minecraft.client.gui.screens.BackupConfirmScreen answered;
    public CombinedClientAudit() {
        NeoForge.EVENT_BUS.addListener(this::serverTick);
        NeoForge.EVENT_BUS.addListener(this::clientTick);
    }
    private void serverTick(ServerTickEvent.Post event) {
        var server = event.getServer();
        if (loaded || server.getPlayerList().getPlayers().isEmpty()) return;
        var player = server.getPlayerList().getPlayers().getFirst();
        var world = server.overworld();
        var pos = new BlockPos(0, 120, 0);
        if (!world.hasChunkAt(pos)) return;
        var be = world.getBlockEntity(pos);
        String id = BuiltInRegistries.BLOCK.getKey(world.getBlockState(pos).getBlock()).toString();
        if (!id.equals("ic2:te_transformer_ev") && !id.contains("transformer"))
            throw new AssertionError("Expected retained EV transformer at [0,120,0], got " + id);
        var data = Map.of("world", server.getWorldData().getLevelName(), "player", player.getGameProfile().name(),
                "block", id, "blockEntity", be == null ? "none" : be.getClass().getName(), "position", "[0,120,0]",
                "integrated", !server.isDedicatedServer(), "gameTime", world.getGameTime());
        try {
            Files.writeString(Path.of("observed.json"), new Gson().toJson(data));
        } catch (Exception ex) { throw new RuntimeException(ex); }
        loaded = true;
    }
    private void clientTick(ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (mc.gui.screen() instanceof net.minecraft.client.gui.screens.BackupConfirmScreen backup) {
            if (backup == answered) return;
            for (var child : backup.children()) {
                if (child instanceof net.minecraft.client.gui.components.Button b
                        && b.getMessage().equals(net.minecraft.network.chat.Component.translatable("selectWorld.backupJoinSkipButton"))) {
                    answered = backup;
                    System.out.println("CombinedQA: opening expendable fixture copy at backup prompt"); b.onPress(null); break;
                }
            }
            return;
        }
        if (!loaded || mc.level == null || mc.player == null || mc.gui.screen() != null) return;
        if (++worldTicks < 40) return;
        mc.disconnectWithSavingScreen();
        mc.stop();
    }
}
