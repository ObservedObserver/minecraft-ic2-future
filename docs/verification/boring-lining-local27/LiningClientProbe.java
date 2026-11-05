package liningverification;

import com.google.gson.*;
import java.nio.file.*;
import java.util.*;
import ic2.api.item.ElectricItem;
import ic2.core.entity.boring.*;
import ic2.core.ref.*;
import net.minecraft.client.*;
import net.minecraft.core.*;
import net.minecraft.world.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.presets.*;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** Isolated final-JAR verification. Not part of the production mod. */
@Mod("lining_probe")
public final class LiningClientProbe {
  int ticks,worldTicks,captureTicks; boolean started,working,closing,driving,recording;String last="",capture;
  final List<Map<String,Object>> trajectory=new ArrayList<>();
  volatile String error;
  Path file(String name){return Minecraft.getInstance().gameDirectory.toPath().resolve(name);}
  void write(String name,Object value)throws Exception{Files.writeString(file(name),new GsonBuilder().setPrettyPrinting().create().toJson(value));}
  void check(boolean value,String message){if(!value)throw new AssertionError(message);}
  public LiningClientProbe(){NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST,this::tick);}
  void server(String[] parts)throws Exception{
    var server=Minecraft.getInstance().getSingleplayerServer();var p=server.getPlayerList().getPlayers().getFirst();var level=p.level();
    if(server.getWorldData() instanceof net.minecraft.world.level.storage.PrimaryLevelData data)data.withConfirmedWarning(true);
    var machines=level.getEntities(Ic2Entities.BORING_MACHINE,e->true);
    if(parts[0].equals("setup")||parts[0].equals("seven")){
      int size=parts[0].equals("seven")?7:3;
      p.stopRiding();p.closeContainer();for(var old:machines)old.discard();
      for(int x=-5;x<=5;x++)for(int z=-20;z<=8;z++){
        level.setBlock(new BlockPos(x,100,z),Blocks.STONE.defaultBlockState(),2|16);
        for(int y=101;y<=108;y++)level.setBlock(new BlockPos(x,y,z),Blocks.AIR.defaultBlockState(),2|16);
      }
      var m=new BoringMachineEntity(Ic2Entities.BORING_MACHINE,level);m.place(new BlockPos(0,101,0),Direction.NORTH,p.getUUID());
      int edge=(size+1)/2;
      for(int d=3;d<=16;d++)for(int x=-edge;x<=edge;x++)for(int y=-1;y<=size;y++)
        level.setBlock(m.cell(x,y,d),Blocks.DEEPSLATE.defaultBlockState(),2|16);
      m.inventory.setItem(0,new ItemStack(size==7?Ic2Items.BORING_HEAD_7:Ic2Items.BORING_HEAD_3));
      m.inventory.setItem(1,new ItemStack(Ic2Items.ENERGY_CRYSTAL));ElectricItem.manager.charge(m.inventory.getItem(1),200000,Integer.MAX_VALUE,true,false);
      m.inventory.setItem(2,new ItemStack(Ic2Items.DIAMOND_DRILL));m.inventory.setItem(5,new ItemStack(Ic2Items.BORING_LINING));
      m.inventory.setItem(6,new ItemStack(Ic2Items.BORING_CARGO));m.energy=65536;level.addFreshEntity(m);
      p.setGameMode(GameType.CREATIVE);p.getInventory().clearContent();
      p.getInventory().setItem(0,new ItemStack(Items.BRICKS,64));
      p.getInventory().setItem(1,new ItemStack(Items.CONCRETE.pick(DyeColor.RED),64));
      p.getInventory().setItem(2,new ItemStack(Items.OAK_PLANKS,64));
      p.getInventory().setItem(3,new ItemStack(Items.STONE_SLAB,64));
      server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"tp @a 0 104 2");m.open(p);
    }else{
      check(machines.size()==1,"exactly one test machine");var m=machines.getFirst();
      if(parts[0].equals("menu"))m.open(p);
      else if(parts[0].equals("view")){
        p.closeContainer();
        p.getAbilities().flying=true;p.onUpdateAbilities();
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"tp @a 8 108 8 135 20");
      }
      else if(parts[0].equals("snapshot")){
        var row=new LinkedHashMap<String,Object>();row.put("uuid",m.getUUID().toString());row.put("position",m.position().toString());
        row.put("anchor",m.anchor().toString());row.put("energy",m.energy);row.put("battery",ElectricItem.manager.getCharge(m.inventory.getItem(1)));
        row.put("mode",m.liningMode);row.put("status",m.status());row.put("rider",m.isVehicle());
        row.put("gear",m.speedGear);row.put("head_size",m.headSize());row.put("head_damage",m.inventory.getItem(0).getDamageValue());
        row.put("head_max_damage",m.inventory.getItem(0).getMaxDamage());
        row.put("in_transit",m.inTransit());row.put("travel_progress",m.travelProgress());row.put("travel_ticks",m.travelTicks());
        var slots=new ArrayList<String>();for(int i=0;i<36;i++)slots.add(m.inventory.getItem(i).toString());row.put("slots",slots);
        int brick=0,concrete=0,wood=0;
        for(int x=-2;x<=2;x++)for(int z=-20;z<=2;z++)for(int y=100;y<=104;y++){
          var state=level.getBlockState(new BlockPos(x,y,z));
          if(state.is(Blocks.BRICKS))brick++;if(state.is(Blocks.CONCRETE.pick(DyeColor.RED)))concrete++;if(state.is(Blocks.OAK_PLANKS))wood++;
        }
        row.put("bricks_placed",brick);row.put("concrete_placed",concrete);row.put("planks_placed",wood);
        write(parts[1]+".json",row);
      }
    }
  }
  void tick(ClientTickEvent.Post event){
    var mc=Minecraft.getInstance();
    try{
      if(error!=null){write("error.json",error);error=null;}
      if(!started&&++ticks>80&&mc.gui.overlay()==null&&mc.gui.screen() instanceof net.minecraft.client.gui.screens.TitleScreen){
        started=true;
        if(Files.exists(file("saves/LiningVerification/level.dat")))mc.createWorldOpenFlows().openWorld("LiningVerification",()->{});
        else mc.createWorldOpenFlows().createFreshLevel("LiningVerification",new LevelSettings("LiningVerification",GameType.CREATIVE,LevelSettings.DifficultySettings.DEFAULT,true,WorldDataConfiguration.DEFAULT),new WorldOptions(42,false,false),WorldPresets::createNormalWorldDimensions,mc.gui.screen());
      }
      if(closing){if(mc.level==null)mc.stop();return;}
      if(mc.player==null||mc.level==null||++worldTicks<80)return;
      if(worldTicks==80){mc.options.pauseOnLostFocus=false;mc.options.guiScale().set(2);write("ready.json",true);}
      if(driving)ClientPacketDistributor.sendToServer(new BoringInput(1));
      if(recording&&mc.player.getVehicle() instanceof BoringMachineEntity m){
        trajectory.add(Map.of("tick",worldTicks,"x",m.getX(),"y",m.getY(),"z",m.getZ(),"head",m.headSize()));
      }
      if(capture!=null&&++captureTicks>12){
        Screenshot.grab(mc.gameDirectory,capture+".png",mc.gameRenderer.mainRenderTarget(),1,c->{});
        write("done.json",last);capture=null;return;
      }
      if(!Files.exists(file("request.txt"))||working||capture!=null)return;
      String request=Files.readString(file("request.txt")).trim();if(request.isEmpty()||request.equals(last))return;last=request;
      var parts=request.split(" ");String action=parts[0];
      if(action.equals("quit")){driving=false;closing=true;mc.disconnectWithSavingScreen();return;}
      if(action.equals("insert")){
        check(mc.player.containerMenu instanceof BoringMenu,"native assembly menu");int source=63+Integer.parseInt(parts[1]);
        mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId,source,0,ContainerInput.PICKUP,mc.player);
        mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId,7,0,ContainerInput.PICKUP,mc.player);
        mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId,source,0,ContainerInput.PICKUP,mc.player);
      }else if(action.equals("button"))mc.gameMode.handleInventoryButtonClick(mc.player.containerMenu.containerId,Integer.parseInt(parts[1]));
      else if(action.equals("drive")){driving=Boolean.parseBoolean(parts[1]);if(!driving)ClientPacketDistributor.sendToServer(new BoringInput(0));}
      else if(action.equals("record")){
        recording=Boolean.parseBoolean(parts[1]);
        if(recording)trajectory.clear();else write(parts[2]+".json",trajectory);
      }
      else if(action.equals("capture")){capture=parts[1];captureTicks=0;if(capture.contains("model")&&!mc.gui.hud.isHidden())mc.gui.hud.toggle();return;}
      else{
        working=true;mc.getSingleplayerServer().execute(()->{try{server(parts);write("done.json",request);}catch(Throwable t){t.printStackTrace();error=t.toString();}finally{working=false;}});return;
      }
      write("done.json",request);
    }catch(Throwable t){try{write("error.json",t.toString());}catch(Exception ignored){}}
  }
}
