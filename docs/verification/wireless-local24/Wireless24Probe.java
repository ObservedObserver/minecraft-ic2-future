package wireless24;

import com.google.gson.*;
import ic2.core.block.wireless.*;
import ic2.core.block.wireless.TileEntityWirelessPower.Mode;
import ic2.core.event.WorldData;
import ic2.core.ref.*;
import java.nio.file.*;
import java.util.*;
import net.irisshaders.iris.Iris;
import net.minecraft.client.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.*;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Disposable fixture/controller. Pairing and GUI changes use production client packets. */
@Mod("wireless24_probe")
public final class Wireless24Probe {
  static final BlockPos[] POS = {new BlockPos(1,101,1), new BlockPos(3,101,1), new BlockPos(3,101,3)};
  int ticks, worldTicks, exitTicks;
  boolean started, exiting;
  String done = "";
  Path file(String name) { return Minecraft.getInstance().gameDirectory.toPath().resolve(name); }
  public Wireless24Probe() { NeoForge.EVENT_BUS.addListener(this::tick); }
  TileEntityWirelessPower node(net.minecraft.server.level.ServerLevel level, int i) {
    return (TileEntityWirelessPower) level.getBlockEntity(POS[i]);
  }
  void command(String text) {
    var s = Minecraft.getInstance().getSingleplayerServer();
    s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), text);
  }
  void tick(ClientTickEvent.Post event) {
    var mc = Minecraft.getInstance();
    try {
      if (exiting) { if (mc.level == null && ++exitTicks > 80) mc.stop(); return; }
      if (!started && ++ticks > 120 && mc.gui.overlay() == null) {
        started = true;
        mc.options.pauseOnLostFocus = false;
        mc.options.renderDistance().set(6);
        if (Boolean.getBoolean("wireless.reopen")) mc.createWorldOpenFlows().openWorld("Wireless24", () -> {});
        else mc.createWorldOpenFlows().createFreshLevel("Wireless24",
            new LevelSettings("Wireless24", GameType.CREATIVE, LevelSettings.DifficultySettings.DEFAULT, true, WorldDataConfiguration.DEFAULT),
            new WorldOptions(42L, false, false), WorldPresets::createNormalWorldDimensions, mc.gui.screen());
      }
      if (mc.gui.screen() instanceof net.minecraft.client.gui.screens.BackupConfirmScreen screen) {
        for (var child : screen.children()) if (child instanceof net.minecraft.client.gui.components.Button b
            && b.getMessage().equals(net.minecraft.network.chat.Component.translatable("selectWorld.backupJoinSkipButton"))) { b.onPress(null); break; }
      }
      if (mc.player == null || mc.level == null) return;
      if (++worldTicks == 100) Files.writeString(file("ready"), "ready");
      if (!Files.exists(file("request.json"))) return;
      var req = JsonParser.parseString(Files.readString(file("request.json"))).getAsJsonObject();
      String id = req.get("id").getAsString();
      if (id.equals(done)) return;
      done = id;
      String action = req.get("action").getAsString();
      switch (action) {
        case "use" -> {
          var pos = POS[req.get("node").getAsInt()];
          mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
              new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        }
        case "click" -> {
          if (!(mc.gui.screen() instanceof GuiWirelessPower g)) throw new IllegalStateException("wireless menu not open");
          g.mouseClicked(g.getX() + req.get("x").getAsInt(), g.getY() + req.get("y").getAsInt(), 0);
        }
        case "air" -> mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
        case "close" -> mc.player.closeContainer();
        case "shot" -> Screenshot.grab(mc.gameDirectory, req.get("name").getAsString()+".png", mc.gameRenderer.mainRenderTarget(), 1, c -> {});
        case "quit" -> { exiting = true; mc.disconnectWithSavingScreen(); }
        default -> mc.getSingleplayerServer().execute(() -> serverAction(action, req));
      }
      Files.writeString(file("done.txt"), id);
    } catch (Throwable t) {
      t.printStackTrace();
      try { Files.writeString(file("probe-error.txt"), t.toString()); } catch (Exception ignored) {}
      exiting = true; mc.disconnectWithSavingScreen();
    }
  }
  void serverAction(String action, JsonObject req) {
    var mc = Minecraft.getInstance();
    var s = mc.getSingleplayerServer();
    var level = s.overworld();
    var player = s.getPlayerList().getPlayers().getFirst();
    try {
      switch (action) {
        case "setup" -> {
          for (int x=-1;x<=7;x++) for(int z=-1;z<=6;z++) {
            level.setBlock(new BlockPos(x,100,z), Blocks.STONE.defaultBlockState(),3);
            for(int y=101;y<=105;y++) level.setBlock(new BlockPos(x,y,z), Blocks.AIR.defaultBlockState(),3);
          }
          for(int i=0;i<3;i++) {
            level.setBlock(POS[i],Ic2Blocks.WIRELESS_POWER_COIL.defaultBlockState(),3);
            var n=node(level,i); n.onPlaced(ItemStack.EMPTY,player,Direction.NORTH);
            n.mode=i==0?Mode.TX:i==1?Mode.RELAY:Mode.RX;
            n.coreSlot.put(0,new ItemStack(Ic2Items.WIRELESS_COPPER_CORE));
          }
          String[] ores={"lead_ore","tin_ore","uranium_ore","deepslate_lead_ore","deepslate_tin_ore","deepslate_uranium_ore"};
          for(int i=0;i<ores.length;i++) level.setBlock(new BlockPos(i,102,-1),net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(net.minecraft.resources.Identifier.fromNamespaceAndPath("ic2",ores[i])).defaultBlockState(),3);
          level.setBlock(new BlockPos(4,101,1), Ic2Blocks.COPPER_CABLE.defaultBlockState(),3);
          level.setBlock(new BlockPos(5,101,1), Ic2Blocks.BATBOX.defaultBlockState(),3);
          command("tp @a 2.5 101 4.5 180 30");
          command("time set 18000"); command("weather clear");
        }
        case "command" -> command(req.get("text").getAsString());
        case "tool" -> player.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Ic2Items.FREQUENCY_TRANSMITTER));
        case "empty" -> player.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        case "offline" -> {
          var tag=new CompoundTag();tag.putString("dimension",level.dimension().identifier().toString());
          tag.putLong("pos",new BlockPos(20000000,100,20000000).asLong());tag.putString("identity","offline-client-fixture");
          CustomData.update(DataComponents.CUSTOM_DATA,player.getMainHandItem(),t->t.put("wirelessTarget",tag));
        }
        case "cold" -> {
          node(level,0).stored=1024;node(level,1).stored=0;node(level,2).stored=0;
          var battery=(ic2.core.block.wiring.tileentity.TileEntityElectricBlock)level.getBlockEntity(new BlockPos(5,101,1));
          var e=battery.getComponent(ic2.core.block.comp.Energy.class);e.addEnergy(e.getCapacity()-64);
        }
        case "local" -> { node(level,0).stored=0;node(level,1).stored=4096;node(level,2).stored=0; }
        case "freeze" -> {
          double[] eu={123.125,45.5,7.75};
          for(int i=0;i<3;i++) {var n=node(level,i);n.enabled=false;n.stored=eu[i];n.setChanged();}
        }
        case "far" -> command("tp @a 4096 110 4096");
        case "home" -> command("tp @a 2.5 101 4.5 180 30");
        case "recover" -> {
          level.setBlock(new BlockPos(4,101,1),Blocks.AIR.defaultBlockState(),3);
          level.setBlock(new BlockPos(5,101,1),Blocks.AIR.defaultBlockState(),3);
          for(int i=0;i<3;i++){var n=node(level,i);n.enabled=true;n.stored=i==0?32:0;n.totalLoss=0;n.setChanged();}
        }
        case "record" -> {
          var row=new LinkedHashMap<String,Object>();
          row.put("label",req.get("name").getAsString());row.put("gameTime",level.getGameTime());
          row.put("irisActive",Iris.isPackInUseQuick());row.put("irisFallback",Iris.isFallback());row.put("shader",Iris.getCurrentPackName());row.put("shaderError",String.valueOf(Iris.getStoredError()));
          row.put("player",player.blockPosition().toShortString());
          row.put("serverSelection",player.getMainHandItem().getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getCompoundOrEmpty("wirelessTarget").toString());
          var nodes=new ArrayList<Map<String,Object>>();
          for(int i=0;i<3;i++){
            var n=node(level,i);var info=new LinkedHashMap<String,Object>();
            info.put("mode",n.mode.name());info.put("identity",n.identity());info.put("eu",n.stored);info.put("loss",n.totalLoss);
            info.put("enabled",n.enabled);info.put("loading",n.chunkLoading);info.put("ticking",n.isTicking(level));
            info.put("upstream",n.upstreamDisplay);info.put("downstream",n.downstreamDisplay);
            info.put("clientPresent",mc.level.getBlockEntity(POS[i])!=null);
            info.put("selfTicket",level.getDataStorage().computeIfAbsent(TicketStorage.TYPE).getTickets(ChunkPos.pack(POS[i])).stream().anyMatch(t->t.getType()==ic2.core.ChunkLoaderLogic.TICKET_TYPE));
            var chunks=WorldData.get(level).chunkLoaders.get(POS[i]);info.put("selectedChunkCount",chunks==null?0:chunks.size());
            nodes.add(info);
          }
          row.put("nodes",nodes);
          var be=level.getBlockEntity(new BlockPos(5,101,1));
          if(be instanceof ic2.core.block.wiring.tileentity.TileEntityElectricBlock battery) row.put("localLoadEU",battery.getComponent(ic2.core.block.comp.Energy.class).getEnergy());
          if(mc.player.containerMenu instanceof ContainerWirelessPower menu){row.put("menuLoading",menu.base.chunkLoading);row.put("menuEU",menu.base.stored);row.put("menuMode",menu.base.mode.name());}
          Files.writeString(file(req.get("name").getAsString()+".json"),new GsonBuilder().setPrettyPrinting().create().toJson(row));
        }
        default -> throw new IllegalArgumentException(action);
      }
    }catch(Throwable t){t.printStackTrace();try{Files.writeString(file("probe-error.txt"),t.toString());}catch(Exception ignored){}}
  }
}
