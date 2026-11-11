package carbineverification;
import com.google.gson.*;
import dev.firearms.*;
import java.nio.file.*;
import java.util.*;
import net.minecraft.client.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
@Mod("carbine_probe")
public final class CarbineProbe {
 int ticks,worldTicks; boolean started,closing; String last=""; volatile String error; LivingEntity target;
 Path file(String n){return Minecraft.getInstance().gameDirectory.toPath().resolve(n);}
 void write(String n,Object v)throws Exception {var p=file(n);var tmp=file(n+".tmp");Files.writeString(tmp,new GsonBuilder().setPrettyPrinting().create().toJson(v));Files.move(tmp,p,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}
 public CarbineProbe(){NeoForge.EVENT_BUS.addListener(this::tick);NeoForge.EVENT_BUS.addListener(this::serverTick);}
 void server(String[] a)throws Exception {
  var mc=Minecraft.getInstance();var server=mc.getSingleplayerServer();var p=server.getPlayerList().getPlayers().getFirst();var level=p.level();
  if(server.getWorldData() instanceof net.minecraft.world.level.storage.PrimaryLevelData d)d.withConfirmedWarning(true);
  switch(a[0]) {
   case "setup" -> {
    if(target!=null)target.discard();GunService.clear(p.getUUID());p.getInventory().clearContent();p.getInventory().setSelectedSlot(0);p.setGameMode(GameType.SURVIVAL);p.setHealth(20);p.getFoodData().setFoodLevel(20);
    server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"difficulty peaceful");
    server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"time set day");
    for(int x=-6;x<=6;x++)for(int z=-5;z<=20;z++){level.setBlock(new BlockPos(x,100,z),Blocks.SMOOTH_STONE.defaultBlockState(),3);for(int y=101;y<=106;y++)level.setBlock(new BlockPos(x,y,z),Blocks.AIR.defaultBlockState(),3);}
    server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"tp @a 0.5 101 0.5 0 0");
    p.getInventory().setItem(0,new ItemStack(Firearms.CARBINE.get()));p.getInventory().setItem(1,Firearms.magazine(30));p.getInventory().setItem(2,Firearms.magazine(30));p.getInventory().setItem(3,new ItemStack(Firearms.AMMO.get(),64));p.getInventory().setItem(4,Firearms.magazine(0));
    target=EntityTypes.COW.create(level,EntitySpawnReason.COMMAND);((net.minecraft.world.entity.Mob)target).setNoAi(true);target.setPos(.5,101.8,8);target.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(100);target.setHealth(100);level.addFreshEntity(target);
    p.containerMenu.broadcastChanges();
   }
   case "wall" -> {for(int x=-1;x<=1;x++)for(int y=101;y<=104;y++)level.setBlock(new BlockPos(x,y,4),Blocks.STONE.defaultBlockState(),3);}
   case "save" -> server.saveEverything(true,true,true);
   default -> throw new IllegalArgumentException(a[0]);
  }
 }
 void serverTick(PlayerTickEvent.Post e){if(!(e.getEntity() instanceof net.minecraft.server.level.ServerPlayer p)||p.tickCount%5!=0)return;try{var mags=new ArrayList<Integer>();int ammo=0;for(int i=0;i<36;i++){var s=p.getInventory().getItem(i);if(s.is(Firearms.MAGAZINE.get()))mags.add(Firearms.rounds(s));if(s.is(Firearms.AMMO.get()))ammo+=s.getCount();}write("server-state.json",Map.of("rounds",Firearms.rounds(p.getInventory().getItem(0)),"inserted",p.getInventory().getItem(0).getOrDefault(Firearms.INSERTED.get(),false),"magazines",mags,"ammo",ammo,"health",target==null?-1:target.getHealth(),"tick",p.tickCount));}catch(Exception ex){error=ex.toString();}}
 void tick(ClientTickEvent.Post e){var mc=Minecraft.getInstance();try{
  if(error!=null){write("error.json",error);error=null;}
  if(!started&&++ticks>60&&mc.gui.overlay()==null&&mc.gui.screen() instanceof net.minecraft.client.gui.screens.TitleScreen){started=true;if(Files.exists(file("saves/CarbineVerification/level.dat")))mc.createWorldOpenFlows().openWorld("CarbineVerification",()->{});else mc.createWorldOpenFlows().createFreshLevel("CarbineVerification",new LevelSettings("CarbineVerification",GameType.CREATIVE,LevelSettings.DifficultySettings.DEFAULT,true,WorldDataConfiguration.DEFAULT),new WorldOptions(42,false,false),WorldPresets::createNormalWorldDimensions,mc.gui.screen());}
  if(closing){if(mc.level==null)mc.stop();return;}
  if(mc.player==null||mc.level==null||++worldTicks<60)return;
  if(worldTicks==60){mc.options.pauseOnLostFocus=false;write("ready.json",true);}
  if(worldTicks%5==0)write("client-state.json",Map.of("active",mc.isWindowActive(),"screen",mc.gui.screen()==null?"":mc.gui.screen().getClass().getSimpleName(),"rounds",Firearms.rounds(mc.player.getMainHandItem()),"pitch",mc.player.getXRot(),"slot",mc.player.getInventory().getSelectedSlot()));
  if(!Files.exists(file("request.txt")))return;String req=Files.readString(file("request.txt")).trim();if(req.equals(last)||req.isEmpty())return;last=req;var a=req.split(" ");
  switch(a[0]){
   case "quit" -> {closing=true;mc.disconnectWithSavingScreen();return;}
   case "shot" -> Screenshot.grab(mc,false);
   case "slot" -> {mc.player.getInventory().setSelectedSlot(Integer.parseInt(a[1]));}
   case "look" -> {mc.player.setXRot(Float.parseFloat(a[1]));mc.player.setYRot(0);}
   case "reload" -> {int key=com.mojang.blaze3d.platform.InputConstants.KEY_R;var ev=new net.minecraft.client.input.KeyEvent(key,key,0);mc.keyboardHandler.keyPress(mc.getWindow().handle(),1,ev);mc.keyboardHandler.keyPress(mc.getWindow().handle(),0,ev);}
   case "hold" -> {
    var mapping=a[1].equals("fire")?mc.options.keyAttack:mc.options.keyUse;
    int key=a[1].equals("fire")?com.mojang.blaze3d.platform.InputConstants.KEY_V:com.mojang.blaze3d.platform.InputConstants.KEY_Z;
    mapping.setKey(com.mojang.blaze3d.platform.InputConstants.getKey(new net.minecraft.client.input.KeyEvent(key,key,0)));KeyMapping.resetMapping();
    mc.keyboardHandler.keyPress(mc.getWindow().handle(),Integer.parseInt(a[2]),new net.minecraft.client.input.KeyEvent(key,key,0));
   }
   case "menu" -> mc.gui.setScreen(new net.minecraft.client.gui.screens.PauseScreen(true));
   case "close" -> {if(mc.gui.screen()!=null)mc.gui.screen().onClose();}
   default -> {mc.getSingleplayerServer().execute(()->{try{server(a);write("done.json",req);}catch(Throwable t){t.printStackTrace();error=t.toString();}});return;}
  }write("done.json",req);
 }catch(Throwable t){t.printStackTrace();try{write("error.json",t.toString());}catch(Exception ignored){}}}
}
