package twilightverification;

import com.google.gson.GsonBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.BackupConfirmScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.network.handling.ClientPayloadContext;
import net.neoforged.neoforge.common.NeoForge;
import twilightforest.entity.TFPart;
import twilightforest.entity.boss.SnowQueen;
import twilightforest.network.UpdateTFMultipartPacket;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Mod("queen_exit_probe")
public class QueenExitProbe {
    private static final String WORLD = "TreeVerification";
    private static final Field INTERPOLATION = field("newPosRotationIncrements");
    private static final Field TARGET_X = field("interpTargetX");
    private final ArrayList<Map<String, Object>> visits = new ArrayList<>();
    private final int requiredVisits = Integer.getInteger("queen.probe.visits", 2);
    private ClientPayloadContext previousConnection;
    private UUID queenId;
    private boolean opening;
    private int frame;
    private int updateTicks;
    private int waitingTicks;
    private boolean rejectedPreviousConnection;
    private boolean done;

    public QueenExitProbe() {
        NeoForge.EVENT_BUS.addListener(this::tick);
    }

    private void tick(ClientTickEvent.Post event) {
        Minecraft client = Minecraft.getInstance();
        if (done) return;
        try {
            if (client.gui.screen() instanceof BackupConfirmScreen backup) {
                for (var child : backup.children()) {
                    if (child instanceof Button button &&
                        button.getMessage().equals(Component.translatable("selectWorld.backupJoinSkipButton"))) {
                        button.onPress(null);
                        break;
                    }
                }
            }
            if (client.level == null && !opening && client.gui.overlay() == null && client.gui.screen() instanceof TitleScreen) {
                opening = true;
                client.options.pauseOnLostFocus = false;
                client.createWorldOpenFlows().openWorld(WORLD, () -> {
                    throw new IllegalStateException("Failed to open verification save");
                });
                return;
            }
            if (client.level == null || client.player == null) return;
            var queens = client.level.getEntitiesOfClass(SnowQueen.class, client.player.getBoundingBox().inflate(48));
            if (queens.size() != 1) {
                if (++waitingTicks > 400) throw new IllegalStateException("Expected one nearby saved Snow Queen: " + queens.size());
                return;
            }

            SnowQueen queen = queens.getFirst();
            if (queenId == null) queenId = queen.getUUID();
            if (!queenId.equals(queen.getUUID())) throw new IllegalStateException("Snow Queen UUID changed on reload");

            if (frame == 0 && previousConnection != null) {
                double oldTarget = TARGET_X.getDouble(queen.iceArray[0]);
                // Give a packet from the old connection the new entity ID, as though the ID were reused.
                UpdateTFMultipartPacket.handle(sample(queen.getId()), previousConnection);
                rejectedPreviousConnection = oldTarget == TARGET_X.getDouble(queen.iceArray[0]);
            }
            if (INTERPOLATION.getInt(queen.iceArray[0]) > 0) ++updateTicks;
            if (++frame < 60) return;
            if (updateTicks < 3) throw new IllegalStateException("Multipart updates stopped during play");

            var visit = new LinkedHashMap<String, Object>();
            visit.put("dimension", client.level.dimension().identifier().toString());
            visit.put("queenUuid", queenId.toString());
            visit.put("queenHealth", queen.getHealth());
            visit.put("shieldParts", queen.iceArray.length);
            visit.put("ticksWithShieldSync", updateTicks);
            if (previousConnection != null) visit.put("ignoredPreviousConnection", rejectedPreviousConnection);

            var connection = new ClientPayloadContext(client.getConnection(), UpdateTFMultipartPacket.TYPE.id());
            int oldEntityId = queen.getId();
            client.disconnectFromWorld(ClientLevel.DEFAULT_QUIT_MESSAGE);
            visit.put("returnedToTitle", client.gui.screen() instanceof TitleScreen);
            visit.put("worldUnloaded", client.level == null && client.player == null);
            if (!(Boolean) visit.get("returnedToTitle") || !(Boolean) visit.get("worldUnloaded"))
                throw new IllegalStateException("World did not unload to the title screen");

            // Replay a late packet through the same handler after the real disconnect, independently of timing.
            try {
                UpdateTFMultipartPacket.handle(sample(oldEntityId), connection);
                visit.put("lateUpdateError", "");
            } catch (RuntimeException ex) {
                visit.put("lateUpdateError", ex.getClass().getSimpleName() + ": " + ex.getMessage());
            }
            visits.add(visit);
            previousConnection = connection;
            opening = false;
            frame = 0;
            updateTicks = 0;
            waitingTicks = 0;
            if (visits.size() == requiredVisits) {
                write(client, "visits.json", visits);
                done = true;
                client.stop();
            }
        } catch (Exception ex) {
            try {
                write(client, "probe-error.json", Map.of("error", ex.toString(), "visits", visits));
            } catch (IOException writeFailure) {
                ex.addSuppressed(writeFailure);
            }
            throw new IllegalStateException("Queen exit test failed", ex);
        }
    }

    private static UpdateTFMultipartPacket sample(int entityId) {
        return new UpdateTFMultipartPacket(entityId, null, Map.of(0,
            new UpdateTFMultipartPacket.PartDataHolder(9999, 0, 0, 0, 0, 1, 1, true, null)));
    }

    private static Field field(String name) {
        try {
            Field field = TFPart.class.getDeclaredField(name);
            field.setAccessible(true);
            return field;
        } catch (ReflectiveOperationException ex) {
            throw new ExceptionInInitializerError(ex);
        }
    }

    private static void write(Minecraft client, String name, Object report) throws IOException {
        Files.writeString(client.gameDirectory.toPath().resolve(name),
            new GsonBuilder().setPrettyPrinting().create().toJson(report) + "\n");
    }
}
