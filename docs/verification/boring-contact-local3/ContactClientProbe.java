package contactverification;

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
@Mod("contact_probe")
public final class ContactClientProbe {
  int ticks,worldTicks,captureTicks; boolean started,working,closing; String last="",capture;
  volatile String error;
  Path file(String name){return Minecraft.getInstance().gameDirectory.toPath().resolve(name);}
  void write(String name,Object value)throws Exception{Files.writeString(file(name),new GsonBuilder().setPrettyPrinting().create().toJson(value));}
  void check(boolean value,String message){if(!value)throw new AssertionError(message);}
  public ContactClientProbe(){NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST,this::tick);NeoForge.EVENT_BUS.addListener(this::serverTick);NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent e)->{if(e.getSource().getDirectEntity() instanceof BoringMachineEntity)hits++;});}
  int hits; volatile int stopSteps; volatile boolean stopHalf; java.util.List<net.minecraft.world.entity.Mob> fish=new ArrayList<>();
  BoringMachineEntity machine(net.minecraft.server.level.ServerLevel l){var list=l.getEntities(dev.ic2.infrastructure.Infrastructure.BORING_ENTITY.get(),e->true);check(list.size()==1,"one vehicle");return list.getFirst();}
  void serverTick(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event){
    if(stopSteps<=0&&!stopHalf)return;var server=Minecraft.getInstance().getSingleplayerServer();if(server==null)return;
    try{var m=machine(server.overworld());if(stopHalf&&m.inTransit()&&m.travelProgress()>=11||stopSteps>0&&m.anchor().getZ()<=-stopSteps){m.stopDriving();for(var p:server.getPlayerList().getPlayers())p.stopRiding();stopSteps=0;stopHalf=false;}}catch(Throwable t){error=t.toString();}
  }
  void server(String[] parts)throws Exception{
    var server=Minecraft.getInstance().getSingleplayerServer();var p=server.getPlayerList().getPlayers().getFirst();var level=p.level();
    if(server.getWorldData() instanceof net.minecraft.world.level.storage.PrimaryLevelData data)data.withConfirmedWarning(true);
    if(parts[0].equals("setup")){
      p.stopRiding();p.closeContainer();stopSteps=0;stopHalf=false;hits=0;fish.clear();
      for(var e:level.getEntitiesOfClass(net.minecraft.world.entity.Entity.class,new net.minecraft.world.phys.AABB(-7,99,-15,7,114,7)))if(e!=p)e.discard();
      for(int x=-5;x<=5;x++)for(int z=-13;z<=6;z++)for(int y=100;y<=109;y++)level.setBlock(new BlockPos(x,y,z),y==100?Blocks.STONE.defaultBlockState():Blocks.AIR.defaultBlockState(),2|16);
      var m=new BoringMachineEntity(dev.ic2.infrastructure.Infrastructure.BORING_ENTITY.get(),level);m.place(new BlockPos(0,101,0),Direction.NORTH,p.getUUID());
      for(int d=-1;d<=2;d++)for(int x=-2;x<=2;x++)for(int y=-1;y<=3;y++)if(x==-2||x==2||y==-1||y==3)level.setBlock(m.cell(x,y,d),Blocks.STONE.defaultBlockState(),2|16);
      for(int d=3;d<=9;d++)for(int x=-4;x<=4;x++)for(int y=0;y<=4;y++)level.setBlock(m.cell(x,y,d),Blocks.WATER.defaultBlockState(),2|16);
      for(int d:new int[]{-2,3})for(int x=-1;x<=1;x++)for(int y=0;y<3;y++)level.setBlock(m.cell(x,y,d),Blocks.STONE_BRICKS.defaultBlockState(),2|16);
      m.inventory.setItem(BoringParts.HEAD,new ItemStack(dev.ic2.infrastructure.Infrastructure.BORING_HEAD_3.get()));m.inventory.setItem(BoringParts.BATTERY,new ItemStack(Ic2Items.ENERGY_CRYSTAL));ElectricItem.manager.charge(m.inventory.getItem(1),100000,Integer.MAX_VALUE,true,false);
      m.inventory.setItem(BoringParts.DRILL,new ItemStack(Ic2Items.DIAMOND_DRILL));m.inventory.setItem(BoringParts.WATER,new ItemStack(dev.ic2.infrastructure.Infrastructure.BORING_WATER.get()));m.inventory.setItem(BoringParts.LINING,new ItemStack(dev.ic2.infrastructure.Infrastructure.BORING_LINING.get()));m.selectMaterial(new ItemStack(Items.STONE_BRICKS));
      for(int i=0;i<5;i++)m.inventory.setItem(BoringParts.supplySlot(i),new ItemStack(Items.STONE_BRICKS,64));m.energy=65536;level.addFreshEntity(m);
      for(int d=4;d<=5;d++){var f=net.minecraft.world.entity.EntityTypes.COD.create(level,net.minecraft.world.entity.EntitySpawnReason.COMMAND);f.setPos(net.minecraft.world.phys.Vec3.atBottomCenterOf(m.cell(0,1,d)));f.setNoAi(true);f.setNoGravity(true);if(parts[1].equals("named"))f.setCustomName(net.minecraft.network.chat.Component.literal("受保护的小鱼"));level.addFreshEntity(f);fish.add(f);}
      var v=net.minecraft.world.phys.Vec3.atCenterOf(m.cell(0,1,3));level.addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(level,v.x,v.y,v.z,new ItemStack(Items.DIAMOND,2)));level.addFreshEntity(new net.minecraft.world.entity.ExperienceOrb(level,v.x,v.y,v.z,5));
      p.setGameMode(GameType.SURVIVAL);p.getInventory().clearContent();server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"tp @a 0 102 0 180 0");m.open(p);
    }else{
      var m=machine(level);
      if(parts[0].equals("watch")){stopSteps=parts[1].equals("two")?2:parts[1].equals("three")?3:0;stopHalf=parts[1].equals("half");}
      else if(parts[0].equals("menu"))m.open(p);
      else if(parts[0].equals("snapshot")){var row=new LinkedHashMap<String,Object>();row.put("uuid",m.getUUID().toString());row.put("position",m.position().toString());row.put("anchor",m.anchor().toString());row.put("anchor_z",m.anchor().getZ());row.put("energy",m.energy);row.put("battery",ElectricItem.manager.getCharge(m.inventory.getItem(1)));row.put("automatic",m.automatic());row.put("rider",m.isVehicle());row.put("status",m.status());row.put("in_transit",m.inTransit());row.put("travel_progress",m.travelProgress());row.put("head_damage",m.inventory.getItem(0).getDamageValue());row.put("materials",m.materialCount());var slots=new ArrayList<String>();for(int i=0;i<m.inventory.getContainerSize();i++)slots.add(m.inventory.getItem(i).toString());row.put("slots",slots);row.put("hits",hits);row.put("fish_health",fish.stream().map(f->f.getHealth()).toList());row.put("fish_alive",fish.stream().filter(f->f.isAlive()).count());row.put("dry",level.getFluidState(new BlockPos(0,102,-3)).isEmpty());row.put("cap",level.getBlockState(new BlockPos(0,102,-5)).toString());write(parts[1]+".json",row);}
    }
  }
  void tick(ClientTickEvent.Post event){
    var mc=Minecraft.getInstance();
    try{
      if(error!=null){write("error.json",error);error=null;}
      if(!started&&++ticks>80&&mc.gui.overlay()==null&&mc.gui.screen() instanceof net.minecraft.client.gui.screens.TitleScreen){
        started=true;
        if(Files.exists(file("saves/ContactVerification/level.dat")))mc.createWorldOpenFlows().openWorld("ContactVerification",()->{});
        else mc.createWorldOpenFlows().createFreshLevel("ContactVerification",new LevelSettings("ContactVerification",GameType.CREATIVE,LevelSettings.DifficultySettings.DEFAULT,true,WorldDataConfiguration.DEFAULT),new WorldOptions(42,false,false),WorldPresets::createNormalWorldDimensions,mc.gui.screen());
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
        check(mc.player.containerMenu instanceof dev.ic2.infrastructure.boring.BoringMenu,"native menu");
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
