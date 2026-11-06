package storageverification;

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
@Mod("storage_probe")
public final class StorageClientProbe {
  int ticks,worldTicks,captureTicks; boolean started,working,closing; String last="",capture;
  volatile String error;
  Path file(String name){return Minecraft.getInstance().gameDirectory.toPath().resolve(name);}
  void write(String name,Object value)throws Exception{Files.writeString(file(name),new GsonBuilder().setPrettyPrinting().create().toJson(value));}
  void check(boolean value,String message){if(!value)throw new AssertionError(message);}
  public StorageClientProbe(){NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST,this::tick);}
  void server(String[] parts)throws Exception{
    var server=Minecraft.getInstance().getSingleplayerServer();var p=server.getPlayerList().getPlayers().getFirst();var level=p.level();
    if(server.getWorldData() instanceof net.minecraft.world.level.storage.PrimaryLevelData data)data.withConfirmedWarning(true);
    var machines=level.getEntities(dev.ic2.infrastructure.Infrastructure.BORING_ENTITY.get(),e->true);
    if(parts[0].equals("setup")||parts[0].equals("legacy")){
      boolean legacy=parts[0].equals("legacy");
      p.stopRiding();p.closeContainer();for(var old:machines)old.discard();
      for(int x=-5;x<=5;x++)for(int z=-24;z<=8;z++){
        level.setBlock(new BlockPos(x,100,z),Blocks.STONE.defaultBlockState(),2|16);
        for(int y=101;y<=108;y++)level.setBlock(new BlockPos(x,y,z),Blocks.AIR.defaultBlockState(),2|16);
      }
      var m=new BoringMachineEntity(dev.ic2.infrastructure.Infrastructure.BORING_ENTITY.get(),level);m.place(new BlockPos(0,101,0),Direction.NORTH,p.getUUID());
      for(int d=3;d<=18;d++)for(int x=-2;x<=2;x++)for(int y=-1;y<=3;y++)
        level.setBlock(m.cell(x,y,d),Blocks.DEEPSLATE.defaultBlockState(),2|16);
      m.inventory.setItem(0,new ItemStack(dev.ic2.infrastructure.Infrastructure.BORING_HEAD_3.get()));
      m.inventory.setItem(1,new ItemStack(Ic2Items.ENERGY_CRYSTAL));ElectricItem.manager.charge(m.inventory.getItem(1),100000,Integer.MAX_VALUE,true,false);
      m.inventory.setItem(2,new ItemStack(Ic2Items.DIAMOND_DRILL));m.inventory.setItem(5,new ItemStack(dev.ic2.infrastructure.Infrastructure.BORING_LINING.get()));
      m.inventory.setItem(6,new ItemStack(dev.ic2.infrastructure.Infrastructure.BORING_CARGO.get()));m.energy=65536;level.addFreshEntity(m);
      if(legacy){
        m.inventory.setItem(7,new ItemStack(Items.BRICKS,12));m.inventory.setItem(9,new ItemStack(Items.BRICKS,64));
        var named=new ItemStack(Items.BRICKS,5);named.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("legacy keep"));
        m.inventory.setItem(10,named);m.inventory.setItem(35,new ItemStack(Items.DIAMOND,41));
      }else{
        m.inventory.setItem(5,new ItemStack(dev.ic2.infrastructure.Infrastructure.BORING_LINING_ADVANCED.get()));
        m.inventory.setItem(BoringParts.CARGO+27,new ItemStack(Items.DIAMOND,17));
        m.inventory.setItem(BoringParts.CARGO_LIMIT-1,new ItemStack(Items.EMERALD,19));
        m.inventory.setItem(BoringParts.supplySlot(53),new ItemStack(Items.OAK_PLANKS,31));
        m.selectMaterial(new ItemStack(Items.BRICKS));
      }
      p.setGameMode(GameType.SURVIVAL);p.getInventory().clearContent();
      p.getInventory().setItem(0,new ItemStack(Items.BRICKS,32));
      p.getInventory().setItem(1,new ItemStack(Items.CONCRETE.pick(DyeColor.RED),64));
      p.getInventory().setItem(2,new ItemStack(Items.OAK_PLANKS,64));
      server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"tp @a 0 104 2");m.open(p);
    }else{
      check(machines.size()==1,"exactly one machine");var m=machines.getFirst();
      if(parts[0].equals("menu"))m.open(p);
      else if(parts[0].equals("view")){
        p.stopRiding();p.closeContainer();p.setGameMode(GameType.SPECTATOR);
        var display=new BoringMachineEntity(dev.ic2.infrastructure.Infrastructure.BORING_ENTITY.get(),level);
        display.place(new BlockPos(0,101,5),Direction.NORTH,p.getUUID());
        for(int i=0;i<7;i++)display.inventory.setItem(i,m.inventory.getItem(i).copy());
        display.inventory.setItem(3,new ItemStack(dev.ic2.infrastructure.Infrastructure.BORING_WATER.get()));
        display.inventory.setItem(4,new ItemStack(dev.ic2.infrastructure.Infrastructure.BORING_COOLING.get()));
        level.addFreshEntity(display);
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"tp @a 5 105 0 45 22");
        var mc=Minecraft.getInstance();mc.execute(()->{mc.options.setCameraType(CameraType.FIRST_PERSON);});
      }
      else if(parts[0].equals("fillcargo")){
        p.stopRiding();for(int i=9;i<m.cargoEnd();i++)m.inventory.setItem(i,new ItemStack(Items.DIRT,64));m.open(p);
      }else if(parts[0].equals("emptycargo")){
        m.inventory.setItem(9,ItemStack.EMPTY);
      }else if(parts[0].equals("refill")){
        m.inventory.setItem(7,new ItemStack(Items.BRICKS,64));
      }else if(parts[0].equals("snapshot")){
        var row=new LinkedHashMap<String,Object>();row.put("uuid",m.getUUID().toString());row.put("position",m.position().toString());
        row.put("anchor",m.anchor().toString());row.put("energy",m.energy);row.put("battery",ElectricItem.manager.getCharge(m.inventory.getItem(1)));
        row.put("mode",m.liningMode);row.put("status",m.status());row.put("rider",m.isVehicle());
        row.put("gear",m.speedGear);row.put("head_damage",m.inventory.getItem(0).getDamageValue());
        row.put("in_transit",m.inTransit());row.put("travel_progress",m.travelProgress());row.put("travel_ticks",m.travelTicks());
        var slots=new ArrayList<String>();for(int i=0;i<m.inventory.getContainerSize();i++)slots.add(m.inventory.getItem(i).toString());row.put("slots",slots);
        try{
          row.put("automatic",m.getClass().getMethod("automatic").invoke(m));
          row.put("material",m.getClass().getMethod("liningMaterial").invoke(m).toString());
          row.put("material_count",m.getClass().getMethod("materialCount").invoke(m));
          row.put("supply_capacity",m.getClass().getMethod("supplyCapacity").invoke(m));
          row.put("cargo_capacity",m.cargoEnd()-9);
          if(p.containerMenu instanceof BoringMenu menu){row.put("tab",menu.tab());row.put("page",menu.page());}
        }catch(NoSuchMethodException ignored){}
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
        if(Files.exists(file("saves/StorageVerification/level.dat")))mc.createWorldOpenFlows().openWorld("StorageVerification",()->{});
        else mc.createWorldOpenFlows().createFreshLevel("StorageVerification",new LevelSettings("StorageVerification",GameType.CREATIVE,LevelSettings.DifficultySettings.DEFAULT,true,WorldDataConfiguration.DEFAULT),new WorldOptions(42,false,false),WorldPresets::createNormalWorldDimensions,mc.gui.screen());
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
      if(action.equals("quit")){closing=true;mc.disconnectWithSavingScreen();return;}
      if(action.equals("click")){
        var screen=mc.gui.screen();check(screen!=null,"screen open for click");
        Button found=null;for(var child:screen.children())if(child instanceof Button b&&b.visible&&b.getMessage().getString().contains(parts[1])){found=b;break;}
        check(found!=null,"visible button "+parts[1]);
        var eventClick=new MouseButtonEvent(found.getX()+found.getWidth()/2.0,found.getY()+found.getHeight()/2.0,new MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT,0));
        check(screen.mouseClicked(eventClick,false),"button click consumed");screen.mouseReleased(eventClick);
      }else if(action.equals("slot")){
        check(mc.player.containerMenu instanceof BoringMenu,"native menu");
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
