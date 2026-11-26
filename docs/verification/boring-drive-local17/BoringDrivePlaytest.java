package boringdrivetest;

import static dev.ic2.infrastructure.boring.BoringParts.*;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.ic2.infrastructure.Infrastructure;
import dev.ic2.infrastructure.boring.BoringMachineEntity;
import dev.ic2.infrastructure.boring.client.BoringClient;
import dev.ic2.infrastructure.boring.client.BoringScreen;
import ic2.api.item.ElectricItem;
import ic2.core.ref.Ic2Items;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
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
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@Mod("boringdrivetest")
public final class BoringDrivePlaytest {
  private static final boolean RESTART = Boolean.getBoolean("boringRestart");
  private static final String WORLD = "Boring turbo charge";
  private static final BlockPos START = new BlockPos(8, 180, 12);
  private static final int STEP_COST = 15760;
  private final Field overlay = field(Hud.class, "overlayMessageString");
  private final Field statusButton = field(BoringScreen.class, "status");
  private final JsonArray waits = new JsonArray();
  private BoringMachineEntity machine;
  private boolean opened, positioned, mounted, autoQueued, menuQueued;
  private int firstTravel, secondTravel;
  private long firstAt, resumedAt, stoppedAt, verifyReloadAt;
  private volatile boolean clientHasMachine;
  private volatile JsonObject stopped;
  private volatile String result;
  private String chargingHud, shortageHud;
  private boolean focusRequested;

  public BoringDrivePlaytest() {
    NeoForge.EVENT_BUS.addListener(this::clientTick);
    NeoForge.EVENT_BUS.addListener(this::serverTick);
  }

  private static Field field(Class<?> owner, String name) {
    try {
      var value = owner.getDeclaredField(name);
      value.setAccessible(true);
      return value;
    } catch (ReflectiveOperationException failure) {
      throw new IllegalStateException(failure);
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
      if (RESTART) {
        if (machine == null) {
          var found = level.getEntitiesOfClass(BoringMachineEntity.class, new AABB(START).inflate(12));
          if (found.isEmpty()) return;
          check(found.size() == 1, "only one saved machine");
          machine = found.getFirst();
          verifyReloadAt = level.getGameTime() + 10;
        }
        if (level.getGameTime() >= verifyReloadAt) {
          var reloaded = snapshot(level);
          var expected = JsonParser.parseString(Files.readString(Path.of("drive.json"))).getAsJsonObject()
              .getAsJsonObject("stopped");
          check(reloaded.equals(expected), "position, terrain, energy, battery and wear reloaded");
          check(machine.status().equals("idle") && !machine.automatic() && !machine.inTransit(), "reloaded idle");
          result = reloaded.toString();
        }
        return;
      }
      if (machine == null) prepare(level, player.getUUID());
      if (!mounted) {
        if (!clientHasMachine) return;
        check(player.startRiding(machine), "owner mounted");
        mounted = true;
      }
      long now = level.getGameTime();
      if (machine.anchor().equals(START) && machine.inTransit()) firstTravel = machine.travelTicks();
      if (firstAt == 0 && machine.anchor().equals(START.north())) {
        firstAt = now;
        System.out.println("Boring drive test: completed first step");
        check(firstTravel == 24 && machine.automatic(), "first diamond turbo step completed in 24 ticks");
      }
      if (machine.status().equals("charging") && machine.anchor().equals(START.north())) {
        check(machine.automatic() && !machine.inTransit(), "automatic drive waits in place");
        check(level.getBlockState(START.north(4).above()).is(Blocks.STONE), "second face stays intact while waiting");
        check(machine.inventory.getItem(HEAD).getDamageValue() == 98, "no wear while waiting");
        waits.add((int) (STEP_COST - machine.energy));
      }
      if (resumedAt == 0 && waits.size() > 0 && machine.anchor().equals(START.north()) && machine.inTransit()) {
        resumedAt = now;
        System.out.println("Boring drive test: resumed automatically");
        secondTravel = machine.travelTicks();
        check(machine.automatic() && secondTravel == 24, "second step starts on its own");
      }
      if (machine.status().equals("energy") && machine.anchor().equals(START.north(2))) {
        check(!machine.automatic() && !machine.inTransit(), "insufficient reserve stops cruise");
        if (stoppedAt == 0) stoppedAt = now;
        if (stopped == null && now >= stoppedAt + 12) {
          check(firstTravel == 24 && secondTravel == 24 && waits.size() == 7, "two 24-tick moves and seven wait ticks");
          check(resumedAt - firstAt == 8, "first eight ticks include the charge that launches the next step");
          check(machine.energy + ElectricItem.manager.getCharge(machine.inventory.getItem(BATTERY)) == STEP_COST - 1,
              "exactly one EU short of the third step");
          stopped = snapshot(level);
          System.out.println("Boring drive test: stopped with a 1 EU deficit");
        }
      }
    } catch (Throwable failure) {
      failure.printStackTrace();
      result = "ERROR " + failure;
    }
  }

  private void prepare(ServerLevel level, java.util.UUID owner) {
    for (int x = -4; x <= 4; x++)
      for (int d = -2; d <= 6; d++)
        for (int y = -1; y <= 7; y++) {
          boolean solid = y == -1 || (d >= 3 && d <= 5 && Math.abs(x) <= 3 && y < 7);
          level.setBlock(START.offset(x, y, -d), (solid ? Blocks.STONE : Blocks.AIR).defaultBlockState(), 2 | 16);
        }
    machine = new BoringMachineEntity(Infrastructure.BORING_ENTITY.get(), level);
    machine.place(START, Direction.NORTH, owner);
    machine.inventory.setItem(HEAD, new ItemStack(Infrastructure.BORING_HEAD_7.get()));
    machine.inventory.setItem(DRILL, new ItemStack(Ic2Items.DIAMOND_DRILL));
    var battery = new ItemStack(Ic2Items.ENERGY_CRYSTAL);
    ElectricItem.manager.charge(battery, 32031, Integer.MAX_VALUE, true, false);
    machine.inventory.setItem(BATTERY, battery);
    machine.speedGear = 2;
    machine.energy = STEP_COST - 512;
    check(level.addFreshEntity(machine), "7x7 machine spawned");
  }

  private JsonObject snapshot(ServerLevel level) {
    check(machine.anchor().equals(START.north(2)), "vehicle stopped after two completed cells");
    check(machine.inventory.getItem(HEAD).getDamageValue() == 196, "two paid cuts");
    check(level.getBlockState(START.north(3).above()).isAir() && level.getBlockState(START.north(4).above()).isAir(),
        "first two faces excavated");
    check(level.getBlockState(START.north(5).above()).is(Blocks.STONE), "third face untouched");
    var data = new JsonObject();
    data.addProperty("uuid", machine.getStringUUID());
    data.addProperty("z", machine.anchor().getZ());
    data.addProperty("buffer_eu", machine.energy);
    data.addProperty("battery_eu", ElectricItem.manager.getCharge(machine.inventory.getItem(BATTERY)));
    data.addProperty("head_damage", machine.inventory.getItem(HEAD).getDamageValue());
    return data;
  }

  private void clientTick(ClientTickEvent.Post event) {
    var mc = Minecraft.getInstance();
    try {
      if (!opened && mc.gui.overlay() == null && mc.gui.screen() instanceof TitleScreen title) {
        opened = true;
        if (RESTART) mc.createWorldOpenFlows().openWorld(WORLD, mc::disconnectWithSavingScreen);
        else mc.createWorldOpenFlows().createFreshLevel(WORLD,
            new LevelSettings(WORLD, GameType.SURVIVAL, LevelSettings.DifficultySettings.DEFAULT,
                true, WorldDataConfiguration.DEFAULT), new WorldOptions(42, false, false),
            WorldPresets::createNormalWorldDimensions, title);
      }
      if (!RESTART && mc.player != null && mc.level != null && result == null) {
        clientHasMachine = !mc.level.getEntitiesOfClass(BoringMachineEntity.class, new AABB(START).inflate(12)).isEmpty();
        if (!autoQueued && mc.player.getVehicle() instanceof BoringMachineEntity && mc.gui.screen() == null) {
          if (!mc.isWindowActive() && !focusRequested) {
            org.lwjgl.sdl.SDLVideo.SDL_RaiseWindow(mc.getWindow().handle());
            focusRequested = true;
          }
          if (mc.isWindowActive() && !mc.isPaused()) {
            check(!mc.options.keyUp.isDown(), "forward key stays released");
            autoQueued = true;
            KeyMapping.click(BoringClient.AUTOMATIC.getDefaultKey());
            System.out.println("Boring drive test: pressed F7 after loading the world");
          }
        }
        var hud = (Component) overlay.get(mc.gui.hud);
        if (hud != null) {
          String shown = hud.getString();
          if (shown.contains("正在充电") && shown.contains("15760 EU") && chargingHud == null)
            chargingHud = shown;
          if (shown.contains("电量不足") && shown.contains("还差 1 EU") && shown.contains("15760 EU"))
            shortageHud = shown;
        }
        if (stopped != null && shortageHud != null && !menuQueued && mc.gui.screen() == null) {
          check(chargingHud != null, "charging displayed during the brief pause");
          menuQueued = true;
          KeyMapping.click(BoringClient.MENU.getDefaultKey());
        }
        if (menuQueued && mc.gui.screen() instanceof BoringScreen screen
            && statusButton.get(screen) instanceof Button button) {
          String shown = button.getMessage().getString();
          if (shown.contains("还差 1 EU") && shown.contains("15760 EU")) {
            var data = new JsonObject();
            data.add("stopped", stopped);
            data.add("buffer_deficits_during_wait", waits);
            data.addProperty("first_travel_ticks", firstTravel);
            data.addProperty("second_travel_ticks", secondTravel);
            data.addProperty("charging_hud", chargingHud);
            data.addProperty("shortage_hud", shortageHud);
            data.addProperty("shortage_menu", shown);
            result = data.toString();
          }
        }
      }
    } catch (Throwable failure) {
      failure.printStackTrace();
      result = "ERROR " + failure;
    }
    if (result != null) {
      try {
        Files.writeString(Path.of(RESTART ? "restart.json" : "drive.json"), result);
      } catch (java.io.IOException failure) {
        throw new RuntimeException(failure);
      }
      mc.disconnectWithSavingScreen();
      mc.stop();
    }
  }

  private static void check(boolean valid, String message) {
    if (!valid) throw new AssertionError(message);
  }
}
