package boringcollisiontest;

import static dev.ic2.infrastructure.boring.BoringParts.*;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.ic2.infrastructure.Infrastructure;
import dev.ic2.infrastructure.boring.BoringInput;
import dev.ic2.infrastructure.boring.BoringMachineEntity;
import dev.ic2.infrastructure.boring.BoringWork;
import ic2.core.ref.Ic2Items;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.PrimaryLevelData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@Mod("boringcollisiontest")
public final class BoringCollisionPlaytest {
  private static final String PHASE = System.getProperty("boringPhase");
  private static final String WORLD = "Boring collision upgrade";
  private static final BlockPos START = new BlockPos(4, 180, 4);
  private boolean opened, positioned;
  private volatile int stage;
  private volatile String result;
  private BoringMachineEntity machine;
  private double lastDistance, expectedStep;
  private int measuredTicks;
  private double serverSideDistance, clientSideDistance;
  private boolean clientRemovedClear, pumpRollback, materialRollback;

  public BoringCollisionPlaytest() {
    NeoForge.EVENT_BUS.addListener(this::clientTick);
    NeoForge.EVENT_BUS.addListener(this::serverTick);
    NeoForge.EVENT_BUS.addListener(this::holdInput);
  }

  private static void check(boolean ok, String message) {
    if (!ok) throw new AssertionError(message);
  }

  private static ItemStack shield() {
    return new ItemStack(Infrastructure.BORING_HEAD_7.get());
  }

  private void holdInput(ServerTickEvent.Pre event) {
    // Let the real client packet start the move. Then use the same server input entry
    // at each tick so a render stall or the idle client heartbeat cannot skew the timing check.
    if (stage == 5 && lastDistance > 0 && result == null
        && machine.getControllingPassenger() instanceof Player player) {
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
        player.teleportTo(9.5, 180, 4.5);
        positioned = true;
      }
      if (!level.shouldTickBlocksAt(ChunkPos.pack(0, 0))) return;
      if (machine == null) {
        if (PHASE.equals("old")) {
          for (int x = -5; x <= 5; x++) {
            for (int d = -3; d <= 8; d++) {
              level.setBlock(START.offset(x, -1, -d), Blocks.STONE.defaultBlockState(), 3);
              for (int y = 0; y < 8; y++) {
                level.setBlock(START.offset(x, y, -d), Blocks.AIR.defaultBlockState(), 18);
              }
            }
          }
          machine = new BoringMachineEntity(Infrastructure.BORING_ENTITY.get(), level);
          machine.place(START, Direction.NORTH, player.getUUID());
          machine.inventory.setItem(HEAD, shield());
          machine.inventory.setItem(WATER, new ItemStack(Infrastructure.BORING_WATER.get()));
          machine.inventory.setItem(LINING, new ItemStack(Infrastructure.BORING_LINING.get()));
          machine.inventory.setItem(DRILL, new ItemStack(Ic2Items.DIAMOND_DRILL));
          machine.inventory.setItem(BATTERY, new ItemStack(Ic2Items.ENERGY_CRYSTAL));
          machine.selectMaterial(new ItemStack(Items.STONE_BRICKS));
          for (int i = 0; i < 4; i++) {
            machine.inventory.setItem(supplySlot(i), new ItemStack(Items.STONE_BRICKS, 64));
          }
          machine.energy = 65536;
          level.addFreshEntity(machine);
        } else {
          var found = level.getEntitiesOfClass(BoringMachineEntity.class, new AABB(START).inflate(12));
          if (found.isEmpty()) return;
          check(found.size() == 1, "unique saved vehicle");
          machine = found.getFirst();
          var previous = JsonParser.parseString(Files.readString(
              Path.of(PHASE.equals("fixed") ? "old.json" : "fixed.json"))).getAsJsonObject();
          check(machine.getStringUUID().equals(previous.get("vehicle").getAsString()), "same vehicle UUID");
          check(machine.anchor().getZ() == previous.get("anchor_z").getAsInt(), "saved anchor");
          check(machine.materialCount() == previous.get("bricks").getAsInt(), "saved bricks");
          check(machine.energy == previous.get("energy").getAsDouble(), "saved energy");
          if (PHASE.equals("restart")) {
            check(level.getBlockState(machine.cell(0, 1, 3)).is(Blocks.STONE_BRICKS), "saved front cap");
          }
        }
        check(machine.has(HEAD) && machine.headSize() == 7, "installed 7x7 shield");
      }
      if (stage == 0) {
        serverSideDistance = checkSideAndWing(player, machine, PHASE.equals("old"));
        stage = 1;
      } else if (stage == 2) {
        if (!PHASE.equals("fixed")) {
          result = snapshot();
          return;
        }
        machine.inventory.setItem(HEAD, ItemStack.EMPTY);
        checkRemovedWing(player, machine);
        stage = 3;
      } else if (stage == 4) {
        machine.inventory.setItem(HEAD, shield());
        for (int x = -5; x <= 5; x++) {
          for (int d = -3; d <= 8; d++) {
            for (int y = 0; y < 2; y++) {
              level.setBlock(machine.cell(x, y, d), Blocks.WATER.defaultBlockState(), 3);
            }
          }
        }
        check(player.startRiding(machine), "owner mounts saved vehicle");
        var pump = machine.inventory.getItem(WATER).copy();
        machine.inventory.setItem(WATER, ItemStack.EMPTY);
        verifyRollback(player, "water", 256);
        pumpRollback = true;
        machine.inventory.setItem(WATER, pump);
        for (int i = 0; i < 4; i++) machine.inventory.setItem(supplySlot(i), ItemStack.EMPTY);
        machine.inventory.setItem(supplySlot(0), new ItemStack(Items.STONE_BRICKS));
        verifyRollback(player, "material", 1);
        materialRollback = true;
        for (int i = 0; i < 4; i++) {
          machine.inventory.setItem(supplySlot(i), new ItemStack(Items.STONE_BRICKS, 64));
        }
        stage = 5;
      } else if (stage == 5) {
        double distance = START.getZ() + .5 - machine.getZ();
        if (machine.inTransit() && machine.travelProgress() > 0) {
          expectedStep = 1.0 / machine.travelTicks();
        }
        if (distance > 0) {
          check(Math.abs(distance - lastDistance - expectedStep) < 1e-7,
              "uniform per-tick travel at " + distance + ", previous " + lastDistance
                  + ", status " + machine.status());
          measuredTicks++;
        }
        lastDistance = distance;
        if (machine.anchor().equals(START.north(2))) {
          check(!machine.inTransit(), "arrival at the second full cell");
          check(level.getBlockState(START.north(5).above()).is(Blocks.STONE_BRICKS), "front seal");
          check(level.getBlockState(START.north(4).east(4).above()).is(Blocks.STONE_BRICKS), "side seal");
          check(!level.getFluidState(START.above()).isEmpty(), "open entrance remains wet");
          check(machine.energy < 65536 && machine.materialCount() < 256, "paid work");
          machine.stopDriving();
          player.stopRiding();
          result = snapshot();
        }
      }
    } catch (Throwable error) {
      error.printStackTrace();
      result = "ERROR " + error;
    }
  }

  private void verifyRollback(Player player, String status, int expectedBricks) {
    var level = machine.level();
    var opening = machine.cell(0, 1, 3);
    var cap = machine.cell(0, 1, 4);
    var rim = machine.cell(4, 1, 3);
    check(!BoringWork.advance(machine, player) && machine.status().equals(status),
        "rejected incomplete step: " + machine.status());
    check(machine.anchor().equals(START) && !machine.inTransit() && machine.energy == 65536
        && machine.materialCount() == expectedBricks
        && machine.inventory.getItem(HEAD).getDamageValue() == 0, "no partial resource payment");
    check(level.getBlockState(opening).is(Blocks.WATER) && level.getBlockState(cap).is(Blocks.WATER)
        && level.getBlockState(rim).is(Blocks.WATER), "no partial construction");
  }

  private void clientTick(ClientTickEvent.Post event) {
    var mc = Minecraft.getInstance();
    try {
      if (!opened && mc.gui.overlay() == null && mc.gui.screen() instanceof TitleScreen title) {
        opened = true;
        if (PHASE.equals("old")) {
          mc.createWorldOpenFlows().createFreshLevel(WORLD,
              new LevelSettings(WORLD, GameType.SURVIVAL, LevelSettings.DifficultySettings.DEFAULT,
                  true, WorldDataConfiguration.DEFAULT),
              new WorldOptions(42, false, false), WorldPresets::createNormalWorldDimensions, title);
        } else {
          mc.createWorldOpenFlows().openWorld(WORLD, mc::disconnectWithSavingScreen);
        }
      }
      if (mc.player != null && mc.level != null && result == null) {
        var found = mc.level.getEntitiesOfClass(BoringMachineEntity.class, new AABB(START).inflate(12));
        if (!found.isEmpty()) {
          var vehicle = found.getFirst();
          if (stage == 1 && vehicle.headSize() == 7 && (vehicle.parts() & 1) != 0) {
            clientSideDistance = checkSideAndWing(mc.player, vehicle, PHASE.equals("old"));
            stage = 2;
          } else if (stage == 3 && (vehicle.parts() & 1) == 0) {
            checkRemovedWing(mc.player, vehicle);
            clientRemovedClear = true;
            stage = 4;
          }
        }
        if (stage == 5 && mc.player.getVehicle() instanceof BoringMachineEntity) {
          ClientPacketDistributor.sendToServer(new BoringInput(1));
        }
      }
    } catch (Throwable error) {
      error.printStackTrace();
      result = "ERROR " + error;
    }
    if (result != null) {
      try {
        Files.writeString(Path.of(PHASE + ".json"), result);
      } catch (Exception error) {
        throw new RuntimeException(error);
      }
      mc.disconnectWithSavingScreen();
      mc.stop();
    }
  }

  private static double checkSideAndWing(Player player, BoringMachineEntity vehicle, boolean old) {
    var origin = vehicle.position();
    double sideDistance = move(player, origin.add(4.5, 0, 0), new Vec3(-2, 0, 0),
        old ? .7 : 2, "same side route");
    move(player, origin.add(2.5, 0, -2.5), new Vec3(0, 0, 1.1), .45, "installed wing");
    return sideDistance;
  }

  private static void checkRemovedWing(Player player, BoringMachineEntity vehicle) {
    check(vehicle.headSize() == 7, "mount size stays 7");
    var origin = vehicle.position();
    move(player, origin.add(2.5, 0, -2.5), new Vec3(0, 0, 1.1), 1.1, "removed wing");
    move(player, origin.add(4.5, 0, 0), new Vec3(-2, 0, 0), 2, "bare chassis side");
  }

  private static double move(Player player, Vec3 start, Vec3 delta, double expected, String name) {
    var originalPosition = player.position();
    var velocity = player.getDeltaMovement();
    player.setPos(start);
    player.move(MoverType.PLAYER, delta);
    double moved = player.position().distanceTo(start);
    player.setPos(originalPosition);
    player.setDeltaMovement(velocity);
    check(Math.abs(moved - expected) < 1e-6, name + " expected " + expected + " got " + moved);
    return moved;
  }

  private String snapshot() {
    var state = new JsonObject();
    state.addProperty("phase", PHASE);
    state.addProperty("vehicle", machine.getStringUUID());
    state.addProperty("anchor_z", machine.anchor().getZ());
    state.addProperty("bricks", machine.materialCount());
    state.addProperty("energy", machine.energy);
    state.addProperty("server_side_distance", serverSideDistance);
    state.addProperty("client_side_distance", clientSideDistance);
    state.addProperty("client_removed_clear", clientRemovedClear);
    state.addProperty("uniform_travel_ticks", measuredTicks);
    state.addProperty("pump_rollback", pumpRollback);
    state.addProperty("material_rollback", materialRollback);
    return state.toString();
  }
}
