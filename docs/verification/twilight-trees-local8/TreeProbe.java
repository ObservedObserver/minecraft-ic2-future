package twilightverification;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

import com.google.gson.GsonBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.BackupConfirmScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import twilightforest.init.TFBiomes;
import twilightforest.init.TFBlocks;

@Mod("twilight_tree_probe")
public class TreeProbe {
    private static final String WORLD = "TreeVerification";
    private static final Heightmap.Types SURFACE = Heightmap.Types.WORLD_SURFACE;
    private static final Heightmap.Types FLOOR = Heightmap.Types.OCEAN_FLOOR;
    private boolean started;
    private boolean running;
    private boolean finished;

    public TreeProbe() {
        NeoForge.EVENT_BUS.addListener(this::tick);
    }

    private void tick(ClientTickEvent.Post event) {
        Minecraft client = Minecraft.getInstance();
        if (!started && client.gui.screen() instanceof TitleScreen && client.gui.overlay() == null) {
            started = true;
            if (Files.exists(client.gameDirectory.toPath().resolve("saves/" + WORLD + "/level.dat"))) {
                client.createWorldOpenFlows().openWorld(WORLD, () -> {});
            } else {
                var settings = new LevelSettings(WORLD, GameType.CREATIVE, LevelSettings.DifficultySettings.DEFAULT, true,
                    WorldDataConfiguration.DEFAULT);
                client.createWorldOpenFlows().createFreshLevel(WORLD, settings, new WorldOptions(42, true, false),
                    WorldPresets::createNormalWorldDimensions, client.gui.screen());
            }
        }
        if (client.gui.screen() instanceof BackupConfirmScreen backup) {
            for (var child : backup.children()) {
                if (child instanceof Button button &&
                    button.getMessage().equals(Component.translatable("selectWorld.backupJoinSkipButton"))) {
                    button.onPress(null);
                    break;
                }
            }
        }
        if (!running && client.player != null) {
            running = true;
            MinecraftServer server = client.getSingleplayerServer();
            server.execute(() -> {
                try {
                    var report = inspect(server);
                    Path path = client.gameDirectory.toPath().resolve("trees.json");
                    Files.writeString(path, new GsonBuilder().setPrettyPrinting().create().toJson(report) + "\n");
                    client.execute(() -> {
                        finished = true;
                        client.disconnectWithSavingScreen();
                    });
                } catch (Exception ex) {
                    throw new RuntimeException("Tree verification failed", ex);
                }
            });
        }
        if (finished && client.level == null) client.stop();
    }

    private static Map<String, Object> inspect(MinecraftServer server) {
        ServerLevel level = null;
        for (var candidate : server.getAllLevels()) {
            if (candidate.dimension().identifier().toString().equals("twilightforest:twilight_forest")) level = candidate;
        }
        if (level == null) throw new IllegalStateException("Twilight Forest dimension unavailable");
        Map<String, Object> report = new LinkedHashMap<>();
        report.put("worldSeed", level.getSeed());
        var taggedBlocks = new TreeMap<String, Boolean>();
        for (var block : new net.minecraft.world.level.block.Block[]{
            TFBlocks.HARDENED_DARK_LEAVES.get(), TFBlocks.DARK_LEAVES.get(), TFBlocks.GIANT_LEAVES.get(),
            TFBlocks.GIANT_LOG.get(), TFBlocks.DEADROCK.get()
        }) {
            taggedBlocks.put(BuiltInRegistries.BLOCK.getKey(block).toString(),
                block.defaultBlockState().is(BlockTags.BLOCKS_MOTION_IN_HEIGHTMAP));
        }
        report.put("blocksMotionInHeightmap", taggedBlocks);
        for (var biome : java.util.List.of(TFBiomes.DARK_FOREST, TFBiomes.DARK_FOREST_CENTER,
                 TFBiomes.FOREST, TFBiomes.SNOWY_FOREST, TFBiomes.SWAMP, TFBiomes.THORNLANDS)) {
            var found = level.findClosestBiome3d(holder -> holder.is(biome), new BlockPos(0, 50, 0), 3072, 16, 16);
            if (found == null) throw new IllegalStateException("Biome not found " + biome);
            BlockPos center = found.getFirst();
            Map<String, Integer> counts = new TreeMap<>();
            for (int cx = (center.getX() >> 4) - 3; cx <= (center.getX() >> 4) + 3; cx++) {
                for (int cz = (center.getZ() >> 4) - 3; cz <= (center.getZ() >> 4) + 3; cz++) {
                    var chunk = level.getChunk(cx, cz);
                    var pos = new BlockPos.MutableBlockPos();
                    for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                        int wx = cx * 16 + x, wz = cz * 16 + z;
                        int top = chunk.getHeight(SURFACE, x, z), floor = chunk.getHeight(FLOOR, x, z);
                        if (!level.getBiome(pos.set(wx, Math.min(top, 70), wz)).is(biome)) continue;
                        counts.merge("columns", 1, Integer::sum);
                        BlockState ceiling = chunk.getBlockState(pos.set(wx, top, wz));
                        if (ceiling.is(TFBlocks.HARDENED_DARK_LEAVES.get())) {
                            counts.merge("canopyColumns", 1, Integer::sum);
                            if (top > floor) counts.merge("canopyColumnsRejectedAsWater", 1, Integer::sum);
                        }
                        int darkLogRun = 0;
                        boolean darkTrunk = false;
                        for (int y = level.getMinY(); y <= top; y++) {
                            var state = chunk.getBlockState(pos.set(wx, y, wz));
                            if (state.is(TFBlocks.BROWN_THORNS.get())) counts.merge("thornBlocks", 1, Integer::sum);
                            if (state.is(TFBlocks.WEATHERED_DEADROCK.get()) && y > floor) counts.merge("deadrockAboveFloorHeight", 1, Integer::sum);
                            darkLogRun = state.is(TFBlocks.DARK_LOG.get()) ? darkLogRun + 1 : 0;
                            darkTrunk |= darkLogRun >= 4;
                            if (state.is(BlockTags.LOGS)) {
                                var name = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
                                counts.merge(name, 1, Integer::sum);
                            }
                        }
                        if (darkTrunk) counts.merge("darkTrunkColumns", 1, Integer::sum);
                    }
                }
            }
            report.put(biome.identifier().toString(), Map.of("sampleCenter", new int[]{center.getX(), center.getZ()}, "counts", counts));
        }
        return report;
    }
}
