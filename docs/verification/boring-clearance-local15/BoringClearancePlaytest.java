package boringclearancetest;

import static dev.ic2.infrastructure.boring.BoringParts.*;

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
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@Mod("boringclearancetest")
public final class BoringClearancePlaytest {
  private static final String PHASE = System.getProperty("boringPhase");
  private static final String WORLD = "Boring cobweb clearance";
  private static final BlockPos START = new BlockPos(8, 180, 8);
  private static final BlockPos WEB = START.north(3).above();
  private static final BlockPos STONE = START.north(3).east();
  private BoringMachineEntity machine;
  private boolean opened, positioned;
  private volatile boolean driving;
  private volatile String result;

  public BoringClearancePlaytest() {
    NeoForge.EVENT_BUS.addListener(this::clientTick);
    NeoForge.EVENT_BUS.addListener(this::serverTick);
  }

  private void serverTick(ServerTickEvent.Post event) {
    var server = event.getServer();
    var level = server.overworld();
    var player = server.getPlayerList().getPlayers().stream().findFirst().orElse(null);
    if (player == null || result != null) return;
    try {
      if (!positioned) {
        ((PrimaryLevelData) server.getWorldData()).withConfirmedWarning(true);
        player.teleportTo(12.5, 180, 8.5);
        positioned = true;
      }
      if (!level.shouldTickBlocksAt(ChunkPos.pack(0, 0))) return;
      if (machine == null) {
        if (PHASE.equals("old")) {
          for (int x = -4; x <= 4; x++)
            for (int z = -6; z <= 4; z++)
              level.setBlockAndUpdate(START.offset(x, -1, z), Blocks.STONE.defaultBlockState());
          machine = new BoringMachineEntity(Infrastructure.BORING_ENTITY.get(), level);
          machine.place(START, Direction.NORTH, player.getUUID());
          machine.inventory.setItem(HEAD, new ItemStack(Infrastructure.BORING_HEAD_3.get()));
          machine.inventory.setItem(DRILL, new ItemStack(Ic2Items.DRILL));
          machine.inventory.setItem(BATTERY, new ItemStack(Ic2Items.ENERGY_CRYSTAL));
          machine.energy = 65536;
          check(level.addFreshEntity(machine), "test vehicle spawned");
          check(machine.cell(0, 1, 3).equals(WEB), "web in excavation face");
          level.setBlockAndUpdate(WEB, Blocks.COBWEB.defaultBlockState());
          level.setBlockAndUpdate(STONE, Blocks.STONE.defaultBlockState());
        } else {
          var found = level.getEntitiesOfClass(BoringMachineEntity.class, new AABB(START).inflate(12));
          if (found.isEmpty()) return;
          check(found.size() == 1, "unique saved vehicle");
          machine = found.getFirst();
          var previous = JsonParser.parseString(Files.readString(Path.of(
              PHASE.equals("fixed") ? "old.json" : "fixed.json"))).getAsJsonObject();
          var current = snapshot();
          for (var key : new String[]{"uuid", "z", "energy", "wear", "web", "stone", "cobblestone", "string"}) {
            check(current.get(key).equals(previous.get(key)), "saved " + key);
          }
        }
        if (PHASE.equals("restart")) {
          check(!machine.inTransit() && !machine.automatic(), "reloaded stopped");
          result = snapshot().toString();
          return;
        }
        check(player.startRiding(machine), "owner mounted");
        driving = true;
      }
      if (PHASE.equals("old") && machine.status().equals("drill")) {
        check(machine.anchor().equals(START) && machine.energy == 65536, "legacy still at start");
        check(level.getBlockState(WEB).is(Blocks.COBWEB), "legacy web intact");
        check(level.getBlockState(STONE).is(Blocks.STONE), "legacy stone intact");
        finish(player);
      } else if (PHASE.equals("fixed") && machine.anchor().equals(START.north())) {
        check(!machine.inTransit(), "full step finished");
        check(level.getBlockState(WEB).isAir() && level.getBlockState(STONE).isAir(), "both blocks cleared");
        check(machine.energy == 65356 && machine.inventory.getItem(HEAD).getDamageValue() == 2, "work charged once");
        check(count(Items.COBBLESTONE) == 1 && count(Items.STRING) == 0, "only correct tool drops");
        finish(player);
      }
    } catch (Throwable error) {
      error.printStackTrace();
      result = "ERROR " + error;
    }
  }

  private void finish(net.minecraft.world.entity.player.Player player) {
    result = snapshot().toString();
    driving = false;
    machine.stopDriving();
    player.stopRiding();
  }

  private int count(net.minecraft.world.item.Item item) {
    int total = 0;
    for (int i = CARGO; i < machine.cargoEnd(); i++) {
      var stack = machine.inventory.getItem(i);
      if (stack.is(item)) total += stack.getCount();
    }
    return total;
  }

  private JsonObject snapshot() {
    var state = new JsonObject();
    state.addProperty("phase", PHASE);
    state.addProperty("uuid", machine.getStringUUID());
    state.addProperty("z", machine.anchor().getZ());
    state.addProperty("energy", machine.energy);
    state.addProperty("wear", machine.inventory.getItem(HEAD).getDamageValue());
    state.addProperty("web", machine.level().getBlockState(WEB).is(Blocks.COBWEB));
    state.addProperty("stone", machine.level().getBlockState(STONE).is(Blocks.STONE));
    state.addProperty("cobblestone", count(Items.COBBLESTONE));
    state.addProperty("string", count(Items.STRING));
    state.addProperty("status", machine.status());
    return state;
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
      if (driving && mc.player != null && mc.player.getVehicle() instanceof BoringMachineEntity) {
        ClientPacketDistributor.sendToServer(new BoringInput(1));
      }
      if (result != null) {
        Files.writeString(Path.of(PHASE + ".json"), result);
        mc.disconnectWithSavingScreen();
        mc.stop();
      }
    } catch (Exception error) {
      throw new RuntimeException(error);
    }
  }

  private static void check(boolean condition, String message) {
    if (!condition) throw new AssertionError(message);
  }
}
