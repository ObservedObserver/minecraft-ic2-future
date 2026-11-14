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
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import twilightforest.init.TFStructures;
import twilightforest.init.TFEntities;
import twilightforest.tags.TFBlockTags;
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
public class WorldgenProbe {
    private static final String WORLD = "TreeVerification";
    private static final Heightmap.Types SURFACE = Heightmap.Types.WORLD_SURFACE;
    private static final Heightmap.Types FLOOR = Heightmap.Types.OCEAN_FLOOR;
    private boolean started;
    private boolean running;
    private volatile boolean finished;
    private int snowTicks;
    private ServerLevel snowLevel;
    private BlockPos palaceSpawner;
    private final Map<String, Object> snowReport = new LinkedHashMap<>();
    private final Map<String, Integer> observedMobs = new TreeMap<>();

    public WorldgenProbe() {
        NeoForge.EVENT_BUS.addListener(this::tick);
        NeoForge.EVENT_BUS.addListener(this::snowTick);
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
                client.createWorldOpenFlows().createFreshLevel(WORLD, settings, new WorldOptions(Long.getLong("twilight.probe.seed", 42L), true, false),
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
                    if (Boolean.getBoolean("twilight.probe.snow")) {
                        snowLevel = twilightLevel(server);
                        var palace = structureReport(snowLevel, TFStructures.AURORA_PALACE, BlockPos.ZERO);
                        var cave = structureReport(snowLevel, TFStructures.YETI_CAVE, BlockPos.ZERO);
                        palaceSpawner = firstSpawner(palace);
                        snowReport.put("palace", palace);
                        snowReport.put("cave", cave);
                        var player = server.getPlayerList().getPlayers().getFirst();
                        player.setGameMode(GameType.SURVIVAL);
                        player.getAbilities().invulnerable = true;
                        movePlayer(player, firstSpawner(cave).offset(0, 4, 32));
                    } else {
                        finish("trees.json", inspect(server));
                    }
                } catch (Exception ex) {
                    throw new RuntimeException("Tree verification failed", ex);
                }
            });
        }
        if (finished && client.level == null) client.stop();
    }

    private static ServerLevel twilightLevel(MinecraftServer server) {
        for (var candidate : server.getAllLevels()) {
            if (candidate.dimension().identifier().toString().equals("twilightforest:twilight_forest")) return candidate;
        }
        throw new IllegalStateException("Twilight Forest dimension unavailable");
    }

    private void finish(String file, Map<String, Object> report) throws java.io.IOException {
        var client = Minecraft.getInstance();
        Files.writeString(client.gameDirectory.toPath().resolve(file),
            new GsonBuilder().setPrettyPrinting().create().toJson(report) + "\n");
        client.execute(() -> {
            finished = true;
            client.disconnectWithSavingScreen();
        });
    }

    private static BlockPos firstSpawner(Map<String, Object> report) {
        var spawners = (java.util.List<?>) report.get("bossSpawners");
        var xyz = (java.util.List<?>) spawners.getFirst();
        return new BlockPos((int) xyz.get(0), (int) xyz.get(1), (int) xyz.get(2));
    }

    private void movePlayer(net.minecraft.server.level.ServerPlayer player, BlockPos pos) {
        player.getAbilities().mayfly = true;
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        player.teleportTo(snowLevel, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, java.util.Set.of(), 0, 0, true);
    }

    private void snowTick(ServerTickEvent.Post event) {
        if (snowLevel == null || finished) return;
        var player = event.getServer().getPlayerList().getPlayers().getFirst();
        var box = player.getBoundingBox().inflate(54, 85, 54);
        ++snowTicks;
        if (snowTicks % 20 == 0) {
            for (var type : java.util.List.of(TFEntities.YETI.get(), TFEntities.SNOW_GUARDIAN.get(),
                TFEntities.STABLE_ICE_CORE.get(), TFEntities.UNSTABLE_ICE_CORE.get(),
                TFEntities.SNOW_QUEEN.get(), TFEntities.ICE_CRYSTAL.get())) {
                int count = snowLevel.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, box,
                    entity -> entity.getType() == type).size();
                observedMobs.merge(BuiltInRegistries.ENTITY_TYPE.getKey(type).toString(), count, Math::max);
            }
        }
        if (snowTicks == 520) {
            snowReport.put("caveNaturalMobPeak", new TreeMap<>(observedMobs));
            observedMobs.clear();
            movePlayer(player, palaceSpawner.offset(23, -29, 0));
        } else if (snowTicks == 1120) {
            snowReport.put("palaceNaturalMobPeak", new TreeMap<>(observedMobs));
            observedMobs.clear();
            movePlayer(player, palaceSpawner.offset(0, 0, 3));
        } else if (snowTicks == 1720) {
            snowReport.put("queenEncounterMobPeak", new TreeMap<>(observedMobs));
            snowReport.put("queenSpawnerConsumed", !snowLevel.getBlockState(palaceSpawner).is(TFBlocks.SNOW_QUEEN_BOSS_SPAWNER.get()));
            snowLevel = null;
            try {
                finish("snow.json", snowReport);
            } catch (java.io.IOException ex) {
                throw new java.io.UncheckedIOException(ex);
            }
        }
    }

    private static Map<String, Object> inspect(MinecraftServer server) throws Exception {
        ServerLevel level = twilightLevel(server);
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
                 TFBiomes.THORNLANDS, TFBiomes.FINAL_PLATEAU)) {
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
        var castles = new LinkedHashMap<String, Object>();
        for (BlockPos origin : java.util.List.of(BlockPos.ZERO, new BlockPos(1700, 0, 1700))) {
            var castle = structureReport(level, TFStructures.FINAL_CASTLE, origin);
            castles.put(castle.get("locate").toString(), castle);
        }
        report.put("finalCastles", castles);
        report.put("yetiCave", structureReport(level, TFStructures.YETI_CAVE, BlockPos.ZERO));
        report.put("auroraPalace", structureReport(level, TFStructures.AURORA_PALACE, BlockPos.ZERO));
        return report;
    }
    private static Map<String, Object> structureReport(ServerLevel level, ResourceKey<Structure> key, BlockPos origin) throws Exception {
        var registry = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
        var holder = registry.getOrThrow(key);
        BlockPos locate = level.findNearestMapStructure(HolderSet.direct(holder), origin, 128, false);
        if (locate == null) throw new IllegalStateException("Cannot locate " + key + " at " + origin);
        var start = level.getChunk(locate).getStartForStructure(holder.value());
        if (start == null || !start.isValid()) throw new IllegalStateException("No valid start at " + locate);
        BoundingBox bounds = start.getBoundingBox();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("locate", java.util.List.of(locate.getX(), locate.getY(), locate.getZ()));
        result.put("bounds", bounds(bounds));
        var pieces = new java.util.ArrayList<>();
        var main = start.getPieces().getFirst().getBoundingBox();
        for (var piece : start.getPieces()) {
            pieces.add(Map.of("type", BuiltInRegistries.STRUCTURE_PIECE.getKey(piece.getType()).toString(),
                "box", bounds(piece.getBoundingBox())));
        }
        result.put("pieces", pieces);
        var digest = java.security.MessageDigest.getInstance("SHA-256");
        var terrain = java.security.MessageDigest.getInstance("SHA-256");
        var keep = java.security.MessageDigest.getInstance("SHA-256");
        var keepTerrain = java.security.MessageDigest.getInstance("SHA-256");
        var blocks = new TreeMap<String, Integer>();
        var spawns = new TreeMap<String, Integer>();
        var eligibleSpawns = new TreeMap<String, Integer>();
        var spawners = new java.util.ArrayList<>();
        boolean castle = key.equals(TFStructures.FINAL_CASTLE);
        for (int cx = bounds.minX() >> 4; cx <= bounds.maxX() >> 4; cx++) {
            for (int cz = bounds.minZ() >> 4; cz <= bounds.maxZ() >> 4; cz++) {
                var chunk = level.getChunk(cx, cz);
                var pos = new BlockPos.MutableBlockPos();
                for (int x = Math.max(cx * 16, bounds.minX()); x <= Math.min(cx * 16 + 15, bounds.maxX()); x++) {
                    for (int z = Math.max(cz * 16, bounds.minZ()); z <= Math.min(cz * 16 + 15, bounds.maxZ()); z++) {
                        int top = chunk.getHeight(SURFACE, x, z);
                        boolean plateau = level.getBiome(pos.set(x, Math.min(top, 70), z)).is(TFBiomes.FINAL_PLATEAU);
                        for (int y = Math.max(bounds.minY(), level.getMinY()); y <= Math.min(top, bounds.maxY()); y++) {
                            var state = chunk.getBlockState(pos.set(x, y, z));
                            if (castle && (state.is(TFBlockTags.CASTLE_BLOCKS) || state.is(TFBlockTags.DEADROCK))) {
                                update(state.is(TFBlockTags.CASTLE_BLOCKS) ? digest : terrain, pos, state);
                                if (state.is(TFBlockTags.CASTLE_BLOCKS)) {
                                    blocks.merge("castleBlocks", 1, Integer::sum);
                                    if (main.isInside(pos)) {
                                        update(keep, pos, state);
                                        blocks.merge("keepBlocks", 1, Integer::sum);
                                    }
                                }
                                if (state.is(TFBlockTags.DEADROCK) && plateau) blocks.merge("plateauDeadrock", 1, Integer::sum);
                                if (state.is(TFBlockTags.DEADROCK) && x >= main.minX() && x <= main.maxX()
                                    && z >= main.minZ() && z <= main.maxZ() && y <= main.minY()) {
                                    update(keepTerrain, pos, state);
                                    blocks.merge("deadrockBelowKeep", 1, Integer::sum);
                                }
                            } else if (!castle) {
                                if (state.is(TFBlocks.ALPHA_YETI_BOSS_SPAWNER.get()) || state.is(TFBlocks.SNOW_QUEEN_BOSS_SPAWNER.get()))
                                    spawners.add(java.util.List.of(x, y, z));
                                if ((x & 3) == 0 && (z & 3) == 0 && state.isAir() && level.getBlockState(pos.below()).isCollisionShapeFullBlock(level, pos.below())) {
                                    var vanilla = level.getChunkSource().getGenerator().getMobsAt(level, level.structureManager(), MobCategory.MONSTER, pos);
                                    var effective = EventHooks.getPotentialSpawns(level, MobCategory.MONSTER, pos, vanilla);
                                    for (var weighted : effective.unwrap()) {
                                        var type = weighted.value().type();
                                        String id = BuiltInRegistries.ENTITY_TYPE.getKey(type).toString();
                                        spawns.merge(id, 1, Integer::sum);
                                        if (net.minecraft.world.entity.SpawnPlacements.checkSpawnRules(type, level, net.minecraft.world.entity.EntitySpawnReason.NATURAL, pos, net.minecraft.util.RandomSource.create(42)))
                                            eligibleSpawns.merge(id, 1, Integer::sum);
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        if (castle) {
            result.put("castleBlocks", blocks);
            result.put("castleBlockDigest", java.util.HexFormat.of().formatHex(digest.digest()));
            result.put("deadrockDigest", java.util.HexFormat.of().formatHex(terrain.digest()));
            result.put("keepBlockDigest", java.util.HexFormat.of().formatHex(keep.digest()));
            result.put("deadrockBelowKeepDigest", java.util.HexFormat.of().formatHex(keepTerrain.digest()));
        } else {
            result.put("bossSpawners", spawners);
            result.put("spawnCandidatePositions", spawns);
            result.put("spawnRulePassedPositions", eligibleSpawns);
        }
        return result;
    }

    private static java.util.List<Integer> bounds(BoundingBox box) {
        return java.util.List.of(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ());
    }

    private static void update(java.security.MessageDigest digest, BlockPos pos, BlockState state) {
        digest.update((pos.asLong() + ":" + state + "\n").getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }
}
