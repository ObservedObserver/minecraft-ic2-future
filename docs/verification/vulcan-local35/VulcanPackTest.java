package verification.vulcanpack;

import com.google.gson.Gson;
import dev.firearms.*;
import java.nio.file.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.*;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.PrimaryLevelData;
import net.minecraft.world.phys.*;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@Mod("vulcanpacktest")
public final class VulcanPackTest {
    private static final boolean REOPEN=Boolean.getBoolean("vulcan.reopen");
    private static final String WORLD="Vulcan range";
    private static final BlockPos GUN=new BlockPos(8,180,12);
    private static final int LOAD=130;
    private int phase, lastClick=-1, idle, firedFrames, releasedTicks, steady=-1, releaseCount=-1, ticks;
    private boolean opened, positioned, focusRaised, pressed, released, quitting;
    private final List<Integer> unoccupied=new ArrayList<>(), shotCounts=new ArrayList<>();
    private final List<Float> angles=new ArrayList<>();
    private volatile int seen=-1;
    private volatile boolean stood, stable;
    private volatile Map<String,Object> result;
    private volatile String error;

    public VulcanPackTest() {
        NeoForge.EVENT_BUS.addListener(this::server);
        NeoForge.EVENT_BUS.addListener(this::client);
    }
    private volatile int expected;
    private void state(int n){ phase=n; expected=n; System.out.println("VULCAN PACK stage "+n); }
    private static void check(boolean b, String why){if(!b) throw new AssertionError(why);}
    private void fail(Throwable t){t.printStackTrace();error=t.toString();}
    private static ItemStack belt(int n){var stack=new ItemStack(Firearms.AMMO_BELT.get());stack.set(Firearms.ROUNDS.get(),n);return stack;}
    private void prepare(ServerLevel level,ServerPlayer p){
        for(int x=-10;x<=10;x++)for(int z=-8;z<=27;z++){
            level.setBlock(GUN.offset(x,-1,z),(Math.abs(x)==10||z==-8||z==27?Blocks.MOSSY_COBBLESTONE:Blocks.GRASS_BLOCK).defaultBlockState(),2|16);
        }
        for(int x=-4;x<=4;x++)for(int y=0;y<5;y++){
            var offset=GUN.offset(x,y,19);
            level.setBlock(offset,(Math.abs(x)==4||y==4?Blocks.STRIPPED_SPRUCE_LOG:
                Math.abs(x)<=1 && y==2?Blocks.REDSTONE_BLOCK:Blocks.QUARTZ_BLOCK).defaultBlockState(),2|16);
        }
        for(int z=4;z<17;z+=4){
            for(int x:new int[]{-4,4})level.setBlock(GUN.offset(x,0,z),Blocks.LANTERN.defaultBlockState(),2|16);
        }
        level.getServer().getCommands().performPrefixedCommand(level.getServer().createCommandSourceStack(),"time set noon");
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Firearms.VULCAN_GUN_ITEM.get()));
    }
    private void server(ServerTickEvent.Post e){
        if (result!=null || error!=null)return;
        try {
            var server=e.getServer();var level=server.overworld();
            var p=server.getPlayerList().getPlayers().stream().findFirst().orElse(null);
            if(p==null)return;
            if(!positioned){((PrimaryLevelData)server.getWorldData()).withConfirmedWarning(true);
                p.teleportTo(8.5,180,9.65);p.setYRot(0);p.setXRot(0);positioned=true;}
            if(server.getTickCount()%60==0)System.out.println("VULCAN PACK srv phase="+phase+" seen="+seen+" p="+p.position()+" held="+p.getMainHandItem()+" block="+level.getBlockState(GUN)+" ticks="+level.shouldTickBlocksAt(ChunkPos.pack(0,0)));
            if(!level.shouldTickBlocksAt(ChunkPos.pack(0,0)))return;
            var station=level.getBlockEntity(GUN) instanceof HeavyMachineGunStation s?s:null;
            if(REOPEN){
                if(station!=null && seen==3){
                    check(station.isVulcan()&&station.rounds()==3&&station.seat()==null,"saved station with 3 rounds");
                    result=Map.of("station",station.getBlockPos().toShortString(),"server_rounds",station.rounds(),
                                  "client_visible_rounds",seen,"occupied",false);
                }
                return;
            }
            if(phase==0){prepare(level,p);p.teleportTo(8.5,180,9.65);state(1);}
            else if(phase==1 && station!=null && seen==0){
                check(station.isVulcan() && p.getMainHandItem().isEmpty(),"block item consumed by placement");
                p.setItemInHand(InteractionHand.MAIN_HAND,belt(1));state(11);
            }else if(phase>=11 && phase<=16 && station.rounds()==phase-10 && seen==phase-10){
                int next=phase-9;
                p.setItemInHand(InteractionHand.MAIN_HAND,belt(next==7?LOAD:next));
                state(next==7?30:10+next);
            }else if(phase==30 && station.rounds()==LOAD){
                check(Firearms.rounds(p.getMainHandItem())==6,"previous belt returned on swap");
                p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
                state(31);
            }else if(phase==31 && p.getVehicle() instanceof GunnerSeat){state(32);}
            else if(phase==32 && stable){state(33);}
            else if(phase==33 && stood && !p.isPassenger()){
                check(station.rounds()==steady&&steady>6&&steady<LOAD&&(LOAD-steady)%4==0,"release and authoritative four-shot tick");
                p.setItemInHand(InteractionHand.MAIN_HAND,belt(3));state(34);
            }else if(phase==34 && station.rounds()==3 && seen==103){
                check(Firearms.rounds(p.getMainHandItem())==steady,"same partially spent belt returned");
                var data=new LinkedHashMap<String,Object>();
                data.put("placement","client BlockItem use on platform; stack consumed");
                data.put("unoccupied_client_visible_rounds",List.copyOf(unoccupied));
                data.put("loaded_before_fire",LOAD);data.put("first_person_shot_samples",List.copyOf(shotCounts));
                data.put("renderer_rotor_degrees",angles);data.put("release_client_rounds",releaseCount);data.put("settled_rounds",steady);
                data.put("same_count_after_release_ticks",releasedTicks);data.put("returned_belt_rounds",Firearms.rounds(p.getMainHandItem()));
                data.put("saved_unoccupied_rounds",station.rounds());data.put("client_visible_before_save",3);
                result=data;
            }
        }catch(Throwable t){fail(t);}
    }
    private void use(Minecraft mc,BlockPos pos,int id){
        if(lastClick==id)return;lastClick=id;
        mc.gameMode.useItemOn(mc.player,InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(pos).add(0,.5,0),Direction.UP,pos,false));
    }
    private static Object rendered(Minecraft mc, HeavyMachineGunStation st, String field) throws Exception {
        var renderer=mc.getBlockEntityRenderDispatcher().getRenderer(st);
        var state=renderer.createRenderState();
        renderer.extractRenderState(st,state,.5f,mc.gameRenderer.mainCamera().position(),null);
        var prop=state.getClass().getDeclaredField(field);prop.setAccessible(true);return prop.get(state);
    }
    private void frame(Minecraft mc){
        Screenshot.grab(mc.gameDirectory,String.format("firing-%02d.png",firedFrames++),mc.gameRenderer.mainRenderTarget(),1,m->{});
    }
    private void client(ClientTickEvent.Post event){
        var mc=Minecraft.getInstance();
        try{
            if(!opened && mc.gui.overlay()==null && mc.gui.screen() instanceof TitleScreen title){
                opened=true;
                if(REOPEN)mc.createWorldOpenFlows().openWorld(WORLD,mc::disconnectWithSavingScreen);
                else mc.createWorldOpenFlows().createFreshLevel(WORLD,new LevelSettings(WORLD,GameType.SURVIVAL,LevelSettings.DifficultySettings.DEFAULT,true,WorldDataConfiguration.DEFAULT),new WorldOptions(42,false,false),WorldPresets::createNormalWorldDimensions,title);
            }
            if(mc.player!=null && mc.level!=null && result==null && error==null) {
                ticks++; var s=mc.level.getBlockEntity(GUN) instanceof HeavyMachineGunStation gun?gun:null;
                var p=mc.player;var held=p.getMainHandItem(); int stage=expected;
                if(ticks%100==0)System.out.println("VULCAN PACK client stage="+stage+" p="+p.position()+" seen="+seen+" held="+held+" visible="+(s==null?-1:s.visibleRounds())+" mounted="+p.isPassenger()+" screen="+mc.gui.screen()+" active="+mc.isWindowActive());
                if(REOPEN){if(s!=null && s.isVulcan()&& s.visibleRounds()==3)seen=3;}
                else if(stage==1){
                    if(ticks>85 && mc.gui.screen()==null && mc.gui.overlay()==null && p.distanceToSqr(8.5,180,9.65)<1 && held.is(Firearms.VULCAN_GUN_ITEM.get())&&s==null&&mc.level.getBlockState(GUN.below()).is(Blocks.GRASS_BLOCK))use(mc,GUN.below(),stage);
                    if(s!=null && s.isVulcan()&&s.visibleRounds()==0 && seen<0){check((int)rendered(mc,s,"visibleLinks")==0,"empty rendered feed");unoccupied.add(0);seen=0;}
                }else if(stage>=11 && stage<=16){
                    int n=stage-10;
                    if(held.is(Firearms.AMMO_BELT.get())&&Firearms.rounds(held)==n)use(mc,GUN,stage);
                    if(s!=null&&s.visibleRounds()==n&&seen!=n){check(!p.isPassenger() && (int)rendered(mc,s,"visibleLinks")==n,"unoccupied renderer count "+n);unoccupied.add(n);seen=n;}
                }else if(stage==30&&Firearms.rounds(held)==LOAD)use(mc,GUN,30);
                else if(stage==31&&held.isEmpty())use(mc,GUN,31);
                else if(stage==32 && p.getVehicle() instanceof GunnerSeat seat && mc.options.getCameraType().isFirstPerson()){
                    if(!mc.isWindowActive()&&!focusRaised){org.lwjgl.sdl.SDLVideo.SDL_RaiseWindow(mc.getWindow().handle());focusRaised=true;}
                    if(mc.gui.screen() instanceof PauseScreen)mc.gui.setScreen(null);
                    if(!mc.isWindowActive()||mc.gui.screen()!=null)return;
                    if(!pressed && ++idle>=7){check(seat.rounds()==LOAD,"loaded synced");frame(mc);pressed=true;mc.options.keyAttack.setDown(true);}
                    if(pressed && !released && seat.rounds()<LOAD && (shotCounts.isEmpty()||shotCounts.getLast()!=seat.rounds())){
                        shotCounts.add(seat.rounds());angles.add((float)rendered(mc,s,"rotorAngle"));
                        if(firedFrames<14)frame(mc);
                        if(seat.rounds()<=74){check(new java.util.HashSet<>(angles).size()>3,"moving barrel in renderer");released=true;mc.options.keyAttack.setDown(false);releaseCount=seat.rounds();}
                    }
                    if(released){
                        if(seat.rounds()!=steady){steady=seat.rounds();releasedTicks=0;}
                        else if(++releasedTicks==15)stable=true;
                    }
                }else if(stage==33){
                    if(p.isPassenger())mc.options.keyShift.setDown(true);
                    else {mc.options.keyShift.setDown(false);stood=true;}
                }else if(stage==34){
                    if(Firearms.rounds(held)==3)use(mc,GUN,34);
                    if(s!=null&&s.visibleRounds()==3&&!p.isPassenger())seen=103;
                }
            }
        }catch(Throwable t){fail(t);}
        if(!quitting && (result!=null||error!=null)){
            quitting=true;
            try{Files.writeString(Path.of(REOPEN?"reopen.json":"initial.json"),new Gson().toJson(error!=null?Map.of("error",error):result));}catch(Exception x){throw new IllegalStateException(x);}
            mc.disconnectWithSavingScreen();mc.stop();
        }
    }
}
