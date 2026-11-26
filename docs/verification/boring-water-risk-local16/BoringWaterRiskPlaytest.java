package boringwaterrisktest;

import static dev.ic2.infrastructure.boring.BoringParts.*;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.ic2.infrastructure.Infrastructure;
import dev.ic2.infrastructure.boring.BoringInput;
import dev.ic2.infrastructure.boring.BoringMachineEntity;
import ic2.core.ref.Ic2Items;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.PrimaryLevelData;
import net.minecraft.world.phys.AABB;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@Mod("boringwaterrisktest")
public final class BoringWaterRiskPlaytest {
  private static final boolean RESTART = Boolean.getBoolean("boringRestart");
  private static final String WORLD = "Boring glass and water risk";
  private static final BlockPos START = new BlockPos(8, 180, 12);
  private static final BlockPos FIRST_GAP = cell(-4, 1, 3);
  private static final BlockPos SECOND_GAP = cell(4, 1, 4);
  private final JsonArray steps = new JsonArray();
  private BoringMachineEntity machine;
  private boolean opened, positioned, mounted;
  private int step;
  private long finishAt;
  private volatile boolean clientHasMachine, driving;
  private volatile String result;

  public BoringWaterRiskPlaytest() {
    NeoForge.EVENT_BUS.addListener(this::clientTick);
    NeoForge.EVENT_BUS.addListener(this::serverTick);
    NeoForge.EVENT_BUS.addListener(this::holdInput);
  }

  private static BlockPos cell(int lateral, int height, int depth) {
    return START.offset(lateral, height, -depth);
  }

  private void holdInput(ServerTickEvent.Pre event) {
    // The real client packet starts travel. Keep its input active through render stalls.
    if (driving && machine.inTransit() && machine.getControllingPassenger()
        instanceof net.minecraft.world.entity.player.Player player) {
      machine.input(player, 1);
    }
  }

  private void serverTick(ServerTickEvent.Post event) {
    var server = event.getServer();
    var level = server.overworld();
    var player = server.getPlayerList().getPlayers().stream().findFirst().orElse(null);
    if (player == null || result != null) return;
    try {
      if (!positioned) {
        ((PrimaryLevelData) server.getWorldData()).withConfirmedWarning(true);
        player.teleportTo(8.5, 180, 13.5);
        positioned = true;
      }
      if (!level.shouldTickBlocksAt(ChunkPos.pack(0, 0))) return;
      if (machine == null && RESTART) {
        var machines = level.getEntitiesOfClass(BoringMachineEntity.class, new AABB(START).inflate(12));
        if (machines.isEmpty()) return;
        check(machines.size() == 1, "one saved machine");
        machine = machines.getFirst();
        var previous = JsonParser.parseString(Files.readString(Path.of("drive.json"))).getAsJsonObject()
            .getAsJsonObject("settled");
        var loaded = verifyWetResult(level);
        check(loaded.equals(previous), "saved UUID, position, supplies, wear and terrain");
        check(!machine.inTransit() && !machine.automatic(), "reloaded stopped");
        result = loaded.toString();
        return;
      }
      if (machine == null) {
        buildCourse(level);
        machine = new BoringMachineEntity(Infrastructure.BORING_ENTITY.get(), level);
        machine.place(START, Direction.NORTH, player.getUUID());
        machine.inventory.setItem(HEAD, new ItemStack(Infrastructure.BORING_HEAD_7.get()));
        machine.inventory.setItem(DRILL, new ItemStack(Ic2Items.DIAMOND_DRILL));
        machine.inventory.setItem(BATTERY, new ItemStack(Ic2Items.ENERGY_CRYSTAL));
        machine.inventory.setItem(WATER, new ItemStack(Infrastructure.BORING_WATER.get()));
        machine.inventory.setItem(LINING, new ItemStack(Infrastructure.BORING_LINING.get()));
        machine.selectMaterial(new ItemStack(Items.GLASS));
        machine.inventory.setItem(MATERIAL, new ItemStack(Items.GLASS, 64));
        machine.inventory.setItem(SUPPLY, new ItemStack(Items.GLASS, 64));
        machine.energy = 65536;
        check(level.addFreshEntity(machine), "machine spawned");
      }
      if (!mounted) {
        if (!clientHasMachine) return;
        check(player.startRiding(machine), "owner mounted");
        mounted = true;
        driving = true;
      }
      if (step < 3 && machine.anchor().equals(START.north(step + 1))) {
        step++;
        var reading = readStep(level, step);
        steps.add(reading);
        if (step == 1) {
          check(level.getBlockState(FIRST_GAP).is(Blocks.GLASS), "first wall is installed");
          check(machine.materialCount() == 127 && glassInFace(level, 4) == 0, "first step uses one wall glass");
        } else if (step == 2) {
          check(level.getBlockState(SECOND_GAP).is(Blocks.GLASS), "second wall is installed");
          check(machine.materialCount() == 126 && glassInFace(level, 5) == 0, "second step uses one wall glass");
          check(level.getBlockState(cell(0, 1, 5)).is(Blocks.STONE), "rock still seals the water");
          check(!level.getFluidState(cell(0, 1, 6)).isEmpty(), "water has flowed against the rock barrier");
        } else {
          verifyWetResult(level);
          driving = false;
          machine.stopDriving();
          player.stopRiding();
          finishAt = level.getGameTime() + 100;
        }
      }
      if (step == 3 && level.getGameTime() >= finishAt) {
        var data = new JsonObject();
        data.add("steps", steps);
        data.add("settled", verifyWetResult(level));
        data.addProperty("natural_fluid_ticks_waited", 100);
        result = data.toString();
      }
    } catch (Throwable error) {
      error.printStackTrace();
      result = "ERROR " + error;
    }
  }

  private static void buildCourse(ServerLevel level) {
    for (int x = -5; x <= 5; x++)
      for (int d = -2; d <= 8; d++)
        for (int y = -1; y <= 7; y++) {
          boolean wall = y == -1 || (d >= 3 && (Math.abs(x) == 4 || y == 7));
          boolean face = (d == 3 || d == 5 || d == 8) && Math.abs(x) <= 3 && y >= 0 && y < 7;
          var block = wall || face ? Blocks.STONE : Blocks.AIR;
          level.setBlock(cell(x, y, d), block.defaultBlockState(), 2 | 16);
        }
    level.setBlock(FIRST_GAP, Blocks.AIR.defaultBlockState(), 2 | 16);
    level.setBlock(SECOND_GAP, Blocks.AIR.defaultBlockState(), 2 | 16);
    level.setBlock(SECOND_GAP.east(), Blocks.STONE.defaultBlockState(), 2 | 16);
    for (int x = -3; x <= 3; x++)
      for (int y = 0; y < 7; y++) {
        var source = cell(x, y, 7);
        level.setBlock(source, Blocks.WATER.defaultBlockState(), 2 | 16);
        level.scheduleTick(source, Fluids.WATER, 1);
      }
  }

  private JsonObject verifyWetResult(ServerLevel level) {
    check(machine.anchor().equals(START.north(3)), "same machine drove three blocks");
    check(machine.materialCount() == 77, "two dry wall blocks plus one wet cap of 49");
    check(machine.inventory.getItem(HEAD).getDamageValue() == 98, "two rock faces cut and no dry caps mined");
    check(glassInFace(level, 6) == 49, "wet front sealed with 49 glass");
    check(level.getBlockState(FIRST_GAP).is(Blocks.GLASS) && level.getBlockState(SECOND_GAP).is(Blocks.GLASS),
        "paid glass remains in both dry walls");
    for (int d = 3; d <= 5; d++)
      for (int x = -3; x <= 3; x++)
        for (int y = 0; y < 7; y++) {
          var pos = cell(x, y, d);
          check(level.getBlockState(pos).isAir() && level.getFluidState(pos).isEmpty(), "dry passage at " + pos);
        }
    check(level.getFluidState(cell(0, 1, 7)).isSource(), "water remains on the other side");
    return readStep(level, 3);
  }

  private static int glassInFace(ServerLevel level, int depth) {
    int glass = 0;
    for (int x = -3; x <= 3; x++)
      for (int y = 0; y < 7; y++)
        if (level.getBlockState(cell(x, y, depth)).is(Blocks.GLASS)) glass++;
    return glass;
  }

  private JsonObject readStep(ServerLevel level, int distance) {
    var data = new JsonObject();
    data.addProperty("uuid", machine.getStringUUID());
    data.addProperty("travelled_blocks", distance);
    data.addProperty("z", machine.anchor().getZ());
    data.addProperty("glass_in_storage", machine.materialCount());
    data.addProperty("glass_in_front_cap", glassInFace(level, distance + 3));
    data.addProperty("head_damage", machine.inventory.getItem(HEAD).getDamageValue());
    data.addProperty("energy", machine.energy);
    return data;
  }

  private void clientTick(ClientTickEvent.Post event) {
    var mc = Minecraft.getInstance();
    try {
      if (!opened && mc.gui.overlay() == null && mc.gui.screen() instanceof TitleScreen title) {
        opened = true;
        if (RESTART) {
          mc.createWorldOpenFlows().openWorld(WORLD, mc::disconnectWithSavingScreen);
        } else {
          mc.createWorldOpenFlows().createFreshLevel(WORLD,
              new LevelSettings(WORLD, GameType.SURVIVAL, LevelSettings.DifficultySettings.DEFAULT,
                  true, WorldDataConfiguration.DEFAULT),
              new WorldOptions(42, false, false), WorldPresets::createNormalWorldDimensions, title);
        }
      }
      if (mc.player != null && mc.level != null) {
        clientHasMachine = !mc.level.getEntitiesOfClass(BoringMachineEntity.class, new AABB(START).inflate(12)).isEmpty();
        if (driving && mc.player.getVehicle() instanceof BoringMachineEntity) {
          ClientPacketDistributor.sendToServer(new BoringInput(1));
        }
      }
      if (result != null) {
        Files.writeString(Path.of(RESTART ? "restart.json" : "drive.json"), result);
        mc.disconnectWithSavingScreen();
        mc.stop();
      }
    } catch (Exception error) {
      throw new RuntimeException(error);
    }
  }

  private static void check(boolean valid, String message) {
    if (!valid) throw new AssertionError(message);
  }
}
