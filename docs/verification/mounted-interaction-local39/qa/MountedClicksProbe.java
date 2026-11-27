package audit;

import com.google.gson.*;
import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.firearms.*;
import io.netty.channel.embedded.EmbeddedChannel;
import java.lang.reflect.Proxy;
import java.nio.file.*;
import java.util.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.core.*;
import net.minecraft.network.*;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.joml.Vector3f;

@Mod("mounted_qa")
public final class MountedClicksProbe {
    static final String phase=System.getProperty("clicks.phase");
    static final boolean old=phase.startsWith("old");
    static final BlockPos pos=new BlockPos(21,180,8);
    static final Gson json=new GsonBuilder().setPrettyPrinting().create();
    record Case(String name,boolean vulcan,float yaw,float pitch,String action) {}
    final List<Case> cases=new ArrayList<>();
    final Map<String,Object> data=new LinkedHashMap<>();
    volatile int index, ready=-1;
    int configured=-1, age;
    volatile Vec3 point;
    volatile int syncedStationRounds;
    volatile String serverHand="", serverPick="";
    volatile boolean serverClear;
    volatile String verifiedRider="";
    volatile boolean finished;
    volatile String failure;
    ServerPlayer dummy;
    BlockPos wall;
    HitResult vanilla;
    Map<String,Object> row;
    boolean started, skipped;
    public MountedClicksProbe() {
        for(boolean v:new boolean[]{false,true}) for(String action:List.of("belt","mount","receiver","base","occupied","occluded","range","beside")){
            cases.add(new Case((v?"vulcan-":"heavy-")+action,v,action.equals("occupied")?90:0,action.equals("occupied")?-35:0,action));
        }
        cases.add(new Case("heavy-level",false,0,0,"view"));
        cases.add(new Case("heavy-raised",false,120,-50,"view"));
        cases.add(new Case("heavy-lowered",false,70,50,"view"));
        cases.add(new Case("heavy-f5",false,70,50,"view"));
        cases.add(new Case("heavy-f5-return",false,70,50,"view"));
        if(phase.endsWith("views")) cases.removeIf(c->!c.action.equals("view"));
        NeoForge.EVENT_BUS.addListener(this::server);
        NeoForge.EVENT_BUS.addListener(this::client);
    }
    static void check(boolean ok,String msg){if(!ok)throw new AssertionError(msg);}
    static List<Double> vec(Vec3 v){return List.of(v.x,v.y,v.z);}
    void fail(Throwable t){t.printStackTrace();failure=t.toString();}
    static Vec3 target(Case c){
        var center=Vec3.atLowerCornerOf(pos).add(.5,1.25,.5);
        if(c.action.equals("receiver"))return center.add(0,.02,-.1);
        if(c.action.equals("base"))return Vec3.atLowerCornerOf(pos).add(.5,.52,.5);
        double hinge=c.vulcan?(7.28-8)/16:(7.05-8)/16;
        var offset=new Vec3(0,(c.vulcan?.11:.03)-hinge,1.14).xRot((float)-Math.toRadians(c.pitch))
            .add(0,hinge,0).yRot((float)-Math.toRadians(c.yaw));
        return center.add(offset).add(0,c.action.equals("beside")?.36:0,0);
    }
    static ServerPlayer makeDummy(ServerLevel l,ServerPlayer connected){
        var profile=new GameProfile(UUID.fromString("10000000-0000-0000-0000-000000000039"),"SeatTester");
        var cookie=new CommonListenerCookie(profile,0,connected.clientInformation(),false,connected.connection.getConnectionType());
        var p=new ServerPlayer(l.getServer(),l,profile,cookie.clientInformation());
        var connection=new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        var negotiated=net.neoforged.neoforge.network.registration.ChannelAttributes.getPayloadSetup(connected.connection.getConnection());
        net.neoforged.neoforge.network.registration.ChannelAttributes.setConnectionType(connection,connected.connection.getConnectionType());
        net.neoforged.neoforge.network.registration.ChannelAttributes.setPayloadSetup(connection,negotiated);
        new net.minecraft.server.network.ServerGamePacketListenerImpl(l.getServer(),connection,p,cookie);
        p.setPos(pos.getX()+.5,pos.getY(),pos.getZ()-.5);
        connected.connection.send(net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket.createPlayerInitializing(List.of(p)));
        l.addNewPlayer(p);
        return p;
    }
    private void server(ServerTickEvent.Post event){
        try{
            int scenario=index;
            if(finished || failure!=null || scenario>=cases.size())return;
            var s=event.getServer();
            var p=s.getPlayerList().getPlayers().stream().filter(a->a!=dummy && !a.getGameProfile().name().equals("SeatTester")).findFirst().orElse(null);
            if(p==null)return;
            var l=s.overworld();var c=cases.get(scenario);
            if(!started){
                p.teleportTo(pos.getX()+3,180,8.5);
                if(!l.shouldTickBlocksAt(ChunkPos.pack(pos.getX() >> 4,pos.getZ() >> 4)))return;
                s.getCommands().performPrefixedCommand(s.createCommandSourceStack(),"time set noon");
                s.getCommands().performPrefixedCommand(s.createCommandSourceStack(),"gamerule minecraft:advance_time false");
                s.getCommands().performPrefixedCommand(s.createCommandSourceStack(),"weather clear 100000");
                for(int x=-10;x<=10;x++)for(int z=-10;z<=10;z++)
                    l.setBlock(pos.offset(x,-1,z),((x%4==0 || z%4==0)?Blocks.SMOOTH_STONE:Blocks.QUARTZ_BLOCK).defaultBlockState(),18);
                started=true;
            }
            if(configured!=scenario){
                if(wall!=null){l.setBlock(wall,Blocks.AIR.defaultBlockState(),3);wall=null;}
                if(dummy!=null && dummy.isPassenger())dummy.stopRiding();
                boolean stay=c.action.equals("view") && p.isPassenger() && configured>=0 && cases.get(configured).action.equals("view");
                if(!stay){
                    if(p.isPassenger())p.stopRiding();
                    l.setBlock(pos,Blocks.AIR.defaultBlockState(),3);
                    l.setBlock(pos,(c.vulcan?Firearms.VULCAN_GUN:Firearms.HEAVY_GUN).get().defaultBlockState(),3);
                }
                var station=(HeavyMachineGunStation)l.getBlockEntity(pos);
                if(!stay && c.action.equals("view"))check(station.mount(p),"setup view rider");
                if(!c.action.equals("view")){
                    point=target(c);
                    double a=Math.toRadians(c.yaw);Vec3 side=new Vec3(Math.cos(a),0,Math.sin(a));
                    Vec3 stand=point.add(side.scale(c.action.equals("range")?7.6:2.7));
                    p.teleportTo(stand.x,180,stand.z);p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
                    if(c.action.equals("belt")){
                        var belt=new ItemStack(Firearms.AMMO_BELT.get());belt.set(Firearms.ROUNDS.get(),37);
                        p.setItemInHand(InteractionHand.MAIN_HAND,belt);
                    }
                    if(c.action.equals("occupied")){
                        if(dummy==null)dummy=makeDummy(l,p);
                        dummy.teleportTo(pos.getX()+.5,180,pos.getZ()-.5);dummy.setYRot(c.yaw);dummy.setYHeadRot(c.yaw);dummy.setXRot(c.pitch);
                        check(station.mount(dummy),"setup remote rider");
                    }
                    if(c.action.equals("occluded")){
                        wall=BlockPos.containing(point.add(side.scale(1.3)));l.setBlock(wall,Blocks.STONE.defaultBlockState(),3);
                    }
                }
                configured=scenario;ready=scenario;
            }
            var actual=(HeavyMachineGunStation)l.getBlockEntity(pos);
            syncedStationRounds=actual.rounds();
            serverHand=p.getMainHandItem().toString();
            serverClear=l.noCollision(p,new AABB(pos.above()).deflate(.12));
            serverPick=pick(p);
            var occ=actual.seat();
            verifiedRider=occ==null || occ.getFirstPassenger()==null?"":occ.getFirstPassenger().getName().getString();
        }catch(Throwable t){fail(t);}
    }
    private void measure(Minecraft mc,HeavyMachineGunStation station,Case c)throws Exception{
        var camera=mc.gameRenderer.mainCamera();
        var renderer=mc.getBlockEntityRenderDispatcher().getRenderer(station);var state=renderer.createRenderState();
        renderer.extractRenderState(station,state,1,camera.position(),null);
        List<Map<String,Object>> parts=new ArrayList<>();
        SubmitNodeCollector collector=(SubmitNodeCollector)Proxy.newProxyInstance(SubmitNodeCollector.class.getClassLoader(),new Class<?>[]{SubmitNodeCollector.class},(self,m,a)->{
            if(m.getName().equals("order"))return self;
            if(!m.getName().equals("submitItem"))throw new AssertionError(m.getName());
            var mat=((PoseStack)a[0]).last().pose();
            var h=mat.transformPosition(.5f,7.05f/16f,.5f,new Vector3f());
            var at=new Vec3(h);
            parts.add(Map.of("quads",((ItemQuads)a[6]).all().size(),"matrix",mat.get(new float[16]),
                "hinge",vec(at),"hingeError",at.distanceTo(new Vec3(.5,1.25+(7.05-8)/16,.5))));
            return null;
        });
        renderer.submit(state,new PoseStack(),collector,new CameraRenderState());
        check(!parts.isEmpty(),"no body submission");
        row.put("view",mc.options.getCameraType().name());row.put("camera",vec(camera.position()));row.put("layers",parts);
        if(!old){
            check(mc.options.getCameraType()==(c.name.equals("heavy-f5")?CameraType.THIRD_PERSON_BACK:CameraType.FIRST_PERSON),"expected F5 transition");
            check(parts.size()>=2,"cradle and receiver independently submitted");
            for(var part:parts.subList(0,2))check((double)part.get("hingeError")<.001,"moving hinge "+part);
        }
    }
    String pick(net.minecraft.world.entity.player.Player p)throws Exception{
        if(old)return "local38";
        var hit=Class.forName("dev.firearms.MountedGunTarget").getMethod("pick",net.minecraft.world.entity.player.Player.class,float.class).invoke(null,p,1f);
        return hit==null?"miss":((BlockHitResult)hit).getBlockPos().toShortString();
    }
    void capture(Minecraft mc,String name){Screenshot.grab(mc.gameDirectory,name+".png",mc.gameRenderer.mainRenderTarget(),1,m->{});}
    void next(){data.put(cases.get(index).name,row);System.out.println("CLICK QA "+cases.get(index).name+" "+row);age=0;index++;}
    void client(ClientTickEvent.Post event){
        var mc=Minecraft.getInstance();
        try{
            if(finished)return;
            if(failure!=null || index==cases.size()){
                if(failure!=null)Files.writeString(Path.of(phase+"-error.txt"),failure);
                else Files.writeString(Path.of(phase+".json"),json.toJson(data));
                finished=true;mc.disconnectWithSavingScreen();mc.stop();return;
            }
            if(mc.gui.screen() instanceof BackupConfirmScreen screen && !skipped){
                for(var ch:screen.children())if(ch instanceof Button b && b.getMessage().equals(Component.translatable("selectWorld.backupJoinSkipButton"))){b.onPress(null);skipped=true;break;}
            }
            if(mc.gui.screen() instanceof PauseScreen)mc.gui.setScreen(null);
            if(ready!=index || mc.player==null || mc.level==null || mc.gui.screen()!=null)return;
            Case c=cases.get(index);var p=mc.player;
            if(!(mc.level.getBlockEntity(pos) instanceof HeavyMachineGunStation station) || c.vulcan!=station.isVulcan())return;
            if(age==0)row=new LinkedHashMap<>();
            age++;
            if(c.action.equals("view")){
                if(!(p.getVehicle() instanceof GunnerSeat)){check(age<120,"mount not visible");return;}
                p.setXRot(c.pitch);p.setYRot(c.yaw);
                if(age==9){
                    if(c.name.equals("heavy-f5"))KeyMapping.click(mc.options.keyTogglePerspective.getKey());
                    if(c.name.equals("heavy-f5-return") && mc.options.getCameraType()==CameraType.THIRD_PERSON_BACK){
                        KeyMapping.click(mc.options.keyTogglePerspective.getKey());KeyMapping.click(mc.options.keyTogglePerspective.getKey());
                    }
                }
                if(age==30){row.put("yaw",p.getYRot());row.put("pitch",p.getXRot());measure(mc,station,c);capture(mc,c.name);next();}
                return;
            }
            if(age<15){mc.options.setCameraType(CameraType.FIRST_PERSON);Vec3 d=point.subtract(p.getEyePosition());
                p.setYRot((float)Math.toDegrees(Math.atan2(-d.x,d.z)));p.setXRot((float)Math.toDegrees(-Math.atan2(d.y,Math.hypot(d.x,d.z))));}
            if(age==15){
                check(mc.isWindowActive(),"client must be focused for native button action");
                check(!p.isPassenger(),"starting outside seat "+c.name);
                vanilla=mc.hitResult;
                var hit=new LinkedHashMap<String,Object>();hit.put("type",vanilla.getType().name());hit.put("location",vec(vanilla.getLocation()));
                if(vanilla instanceof BlockHitResult b)hit.put("block",b.getBlockPos().toShortString());
                row.put("pickBeforeUse",hit);row.put("eye",vec(p.getEyePosition()));row.put("aimPoint",vec(point));
                row.put("serverHandBeforeUse",serverHand);row.put("serverPickBeforeUse",serverPick);
                row.put("clientPickBeforeUse",pick(p));row.put("serverHeadroom",serverClear);
                capture(mc,c.name+"-aim");KeyMapping.click(mc.options.keyUse.getKey());
            }
            if(age==23){
                boolean mounted=p.getVehicle() instanceof GunnerSeat;
                int rounds=syncedStationRounds;
                var f=mc.gui.hud.getClass().getDeclaredField("overlayMessageString");f.setAccessible(true);
                var msg=(Component)f.get(mc.gui.hud);
                boolean occupiedMessage=msg!=null && msg.equals(Component.translatable("message.firearms.occupied"));
                row.put("mounted",mounted);row.put("rounds",rounds);row.put("clientBeltInHand",p.getMainHandItem().is(Firearms.AMMO_BELT.get()));
                row.put("occupiedMessage",occupiedMessage);row.put("rider",verifiedRider);
                if(!old){
                    if(c.action.equals("belt"))check(rounds==37 && !p.getMainHandItem().is(Firearms.AMMO_BELT.get()),"client failed to insert belt "+row);
                    check(mounted==(c.action.equals("mount") || c.action.equals("receiver") || c.action.equals("base")),"wrong mount result "+c+" "+row);
                    if(c.action.equals("occupied"))check(occupiedMessage && ((String)row.get("rider")).equals("SeatTester"),"occupied click not dispatched "+row);
                }
                if(c.action.equals("occupied"))capture(mc,c.name+"-result");
                next();
            }
        }catch(Throwable t){fail(t);}
    }
}
