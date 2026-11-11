package utilitiesverification;

import com.google.gson.*;
import dev.clientutilities.*;
import ic2.api.item.ElectricItem;
import ic2.core.item.ElectricItemManager;
import ic2.core.ref.Ic2Items;
import ic2.forge.NanoSaberCapabilities;
import java.nio.file.*;
import java.util.*;
import net.minecraft.client.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Isolated verification mod. Observes production controller and ordinary native client packets. */
@Mod("utilities_probe")
public final class UtilitiesProbe {
    int ticks, worldTicks; boolean started, closing; String last="";
    com.mojang.blaze3d.platform.InputConstants.Key oldUseKey;
    volatile int trackedId = -1;
    volatile String error; List<LivingEntity> subjects = new ArrayList<>();
    Path file(String name) { return Minecraft.getInstance().gameDirectory.toPath().resolve(name); }
    void write(String name, Object value) throws Exception {
        Path p=file(name),tmp=file(name+".tmp");
        Files.writeString(tmp,new GsonBuilder().setPrettyPrinting().create().toJson(value));
        Files.move(tmp,p,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);
    }
    public UtilitiesProbe() { NeoForge.EVENT_BUS.addListener(this::tick); NeoForge.EVENT_BUS.addListener(this::serverTick); }
    void server(String[] a) throws Exception {
        var server=Minecraft.getInstance().getSingleplayerServer(); var p=server.getPlayerList().getPlayers().getFirst(); var level=p.level();
        if(server.getWorldData() instanceof net.minecraft.world.level.storage.PrimaryLevelData d)d.withConfirmedWarning(true);
        switch(a[0]) {
            case "setup" -> {
                for(var e:subjects)e.discard();subjects.clear();if(p.fishing!=null)p.fishing.discard();
                p.getInventory().clearContent();p.getInventory().setSelectedSlot(0);p.setGameMode(GameType.SURVIVAL);p.setHealth(20);
                p.getFoodData().setFoodLevel(20);p.getFoodData().setSaturation(0);
                server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"difficulty normal");
                server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"time set midnight");
                for(int x=-8;x<=8;x++)for(int z=-8;z<=16;z++) {
                    level.setBlock(new BlockPos(x,99,z),Blocks.STONE.defaultBlockState(),3);
                    for(int y=100;y<=105;y++)level.setBlock(new BlockPos(x,y,z),y==100?Blocks.STONE.defaultBlockState():Blocks.AIR.defaultBlockState(),3);
                }
                server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"tp @a 0.5 101 0.5 0 0");
                p.getInventory().setItem(0,new ItemStack(Items.IRON_SWORD));
                String type=a[1]; trackedId = -1;
                if(type.startsWith("food")||type.equals("combined")) {
                    p.getFoodData().setFoodLevel(type.equals("foodfull")?20:10);
                    p.getInventory().setItem(2,new ItemStack(Items.COOKED_BEEF,4));
                    p.getInventory().setItem(3,new ItemStack(Items.GOLDEN_APPLE,2));
                    p.getInventory().setItem(4,new ItemStack(Items.ROTTEN_FLESH,2));
                    if(type.equals("foodoffhand")){p.getInventory().setItem(2,ItemStack.EMPTY);p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(Items.BREAD,4));}
                    if(type.equals("foodblacklist"))p.getInventory().setItem(2,ItemStack.EMPTY);
                }
                if(type.startsWith("feet")||type.equals("trapgap")||type.equals("sidegap")||type.equals("wallfar")||type.equals("attack")||type.equals("combined")||type.equals("named")||type.equals("wall")||type.equals("range")||type.equals("saber")) {
                    Zombie z=EntityTypes.ZOMBIE.create(level,EntitySpawnReason.COMMAND);z.setNoAi(true);z.setPersistenceRequired();
                    z.setPos(.5,101,type.equals("range")?6.5:2.8);if(type.equals("named"))z.setCustomName(Component.literal("Protected"));
                    level.addFreshEntity(z);subjects.add(z);trackedId=z.getId();
                    if(type.startsWith("feet")||type.equals("trapgap")) {
                        for(int x=-3;x<=3;x++)for(int zz=2;zz<=5;zz++)level.setBlock(new BlockPos(x,101,zz),Blocks.STONE.defaultBlockState(),3);
                        for(int x=-3;x<=3;x++)for(int y=101;y<=105;y++)level.setBlock(new BlockPos(x,y,1),Blocks.STONE.defaultBlockState(),3);
                        var opening=type.equals("trapgap")?Blocks.IRON_TRAPDOOR.defaultBlockState().setValue(net.minecraft.world.level.block.TrapDoorBlock.HALF,net.minecraft.world.level.block.state.properties.Half.TOP)
                            :Blocks.STONE_SLAB.defaultBlockState().setValue(net.minecraft.world.level.block.SlabBlock.TYPE,net.minecraft.world.level.block.state.properties.SlabType.TOP);
                        for(int x=-3;x<=3;x++)level.setBlock(new BlockPos(x,102,1),opening,3);
                        z.setPos(.5,102,2.8);
                        if(type.equals("feetnamed"))z.setCustomName(Component.literal("Protected"));
                        if(type.equals("feetbaby"))z.setBaby(true);
                    }
                    if(type.equals("sidegap")) {
                        z.setPos(.9,101,2.8);
                        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"tp @a 1.05 101 0.5 0 0");
                        for(int y=101;y<=105;y++)level.setBlock(new BlockPos(0,y,1),Blocks.STONE.defaultBlockState(),3);
                    }
                    if(type.equals("wallfar"))z.setPos(.5,101,4.4);
                    if(type.equals("wall")||type.equals("wallfar"))for(int x=-1;x<=1;x++)for(int y=101;y<=104;y++)level.setBlock(new BlockPos(x,y,1),Blocks.STONE.defaultBlockState(),3);
                    if(type.equals("saber")){var stack=ElectricItemManager.getCharged(Ic2Items.NANO_SABER,160000);NanoSaberCapabilities.setActive(stack,true);p.getInventory().setItem(0,stack);}
                }
                if(type.equals("animal")||type.equals("pet")) {
                    var e=type.equals("animal")?EntityTypes.COW.create(level,EntitySpawnReason.COMMAND):EntityTypes.WOLF.create(level,EntitySpawnReason.COMMAND);
                    e.setNoAi(true);e.setPos(.5,101,2.8);level.addFreshEntity(e);subjects.add(e);
                }
                if(type.equals("fish")||type.equals("rodlow")) {
                    for(int x=-7;x<=7;x++)for(int z=2;z<=15;z++)for(int y=99;y<=100;y++)level.setBlock(new BlockPos(x,y,z),Blocks.WATER.defaultBlockState(),3);
                    var rod=new ItemStack(Items.FISHING_ROD);if(type.equals("rodlow"))rod.setDamageValue(rod.getMaxDamage()-5);
                    p.getInventory().setItem(0,rod);
                    server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"tp @a 0.5 101 0.5 0 15");
                }
                p.containerMenu.broadcastChanges();
            }
            case "slot" -> {p.getInventory().setSelectedSlot(Integer.parseInt(a[1]));p.containerMenu.broadcastChanges();}
            case "hunger" -> {p.getFoodData().setFoodLevel(Integer.parseInt(a[1]));p.getFoodData().setSaturation(0);}
            default -> throw new IllegalArgumentException(a[0]);
        }
    }
    void serverTick(PlayerTickEvent.Post event) {
        if(!(event.getEntity() instanceof net.minecraft.server.level.ServerPlayer p)||p.tickCount%5!=0)return;
        try {
            var out=new LinkedHashMap<String,Object>();out.put("tick",p.tickCount);out.put("food",p.getFoodData().getFoodLevel());
            out.put("slot",p.getInventory().getSelectedSlot());out.put("using",p.isUsingItem());out.put("hook",p.fishing==null?-1:p.fishing.getId());
            out.put("hookWater",p.fishing!=null&&p.fishing.isInWater());
            var stacks=new ArrayList<Object>();for(int i=0;i<9;i++){var s=p.getInventory().getItem(i);stacks.add(Map.of("id",BuiltInRegistries.ITEM.getKey(s.getItem()).toString(),"count",s.getCount(),"damage",s.getDamageValue()));}
            out.put("hotbar",stacks);out.put("offhandCount",p.getOffhandItem().getCount());
            out.put("subjects",subjects.stream().map(e->Map.of("health",e.getHealth(),"alive",e.isAlive(),"id",e.getId())).toList());
            out.put("saberCharge",p.getMainHandItem().is(Ic2Items.NANO_SABER)?ElectricItem.manager.getCharge(p.getMainHandItem()):-1);
            write("server-state.json",out);
        }catch(Throwable t){error=t.toString();t.printStackTrace();}
    }
    void tick(ClientTickEvent.Post event) {
        var mc=Minecraft.getInstance();
        try {
            if(error!=null){write("error.json",error);error=null;}
            if(!started&&++ticks>80&&mc.gui.overlay()==null&&mc.gui.screen() instanceof net.minecraft.client.gui.screens.TitleScreen){
                started=true;
                if(Files.exists(file("saves/UtilitiesVerification/level.dat")))mc.createWorldOpenFlows().openWorld("UtilitiesVerification",()->{});
                else mc.createWorldOpenFlows().createFreshLevel("UtilitiesVerification",new LevelSettings("UtilitiesVerification",GameType.CREATIVE,LevelSettings.DifficultySettings.DEFAULT,true,WorldDataConfiguration.DEFAULT),new WorldOptions(42,false,false),WorldPresets::createNormalWorldDimensions,mc.gui.screen());
            }
            if(closing){if(mc.level==null)mc.stop();return;}
            if(mc.player==null||mc.level==null||++worldTicks<80)return;
            if(worldTicks==80){mc.options.pauseOnLostFocus=false;write("ready.json",true);}
            if(worldTicks%5==0){var c=ClientUtilities.CONTROL;write("client-state.json",Map.of("tick",worldTicks,"active",mc.isWindowActive(),"screen",mc.gui.screen()==null?"":mc.gui.screen().getClass().getSimpleName(),"enabled",Arrays.stream(Controller.Feature.values()).filter(c::enabled).map(Enum::name).toList(),"eating",c.isEating(),"status",c.status(),"slot",mc.player.getInventory().getSelectedSlot(),"hungerSetting",ClientUtilities.config.hunger,"keyUse",mc.options.keyUse.isDown()));}
            if(worldTicks%5==0) {
                var entity=mc.level.getEntity(trackedId);var geometry=new LinkedHashMap<String,Object>();
                geometry.put("config",new Gson().toJsonTree(ClientUtilities.config));geometry.put("pitch",mc.player.getXRot());
                if(entity instanceof LivingEntity target) {
                    var eye=mc.player.getEyePosition();var box=target.getBoundingBox();
                    var hit=box.clip(eye,eye.add(mc.player.getViewVector(1).scale(5)));
                    geometry.put("eyeLineClear",mc.player.hasLineOfSight(target));geometry.put("viewHitsTarget",hit.isPresent());
                    geometry.put("viewPointClear",hit.isPresent()&&mc.level.clip(new net.minecraft.world.level.ClipContext(eye,hit.get(),net.minecraft.world.level.ClipContext.Block.COLLIDER,net.minecraft.world.level.ClipContext.Fluid.NONE,mc.player)).getType()==net.minecraft.world.phys.HitResult.Type.MISS);
                    geometry.put("clientHealth",target.getHealth());geometry.put("targetFeetY",target.getY());
                }
                write("geometry-state.json",geometry);
            }
            if(!Files.exists(file("request.txt")))return;
            String request=Files.readString(file("request.txt")).trim();if(request.isEmpty()||request.equals(last))return;last=request;String[] a=request.split(" ");
            switch(a[0]){
                case "quit" -> {ClientUtilities.CONTROL.disableAll();closing=true;mc.disconnectWithSavingScreen();return;}
                case "stop" -> ClientUtilities.CONTROL.disableAll();
                case "enable" -> {for(int i=1;i<a.length-1;i++){var f=Controller.Feature.valueOf(a[i]);if(!ClientUtilities.CONTROL.enabled(f))ClientUtilities.CONTROL.toggle(f);}}
                case "usekey" -> {
                    int key=com.mojang.blaze3d.platform.InputConstants.KEY_V;
                    if(a[1].equals("hold")) {oldUseKey=mc.options.keyUse.getKey();mc.options.keyUse.setKey(com.mojang.blaze3d.platform.InputConstants.getKey(new net.minecraft.client.input.KeyEvent(key,key,0)));KeyMapping.resetMapping();}
                    mc.keyboardHandler.keyPress(mc.getWindow().handle(),a[1].equals("hold")?1:0,new net.minecraft.client.input.KeyEvent(key,key,0));
                    if(a[1].equals("release")){mc.options.keyUse.setKey(oldUseKey);KeyMapping.resetMapping();}
                }
                case "key" -> {
                    int key=com.mojang.blaze3d.platform.InputConstants.class.getField(a[1]).getInt(null);
                    var ev=new net.minecraft.client.input.KeyEvent(key,key,0);
                    mc.keyboardHandler.keyPress(mc.getWindow().handle(),1,ev);
                    mc.keyboardHandler.keyPress(mc.getWindow().handle(),0,ev);
                }
                case "click" -> {
                    var screen=mc.gui.screen();var b=screen.children().stream().filter(e->e instanceof net.minecraft.client.gui.components.Button)
                        .map(e->(net.minecraft.client.gui.components.Button)e).filter(e->e.getMessage().getString().startsWith(a[1])).findFirst().orElseThrow();
                    var ev=new net.minecraft.client.input.MouseButtonEvent(b.getX()+b.getWidth()/2.,b.getY()+b.getHeight()/2.,new net.minecraft.client.input.MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT,0));
                    if(!screen.mouseClicked(ev,false))throw new AssertionError("Button click was not accepted");screen.mouseReleased(ev);
                }
                case "field" -> {
                    var fields=mc.gui.screen().children().stream().filter(e->e instanceof net.minecraft.client.gui.components.EditBox).map(e->(net.minecraft.client.gui.components.EditBox)e).toList();
                    fields.get(Integer.parseInt(a[1])).setValue(a[2]);
                }
                case "uiscale" -> {mc.options.guiScale().set(Integer.parseInt(a[1]));mc.resizeGui();}
                case "widgets" -> {
                    var screen=mc.gui.screen();write("widgets.json",Map.of("width",screen.width,"height",screen.height,"buttons",screen.children().stream()
                        .filter(e->e instanceof net.minecraft.client.gui.components.AbstractWidget).map(e->(net.minecraft.client.gui.components.AbstractWidget)e)
                        .map(b->Map.of("text",b.getMessage().getString(),"x",b.getX(),"y",b.getY(),"width",b.getWidth(),"height",b.getHeight())).toList()));
                }
                case "menu" -> mc.gui.setScreen(new UtilitiesScreen());
                case "close" -> {if(mc.gui.screen()!=null)mc.gui.screen().onClose();}
                case "shot" -> Screenshot.grab(mc,false);
                case "manual" -> {ClientUtilities.CONTROL.manualInput();mc.player.getInventory().setSelectedSlot(Integer.parseInt(a[1]));}
                case "config" -> {var field=ClientConfig.class.getField(a[1]);if(field.getType()==int.class)field.setInt(ClientUtilities.config,Integer.parseInt(a[2]));else if(field.getType()==double.class)field.setDouble(ClientUtilities.config,Double.parseDouble(a[2]));else if(field.getType()==boolean.class)field.setBoolean(ClientUtilities.config,Boolean.parseBoolean(a[2]));ClientUtilities.save();}
                default -> {mc.getSingleplayerServer().execute(()->{try{server(a);write("done.json",request);}catch(Throwable t){error=t.toString();t.printStackTrace();}});return;}
            }
            write("done.json",request);
        }catch(Throwable t){t.printStackTrace();try{write("error.json",t.toString());}catch(Exception ignored){}}
    }
}
