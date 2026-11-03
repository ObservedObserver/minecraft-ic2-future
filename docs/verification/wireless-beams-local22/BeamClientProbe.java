package beamverification;

import ic2.core.block.wireless.*;
import ic2.core.ref.*;
import java.nio.file.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.irisshaders.iris.Iris;

/** Isolated acceptance fixture. No probe classes are placed inside the production JAR. */
@Mod("beam_client_probe")
public class BeamClientProbe {
  int ticks, worldTicks;
  boolean started;
  volatile boolean drain = !Boolean.getBoolean("beam.reopen");
  volatile int observe = -1;
  final List<String> trace = new ArrayList<>();
  int clientObserve = -1;
  final List<String> clientTrace = new ArrayList<>();
  final List<TileEntityWirelessPower> nodes = new ArrayList<>();
  String done = "";
  public BeamClientProbe() {
    NeoForge.EVENT_BUS.addListener(this::client);
    NeoForge.EVENT_BUS.addListener(this::server);
  }

  void server(LevelTickEvent.Post event) {
    if (event.getLevel().isClientSide() || nodes.isEmpty()) return;
    if (event.getLevel() != nodes.getFirst().getLevel()) return;
    if (observe >= 0) {
      var n = nodes.getFirst(); var b = n.visualBeam();
      trace.add(observe + "," + n.status + "," + n.displayStatus + "," + n.getActive() + "," + (b == null ? -1 : b.age()) + "," + n.stored);
      if (observe == 120) drain = false;
      if (++observe == 200) {
        try { Files.write(Minecraft.getInstance().gameDirectory.toPath().resolve("server-trace.csv"), trace); }
        catch (Exception e) { throw new RuntimeException(e); }
        observe = -1;
      }
    }
    if (drain && event.getLevel().getGameTime() % 2 == 0)
      for (int i = 1; i < nodes.size(); i += 2) nodes.get(i).drawEnergy(8);
  }

  void client(ClientTickEvent.Post event) {
    var mc = Minecraft.getInstance();
    try {
      if (!started && ++ticks > 150 && mc.gui.overlay() == null) {
        started = true;
        mc.options.pauseOnLostFocus = false;
        mc.options.renderDistance().set(6);
        mc.options.fov().set(70);
        String world = System.getProperty("beam.world", "WirelessBeams");
        if (Boolean.getBoolean("beam.reopen")) {
          mc.createWorldOpenFlows().openWorld(world, () -> {});
        } else {
          mc.createWorldOpenFlows().createFreshLevel(world,
              new LevelSettings(world, GameType.CREATIVE, LevelSettings.DifficultySettings.DEFAULT, true, WorldDataConfiguration.DEFAULT),
              new WorldOptions(42L, false, false), WorldPresets::createNormalWorldDimensions, mc.gui.screen());
        }
      }
      if (mc.gui.screen() instanceof net.minecraft.client.gui.screens.BackupConfirmScreen screen
          && screen.getTitle().equals(net.minecraft.network.chat.Component.translatable("selectWorld.backupQuestion.experimental"))) {
        Files.writeString(mc.gameDirectory.toPath().resolve("reopen-warning.txt"), screen.getTitle().getString());
        Screenshot.grab(mc.gameDirectory, "reopen-warning.png", mc.gameRenderer.mainRenderTarget(), 1, m -> {});
        for (var child : screen.children()) if (child instanceof net.minecraft.client.gui.components.Button button
            && button.getMessage().equals(net.minecraft.network.chat.Component.translatable("selectWorld.backupJoinSkipButton"))) {
          button.onPress(null); break;
        }
      }
      if (mc.player == null || mc.level == null) return;
      worldTicks++;
      if (worldTicks == 60 && !Boolean.getBoolean("beam.reopen")) mc.getSingleplayerServer().execute(() -> setup(mc));
      Path dir = mc.gameDirectory.toPath();
      if (worldTicks == 60 && Boolean.getBoolean("beam.reopen")) mc.getSingleplayerServer().execute(() -> {
        for (int row = 0; row < 4; row++) for (int x : new int[]{-6, 6})
          nodes.add((TileEntityWirelessPower) mc.getSingleplayerServer().overworld().getBlockEntity(new BlockPos(x, 100, 6 - row * 4)));
      });
      if (clientObserve >= 0) {
        var f = WirelessBeamRenderer.class.getDeclaredField("snapshot"); f.setAccessible(true);
        var r = WirelessBeamRenderer.class.getDeclaredField("receivedAt"); r.setAccessible(true);
        var beams = (List<WirelessBeamPayload.Beam>) f.get(null);
        var b = beams.isEmpty() ? null : beams.stream().filter(v -> v.source().equals(new BlockPos(-6,100,6))).findFirst().orElse(null);
        double age = b == null ? -1 : b.age() + mc.level.getGameTime() - r.getLong(null);
        String menu = mc.player.containerMenu instanceof ContainerWirelessPower c ? c.base.displayStatus + "," + c.base.downstreamStatus : "none,none";
        clientTrace.add(clientObserve + "," + age + "," + (age < 0 ? -1 : WirelessActivity.intensity(age)) + "," + menu);
        if (++clientObserve == 220) { Files.write(dir.resolve("client-trace.csv"), clientTrace); clientObserve = -1; }
      }
      if (worldTicks == 200) Files.writeString(dir.resolve("ready"), "ready");
      Path request = dir.resolve("request.txt");
      if (!Files.exists(request)) return;
      String command = Files.readString(request).trim();
      if (command.equals(done)) return;
      done = command;
      String[] words = command.split(" ");
      switch (words[0]) {
        case "shot" -> capture(mc, words[1]);
        case "observe" -> { trace.clear(); clientTrace.clear(); drain = true; observe = 0; clientObserve = 0; }
        case "oit" -> mc.options.improvedTransparency().set(Boolean.parseBoolean(words[1]));
        case "drain" -> drain = Boolean.parseBoolean(words[1]);
        case "shader" -> {
          Iris.getIrisConfig().setShadersEnabled(Boolean.parseBoolean(words[1]));
          Iris.getIrisConfig().save(); Iris.reload();
        }
        case "command" -> {
          String c = command.substring(8);
          mc.getSingleplayerServer().execute(() -> mc.getSingleplayerServer().getCommands()
              .performPrefixedCommand(mc.getSingleplayerServer().createCommandSourceStack(), c));
        }
        case "disable" -> mc.getSingleplayerServer().execute(() -> nodes.forEach(n -> n.enabled = false));
        case "enable" -> mc.getSingleplayerServer().execute(() -> nodes.forEach(n -> n.enabled = true));
        case "menu" -> {
          var p = new BlockPos(-6, 100, 6);
          mc.gameMode.useItemOn(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND,
              new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(p), net.minecraft.core.Direction.UP, p, false));
        }
        case "close" -> mc.player.closeContainer();
        case "quit" -> { mc.disconnectFromWorld(net.minecraft.network.chat.Component.literal("Beam verification complete")); }
      }
      Files.writeString(dir.resolve("done.txt"), command);
    } catch (Exception e) { throw new RuntimeException(e); }
  }

  void setup(Minecraft mc) {
    var server = mc.getSingleplayerServer(); var level = server.overworld();
    String[] commands = {"time set midnight", "gamerule minecraft:advance_time false", "weather clear",
        "fill -20 99 -18 22 115 28 minecraft:air", "fill -20 99 -18 22 99 28 minecraft:gray_concrete",
        "tp @a 16.5 107 22.5 143 15"};
    for (String c : commands) server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), c);
    var cores = List.of(Ic2Items.WIRELESS_COPPER_CORE, Ic2Items.WIRELESS_GOLD_CORE,
        Ic2Items.WIRELESS_COMPOSITE_CORE, Ic2Items.WIRELESS_LAPOTRON_CORE);
    for (int row = 0; row < 4; row++) {
      var a = new BlockPos(-6, 100, 6 - row * 4); var b = new BlockPos(6, 100, 6 - row * 4);
      for (var p : List.of(a, b)) {
        level.setBlockAndUpdate(p, Ic2Blocks.WIRELESS_POWER_COIL.defaultBlockState());
        var n = (TileEntityWirelessPower) level.getBlockEntity(p);
        n.coreSlot.put(0, new ItemStack(cores.get(row)));
        n.mode = p.equals(a) ? TileEntityWirelessPower.Mode.TX : TileEntityWirelessPower.Mode.RX;
        n.stored = 8192; nodes.add(n);
      }
      TileEntityWirelessPower.pair(nodes.get(row * 2), nodes.get(row * 2 + 1), server.getPlayerList().getPlayers().getFirst());
      level.setBlockAndUpdate(a.below(), Ic2Blocks.CREATIVE_GENERATOR.defaultBlockState());
    }
  }

  void capture(Minecraft mc, String name) throws Exception {
    String result = "pack=" + Iris.getCurrentPackName() + "\nactive=" + Iris.isPackInUseQuick()
        + "\nfallback=" + Iris.isFallback() + "\nerror=" + Iris.getStoredError() + "\ntime=" + mc.level.getOverworldClockTime()
        + "\noit=" + mc.options.improvedTransparency().get() + "\nproduction=" + TileEntityWirelessPower.class.getProtectionDomain().getCodeSource().getLocation() + "\n";
    if (mc.player.containerMenu instanceof ContainerWirelessPower menu)
      result += "menu=" + menu.base.displayStatus + ";port=" + menu.base.downstreamVisualStatus + ";raw=" + menu.base.downstreamStatus + "\n";
    Files.writeString(mc.gameDirectory.toPath().resolve(name + ".txt"), result);
    Screenshot.grab(mc.gameDirectory, name + ".png", mc.gameRenderer.mainRenderTarget(), 1, message -> {});
    mc.getSingleplayerServer().execute(() -> {
      try {
        var lines = new ArrayList<String>();
        for (var n : nodes) lines.add(n.mode + " " + n.stored + " " + n.status + " " + n.displayStatus + " active=" + n.getActive() + " beam=" + n.visualBeam());
        Files.write(mc.gameDirectory.toPath().resolve(name + "-server.txt"), lines);
      } catch (Exception e) { throw new RuntimeException(e); }
    });
  }
}
