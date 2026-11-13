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
 final java.util.List<Object> playedSources=new java.util.ArrayList<>();
 int manualPrevious; final java.util.List<Object> manualCredits=new java.util.ArrayList<>();
 int delay; final java.util.List<Delayed> delayed=new java.util.ArrayList<>(); record Delayed(int due,GunFeedback packet) {}
 final java.util.Map<String,Object> armStates=new java.util.LinkedHashMap<>(); boolean cancelArms;
 ShotVisual lastVisual; int visuals;
 int ticks,worldTicks,recordUntil,recordStart; String recordName="capture"; final java.util.List<Object> observations=new java.util.ArrayList<>(); final java.util.List<Object> sounds=new java.util.ArrayList<>(); boolean started,closing; String last=""; volatile String error; LivingEntity target;
 Path file(String n){return Minecraft.getInstance().gameDirectory.toPath().resolve(n);}
 void write(String n,Object v)throws Exception {var p=file(n);var tmp=file(n+".tmp");Files.writeString(tmp,new GsonBuilder().setPrettyPrinting().create().toJson(v));Files.move(tmp,p,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}
 void arm(net.neoforged.neoforge.client.event.RenderArmEvent e){
  var mc=Minecraft.getInstance();if(mc.player==null||!(mc.player.getMainHandItem().is(Firearms.CARBINE.get())||mc.player.getMainHandItem().is(Firearms.MAGAZINE.get())))return;
  var cube=e.getArmPart().getRandomCube(net.minecraft.util.RandomSource.create(0));
  armStates.put(e.getArm().name(),Map.of("skin",e.getSkinTexture().toString(),"model",e.getPlayerRenderState().avatarRenderState.skin.model().toString(),"sleeve",e.hasSleeve(),"width",cube.maxX-cube.minX,"canceled",cancelArms));
  if(cancelArms)e.setCanceled(true);
 }
 public CarbineProbe(){NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.sound.PlaySoundSourceEvent e)->{
  var sound=e.getSound();if(sound.getIdentifier().getNamespace().equals("firearms")){
   var row=Map.of("id",sound.getIdentifier().toString(),"file",sound.getSound().getPath().toString(),"relative",sound.isRelative(),"looping",sound.isLooping(),"volume",sound.getVolume(),"pitch",sound.getPitch());
   Minecraft.getInstance().execute(()->playedSources.add(row));
  }
 });NeoForge.EVENT_BUS.addListener(this::arm);NeoForge.EVENT_BUS.addListener(this::tick);NeoForge.EVENT_BUS.addListener(this::serverTick);NeoForge.EVENT_BUS.addListener(this::manualTick);NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.sound.PlaySoundEvent e)->{if(e.getSound()!=null&&e.getSound().getIdentifier().getNamespace().equals("firearms"))sounds.add(Map.of("tick",worldTicks,"id",e.getSound().getIdentifier().toString()));});}
 void server(String[] a)throws Exception {
  var mc=Minecraft.getInstance();var server=mc.getSingleplayerServer();var p=server.getPlayerList().getPlayers().getFirst();var level=p.level();
  if(server.getWorldData() instanceof net.minecraft.world.level.storage.PrimaryLevelData d)d.withConfirmedWarning(true);
  switch(a[0]) {
   case "setup" -> {
    level.getEntitiesOfClass(net.minecraft.world.entity.animal.cow.Cow.class,new net.minecraft.world.phys.AABB(-6,100,-5,7,110,21)).forEach(Entity::discard);if(target!=null)target.discard();GunService.clear(p.getUUID());p.getInventory().clearContent();p.getInventory().setSelectedSlot(0);p.setGameMode(GameType.SURVIVAL);p.setHealth(20);p.getFoodData().setFoodLevel(20);
    server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"difficulty peaceful");
    server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"time set day");
    for(int x=-6;x<=6;x++)for(int z=-5;z<=20;z++){level.setBlock(new BlockPos(x,100,z),Blocks.SMOOTH_STONE.defaultBlockState(),3);for(int y=101;y<=106;y++)level.setBlock(new BlockPos(x,y,z),Blocks.AIR.defaultBlockState(),3);}
    server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"tp @a 0.5 101 0.5 0 0");
    p.getInventory().setItem(0,new ItemStack(Firearms.CARBINE.get()));p.getInventory().setItem(1,Firearms.magazine(30));p.getInventory().setItem(2,Firearms.magazine(30));p.getInventory().setItem(3,new ItemStack(Firearms.AMMO.get(),64));p.getInventory().setItem(4,Firearms.magazine(0));
    target=EntityTypes.COW.create(level,EntitySpawnReason.COMMAND);((net.minecraft.world.entity.Mob)target).setNoAi(true);target.setPos(.5,101.8,8);target.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(100);target.setHealth(100);level.addFreshEntity(target);
    p.containerMenu.broadcastChanges();
   }
   case "ammocraft" -> {
    p.closeContainer();p.getInventory().clearContent();var pos=new BlockPos(0,101,2);level.setBlock(pos,Blocks.CRAFTING_TABLE.defaultBlockState(),3);
    p.openMenu(new net.minecraft.world.SimpleMenuProvider((id,inv,who)->new net.minecraft.world.inventory.CraftingMenu(id,inv,net.minecraft.world.inventory.ContainerLevelAccess.create(level,pos)),net.minecraft.network.chat.Component.literal("标准弹药组装")));
    var menu=(net.minecraft.world.inventory.CraftingMenu)p.containerMenu;menu.getInputGridSlots().get(0).set(new ItemStack(Firearms.CASE.get(),32));menu.getInputGridSlots().get(1).set(new ItemStack(Firearms.PROJECTILE.get(),32));menu.getInputGridSlots().get(2).set(new ItemStack(Firearms.POWDER.get(),32));menu.broadcastChanges();
   }
   case "ammocraftstate" -> {var list=new ArrayList<Object>();for(int i=0;i<10;i++){var s=p.containerMenu.getSlot(i).getItem();list.add(Map.of("item",s.getItem().toString(),"count",s.getCount()));}write("crafting.json",list);}
   case "ammostage" -> {
    p.closeContainer();p.getInventory().clearContent();p.setGameMode(GameType.CREATIVE);p.setNoGravity(true);
    level.getEntitiesOfClass(net.minecraft.world.entity.decoration.ItemFrame.class,new net.minecraft.world.phys.AABB(-9,99,-9,9,109,9)).forEach(Entity::discard);
    var items=java.util.List.of(Items.COPPER_INGOT,Firearms.CASE.get(),Firearms.PROJECTILE.get(),Firearms.POWDER.get(),Firearms.AMMO.get());
    for(int i=0;i<items.size();i++){int x=2-i;level.setBlock(new BlockPos(x,102,2),Blocks.SMOOTH_STONE.defaultBlockState(),3);var f=new net.minecraft.world.entity.decoration.ItemFrame(level,new BlockPos(x,102,1),net.minecraft.core.Direction.NORTH);f.setItem(new ItemStack(items.get(i)),false);level.addFreshEntity(f);}
    p.getInventory().setItem(0,new ItemStack(Firearms.AMMO.get()));p.getInventory().setItem(1,new ItemStack(Firearms.CASE.get()));p.getInventory().setItem(2,new ItemStack(Firearms.PROJECTILE.get()));
   }
   case "magstage" -> {
    p.closeContainer();p.getInventory().clearContent();p.setGameMode(GameType.CREATIVE);p.setNoGravity(true);
    level.getEntitiesOfClass(net.minecraft.world.entity.decoration.ItemFrame.class,new net.minecraft.world.phys.AABB(-9,99,-9,9,109,9)).forEach(Entity::discard);
    var items=java.util.List.of(Firearms.CARBINE.get(),Firearms.MAGAZINE.get(),Firearms.AMMO.get());
    for(int i=0;i<items.size();i++){int x=2-i;level.setBlock(new BlockPos(x,102,2),Blocks.SMOOTH_STONE.defaultBlockState(),3);var f=new net.minecraft.world.entity.decoration.ItemFrame(level,new BlockPos(x,102,1),net.minecraft.core.Direction.NORTH);f.setItem(new ItemStack(items.get(i)),false);level.addFreshEntity(f);}
    p.getInventory().setItem(0,new ItemStack(Firearms.AMMO.get()));p.getInventory().setItem(1,new ItemStack(Firearms.CASE.get()));p.getInventory().setItem(2,new ItemStack(Firearms.PROJECTILE.get()));
   }
   case "dropmag" -> {var dropped=new net.minecraft.world.entity.item.ItemEntity(level,.5,101.1,2.5,Firearms.magazine(0));dropped.setNoGravity(true);dropped.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);dropped.setPickUpDelay(32767);level.addFreshEntity(dropped);}
   case "partsstock" -> {p.getInventory().setItem(6,new ItemStack(Firearms.CASE.get(),19));p.getInventory().setItem(7,new ItemStack(Firearms.PROJECTILE.get(),11));p.getInventory().setItem(8,new ItemStack(Firearms.POWDER.get(),7));}
   case "partsstate" -> {var list=new ArrayList<Object>();for(int i=6;i<9;i++){var s=p.getInventory().getItem(i);list.add(Map.of("item",s.getItem().toString(),"count",s.getCount()));}write("parts-stock.json",list);}
   case "artscene" -> {
    p.closeContainer();p.getInventory().clearContent();p.setGameMode(GameType.CREATIVE);p.setNoGravity(true);
    for(int x=-7;x<=7;x++)for(int z=-7;z<=7;z++){level.setBlock(new BlockPos(x,100,z),Blocks.POLISHED_ANDESITE.defaultBlockState(),3);for(int y=101;y<=107;y++)level.setBlock(new BlockPos(x,y,z),Blocks.AIR.defaultBlockState(),3);}
    for(int x=-7;x<=7;x++)for(int y=101;y<=106;y++)level.setBlock(new BlockPos(x,y,5),y==101?Blocks.DEEPSLATE_TILES.defaultBlockState():Blocks.SMOOTH_STONE.defaultBlockState(),3);
    level.setBlock(new BlockPos(-1,101,1),Firearms.BENCH.get().defaultBlockState(),3);level.setBlock(new BlockPos(1,101,1),Firearms.LOADER.get().defaultBlockState(),3);
    level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new net.minecraft.world.phys.AABB(-9,99,-9,9,109,9)).forEach(Entity::discard);
    level.getEntitiesOfClass(net.minecraft.world.entity.animal.cow.Cow.class,new net.minecraft.world.phys.AABB(-9,99,-9,9,109,21)).forEach(Entity::discard);
    server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"time set day");
   }
   case "artcamera" -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"tp @a "+a[1]+" "+a[2]+" "+a[3]+" "+a[4]+" "+a[5]);
   case "artrotate" -> {var direction=net.minecraft.core.Direction.byName(a[1]);for(int x:new int[]{-1,1}){var pos=new BlockPos(x,101,1);level.setBlock(pos,level.getBlockState(pos).setValue(WorkshopBlock.FACING,direction),3);}}
   case "artitems" -> {p.getInventory().setItem(0,new ItemStack(Firearms.BENCH_ITEM.get()));p.getInventory().setItem(1,new ItemStack(Firearms.LOADER_ITEM.get()));}
   case "workshops" -> {
    var b=new BlockPos(2,101,3);var l=new BlockPos(-2,101,3);level.setBlock(b,Firearms.BENCH.get().defaultBlockState(),3);level.setBlock(l,Firearms.LOADER.get().defaultBlockState(),3);
    var bench=(WorkshopEntity)level.getBlockEntity(b);bench.clearContent();bench.setItem(0,new ItemStack(Firearms.RECEIVER.get(),2));bench.setItem(1,new ItemStack(Firearms.BARREL.get(),2));bench.setItem(2,new ItemStack(Firearms.FURNITURE.get(),2));bench.setItem(3,new ItemStack(Items.FLINT,2));
    var loader=(WorkshopEntity)level.getBlockEntity(l);loader.clearContent();loader.setItem(0,new ItemStack(Firearms.AMMO.get(),17));loader.setItem(1,Firearms.magazine(0));
   }
   case "openbench","openloader" -> {p.closeContainer();WorkshopMenu.open(p,(WorkshopEntity)level.getBlockEntity(new BlockPos(a[0].equals("openbench")?2:-2,101,3)));}
   case "repairsetup" -> {var bench=(WorkshopEntity)level.getBlockEntity(new BlockPos(2,101,3));bench.clearContent();var gun=new ItemStack(Firearms.CARBINE.get());gun.set(Firearms.WEAR.get(),2000);gun.set(Firearms.ROUNDS.get(),13);gun.set(Firearms.INSERTED.get(),true);gun.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("保留命名"));bench.setItem(0,gun);bench.setItem(1,new ItemStack(Firearms.REPAIR_KIT.get(),4));}
   case "manualsetup" -> {manualCredits.clear();manualPrevious=0;p.closeContainer();p.getInventory().clearContent();p.getInventory().setSelectedSlot(0);p.getInventory().setItem(0,Firearms.magazine(0));p.getInventory().setItem(1,new ItemStack(Firearms.AMMO.get(),64));}
   case "wearsetup" -> {p.closeContainer();p.getInventory().clearContent();p.getInventory().setSelectedSlot(0);var g=new ItemStack(Firearms.CARBINE.get());g.set(Firearms.WEAR.get(),1999);g.set(Firearms.ROUNDS.get(),5);g.set(Firearms.INSERTED.get(),true);p.getInventory().setItem(0,g);}
   case "hopperfixture" -> {var l=new BlockPos(-2,101,3);var loader=(WorkshopEntity)level.getBlockEntity(l);loader.clearContent();loader.setItem(1,Firearms.magazine(27));
    level.setBlock(l.above(),Blocks.HOPPER.defaultBlockState(),3);level.setBlock(l.east(),Blocks.HOPPER.defaultBlockState().setValue(net.minecraft.world.level.block.HopperBlock.FACING,net.minecraft.core.Direction.WEST),3);level.setBlock(l.below(),Blocks.HOPPER.defaultBlockState(),3);
    ((net.minecraft.world.level.block.entity.HopperBlockEntity)level.getBlockEntity(l.above())).setItem(0,new ItemStack(Firearms.AMMO.get(),5));
    ((net.minecraft.world.level.block.entity.HopperBlockEntity)level.getBlockEntity(l.east())).setItem(0,Firearms.magazine(0));
   }
   case "workshopstate" -> {var result=new LinkedHashMap<String,Object>();for(int x:new int[]{2,-2}){var station=(WorkshopEntity)level.getBlockEntity(new BlockPos(x,101,3));var list=new ArrayList<Object>();for(int i=0;i<5;i++){var stack=station.getItem(i);list.add(Map.of("item",stack.getItem().toString(),"count",stack.getCount(),"rounds",Firearms.rounds(stack),"wear",CarbineItem.wear(stack),"name",stack.getHoverName().getString()));}result.put(x==2?"bench":"loader",list);}
    if(level.getBlockEntity(new BlockPos(-2,100,3)) instanceof net.minecraft.world.level.block.entity.HopperBlockEntity hopper){var list=new ArrayList<Object>();for(int i=0;i<5;i++){var stack=hopper.getItem(i);list.add(Map.of("item",stack.getItem().toString(),"count",stack.getCount(),"rounds",Firearms.rounds(stack)));}result.put("output_hopper",list);}write("workshops.json",result);}
   case "invisible" -> {if(a[1].equals("1"))p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.INVISIBILITY,600,0,false,false));else p.removeEffect(net.minecraft.world.effect.MobEffects.INVISIBILITY);}
   case "clearwall" -> {for(int x=-1;x<=1;x++)for(int y=101;y<=104;y++)level.setBlock(new BlockPos(x,y,4),Blocks.AIR.defaultBlockState(),3);}
   case "wall" -> {for(int x=-1;x<=1;x++)for(int y=101;y<=104;y++)level.setBlock(new BlockPos(x,y,4),Blocks.STONE.defaultBlockState(),3);}
   case "save" -> server.saveEverything(true,true,true);
   default -> throw new IllegalArgumentException(a[0]);
  }
 }
 void manualTick(PlayerTickEvent.Post e){if(e.getEntity() instanceof net.minecraft.server.level.ServerPlayer p&&p.getMainHandItem().is(Firearms.MAGAZINE.get())){int n=Firearms.rounds(p.getMainHandItem());if(n>0&&n!=manualPrevious){manualCredits.add(Map.of("tick",p.tickCount,"rounds",n));manualPrevious=n;try{write("manual-credits.json",manualCredits);}catch(Exception ex){error=ex.toString();}}}}
 void serverTick(PlayerTickEvent.Post e){if(!(e.getEntity() instanceof net.minecraft.server.level.ServerPlayer p)||p.tickCount%5!=0)return;try{var mags=new ArrayList<Integer>();int ammo=0;for(int i=0;i<36;i++){var s=p.getInventory().getItem(i);if(s.is(Firearms.MAGAZINE.get()))mags.add(Firearms.rounds(s));if(s.is(Firearms.AMMO.get()))ammo+=s.getCount();}write("server-state.json",Map.of("rounds",Firearms.rounds(p.getInventory().getItem(0)),"inserted",p.getInventory().getItem(0).getOrDefault(Firearms.INSERTED.get(),false),"magazines",mags,"ammo",ammo,"health",target==null?-1:target.getHealth(),"tick",p.tickCount,"wear",CarbineItem.wear(p.getInventory().getItem(0))));}catch(Exception ex){error=ex.toString();}}
 void tick(ClientTickEvent.Post e){var mc=Minecraft.getInstance();try{
  if(error!=null){write("error.json",error);error=null;}
  if(!started&&++ticks>60&&mc.gui.overlay()==null&&mc.gui.screen() instanceof net.minecraft.client.gui.screens.TitleScreen){started=true;if(Files.exists(file("saves/CarbineVerification/level.dat")))mc.createWorldOpenFlows().openWorld("CarbineVerification",()->{});else mc.createWorldOpenFlows().createFreshLevel("CarbineVerification",new LevelSettings("CarbineVerification",GameType.CREATIVE,LevelSettings.DifficultySettings.DEFAULT,true,WorldDataConfiguration.DEFAULT),new WorldOptions(42,false,false),WorldPresets::createNormalWorldDimensions,mc.gui.screen());}
  if(closing){if(mc.level==null)mc.stop();return;}
  if(mc.player==null||mc.level==null||++worldTicks<60)return;
  if(worldTicks==60){mc.options.pauseOnLostFocus=false;var receive=ShotVisual.receiver;ShotVisual.receiver=shot->{lastVisual=shot;visuals++;receive.accept(shot);};write("ready.json",true);}
  if(worldTicks%5==0)write("client-state.json",Map.of("hand",mc.player.getMainArm().name(),"active",mc.isWindowActive(),"screen",mc.gui.screen()==null?"":mc.gui.screen().getClass().getSimpleName(),"rounds",Firearms.rounds(mc.player.getMainHandItem()),"pitch",mc.player.getXRot(),"slot",mc.player.getInventory().getSelectedSlot()));
  if(worldTicks%5==0){write("arms.json",armStates);write("played-sources.json",playedSources);}
  if(recordUntil>worldTicks){
   var sample=new LinkedHashMap<String,Object>();sample.put("tick",worldTicks-recordStart);sample.put("rounds",Firearms.rounds(mc.player.getMainHandItem()));sample.put("pitch",mc.player.getXRot());
   for(String n:new String[]{"aim","recoil","camera","localRounds","reloadStart","clock"}){var f=dev.firearms.client.CarbineClient.class.getDeclaredField(n);f.setAccessible(true);sample.put(n,f.get(null));}
   observations.add(sample);
   Screenshot.grab(mc.gameDirectory,recordName+String.format("-%04d.png",worldTicks-recordStart),mc.gameRenderer.mainRenderTarget(),2,message->{});
  }else if(recordUntil>0){write(recordName+"-observations.json",observations);write(recordName+"-sounds.json",sounds);recordUntil=0;}
  for(var it=delayed.iterator();it.hasNext();){var entry=it.next();if(entry.due()<=worldTicks){dev.firearms.client.CarbineClient.feedback(entry.packet());it.remove();}}
  if(!Files.exists(file("request.txt")))return;String req=Files.readString(file("request.txt")).trim();if(req.equals(last)||req.isEmpty())return;last=req;var a=req.split(" ");
  switch(a[0]){
   case "crafttake" -> mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId,0,0,net.minecraft.world.inventory.ContainerInput.QUICK_MOVE,mc.player);
   case "workbutton" -> mc.gameMode.handleInventoryButtonClick(mc.player.containerMenu.containerId,0);
   case "shiftoutput" -> mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId,4,0,net.minecraft.world.inventory.ContainerInput.QUICK_MOVE,mc.player);
   case "quit" -> {closing=true;mc.disconnectWithSavingScreen();return;}
   case "shot" -> Screenshot.grab(mc.gameDirectory,a.length>2?a[1]+".png":null,mc.gameRenderer.mainRenderTarget(),1,message->{});
   case "delay" -> {delay=Integer.parseInt(a[1]);GunFeedback.receiver=packet->delayed.add(new Delayed(worldTicks+delay,packet));}
   case "record" -> {recordName=a[1];recordStart=worldTicks;recordUntil=worldTicks+Integer.parseInt(a[2]);observations.clear();sounds.clear();}
   case "slot" -> {mc.player.getInventory().setSelectedSlot(Integer.parseInt(a[1]));}
   case "skin" -> {
    var info=mc.getConnection().getPlayerInfo(mc.player.getUUID());var field=net.minecraft.client.multiplayer.PlayerInfo.class.getDeclaredField("skinLookup");field.setAccessible(true);
    if(a[1].equals("native")){field.set(info,null);}else{
     boolean slim=a[1].endsWith("slim");var type=slim?net.minecraft.world.entity.player.PlayerModelType.SLIM:net.minecraft.world.entity.player.PlayerModelType.WIDE;
     var path=a[1].startsWith("test")?net.minecraft.resources.Identifier.fromNamespaceAndPath("carbine_probe","test_skin"):net.minecraft.resources.Identifier.withDefaultNamespace(slim?"entity/player/slim/alex":"entity/player/wide/steve");
     var skin=new net.minecraft.world.entity.player.PlayerSkin(new net.minecraft.core.ClientAsset.ResourceTexture(path),null,null,type,true);
     field.set(info,(java.util.function.Supplier<net.minecraft.world.entity.player.PlayerSkin>)()->skin);
    }
   }
   case "sleeves" -> {mc.options.setModelPart(net.minecraft.world.entity.player.PlayerModelPart.LEFT_SLEEVE,a[1].equals("1"));mc.options.setModelPart(net.minecraft.world.entity.player.PlayerModelPart.RIGHT_SLEEVE,a[2].equals("1"));mc.options.broadcastOptions();}
   case "cleararms" -> armStates.clear();
   case "cancelarms" -> cancelArms=a[1].equals("1");
   case "left" -> {mc.options.mainHand().set(net.minecraft.world.entity.HumanoidArm.LEFT);mc.options.broadcastOptions();}
   case "right" -> {mc.options.mainHand().set(net.minecraft.world.entity.HumanoidArm.RIGHT);mc.options.broadcastOptions();}
   case "effectburst" -> {if(lastVisual!=null)for(int i=0;i<200;i++)ShotVisual.receiver.accept(lastVisual);}
   case "effects" -> {var values=new LinkedHashMap<String,Object>();for(String n:new String[]{"marks","casings","tracers"}){var f=dev.firearms.client.ShotEffects.class.getDeclaredField(n);f.setAccessible(true);values.put(n,((java.util.Collection<?>)f.get(null)).size());}var pose=net.neoforged.neoforge.client.extensions.common.IClientItemExtensions.of(Firearms.CARBINE.get()).getArmPose(mc.player,net.minecraft.world.InteractionHand.MAIN_HAND,mc.player.getMainHandItem());values.put("pose",pose==null?"idle":pose.name());values.put("received",visuals);write("effects.json",values);}
   case "view" -> mc.options.setCameraType(net.minecraft.client.CameraType.valueOf(a[1]));
   case "fps" -> mc.options.framerateLimit().set(Integer.parseInt(a[1]));
   case "artfov" -> mc.options.fov().set(Integer.parseInt(a[1]));
   case "hud" -> {int key=com.mojang.blaze3d.platform.InputConstants.KEY_F1;var ev=new net.minecraft.client.input.KeyEvent(key,key,0);mc.keyboardHandler.keyPress(mc.getWindow().handle(),1,ev);mc.keyboardHandler.keyPress(mc.getWindow().handle(),0,ev);}
   case "reloadassets" -> mc.reloadResourcePacks();
   case "look" -> {mc.player.setXRot(Float.parseFloat(a[1]));mc.player.setYRot(0);}
   case "reload" -> {int key=com.mojang.blaze3d.platform.InputConstants.KEY_R;var ev=new net.minecraft.client.input.KeyEvent(key,key,0);mc.keyboardHandler.keyPress(mc.getWindow().handle(),1,ev);mc.keyboardHandler.keyPress(mc.getWindow().handle(),0,ev);}
   case "hold" -> {
    var mapping=a[1].equals("fire")?mc.options.keyAttack:a[1].equals("move")?mc.options.keyUp:mc.options.keyUse;
    int key=a[1].equals("fire")?com.mojang.blaze3d.platform.InputConstants.KEY_V:a[1].equals("move")?com.mojang.blaze3d.platform.InputConstants.KEY_W:com.mojang.blaze3d.platform.InputConstants.KEY_Z;
    mapping.setKey(com.mojang.blaze3d.platform.InputConstants.getKey(new net.minecraft.client.input.KeyEvent(key,key,0)));KeyMapping.resetMapping();
    mc.keyboardHandler.keyPress(mc.getWindow().handle(),Integer.parseInt(a[2]),new net.minecraft.client.input.KeyEvent(key,key,0));
   }
   case "inventory" -> mc.gui.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
   case "menu" -> mc.gui.setScreen(new net.minecraft.client.gui.screens.PauseScreen(true));
   case "close" -> {if(mc.gui.screen()!=null)mc.gui.screen().onClose();}
   default -> {mc.getSingleplayerServer().execute(()->{try{server(a);write("done.json",req);}catch(Throwable t){t.printStackTrace();error=t.toString();}});return;}
  }write("done.json",req);
 }catch(Throwable t){t.printStackTrace();try{write("error.json",t.toString());}catch(Exception ignored){}}}
}
