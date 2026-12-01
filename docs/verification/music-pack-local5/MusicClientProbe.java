package musicverification;

import com.google.gson.*;
import dev.music.*;
import java.nio.file.*;
import java.util.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.input.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.*;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.presets.*;
import net.minecraft.world.phys.*;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Isolated client probe, never part of the music JAR. */
@Mod("music_probe")
public final class MusicClientProbe {
    int ticks, worldTicks, captureTicks; boolean started, working, closing;
    String last = "", capture; volatile String error;
    final Map<String,net.minecraft.client.resources.sounds.SoundInstance> sounds = new java.util.concurrent.ConcurrentHashMap<>();
    Path file(String name) { return Minecraft.getInstance().gameDirectory.toPath().resolve(name); }
    void write(String name, Object value) throws Exception { Files.writeString(file(name), new GsonBuilder().setPrettyPrinting().create().toJson(value)); }
    void check(boolean ok, String message) { if (!ok) throw new AssertionError(message); }
    public MusicClientProbe() { NeoForge.EVENT_BUS.addListener(this::tick); }
    void server(String[] args) throws Exception {
        var server = Minecraft.getInstance().getSingleplayerServer();
        var p = server.getPlayerList().getPlayers().getFirst(); var level = p.level();
        if (server.getWorldData() instanceof net.minecraft.world.level.storage.PrimaryLevelData data) data.withConfirmedWarning(true);
        if (args[0].equals("setup")) {
            p.closeContainer(); p.setGameMode(GameType.SURVIVAL); p.getInventory().clearContent();
            for (int i=0; i<13; i++) p.getInventory().setItem(i, new ItemStack(Items.EMERALD, 64));
            for (int x=-3; x<=3; x++) for(int z=-3; z<=3; z++) level.setBlock(new BlockPos(x,100,z), Blocks.STONE.defaultBlockState(),3);
            level.setBlock(new BlockPos(1,101,0), Music.CABINET.get().defaultBlockState(),3);
            level.setBlock(new BlockPos(-1,101,0), Blocks.JUKEBOX.defaultBlockState(),3);
            Villager v = new Villager(EntityTypes.VILLAGER, level); v.setNoAi(true); v.setPersistenceRequired();
            v.setVillagerData(v.getVillagerData().withProfession(Music.MERCHANT).withLevel(1));
            v.setPos(0,101,0); level.addFreshEntity(v);
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "tp @a 0 101 2 180 15");
            v.mobInteract(p, InteractionHand.MAIN_HAND);
            return;
        }
        var villagers = level.getEntities(EntityTypes.VILLAGER, RecordTrades::owns);
        check(villagers.size()==1, "One persisted record merchant"); var v = villagers.getFirst();
        if (args[0].equals("fund")) {
            for(int i=0;i<3;i++) p.getInventory().add(new ItemStack(Items.EMERALD,64));
        } else if (args[0].equals("open")) v.mobInteract(p, InteractionHand.MAIN_HAND);
        else if (args[0].equals("close")) p.closeContainer();
        else if (args[0].equals("snapshot")) {
            var row = new LinkedHashMap<String,Object>();
            row.put("level",v.getVillagerData().level()); row.put("xp",v.getVillagerXp());
            row.put("offers",v.getOffers().stream().map(o->Map.of("result",o.getResult().toString(), "cost",o.getCostA().toString(), "uses",o.getUses())).toList());
            row.put("inventory",java.util.stream.IntStream.range(0,36).mapToObj(i->p.getInventory().getItem(i).toString()).toList());
            row.put("carried",p.containerMenu.getCarried().toString()); write(args[1]+".json",row);
        } else if (args[0].equals("eject")) {
            ((net.minecraft.world.level.block.entity.JukeboxBlockEntity)level.getBlockEntity(new BlockPos(-1,101,0))).popOutTheItem();
        } else if (args[0].equals("play")) {
            p.closeContainer(); int slot=-1;
            for(int i=0;i<36;i++) if(p.getInventory().getItem(i).is(Music.DISCS.get(args[1]).get())) {slot=i;break;}
            check(slot>=0,"Purchased playable disc in inventory");
            var disc=p.getInventory().getItem(slot); p.getInventory().setItem(slot,p.getInventory().getItem(0));p.getInventory().setItem(0,disc);p.getInventory().setSelectedSlot(0);
            var pos=new BlockPos(-1,101,0);
            var result=p.gameMode.useItemOn(p,level,disc,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(pos),Direction.UP,pos,false));
            check(result.consumesAction(),"Native jukebox accepts imported disc");
            var be=(net.minecraft.world.level.block.entity.JukeboxBlockEntity)level.getBlockEntity(pos);
            check(!be.getItem(0).isEmpty(),"Jukebox holds purchased record");
            write("play-"+args[1]+".json",Map.of("disc",be.getItem(0).toString(),"accepted",true));
        }
    }
    void tick(ClientTickEvent.Post event) {
        var mc=Minecraft.getInstance();
        try {
            if(error!=null){write("error.json",error);error=null;}
            if(!started && ++ticks>80 && mc.gui.overlay()==null && mc.gui.screen() instanceof net.minecraft.client.gui.screens.TitleScreen) {
                started=true;
                if(Files.exists(file("saves/MusicVerification/level.dat"))) mc.createWorldOpenFlows().openWorld("MusicVerification",()->{});
                else mc.createWorldOpenFlows().createFreshLevel("MusicVerification",new LevelSettings("MusicVerification",GameType.CREATIVE,LevelSettings.DifficultySettings.DEFAULT,true,WorldDataConfiguration.DEFAULT),new WorldOptions(42,false,false),WorldPresets::createNormalWorldDimensions,mc.gui.screen());
            }
            if(closing){if(mc.level==null)mc.stop();return;}
            if(mc.player==null||mc.level==null||++worldTicks<80)return;
            if(worldTicks==80){
                mc.getSoundManager().addListener((sound,soundEvent,range)-> {if(sound.getIdentifier().getNamespace().equals("music")) sounds.put(sound.getIdentifier().toString(),sound);});
                mc.options.pauseOnLostFocus=false;mc.options.guiScale().set(2);write("ready.json",true);}
            if(capture!=null && ++captureTicks>12){Screenshot.grab(mc.gameDirectory,capture+".png",mc.gameRenderer.mainRenderTarget(),1,c->{});write("done.json",last);capture=null;return;}
            if(!Files.exists(file("request.txt"))||working||capture!=null)return;
            String request=Files.readString(file("request.txt")).trim();if(request.isEmpty()||request.equals(last))return;last=request;
            String[] args=request.split(" ");
            if(args[0].equals("quit")){closing=true;mc.disconnectWithSavingScreen();return;}
            if(args[0].equals("clean")) {
                mc.gui.hud.toggle(); mc.options.fov().set(45);
            } else if(args[0].equals("audio")) {
                var sound=sounds.get("music:record."+args[1]);
                check(sound!=null,"Native music sound event received");
                boolean active=mc.getSoundManager().isActive(sound);
                check(active==Boolean.parseBoolean(args[2]),"Expected sound engine activity");
                write("audio-"+args[1]+"-"+args[2]+".json",Map.of("sound",sound.getIdentifier().toString(),"active",active,"source",sound.getSource().toString(),"stream",sound.getSound().shouldStream(),"channels",mc.getSoundManager().getChannelDebugString()));
            } else if(args[0].equals("select")) {
                var screen=mc.gui.screen(); check(screen instanceof net.minecraft.client.gui.screens.inventory.MerchantScreen,"Real merchant screen");
                int total=((MerchantMenu)mc.player.containerMenu).getOffers().size();
                int selected=args[1].equals("last")?total-1:args[1].equals("first")?0:Integer.parseInt(args[1]);
                screen.mouseScrolled(0,0,0,100);
                boolean bottom=selected>=7;
                if(bottom)screen.mouseScrolled(0,0,0,-100);
                var buttons=screen.children().stream().filter(c->c instanceof Button b && b.visible && c.getClass().getSimpleName().equals("TradeOfferButton")).map(c->(Button)c).toList();
                var b=buttons.get(bottom?selected-(total-buttons.size()):selected);
                var click=new MouseButtonEvent(b.getX()+b.getWidth()/2.0,b.getY()+b.getHeight()/2.0,new MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT,0));
                check(screen.mouseClicked(click,false),"Native trade selection click");screen.mouseReleased(click);
            } else if(args[0].equals("buy")) mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId,2,0,ContainerInput.PICKUP,mc.player);
            else if(args[0].equals("capture")){capture=args[1];captureTicks=0;return;}
            else {working=true;mc.getSingleplayerServer().execute(()->{try{server(args);write("done.json",request);}catch(Throwable t){t.printStackTrace();error=t.toString();}finally{working=false;}});return;}
            write("done.json",request);
        } catch(Throwable t){t.printStackTrace();try{write("error.json",t.toString());}catch(Exception ignored){}}
    }
}
