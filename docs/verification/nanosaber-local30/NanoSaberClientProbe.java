package saberverification;

import com.google.gson.*;
import ic2.api.item.ElectricItem;
import ic2.core.item.ElectricItemManager;
import ic2.core.item.tool.AbstractItemNanoSaber;
import ic2.core.ref.Ic2Items;
import ic2.forge.NanoSaberCapabilities;
import java.nio.file.*;
import java.util.*;
import net.minecraft.client.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Temporary full-pack client probe; never included in the release. */
@Mod("saber_probe")
public final class NanoSaberClientProbe {
  int ticks, worldTicks, remaining = -1, slot;
  boolean started, closing, working;
  String last = "", measurement;
  volatile String error;
  final BlockPos chestPos = new BlockPos(2, 101, 0);
  Path file(String name) { return Minecraft.getInstance().gameDirectory.toPath().resolve(name); }
  void write(String name, Object value) throws Exception {
    Files.writeString(file(name), new GsonBuilder().setPrettyPrinting().create().toJson(value));
  }
  void check(boolean ok, String message) { if (!ok) throw new AssertionError(message); }
  public NanoSaberClientProbe() {
    NeoForge.EVENT_BUS.addListener(this::tick);
    NeoForge.EVENT_BUS.addListener(this::playerTick);
  }
  Map<String, Object> state(ItemStack stack) {
    return Map.of("charge", ElectricItem.manager.getCharge(stack), "active", AbstractItemNanoSaber.isActive(stack),
        "timer", NanoSaberCapabilities.getEnergyTick(stack));
  }
  void server(String[] args) throws Exception {
    var server = Minecraft.getInstance().getSingleplayerServer();
    var p = server.getPlayerList().getPlayers().getFirst(); var level = p.level();
    if (server.getWorldData() instanceof net.minecraft.world.level.storage.PrimaryLevelData data) data.withConfirmedWarning(true);
    switch (args[0]) {
      case "setup" -> {
        p.setGameMode(GameType.SURVIVAL); p.getInventory().clearContent();
        for (int x=-3; x<=3; x++) for(int z=-3; z<=3; z++) level.setBlock(new BlockPos(x,100,z), Blocks.STONE.defaultBlockState(),3);
        level.setBlock(chestPos, Blocks.CHEST.defaultBlockState(), 3);
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "tp @a 0 101 0 180 0");
        p.getInventory().setSelectedSlot(0);
        p.setItemInHand(InteractionHand.MAIN_HAND, ElectricItemManager.getCharged(Ic2Items.NANO_SABER, 160000));
        p.containerMenu.broadcastChanges();
      }
      case "checkactive" -> {
        check(AbstractItemNanoSaber.isActive(p.getMainHandItem()), "Native client use packet activated server saber");
        write("native-use.json", state(p.getMainHandItem()));
      }
      case "measure" -> { slot = Integer.parseInt(args[1]); measurement=args[1]; remaining=129; }
      case "prepare" -> {
        p.getInventory().clearContent();
        ItemStack saber=ElectricItemManager.getCharged(Ic2Items.NANO_SABER,123456);
        NanoSaberCapabilities.setActive(saber,true); NanoSaberCapabilities.setEnergyTick(saber,15);
        var chest=(ChestBlockEntity)level.getBlockEntity(chestPos); chest.setItem(0,saber); chest.setChanged();
        write("before-restart.json",state(saber));
      }
      case "restore" -> {
        var chest=(ChestBlockEntity)level.getBlockEntity(chestPos); ItemStack saber=chest.getItem(0);
        check(saber.is(Ic2Items.NANO_SABER),"Persisted saber exists");
        check(ElectricItem.manager.getCharge(saber)==123456 && NanoSaberCapabilities.getEnergyTick(saber)==15
            && AbstractItemNanoSaber.isActive(saber),"All pending state survives actual JVM restart");
        write("after-restart.json",state(saber));
        chest.setItem(0,ItemStack.EMPTY); chest.setChanged();
        p.getInventory().clearContent();p.getInventory().setItem(0,saber);
        measurement="restored";remaining=1;
      }
      default -> throw new IllegalArgumentException(args[0]);
    }
  }
  void playerTick(PlayerTickEvent.Post event) {
    if (!(event.getEntity() instanceof net.minecraft.server.level.ServerPlayer p) || remaining<0) return;
    try {
      if (remaining==129) {
        p.getInventory().clearContent();
        var saber=ElectricItemManager.getCharged(Ic2Items.NANO_SABER,160000);
        NanoSaberCapabilities.setActive(saber,true);p.getInventory().setItem(slot,saber);
        remaining=128; return;
      }
      if (--remaining>0) return;
      ItemStack saber=p.getInventory().getItem(measurement.equals("restored")?0:slot);
      double expected=measurement.equals("restored")?123392:160000-(slot<9?512:32);
      write("measure-"+measurement+".json",state(saber));
      check(ElectricItem.manager.getCharge(saber)==expected,"Natural server ticks drain exactly once: "+measurement);
      NanoSaberCapabilities.setActive(saber,false);NanoSaberCapabilities.setEnergyTick(saber,0);
      remaining=-1;working=false;write("done.json",last);
    } catch(Throwable t) { t.printStackTrace();error=t.toString();remaining=-1;working=false; }
  }
  void tick(ClientTickEvent.Post event) {
    var mc=Minecraft.getInstance();
    try {
      if(error!=null){write("error.json",error);error=null;}
      if(!started && ++ticks>80 && mc.gui.overlay()==null && mc.gui.screen() instanceof net.minecraft.client.gui.screens.TitleScreen){
        started=true;
        if(Files.exists(file("saves/SaberVerification/level.dat"))) mc.createWorldOpenFlows().openWorld("SaberVerification",()->{});
        else mc.createWorldOpenFlows().createFreshLevel("SaberVerification",new LevelSettings("SaberVerification",GameType.CREATIVE,LevelSettings.DifficultySettings.DEFAULT,true,WorldDataConfiguration.DEFAULT),new WorldOptions(42,false,false),WorldPresets::createNormalWorldDimensions,mc.gui.screen());
      }
      if(closing){if(mc.level==null)mc.stop();return;}
      if(mc.player==null||mc.level==null||++worldTicks<80)return;
      if(worldTicks==80){mc.options.pauseOnLostFocus=false;write("ready.json",true);}
      if(!Files.exists(file("request.txt"))||working)return;
      String request=Files.readString(file("request.txt")).trim();if(request.isEmpty()||request.equals(last))return;last=request;
      String[] args=request.split(" ");
      if(args[0].equals("quit")){closing=true;mc.disconnectWithSavingScreen();return;}
      if(args[0].equals("use")){
        mc.gameMode.useItem(mc.player,InteractionHand.MAIN_HAND);write("done.json",request);return;
      }
      working=true;mc.getSingleplayerServer().execute(()->{
        try{server(args);if(remaining<0){working=false;write("done.json",request);}}
        catch(Throwable t){t.printStackTrace();error=t.toString();working=false;}
      });
    } catch(Throwable t){t.printStackTrace();try{write("error.json",t.toString());}catch(Exception ignored){}}
  }
}
