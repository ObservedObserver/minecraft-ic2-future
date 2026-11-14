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
 final Map<Integer,Object> thirdPoses=new LinkedHashMap<>(); boolean forceFocus;
 int manualPrevious; final java.util.List<Object> manualCredits=new java.util.ArrayList<>();
 int delay; final java.util.List<Delayed> delayed=new java.util.ArrayList<>(); record Delayed(int due,GunFeedback packet) {}
 final java.util.Map<String,Object> armStates=new java.util.LinkedHashMap<>(); boolean cancelArms;
 int visualDelay; final java.util.List<VisualDelay> waitingVisuals=new java.util.ArrayList<>(); record VisualDelay(int due,ShotVisual shot) {} java.util.function.Consumer<ShotVisual> actualVisual;
 ShotVisual lastVisual; int visuals; float sweepYaw;
 final java.util.List<Object> cameraFrames=new java.util.ArrayList<>(); long frameUntil,frameStarted; String frameName="camera"; int frameCount;
 int ticks,worldTicks,recordUntil,recordStart; String recordName="capture"; final java.util.List<Object> observations=new java.util.ArrayList<>(); final java.util.List<Object> sounds=new java.util.ArrayList<>(); boolean started,closing; String last=""; volatile String error; LivingEntity target;
 Path file(String n){return Minecraft.getInstance().gameDirectory.toPath().resolve(n);}
 void write(String n,Object v)throws Exception {var p=file(n);var tmp=file(n+".tmp");Files.writeString(tmp,new GsonBuilder().create().toJson(v));Files.move(tmp,p,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}
 void arm(net.neoforged.neoforge.client.event.RenderArmEvent e){
  var mc=Minecraft.getInstance();if(mc.player==null||!(GunDefinitions.isGun(mc.player.getMainHandItem())||mc.player.getMainHandItem().is(Firearms.MAGAZINE.get())))return;
  var cube=e.getArmPart().getRandomCube(net.minecraft.util.RandomSource.create(0));
  armStates.put(e.getArm().name(),Map.of("skin",e.getSkinTexture().toString(),"model",e.getPlayerRenderState().avatarRenderState.skin.model().toString(),"sleeve",e.hasSleeve(),"width",cube.maxX-cube.minX,"canceled",cancelArms));
  if(cancelArms)e.setCanceled(true);
 }
 public CarbineProbe(){NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.RenderPlayerEvent.Post<?> e)->{var m=e.getRenderer().getModel();var state=e.getRenderState();thirdPoses.put(state.id,Map.of("right",part(m.rightArm),"left",part(m.leftArm),"right_sleeve",m.rightSleeve.visible,"left_sleeve",m.leftSleeve.visible,"skin",state.skin.model().name(),"held",state.getMainHandItemStack().getItem().toString(),"optic",state.getMainHandItemStack().getOrDefault(Firearms.OPTIC.get(),""),"native_item_empty",state.getMainHandItemState().isEmpty()));});NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.ServerTickEvent.Pre e)->{
  if(Files.exists(file("freeze-caliber-fixture")))e.getServer().tickRateManager().setFrozen(true);
 });NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.sound.PlaySoundSourceEvent e)->{
  var sound=e.getSound();if(sound.getIdentifier().getNamespace().equals("firearms")){
   var row=Map.of("id",sound.getIdentifier().toString(),"file",sound.getSound().getPath().toString(),"relative",sound.isRelative(),"looping",sound.isLooping(),"volume",sound.getVolume(),"pitch",sound.getPitch());
   Minecraft.getInstance().execute(()->playedSources.add(row));
  }
 });NeoForge.EVENT_BUS.addListener(this::frame);NeoForge.EVENT_BUS.addListener(this::arm);NeoForge.EVENT_BUS.addListener(this::tick);NeoForge.EVENT_BUS.addListener(this::serverTick);NeoForge.EVENT_BUS.addListener(this::manualTick);NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.sound.PlaySoundEvent e)->{if(e.getSound()!=null&&e.getSound().getIdentifier().getNamespace().equals("firearms"))sounds.add(Map.of("tick",worldTicks,"id",e.getSound().getIdentifier().toString()));});}

 java.util.List<Float> part(net.minecraft.client.model.geom.ModelPart p){return List.of(p.x,p.y,p.z,p.xRot,p.yRot,p.zRot);}
 java.util.List<Double> vector(net.minecraft.world.phys.Vec3 v){return java.util.List.of(v.x,v.y,v.z);}
 java.util.Map<String,Object> cameraSnapshot() throws Exception {
  var mc=Minecraft.getInstance();var c=mc.gameRenderer.mainCamera();var p=mc.player;var out=new LinkedHashMap<String,Object>();
  var position=c.position();var eye=p.getEyePosition();var forward=new net.minecraft.world.phys.Vec3(c.forwardVector());var end=position.add(forward.scale(64));
  out.put("camera",vector(position));out.put("eye",vector(eye));out.put("forward",vector(forward));out.put("camera_offset",vector(position.subtract(eye)));
  out.put("shoulder_active",dev.firearms.client.ShoulderCamera.active());out.put("local_avatar_hidden",dev.firearms.client.ShoulderCamera.hidesLocalAvatar());out.put("shoulder_blend",dev.firearms.client.ShoulderCamera.blend());out.put("shoulder_blocked",dev.firearms.client.ShoulderCamera.blocked());out.put("shoulder_yaw",dev.firearms.client.ShoulderCamera.viewYaw());out.put("shoulder_pitch",dev.firearms.client.ShoulderCamera.viewPitch());
  out.put("camera_distance",position.distanceTo(eye));out.put("pov",mc.options.getCameraType().name());out.put("fov",c.getFov());out.put("pitch",p.getXRot());out.put("yaw",p.getYRot());out.put("detached",c.isDetached());
  out.put("slot",p.getInventory().getSelectedSlot());out.put("held",p.getMainHandItem().getItem().toString());out.put("screen",mc.gui.screen()==null?"":mc.gui.screen().getClass().getSimpleName());out.put("active_window",mc.isWindowActive());out.put("passenger",p.isPassenger());out.put("spectator",p.isSpectator());out.put("frame",frameCount);
  out.put("center_intersects_player",p.getBoundingBox().clip(position,end).isPresent());
  var clip=mc.level.clip(new net.minecraft.world.level.ClipContext(position,end,net.minecraft.world.level.ClipContext.Block.COLLIDER,net.minecraft.world.level.ClipContext.Fluid.NONE,p));
  var hit=clip.getLocation();String entity="";double distance=position.distanceToSqr(hit);
  for(var e:mc.level.getEntities(p,new net.minecraft.world.phys.AABB(position,hit).inflate(1),e->e instanceof LivingEntity&&e.isAlive()&&!e.isSpectator())){
   var intersection=e.getBoundingBox().clip(position,hit);
   if(intersection.isPresent()&&position.distanceToSqr(intersection.get())<distance){hit=intersection.get();distance=position.distanceToSqr(hit);entity=e.getType().toString();}
  }
  out.put("center_ray_end",vector(hit));out.put("center_ray_entity",entity);out.put("center_ray_block",clip.getType().name());
  out.put("camera_in_solid",!mc.level.getBlockState(net.minecraft.core.BlockPos.containing(position)).getCollisionShape(mc.level,net.minecraft.core.BlockPos.containing(position)).isEmpty());
  var wall=mc.level.clip(new net.minecraft.world.level.ClipContext(eye,hit,net.minecraft.world.level.ClipContext.Block.COLLIDER,net.minecraft.world.level.ClipContext.Fluid.NONE,p));out.put("eye_to_center_blocked",wall.getType()!=net.minecraft.world.phys.HitResult.Type.MISS&&eye.distanceToSqr(wall.getLocation())+.01<eye.distanceToSqr(hit));
  for(String n:new String[]{"aim","recoil","camera","localRounds","reloadStart","clock"}){var f=dev.firearms.client.CarbineClient.class.getDeclaredField(n);f.setAccessible(true);out.put(n.equals("camera")?"camera_kick":n,f.get(null));}
  var actions=Class.forName("dev.firearms.client.RifleActions");var ageMethod=actions.getDeclaredMethod("localAge",float.class);ageMethod.setAccessible(true);
  float age=(Float)ageMethod.invoke(null,mc.getDeltaTracker().getGameTimeDeltaPartialTick(false));out.put("bolt_age",age);out.put("bolt_pose",RifleCycle.pose(age));
  for(String n:new String[]{"casings","tracers","smoke"}){var f=dev.firearms.client.ShotEffects.class.getDeclaredField(n);f.setAccessible(true);out.put(n,((java.util.Collection<?>)f.get(null)).size());}
  out.put("speed",p.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED));out.put("sprinting",p.isSprinting());out.put("world_tick",worldTicks);out.put("optic",p.getMainHandItem().getOrDefault(Firearms.OPTIC.get(),""));out.put("magnified",Attachments.magnified(p.getMainHandItem()));out.put("third_poses",new LinkedHashMap<>(thirdPoses));
  var remote=new ArrayList<Object>();var ages=actions.getDeclaredMethod("age",int.class,float.class);ages.setAccessible(true);
  for(var other:mc.level.players())if(other!=mc.player)remote.add(Map.of("id",other.getId(),"name",other.getName().getString(),"age",ages.invoke(null,other.getId(),mc.getDeltaTracker().getGameTimeDeltaPartialTick(false)),"held",other.getMainHandItem().getItem().toString(),"position",vector(other.position())));
  out.put("others",remote);
  if(lastVisual!=null){out.put("last_visual",Map.of("start",vector(lastVisual.start()),"end",vector(lastVisual.end()),"face",lastVisual.face()));out.put("received_shots",visuals);}
  return out;
 }
 void frame(net.neoforged.neoforge.client.event.RenderFrameEvent.Post e){
  var mc=Minecraft.getInstance();if(mc.player==null||mc.level==null||worldTicks<60)return;
  try{frameCount++;if(frameUntil>0){var sample=cameraSnapshot();sample.put("elapsed_ms",(System.nanoTime()-frameStarted)/1_000_000.0);cameraFrames.add(sample);if(System.nanoTime()>=frameUntil){write(frameName+"-frames.json",cameraFrames);frameUntil=0;}}}catch(Exception ex){error=ex.toString();}
 }

 java.util.Map<String,Object> stackSnapshot(ItemStack s) {
  var name=s.get(net.minecraft.core.component.DataComponents.CUSTOM_NAME);
  var out=new LinkedHashMap<String,Object>();out.put("item",s.getItem().toString());out.put("count",s.getCount());out.put("rounds",Firearms.rounds(s));out.put("wear",CarbineItem.wear(s));out.put("optic",s.getOrDefault(Firearms.OPTIC.get(),""));out.put("inserted",s.getOrDefault(Firearms.INSERTED.get(),false));out.put("custom_name",name==null?"":name.getString());
  return out;
 }
 void caliberSnapshot(net.minecraft.server.level.ServerPlayer p)throws Exception {
  var out=new LinkedHashMap<String,Object>();var inventory=new ArrayList<Object>();
  for(int i=0;i<36;i++)inventory.add(stackSnapshot(p.getInventory().getItem(i)));
  out.put("inventory",inventory);var loader=(WorkshopEntity)p.level().getBlockEntity(new BlockPos(-2,101,3));
  if(loader!=null){var slots=new ArrayList<Object>();for(int i=0;i<5;i++)slots.add(stackSnapshot(loader.getItem(i)));out.put("loader",slots);out.put("loader_progress",loader.progress);}
  out.put("frozen",p.level().getServer().tickRateManager().isFrozen());write("caliber-state.json",out);
 }
 void server(String[] a)throws Exception {
  var mc=Minecraft.getInstance();var server=mc.getSingleplayerServer();var p=server.getPlayerList().getPlayers().getFirst();var level=p.level();
  if(server.getWorldData() instanceof net.minecraft.world.level.storage.PrimaryLevelData d)d.withConfirmedWarning(true);
  switch(a[0]) {
   case "lan" -> {boolean ok=server.publishServer(net.minecraft.server.MinecraftServer.MultiplayerScope.LAN,true,Integer.parseInt(a[1]));server.setUsesAuthentication(false);write("lan.json",Map.of("published",ok,"port",a[1]));}
   case "observerplace" -> {for(var other:server.getPlayerList().getPlayers())if(other!=p){other.setGameMode(GameType.CREATIVE);server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"tp "+other.getName().getString()+" -2.5 101 2.5 -125 5");}}
   case "caliberfixture" -> {
    server(new String[]{"setup"});p.closeContainer();p.getInventory().clearContent();p.setGameMode(GameType.SURVIVAL);p.setNoGravity(false);
    var gun=new ItemStack(Firearms.CARBINE.get());gun.set(Firearms.ROUNDS.get(),7);gun.set(Firearms.WEAR.get(),123);gun.set(Firearms.INSERTED.get(),true);gun.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("旧存档卡宾枪"));
    p.getInventory().setItem(0,gun);var partial=Firearms.magazine(9);partial.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("旧半匣"));p.getInventory().setItem(1,partial);p.getInventory().setItem(2,Firearms.magazine(30));
    p.getInventory().setItem(3,new ItemStack(Firearms.AMMO.get(),17));p.getInventory().setItem(4,new ItemStack(Firearms.CASE.get(),19));p.getInventory().setItem(5,new ItemStack(Firearms.PROJECTILE.get(),11));p.getInventory().setItem(6,new ItemStack(Firearms.POWDER.get(),13));
    var pos=new BlockPos(-2,101,3);level.setBlock(pos,Firearms.LOADER.get().defaultBlockState(),3);var loader=(WorkshopEntity)level.getBlockEntity(pos);loader.clearContent();loader.setItem(0,new ItemStack(Firearms.AMMO.get(),25));loader.setItem(1,Firearms.magazine(7));loader.progress=5;loader.setChanged();
    Files.writeString(file("freeze-caliber-fixture"),"Keep this disposable old-JAR fixture frozen until its saved inventory has been compared.");server.tickRateManager().setFrozen(true);p.containerMenu.broadcastChanges();server.saveEverything(true,true,true);caliberSnapshot(p);
   }
   case "caliberstate" -> caliberSnapshot(p);
   case "caliberresume" -> {Files.deleteIfExists(file("freeze-caliber-fixture"));server.tickRateManager().setFrozen(false);}
   case "caliberfreeze" -> {Files.writeString(file("freeze-caliber-fixture"),"Saved verification state.");server.tickRateManager().setFrozen(true);server.saveEverything(true,true,true);caliberSnapshot(p);}
   case "calibercraft" -> {
    p.closeContainer();var pos=new BlockPos(0,101,2);level.setBlock(pos,Blocks.CRAFTING_TABLE.defaultBlockState(),3);
    p.openMenu(new net.minecraft.world.SimpleMenuProvider((id,inv,who)->new net.minecraft.world.inventory.CraftingMenu(id,inv,net.minecraft.world.inventory.ContainerLevelAccess.create(level,pos)),net.minecraft.network.chat.Component.literal("口径兼容验证")));
    var menu=(net.minecraft.world.inventory.CraftingMenu)p.containerMenu;
    switch(a[1]) {
     case "round" -> {for(int i=0;i<3;i++){var old=p.getInventory().getItem(4+i);if(old.isEmpty())throw new IllegalStateException("Missing old component");menu.getInputGridSlots().get(i).set(old.split(1));}}
     case "case" -> {menu.getInputGridSlots().get(0).set(new ItemStack(Items.COPPER_INGOT));menu.getInputGridSlots().get(1).set(new ItemStack(Items.COPPER_INGOT));}
     case "projectile" -> {menu.getInputGridSlots().get(0).set(new ItemStack(Items.COPPER_INGOT));menu.getInputGridSlots().get(1).set(new ItemStack(Items.IRON_INGOT));}
     case "powder" -> menu.getInputGridSlots().get(0).set(new ItemStack(Items.GUNPOWDER));
     default -> throw new IllegalArgumentException(a[1]);
    }
    p.getInventory().setChanged();menu.broadcastChanges();
   }
   case "setup" -> {
    level.getEntitiesOfClass(net.minecraft.world.entity.animal.cow.Cow.class,new net.minecraft.world.phys.AABB(-6,100,-5,7,310,181)).forEach(Entity::discard);if(target!=null)target.discard();GunService.clear(p.getUUID());p.getInventory().clearContent();p.getInventory().setSelectedSlot(0);p.setGameMode(GameType.SURVIVAL);p.setHealth(20);p.getFoodData().setFoodLevel(20);
    server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"difficulty peaceful");
    server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"time set day");
    for(int x=-6;x<=6;x++)for(int z=-5;z<=20;z++){level.setBlock(new BlockPos(x,100,z),Blocks.SMOOTH_STONE.defaultBlockState(),3);for(int y=101;y<=106;y++)level.setBlock(new BlockPos(x,y,z),Blocks.AIR.defaultBlockState(),3);}
    server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"tp @a 0.5 101 0.5 0 0");
    p.getInventory().setItem(0,new ItemStack(Firearms.CARBINE.get()));p.getInventory().setItem(1,Firearms.magazine(30));p.getInventory().setItem(2,Firearms.magazine(30));p.getInventory().setItem(3,new ItemStack(Firearms.AMMO.get(),64));p.getInventory().setItem(4,Firearms.magazine(0));
    target=EntityTypes.COW.create(level,EntitySpawnReason.COMMAND);((net.minecraft.world.entity.Mob)target).setNoAi(true);target.setPos(.5,101.8,8);target.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(100);target.setHealth(100);level.addFreshEntity(target);
    p.containerMenu.broadcastChanges();
   }

   case "camerafixture" -> {
    server(new String[]{"setup"});p.setNoGravity(false);p.stopRiding();p.setPose(net.minecraft.world.entity.Pose.STANDING);p.setShiftKeyDown(false);
    level.getEntitiesOfClass(net.minecraft.world.entity.decoration.ItemFrame.class,new net.minecraft.world.phys.AABB(-9,99,-9,9,110,21)).forEach(Entity::discard);
    level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new net.minecraft.world.phys.AABB(-9,99,-9,9,110,21)).forEach(Entity::discard);
    var gun=p.getInventory().getItem(0);gun.set(Firearms.ROUNDS.get(),30);gun.set(Firearms.INSERTED.get(),true);
    p.getInventory().setItem(5,new ItemStack(Items.STICK));
    target.setPos(.5,101,8);target.setNoGravity(true);
    if(a[1].startsWith("rear")||a[1].equals("narrow"))for(int x=-3;x<=3;x++)for(int y=101;y<=104;y++)level.setBlock(new BlockPos(x,y,-1),Blocks.STONE.defaultBlockState(),3);
    if(a[1].equals("rear-mid"))server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"tp @a 0.5 101 1.05 0 0");
    if(a[1].equals("rear-mid2"))server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"tp @a 0.5 101 1.25 0 0");
    if(a[1].equals("rear-edge"))server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"tp @a 0.5 101 1.55 0 0");
    if(a[1].equals("side")||a[1].equals("narrow"))for(int z=-4;z<=2;z++)for(int y=101;y<=104;y++)level.setBlock(new BlockPos(-1,y,z),Blocks.STONE.defaultBlockState(),3);
    if(a[1].equals("ceiling")||a[1].equals("narrow"))for(int x=-3;x<=3;x++)for(int z=-4;z<=1;z++)level.setBlock(new BlockPos(x,103,z),Blocks.STONE.defaultBlockState(),3);
    if(a[1].equals("blocked"))for(int y=101;y<=103;y++)level.setBlock(new BlockPos(0,y,2),Blocks.STONE.defaultBlockState(),3);
    if(a[1].equals("near"))target.setPos(.5,101,3);
    if(a[1].equals("corner")){target.setPos(-.8,101,6);for(int y=101;y<=103;y++)level.setBlock(new BlockPos(0,y,1),Blocks.STONE.defaultBlockState(),3);}
    p.containerMenu.broadcastChanges();
   }
   case "cameratarget" -> {target.setPos(Double.parseDouble(a[1]),Double.parseDouble(a[2]),Double.parseDouble(a[3]));target.setNoGravity(true);target.setHealth(100);}
   case "cameramode" -> {p.setGameMode(GameType.valueOf(a[1]));}
   case "cameramount" -> {if(a[1].equals("1")){var stand=EntityTypes.ARMOR_STAND.create(level,EntitySpawnReason.COMMAND);stand.setPos(p.position());stand.setNoGravity(true);level.addFreshEntity(stand);p.startRiding(stand,true,true);}else{var vehicle=p.getVehicle();p.stopRiding();if(vehicle!=null)vehicle.discard();}}
   case "cameracrouch" -> {p.setShiftKeyDown(a[1].equals("1"));p.setPose(a[1].equals("1")?net.minecraft.world.entity.Pose.CROUCHING:net.minecraft.world.entity.Pose.STANDING);}

   case "reddotsetup" -> {
    p.closeContainer();p.getInventory().clearContent();p.getInventory().setSelectedSlot(0);var g=new ItemStack(Firearms.CARBINE.get());g.set(Firearms.ROUNDS.get(),30);g.set(Firearms.INSERTED.get(),true);g.set(Firearms.WEAR.get(),123);g.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("旧存档卡宾枪"));
    if(a[1].equals("1"))g.set(Firearms.OPTIC.get(),Attachments.RED_DOT.id());p.getInventory().setItem(0,g);p.getInventory().setItem(1,Firearms.magazine(30));p.getInventory().setItem(2,new ItemStack(Firearms.RED_DOT.get()));p.getInventory().setItem(3,new ItemStack(Firearms.REPAIR_KIT.get()));p.getInventory().setItem(4,new ItemStack(Firearms.SCOPE.get()));p.containerMenu.broadcastChanges();
   }
   case "opticbench" -> {
    p.closeContainer();var pos=new BlockPos(2,101,3);level.setBlock(pos,Firearms.BENCH.get().defaultBlockState(),3);var w=(WorkshopEntity)level.getBlockEntity(pos);w.clearContent();WorkshopMenu.open(p,w);
   }
   case "redcraft" -> {
    p.closeContainer();p.getInventory().clearContent();var pos=new BlockPos(0,101,2);level.setBlock(pos,Blocks.CRAFTING_TABLE.defaultBlockState(),3);
    p.openMenu(new net.minecraft.world.SimpleMenuProvider((id,inv,who)->new net.minecraft.world.inventory.CraftingMenu(id,inv,net.minecraft.world.inventory.ContainerLevelAccess.create(level,pos)),net.minecraft.network.chat.Component.literal("红点镜合成")));
    var menu=(net.minecraft.world.inventory.CraftingMenu)p.containerMenu;var ingredients=new Item[]{Items.IRON_INGOT,Items.IRON_INGOT,Items.GLASS_PANE,Items.REDSTONE};for(int i=0;i<4;i++)menu.getInputGridSlots().get(i).set(new ItemStack(ingredients[i],2));menu.broadcastChanges();
   }
   case "riflecraft" -> {
    p.closeContainer();var pos=new BlockPos(0,101,2);level.setBlock(pos,Blocks.CRAFTING_TABLE.defaultBlockState(),3);
    p.openMenu(new net.minecraft.world.SimpleMenuProvider((id,inv,who)->new net.minecraft.world.inventory.CraftingMenu(id,inv,net.minecraft.world.inventory.ContainerLevelAccess.create(level,pos)),net.minecraft.network.chat.Component.literal("7.92 装配")));
    var menu=(net.minecraft.world.inventory.CraftingMenu)p.containerMenu;var ingredients=new Item[]{Firearms.RIFLE_CASE.get(),Firearms.RIFLE_PROJECTILE.get(),Firearms.POWDER.get(),Firearms.POWDER.get()};for(int i=0;i<4;i++)menu.getInputGridSlots().get(i).set(new ItemStack(ingredients[i],2));menu.broadcastChanges();
   }
   case "riflebench" -> {
    p.closeContainer();var pos=new BlockPos(2,101,3);level.setBlock(pos,Firearms.BENCH.get().defaultBlockState(),3);var w=(WorkshopEntity)level.getBlockEntity(pos);w.clearContent();
    if(a[1].equals("assemble")){w.setItem(0,new ItemStack(Firearms.BOLT_RECEIVER.get()));w.setItem(1,new ItemStack(Firearms.BARREL.get()));w.setItem(2,new ItemStack(Firearms.WOOD_STOCK.get()));w.setItem(3,new ItemStack(Items.FLINT));}
    else if(a[1].equals("scope")){w.setItem(0,p.getInventory().getItem(0).split(1));w.getItem(0).remove(Firearms.OPTIC.get());w.setItem(1,new ItemStack(Firearms.SCOPE.get()));}
    WorkshopMenu.open(p,w);
   }
   case "riflebenchstate" -> {var w=(WorkshopEntity)level.getBlockEntity(new BlockPos(2,101,3));var rows=new ArrayList<Object>();for(int i=0;i<5;i++)rows.add(stackSnapshot(w.getItem(i)));write("rifle-bench.json",rows);}
   case "riflebenchdetach" -> {var w=(WorkshopEntity)level.getBlockEntity(new BlockPos(2,101,3));w.setItem(0,w.removeItemNoUpdate(4));}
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
   case "aimfixture" -> {var gun=new ItemStack(Firearms.CARBINE.get());gun.set(Firearms.ROUNDS.get(),30);gun.set(Firearms.INSERTED.get(),true);gun.set(Firearms.OPTIC.get(),Attachments.RED_DOT.id());p.getInventory().setSelectedSlot(0);p.getInventory().setItem(0,gun);}
   case "expanded" -> {
    p.closeContainer();p.getInventory().clearContent();p.setGameMode(GameType.SURVIVAL);
    int capacity=Integer.parseInt(a[1]);var gun=new ItemStack(Firearms.CARBINE.get());gun.set(Firearms.MAGAZINE_CAPACITY.get(),capacity);gun.set(Firearms.INSERTED.get(),true);gun.set(Firearms.ROUNDS.get(),7);
    p.getInventory().setItem(0,gun);p.getInventory().setItem(1,Firearms.magazine(capacity,capacity));p.getInventory().setItem(2,Firearms.magazine(0,capacity));p.getInventory().setItem(3,new ItemStack(Firearms.AMMO.get(),64));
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
   case "rangetarget" -> {
    if(target!=null)target.discard();
    int distance=Integer.parseInt(a[1]);boolean shoulder=a[2].equals("1");
    server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"forceload add -16 -16 16 176");
    server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"tp "+p.getName().getString()+" 0.5 290 0.5 0 0");
    for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++)level.setBlock(new BlockPos(x,289,z),Blocks.STONE.defaultBlockState(),3);
    for(int z=-8;z<=176;z+=4)for(int x:new int[]{-4,4})level.getChunk(BlockPos.containing(p.position().add(x,0,z)));
    level.getEntitiesOfClass(net.minecraft.world.entity.animal.cow.Cow.class,new net.minecraft.world.phys.AABB(-6,285,-5,7,310,181)).forEach(Entity::discard);
    target=EntityTypes.COW.create(level,EntitySpawnReason.COMMAND);var mob=(net.minecraft.world.entity.Mob)target;mob.setNoAi(true);mob.setPersistenceRequired();target.setNoGravity(true);
    target.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(100);target.setHealth(100);
    target.setPos(p.getX()-(shoulder?.65:0),p.getEyeY()-.4,p.getZ()+distance);level.addFreshEntity(target);
    p.getMainHandItem().set(Firearms.ROUNDS.get(),5);GunService.clear(p);p.containerMenu.broadcastChanges();
   }
   case "rangecleanup" -> {if(target!=null)target.discard();server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"forceload remove -16 -16 16 176");}
   case "rangehealth" -> write("range-health.json",Map.of("health",target.getHealth(),"rounds",Firearms.rounds(p.getMainHandItem()),"range",GunDefinitions.of(p.getMainHandItem()).range()));
   case "iconsetup" -> {
    p.closeContainer();p.getInventory().clearContent();p.getInventory().setSelectedSlot(0);
    var types=new Item[]{Firearms.CARBINE.get(),Firearms.KAR98K.get(),Firearms.SCOPE.get(),Firearms.RED_DOT.get(),Firearms.WOOD_STOCK.get(),Firearms.FURNITURE.get(),Firearms.RECEIVER.get(),Firearms.BOLT_RECEIVER.get(),Firearms.BARREL.get(),Firearms.MAGAZINE.get(),Firearms.EXTENDED_MAGAZINE.get(),Firearms.DRUM_MAGAZINE.get()};
    for(int i=0;i<types.length;i++)p.getInventory().setItem(i,new ItemStack(types[i]));
    p.getMainHandItem().set(Firearms.ROUNDS.get(),30);p.getMainHandItem().set(Firearms.INSERTED.get(),true);
    p.containerMenu.broadcastChanges();
   }
   case "riflesetup" -> {p.closeContainer();p.getInventory().clearContent();p.getInventory().setSelectedSlot(0);var g=new ItemStack(Firearms.KAR98K.get());g.set(Firearms.ROUNDS.get(),Integer.parseInt(a[1]));if(a[2].equals("1"))g.set(Firearms.OPTIC.get(),Attachments.FOUR_X.id());p.getInventory().setItem(0,g);p.getInventory().setItem(1,new ItemStack(Firearms.RIFLE_AMMO.get(),40));p.getInventory().setItem(2,new ItemStack(Firearms.SCOPE.get()));server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"weather clear");}
   case "save" -> server.saveEverything(true,true,true);
   default -> throw new IllegalArgumentException(a[0]);
  }
 }
 void manualTick(PlayerTickEvent.Post e){if(e.getEntity() instanceof net.minecraft.server.level.ServerPlayer p&&p.getMainHandItem().is(Firearms.MAGAZINE.get())){int n=Firearms.rounds(p.getMainHandItem());if(n>0&&n!=manualPrevious){manualCredits.add(Map.of("tick",p.tickCount,"rounds",n));manualPrevious=n;try{write("manual-credits.json",manualCredits);}catch(Exception ex){error=ex.toString();}}}}
 void serverTick(PlayerTickEvent.Post e){if(!(e.getEntity() instanceof net.minecraft.server.level.ServerPlayer p)||p.tickCount%5!=0)return;try{var mags=new ArrayList<Integer>();int ammo=0;for(int i=0;i<36;i++){var s=p.getInventory().getItem(i);if(s.is(Firearms.MAGAZINE.get()))mags.add(Firearms.rounds(s));if(s.is(Firearms.AMMO.get()))ammo+=s.getCount();}write("server-state.json",Map.of("rounds",Firearms.rounds(p.getInventory().getItem(0)),"inserted",p.getInventory().getItem(0).getOrDefault(Firearms.INSERTED.get(),false),"magazines",mags,"ammo",ammo,"health",target==null?-1:target.getHealth(),"tick",p.tickCount,"wear",CarbineItem.wear(p.getInventory().getItem(0))));}catch(Exception ex){error=ex.toString();}}
 void tick(ClientTickEvent.Post e){var mc=Minecraft.getInstance();try{
  if(forceFocus){var focus=mc.getWindow().getClass().getDeclaredField("focused");focus.setAccessible(true);focus.setBoolean(mc.getWindow(),true);}
  if(error!=null){write("error.json",error);error=null;}
  if(!started&&++ticks>60&&mc.gui.overlay()==null&&mc.gui.screen() instanceof net.minecraft.client.gui.screens.TitleScreen){started=true;if(System.getProperty("firearms.probe.join")!=null){String address=System.getProperty("firearms.probe.join");net.minecraft.client.gui.screens.ConnectScreen.startConnecting(mc.gui.screen(),mc,net.minecraft.client.multiplayer.resolver.ServerAddress.parseString(address),new net.minecraft.client.multiplayer.ServerData("Loopback verification",address,net.minecraft.client.multiplayer.ServerData.Type.LAN),false,null);}else if(Files.exists(file("saves/CarbineVerification/level.dat")))mc.createWorldOpenFlows().openWorld("CarbineVerification",()->{});else mc.createWorldOpenFlows().createFreshLevel("CarbineVerification",new LevelSettings("CarbineVerification",GameType.CREATIVE,LevelSettings.DifficultySettings.DEFAULT,true,WorldDataConfiguration.DEFAULT),new WorldOptions(42,false,false),WorldPresets::createNormalWorldDimensions,mc.gui.screen());}
  if(closing){if(mc.level==null)mc.stop();return;}
  if(mc.player==null||mc.level==null||++worldTicks<60)return;
  if(worldTicks==60){mc.options.pauseOnLostFocus=false;actualVisual=ShotVisual.receiver;ShotVisual.receiver=shot->{lastVisual=shot;visuals++;if(visualDelay>0)waitingVisuals.add(new VisualDelay(worldTicks+visualDelay,shot));else actualVisual.accept(shot);};write("ready.json",true);}
  if(sweepYaw!=0)mc.player.turn(sweepYaw / .15,0);
  if(worldTicks%5==0)write("client-state.json",Map.of("hand",mc.player.getMainArm().name(),"active",mc.isWindowActive(),"screen",mc.gui.screen()==null?"":mc.gui.screen().getClass().getSimpleName(),"rounds",Firearms.rounds(mc.player.getMainHandItem()),"pitch",mc.player.getXRot(),"slot",mc.player.getInventory().getSelectedSlot()));
  if(worldTicks%5==0){write("arms.json",armStates);write("played-sources.json",playedSources);}
  if(recordUntil>worldTicks){
   var sample=new LinkedHashMap<String,Object>();sample.put("tick",worldTicks-recordStart);sample.put("rounds",Firearms.rounds(mc.player.getMainHandItem()));sample.put("pitch",mc.player.getXRot());sample.put("camera_state",cameraSnapshot());
   for(String n:new String[]{"aim","recoil","camera","localRounds","reloadStart","clock"}){var f=dev.firearms.client.CarbineClient.class.getDeclaredField(n);f.setAccessible(true);sample.put(n,f.get(null));}
   observations.add(sample);
   Screenshot.grab(mc.gameDirectory,recordName+String.format("-%04d.png",worldTicks-recordStart),mc.gameRenderer.mainRenderTarget(),2,message->{});
  }else if(recordUntil>0){write(recordName+"-observations.json",observations);write(recordName+"-sounds.json",sounds);recordUntil=0;}
  for(var it=waitingVisuals.iterator();it.hasNext();){var entry=it.next();if(entry.due()<=worldTicks){actualVisual.accept(entry.shot());it.remove();}}
  for(var it=delayed.iterator();it.hasNext();){var entry=it.next();if(entry.due()<=worldTicks){dev.firearms.client.CarbineClient.feedback(entry.packet());it.remove();}}
  if(!Files.exists(file("request.txt")))return;String req=Files.readString(file("request.txt")).trim();if(req.equals(last)||req.isEmpty())return;last=req;var a=req.split(" ");
  switch(a[0]){

   case "sweep" -> sweepYaw=Float.parseFloat(a[1]);
   case "scroll" -> mc.mouseHandler.onScroll(mc.getWindow().handle(),0,Double.parseDouble(a[1]));
   case "zoomstate" -> write("zoom-state.json",Map.of("target",dev.firearms.client.ScopeZoom.target(),"current",dev.firearms.client.ScopeZoom.magnification(),"active",dev.firearms.client.ScopeZoom.active(),"slot",mc.player.getInventory().getSelectedSlot()));
   case "sprint" -> {mc.options.keySprint.setDown(a[1].equals("1"));}
   case "focus" -> {forceFocus=a[1].equals("1");}
   case "caliberlabels" -> {
    var labels=new LinkedHashMap<String,Object>();
    for(var item:java.util.List.of(Firearms.AMMO.get(),Firearms.CASE.get(),Firearms.PROJECTILE.get(),Firearms.POWDER.get(),Firearms.CARBINE.get(),Firearms.MAGAZINE.get())){
     var stack=new ItemStack(item);var tips=stack.getTooltipLines(Item.TooltipContext.of(mc.level),mc.player,TooltipFlag.NORMAL).stream().map(net.minecraft.network.chat.Component::getString).toList();
     labels.put(item.toString(),Map.of("name",stack.getHoverName().getString(),"tooltip",tips));
    }
    labels.put("locale",mc.getLanguageManager().getSelected());write("caliber-labels.json",labels);
   }
   case "language" -> {mc.options.languageCode=a[1];mc.getLanguageManager().setSelected(a[1]);mc.reloadResourcePacks();}
   case "camerastate" -> write("camera-state.json",cameraSnapshot());
   case "camerarecord" -> {frameName=a[1];frameStarted=System.nanoTime();frameUntil=frameStarted+(long)(Double.parseDouble(a[2])*1_000_000_000);cameraFrames.clear();}
   case "f5" -> {int key=com.mojang.blaze3d.platform.InputConstants.KEY_F5;var ev=new net.minecraft.client.input.KeyEvent(key,key,0);mc.keyboardHandler.keyPress(mc.getWindow().handle(),1,ev);mc.keyboardHandler.keyPress(mc.getWindow().handle(),0,ev);}
   case "aimat" -> {var c=mc.gameRenderer.mainCamera();var delta=new net.minecraft.world.phys.Vec3(Double.parseDouble(a[1]),Double.parseDouble(a[2]),Double.parseDouble(a[3])).subtract(c.position());mc.player.setYRot((float)Math.toDegrees(Math.atan2(-delta.x,delta.z)));mc.player.setXRot((float)-Math.toDegrees(Math.atan2(delta.y,delta.horizontalDistance())));}
   case "shader" -> {var iris=Class.forName("net.irisshaders.iris.Iris");var config=iris.getMethod("getIrisConfig").invoke(null);config.getClass().getMethod("setShaderPackName",String.class).invoke(config,"ComplementaryReimagined_r5.9.3.zip");config.getClass().getMethod("setShadersEnabled",boolean.class).invoke(config,a[1].equals("1"));config.getClass().getMethod("save").invoke(config);iris.getMethod("reload").invoke(null);}

   case "shift" -> mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId,Integer.parseInt(a[1]),0,net.minecraft.world.inventory.ContainerInput.QUICK_MOVE,mc.player);
   case "tooltip" -> {var tips=mc.player.getMainHandItem().getTooltipLines(Item.TooltipContext.of(mc.level),mc.player,TooltipFlag.NORMAL).stream().map(net.minecraft.network.chat.Component::getString).toList();write("tooltip.json",tips);}
   case "crafttake" -> mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId,0,0,net.minecraft.world.inventory.ContainerInput.QUICK_MOVE,mc.player);
   case "detachbutton" -> mc.gameMode.handleInventoryButtonClick(mc.player.containerMenu.containerId,1);
   case "workbutton" -> mc.gameMode.handleInventoryButtonClick(mc.player.containerMenu.containerId,0);
   case "shiftoutput" -> mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId,4,0,net.minecraft.world.inventory.ContainerInput.QUICK_MOVE,mc.player);
   case "quit" -> {closing=true;mc.disconnectWithSavingScreen();return;}
   case "shot" -> Screenshot.grab(mc.gameDirectory,a.length>2?a[1]+".png":null,mc.gameRenderer.mainRenderTarget(),1,message->{});
   case "visualdelay" -> visualDelay=Integer.parseInt(a[1]);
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
   case "effects" -> {var values=new LinkedHashMap<String,Object>();for(String n:new String[]{"marks","casings","tracers","smoke"}){var f=dev.firearms.client.ShotEffects.class.getDeclaredField(n);f.setAccessible(true);values.put(n,((java.util.Collection<?>)f.get(null)).size());}var pose=net.neoforged.neoforge.client.extensions.common.IClientItemExtensions.of(Firearms.CARBINE.get()).getArmPose(mc.player,net.minecraft.world.InteractionHand.MAIN_HAND,mc.player.getMainHandItem());values.put("pose",pose==null?"idle":pose.name());values.put("received",visuals);write("effects.json",values);}
   case "view" -> mc.options.setCameraType(net.minecraft.client.CameraType.valueOf(a[1]));
   case "resize" -> {mc.getWindow().setWindowed(Integer.parseInt(a[1]),Integer.parseInt(a[2]));}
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
