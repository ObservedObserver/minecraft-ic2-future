package quarryverification;

import com.google.gson.*;
import java.nio.file.*;
import java.util.*;
import ic2.api.item.ElectricItem;
import dev.ic2.infrastructure.boring.*;
import ic2.core.ref.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.input.*;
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
import org.lwjgl.sdl.SDLVideo;

/** Temporary full-pack probe. UI clicks and production key mappings; never shipped. */
@Mod("quarry_probe")
public final class QuarryClientProbe {
  int ticks,worldTicks,captureTicks; boolean started,working,closing; String last="",capture;
  volatile String error;
  Path file(String name){return Minecraft.getInstance().gameDirectory.toPath().resolve(name);}
  void write(String name,Object value)throws Exception{Files.writeString(file(name),new GsonBuilder().setPrettyPrinting().create().toJson(value));}
  void check(boolean value,String message){if(!value)throw new AssertionError(message);}
  public QuarryClientProbe(){NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST,this::tick);}
  static final BlockPos SOLO=new BlockPos(0,104,0), RAIL=new BlockPos(8,107,0);
  void put(dev.ic2.infrastructure.quarry.QuarryEntity q,int i,ItemStack s){q.storage.setStack(i,net.neoforged.neoforge.transfer.item.ItemResource.of(s),s.getCount());}
  Map<String,Object> snap(dev.ic2.infrastructure.quarry.QuarryEntity q){var r=new LinkedHashMap<String,Object>();r.put("outputSide",q.outputSide);r.put("discardEnabled",q.discardEnabled);r.put("sample",q.discardSample(0).toString());r.put("eu",q.energy);r.put("credits",q.credits);r.put("running",q.running);r.put("assembled",q.assembled);r.put("status",q.status);r.put("width",q.width);r.put("depth",q.depth);r.put("workY",q.workY);r.put("stopY",q.stopY);r.put("cellX",q.cellX);r.put("cellZ",q.cellZ);r.put("headX",q.headX);r.put("headZ",q.headZ);r.put("layerPending",q.layerPending);r.put("owner",q.owner.toString());var slots=new ArrayList<String>();int drops=0;for(int i=0;i<32;i++){var s=q.storage.stack(i);slots.add(s.toString());if(i>=5&&s.is(Items.COBBLESTONE))drops+=s.getCount();}r.put("slots",slots);r.put("cobblestone",drops);return r;}
  void server(String[] parts)throws Exception{
    var server=Minecraft.getInstance().getSingleplayerServer();var p=server.getPlayerList().getPlayers().getFirst();var level=p.level();
    if(server.getWorldData() instanceof net.minecraft.world.level.storage.PrimaryLevelData data)data.withConfirmedWarning(true);
    if(parts[0].equals("setup")){
      p.closeContainer();p.setGameMode(GameType.CREATIVE);
      for(int x=-5;x<20;x++)for(int z=-12;z<6;z++)for(int y=100;y<112;y++)level.setBlock(new BlockPos(x,y,z),y==100?Blocks.STONE.defaultBlockState():Blocks.AIR.defaultBlockState(),2|16);
      level.setBlockAndUpdate(SOLO,dev.ic2.infrastructure.quarry.QuarryRegistry.MINER.get().defaultBlockState());
      level.setBlockAndUpdate(RAIL,dev.ic2.infrastructure.quarry.QuarryRegistry.CONTROLLER.get().defaultBlockState());
      for(var pos:new BlockPos[]{SOLO,RAIL}){var q=(dev.ic2.infrastructure.quarry.QuarryEntity)level.getBlockEntity(pos);q.owner=p.getUUID();q.energy=65536;put(q,0,new ItemStack(Items.TNT,8));q.changed();}
      var q=(dev.ic2.infrastructure.quarry.QuarryEntity)level.getBlockEntity(SOLO);q.stopY=101;
      for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)for(int y=101;y<=103;y++)level.setBlock(new BlockPos(x,y,z),Blocks.STONE.defaultBlockState(),2|16);
      level.setBlockAndUpdate(SOLO.below(),Blocks.BEDROCK.defaultBlockState());level.setBlockAndUpdate(SOLO.below(2),Blocks.BEDROCK.defaultBlockState());level.setBlockAndUpdate(SOLO.below(3),Blocks.DIAMOND_ORE.defaultBlockState());
      level.setBlockAndUpdate(SOLO.east(),Blocks.CHEST.defaultBlockState());
      put(q,5,new ItemStack(Items.COBBLESTONE,12));
      p.getInventory().clearContent();p.getInventory().setItem(0,new ItemStack(Items.COBBLESTONE,32));p.getInventory().setItem(1,new ItemStack(dev.ic2.infrastructure.quarry.QuarryRegistry.MINER_ITEM.get()));
      server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"tp @a 0 104 2 180 20");p.getAbilities().flying=true;p.onUpdateAbilities();dev.ic2.infrastructure.quarry.QuarryMenu.open(p,q);
    }else if(parts[0].equals("menu")){
      p.closeContainer();var pos=parts[1].equals("solo")?SOLO:RAIL;server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"tp @a "+pos.getX()+" "+pos.getY()+" "+(pos.getZ()+2)+" 180 20");dev.ic2.infrastructure.quarry.QuarryMenu.open(p,(dev.ic2.infrastructure.quarry.QuarryEntity)level.getBlockEntity(pos));
    }else if(parts[0].equals("blocked")){
      var q=(dev.ic2.infrastructure.quarry.QuarryEntity)level.getBlockEntity(SOLO);q.running=false;q.workY=103;q.stopY=103;q.cellX=q.cellZ=0;q.layerPending=false;q.timer=0;
      for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)level.setBlock(new BlockPos(x,103,z),Blocks.STONE.defaultBlockState(),2|16);
      level.setBlockAndUpdate(SOLO.below(),Blocks.DIAMOND_ORE.defaultBlockState());
      for(int i=5;i<32;i++)put(q,i,new ItemStack(Items.DIRT,64));
      var chest=(net.minecraft.world.level.block.entity.ChestBlockEntity)level.getBlockEntity(SOLO.east());for(int i=0;i<27;i++)chest.setItem(i,new ItemStack(Items.DIRT,64));q.changed();
    }else if(parts[0].equals("unblock")){
      var chest=(net.minecraft.world.level.block.entity.ChestBlockEntity)level.getBlockEntity(SOLO.east());chest.clearContent();
    }else if(parts[0].equals("snapshot")){
      var q=(dev.ic2.infrastructure.quarry.QuarryEntity)level.getBlockEntity(SOLO);var all=new LinkedHashMap<String,Object>();all.put("solo",snap(q));all.put("rail",snap((dev.ic2.infrastructure.quarry.QuarryEntity)level.getBlockEntity(RAIL)));
      var chest=(net.minecraft.world.level.block.entity.ChestBlockEntity)level.getBlockEntity(SOLO.east());var inventory=new ArrayList<String>();int diamond=0,cobble=0,dirt=0;for(int i=0;i<27;i++){var stack=chest.getItem(i);inventory.add(stack.toString());if(stack.is(Items.DIAMOND))diamond+=stack.getCount();if(stack.is(Items.COBBLESTONE))cobble+=stack.getCount();if(stack.is(Items.DIRT))dirt+=stack.getCount();}all.put("chest",inventory);all.put("diamonds",diamond);all.put("cobble",cobble);all.put("dirt",dirt);all.put("bedrock",level.getBlockState(SOLO.below()).is(Blocks.BEDROCK)&&level.getBlockState(SOLO.below(2)).is(Blocks.BEDROCK));all.put("lowestCleared",level.getBlockState(SOLO.below(3)).isAir());all.put("held",p.containerMenu.getCarried().toString());all.put("hotbar0",p.getInventory().getItem(0).toString());write(parts[1]+".json",all);
    }else if(parts[0].equals("freeze")){
      var q=(dev.ic2.infrastructure.quarry.QuarryEntity)level.getBlockEntity(SOLO);q.running=false;q.changed();
    }
  }

  void tick(ClientTickEvent.Post event){
    var mc=Minecraft.getInstance();
    try{
      if(error!=null){write("error.json",error);error=null;}
      if(!started&&++ticks>80&&mc.gui.overlay()==null&&mc.gui.screen() instanceof net.minecraft.client.gui.screens.TitleScreen){
        started=true;
        if(Files.exists(file("saves/QuarryVerification/level.dat")))mc.createWorldOpenFlows().openWorld("QuarryVerification",()->{});
        else mc.createWorldOpenFlows().createFreshLevel("QuarryVerification",new LevelSettings("QuarryVerification",GameType.CREATIVE,LevelSettings.DifficultySettings.DEFAULT,true,WorldDataConfiguration.DEFAULT),new WorldOptions(42,false,false),WorldPresets::createNormalWorldDimensions,mc.gui.screen());
      }
      if(closing){if(mc.level==null)mc.stop();return;}
      if(mc.player==null||mc.level==null||++worldTicks<80)return;
      if(worldTicks==80){mc.options.pauseOnLostFocus=false;mc.options.guiScale().set(2);write("ready.json",true);}
      if(capture!=null&&++captureTicks>12){
        Screenshot.grab(mc.gameDirectory,capture+".png",mc.gameRenderer.mainRenderTarget(),1,c->{});
        write("done.json",last);capture=null;return;
      }
      if(!Files.exists(file("request.txt"))||working||capture!=null)return;
      String request=Files.readString(file("request.txt")).trim();if(request.isEmpty()||request.equals(last))return;last=request;
      var parts=request.split(" ");String action=parts[0];
      if(action.equals("quit")){write("done.json",request);closing=true;mc.disconnectWithSavingScreen();return;}
      if(action.equals("hudoff")){if(!mc.gui.hud.isHidden())mc.gui.hud.toggle();write("done.json",request);return;}
      if(action.equals("click")){
        var screen=mc.gui.screen();check(screen!=null,"screen open for click");
        Button found=null;for(var child:screen.children())if(child instanceof Button b&&b.visible&&b.getMessage().getString().contains(parts[1])){found=b;break;}
        check(found!=null,"visible button "+parts[1]);
        var eventClick=new MouseButtonEvent(found.getX()+found.getWidth()/2.0,found.getY()+found.getHeight()/2.0,new MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT,0));
        check(screen.mouseClicked(eventClick,false),"button click consumed");screen.mouseReleased(eventClick);
      }else if(action.equals("slot")){
        check(mc.player.containerMenu instanceof dev.ic2.infrastructure.quarry.QuarryMenu,"native menu");
        mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId,Integer.parseInt(parts[1]),Integer.parseInt(parts[2]),ContainerInput.valueOf(parts[3]),mc.player);
      }else if(action.equals("key")){
        int key=parts[1].equals("auto")?com.mojang.blaze3d.platform.InputConstants.KEY_F7:com.mojang.blaze3d.platform.InputConstants.KEY_F8;
        KeyMapping.click(com.mojang.blaze3d.platform.InputConstants.Type.KEYBOARD.getOrCreate(key));
      }else if(action.equals("focus")){
        SDLVideo.SDL_RestoreWindow(mc.getWindow().handle());SDLVideo.SDL_RaiseWindow(mc.getWindow().handle());
      }else if(action.equals("blur"))SDLVideo.SDL_MinimizeWindow(mc.getWindow().handle());
      else if(action.equals("clientstate"))write(parts[1]+".json",Map.of("active",mc.isWindowActive(),"up",mc.options.keyUp.isDown(),"down",mc.options.keyDown.isDown(),"screen",mc.gui.screen()==null?"none":mc.gui.screen().getClass().getName()));
      else if(action.equals("capture")){capture=parts[1];captureTicks=0;return;}
      else{
        working=true;mc.getSingleplayerServer().execute(()->{try{server(parts);write("done.json",request);}catch(Throwable t){t.printStackTrace();error=t.toString();}finally{working=false;}});return;
      }
      write("done.json",request);
    }catch(Throwable t){t.printStackTrace();try{write("error.json",t.toString());}catch(Exception ignored){}}
  }
}
