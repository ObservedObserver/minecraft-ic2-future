package packverification;

import ic2.core.ref.Ic2Blocks;
import java.nio.file.*;
import java.util.*;
import net.irisshaders.iris.Iris;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Isolated acceptance fixture. Does not modify production rendering or weather. */
@Mod("pack_client_probe")
public class PackClientProbe {
  private int ticks, worldTicks, view;
  private boolean started;
  private String done = "";
  private static final int[] X = {-18, -6, 6, 18};
  private static final String[] IDS = {"reactor_vessel", "reactor_access_hatch", "reactor_fluid_port", "reactor_redstone_port"};

  public PackClientProbe() { NeoForge.EVENT_BUS.addListener(this::client); }

  private void client(ClientTickEvent.Post event) {
    var mc = Minecraft.getInstance();
    try {
      if (!started && ++ticks > 150 && mc.gui.overlay() == null) {
        started = true;
        mc.options.pauseOnLostFocus = false;
        mc.options.renderDistance().set(6);
        mc.options.fov().set(70);
        mc.options.bobView().set(false);
        String world = System.getProperty("rain.world", "RainAcceptance");
        if (Boolean.getBoolean("rain.reopen")) {
          mc.createWorldOpenFlows().openWorld(world, () -> {});
        } else {
          mc.createWorldOpenFlows().createFreshLevel(world,
              new LevelSettings(world, GameType.CREATIVE, LevelSettings.DifficultySettings.DEFAULT, true, WorldDataConfiguration.DEFAULT),
              new WorldOptions(42L, false, false), WorldPresets::createNormalWorldDimensions, mc.gui.screen());
        }
      }
      if (mc.gui.screen() instanceof net.minecraft.client.gui.screens.BackupConfirmScreen screen
          && screen.getTitle().equals(net.minecraft.network.chat.Component.translatable("selectWorld.backupQuestion.experimental"))) {
        for (var child : screen.children()) if (child instanceof net.minecraft.client.gui.components.Button button
            && button.getMessage().equals(net.minecraft.network.chat.Component.translatable("selectWorld.backupJoinSkipButton"))) {
          button.onPress(null); break;
        }
      }
      if (mc.player == null || mc.level == null) return;
      ++worldTicks;
      Path dir = mc.gameDirectory.toPath();
      if (worldTicks == 60 && !Boolean.getBoolean("rain.reopen"))
        mc.getSingleplayerServer().execute(() -> setup(mc));
      if (worldTicks == 200) Files.writeString(dir.resolve("ready"), "ready");
      Path request = dir.resolve("request.txt");
      if (!Files.exists(request)) return;
      String command = Files.readString(request).trim();
      if (command.equals(done)) return;
      done = command;
      String[] words = command.split(" ");
      switch (words[0]) {
        case "tea" -> mc.getSingleplayerServer().execute(() -> tea(mc, false));
        case "tea-check" -> mc.getSingleplayerServer().execute(() -> tea(mc, true));
        case "view" -> {
          view = Integer.parseInt(words[1]);
          mc.getSingleplayerServer().execute(() -> run(mc, "tp @a " + (X[view] + 0.5) + " 150 0.5 0 -8"));
        }
        case "outside" -> mc.getSingleplayerServer().execute(() -> run(mc, "tp @a " + (X[view] + 0.5) + " 150 7.5 180 -8"));
        case "shot" -> capture(mc, words[1]);
        case "shader" -> {
          Iris.getIrisConfig().setShadersEnabled(Boolean.parseBoolean(words[1]));
          Iris.getIrisConfig().save(); Iris.reload();
        }
        case "oit" -> mc.options.improvedTransparency().set(Boolean.parseBoolean(words[1]));
        case "command" -> mc.getSingleplayerServer().execute(() -> run(mc, command.substring(8)));
        case "quit" -> mc.disconnectFromWorld(net.minecraft.network.chat.Component.literal("Rain verification complete"));
        case "exit" -> mc.stop();
      }
      Files.writeString(dir.resolve("done.txt"), command);
    } catch (Exception e) { throw new RuntimeException(e); }
  }

  private void run(Minecraft mc, String command) {
    var server = mc.getSingleplayerServer();
    server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command);
  }

  private void setup(Minecraft mc) {
    String[] commands = {"time set 6000", "gamerule minecraft:advance_time false",
        "fill -26 149 -12 26 165 12 minecraft:air", "fill -26 149 -12 26 149 12 minecraft:gray_concrete",
        "fillbiome -26 148 -12 26 160 12 minecraft:plains", "weather rain",
        "tp @a -17.5 150 0.5 0 -8"};
    for (String command : commands) run(mc, command);
    var level = mc.getSingleplayerServer().overworld();
    var blocks = List.of(Ic2Blocks.REACTOR_VESSEL, Ic2Blocks.REACTOR_ACCESS_HATCH,
        Ic2Blocks.REACTOR_FLUID_PORT, Ic2Blocks.REACTOR_REDSTONE_PORT);
    for (int i = 0; i < X.length; i++) {
      for (int x = X[i] - 4; x <= X[i] + 4; x++) for (int z = -4; z <= 4; z++)
        level.setBlockAndUpdate(new BlockPos(x, 154, z), blocks.get(i).defaultBlockState());
      for (int dx : new int[]{-4, 4}) for (int z : new int[]{-4, 4}) for (int y = 150; y <= 153; y++)
        level.setBlockAndUpdate(new BlockPos(X[i] + dx, y, z), net.minecraft.world.level.block.Blocks.STONE_BRICKS.defaultBlockState());
    }
  }


  private void tea(Minecraft mc, boolean restart) {
    Path dir = mc.gameDirectory.toPath();
    try {
      var server = mc.getSingleplayerServer();
      var player = server.getPlayerList().getPlayers().getFirst();
      var level = player.level();
      var pos = new BlockPos(-18, 150, 2);
      if (!restart) {
        player.setGameMode(GameType.SURVIVAL);
        player.getInventory().clearContent();
        player.setShiftKeyDown(false);
        level.setBlockAndUpdate(pos.below(), net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState());
        level.setBlockAndUpdate(pos, com.heishandashu.teacraft.item.TeaItems.TEA_BUSH.get().defaultBlockState()
            .setValue(com.heishandashu.teacraft.block.TeaBushBlock.AGE, 3));
        var hit = new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(pos), net.minecraft.core.Direction.UP, pos, false);
        var hand = net.minecraft.world.InteractionHand.MAIN_HAND;
        var harvest = player.gameMode.useItemOn(player, level, player.getMainHandItem(), hand, hit);
        if (!harvest.consumesAction() || level.getBlockState(pos).getValue(com.heishandashu.teacraft.block.TeaBushBlock.AGE) != 2
            || leaves(player) < 1 || leaves(player) > 3) throw new IllegalStateException("native empty hand harvest");
        if (!player.getMainHandItem().isEmpty()) {
          player.getInventory().setItem(9, player.getMainHandItem().copy());
        }
        level.setBlockAndUpdate(pos, level.getBlockState(pos).setValue(com.heishandashu.teacraft.block.TeaBushBlock.AGE, 3));
        player.setItemInHand(hand, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.SHEARS));
        var branch = player.gameMode.useItemOn(player, level, player.getMainHandItem(), hand, hit);
        if (!branch.consumesAction()) throw new IllegalStateException("native shears branch");
      }
      int age = level.getBlockState(pos).getValue(com.heishandashu.teacraft.block.TeaBushBlock.AGE);
      int seedlings = count(player, com.heishandashu.teacraft.item.TeaItems.TEA_BUSH_ITEM.get());
      int damage = player.getMainHandItem().getDamageValue();
      var bush = com.heishandashu.teacraft.block.TeaBushBlock.bushEntityAt(level, pos);
      long remaining = bush == null ? -1 : bush.remainingTicks(level.getGameTime());
      if (age != 0 || seedlings != 2 || damage != 1 || remaining <= 0) throw new IllegalStateException("branch state or persistence");
      var row = new LinkedHashMap<String,Object>();
      row.put("restart", restart); row.put("age", age); row.put("leaves", leaves(player)); row.put("seedlings", seedlings);
      row.put("shears_damage", damage); row.put("remaining", remaining);
      row.put("production", com.heishandashu.teacraft.block.TeaBushBlock.class.getProtectionDomain().getCodeSource().getLocation().toString());
      if (restart) {
        var before = com.google.gson.JsonParser.parseString(Files.readString(dir.resolve("tea-result.json"))).getAsJsonObject();
        if (before.get("leaves").getAsInt() != leaves(player)) throw new IllegalStateException("saved leaf count");
      }
      Files.writeString(dir.resolve(restart ? "tea-restart.json" : "tea-result.json"), new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(row));
      player.setGameMode(GameType.SPECTATOR);
    } catch (Exception e) {
      try { Files.writeString(dir.resolve("tea-error.txt"), e.toString()); } catch (Exception ignored) {}
      throw new RuntimeException(e);
    }
  }
  private int count(net.minecraft.server.level.ServerPlayer player, net.minecraft.world.item.Item item) {
    int n = 0;
    for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
      var stack = player.getInventory().getItem(i); if (stack.is(item)) n += stack.getCount();
    }
    return n;
  }
  private int leaves(net.minecraft.server.level.ServerPlayer player) {
    int n = 0;
    for (var origin : com.heishandashu.teacraft.core.TeaOrigin.values()) n += count(player, com.heishandashu.teacraft.item.TeaItems.freshLeaf(origin));
    return n;
  }

  private void capture(Minecraft mc, String name) throws Exception {
    Path dir = mc.gameDirectory.toPath();
    var p = new BlockPos(X[view], 151, 0);
    var weather = new net.minecraft.client.renderer.state.level.WeatherRenderState();
    mc.levelRenderer.weatherEffectRenderer().extractRenderState(mc.level, 1.0F, mc.gameRenderer.mainCamera().position(), weather);
    var lines = new ArrayList<String>();
    int under = 0, leaking = 0;
    for (var column : weather.rainColumns) {
      if (Math.abs(column.x() - X[view]) <= 4 && Math.abs(column.z()) <= 4) {
        under++;
        if (column.bottomY() < 155) leaking++;
      }
    }
    lines.add("block=" + IDS[view]);
    lines.add("pack=" + Iris.getCurrentPackName());
    lines.add("active=" + Iris.isPackInUseQuick());
    lines.add("fallback=" + Iris.isFallback());
    lines.add("error=" + Iris.getStoredError());
    lines.add("rain=" + mc.level.getRainLevel(1.0F));
    lines.add("oit=" + mc.options.improvedTransparency().get());
    lines.add("camera=" + mc.gameRenderer.mainCamera().position());
    lines.add("roofY=154");
    lines.add("clientHeight=" + mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING, p.getX(), p.getZ()));
    lines.add("clientRainingUnder=" + mc.level.isRainingAt(p));
    lines.add("clientRainingOutside=" + mc.level.isRainingAt(p.offset(0, 0, 7)));
    lines.add("rainColumns=" + weather.rainColumns.size());
    lines.add("columnsOverRoof=" + under);
    lines.add("columnsBelowRoof=" + leaking);
    lines.add("production=" + Ic2Blocks.class.getProtectionDomain().getCodeSource().getLocation());
    Files.write(dir.resolve(name + ".txt"), lines);
    Screenshot.grab(mc.gameDirectory, name + ".png", mc.gameRenderer.mainRenderTarget(), 1, message -> {});
    mc.getSingleplayerServer().execute(() -> {
      var level = mc.getSingleplayerServer().overworld();
      try {
        Files.writeString(dir.resolve(name + "-server.txt"), "height="
            + level.getHeight(Heightmap.Types.MOTION_BLOCKING, p.getX(), p.getZ())
            + "\nrainingUnder=" + level.isRainingAt(p)
            + "\nrainingOutside=" + level.isRainingAt(p.offset(0, 0, 7)) + "\n");
      } catch (Exception e) { throw new RuntimeException(e); }
    });
  }
}
