package verification.mount;
import com.google.gson.Gson;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.firearms.*;
import java.lang.reflect.Proxy;
import java.nio.file.*;
import java.util.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.joml.Vector3f;

@Mod("mountvisualprobe")
public final class MountVisualProbe {
    private static final BlockPos V = new BlockPos(8,180,8), H = V.offset(5,0,0);
    private record Sample(String name, float yaw, float pitch, int fov, CameraType view, boolean fire) {}
    private static Sample fp(String name, float yaw, float pitch) {
        return new Sample(name,yaw,pitch,70,CameraType.FIRST_PERSON,false);
    }
    private static final Sample[] shots={
        fp("level",0,0),fp("turn",90,0),fp("raised",-132,-45),fp("lowered",66,50),
        new Sample("lowered-f5",66,50,70,CameraType.THIRD_PERSON_BACK,false),
        new Sample("lowered-f5-front",66,50,70,CameraType.THIRD_PERSON_FRONT,false),
        fp("lowered-return",66,50),fp("raised-limit",112,-83),fp("lowered-limit",-55,82),
        new Sample("steep-45",-55,82,45,CameraType.FIRST_PERSON,false),
        new Sample("steep-30",-55,82,30,CameraType.FIRST_PERSON,false),
        new Sample("upper-30",112,-83,30,CameraType.FIRST_PERSON,false),
        new Sample("narrow",31,18,45,CameraType.FIRST_PERSON,false),
        new Sample("wide",31,18,100,CameraType.FIRST_PERSON,false),
        new Sample("firing",81,27,70,CameraType.FIRST_PERSON,true),
        new Sample("near-target",0,1,70,CameraType.FIRST_PERSON,true),
        fp("near-target-hud",0,1),fp("near-target-hidden",0,1),
        new Sample("far-target",0,1,70,CameraType.FIRST_PERSON,true),
        fp("far-target-hud",0,1),fp("far-target-hidden",0,1),
        fp("rear-wall",0,-30),fp("low-roof",0,65),fp("clear-again",0,65),
        fp("heavy-level",0,0),fp("heavy-lowered",70,48),
        new Sample("heavy-firing",70,48,70,CameraType.FIRST_PERSON,true)
    };
    private boolean opened, prepared, finishing;
    private volatile int index;
    private volatile String error;
    private String lastBarrier="";
    private int stepTicks, idleTicks, ending, shootTicks;
    private volatile boolean fire;
    private final Map<String,Object> observations=new LinkedHashMap<>();

    public MountVisualProbe(){
        NeoForge.EVENT_BUS.addListener(this::server);
        NeoForge.EVENT_BUS.addListener(this::client);
    }
    private void server(ServerTickEvent.Post e){
        try{
            var level=e.getServer().overworld();
            var player=e.getServer().getPlayerList().getPlayers().stream().findFirst().orElse(null);
            if(player==null || index>=shots.length)return;
            if(!prepared){
                player.teleportTo(8.5,180,6.5);
                if(!level.shouldTickBlocksAt(ChunkPos.pack(0,0)))return;
                var command=e.getServer().getCommands();
                var source=e.getServer().createCommandSourceStack();
                command.performPrefixedCommand(source,"time set noon");
                command.performPrefixedCommand(source,"gamerule minecraft:advance_time false");
                command.performPrefixedCommand(source,"weather clear 100000");
                for(int x=-23;x<=23;x++)for(int z=-23;z<=23;z++){
                    var b=(Math.floorMod(x,4)==0 || Math.floorMod(z,4)==0)?Blocks.SMOOTH_STONE:Blocks.QUARTZ_BLOCK;
                    level.setBlock(V.offset(x,-1,z),b.defaultBlockState(),2|16);
                }
                level.setBlock(V,Firearms.VULCAN_GUN.get().defaultBlockState(),3);
                level.setBlock(H,Firearms.HEAVY_GUN.get().defaultBlockState(),3);
                for(var pos:List.of(V,H)){
                    var belt=new ItemStack(Firearms.AMMO_BELT.get());belt.set(Firearms.ROUNDS.get(),150);
                    player.setItemInHand(InteractionHand.MAIN_HAND,belt);
                    var station=(HeavyMachineGunStation)level.getBlockEntity(pos);
                    if(!station.swapBelt(player,InteractionHand.MAIN_HAND))throw new AssertionError("load "+pos);
                }
                prepared=true;
            }
            String current=shots[index].name;
            String barrier=current.startsWith("near-target")?"near-target":current.startsWith("far-target")?"far-target":
                current.equals("rear-wall") || current.equals("low-roof") ? current : "";
            if(!barrier.equals(lastBarrier)){
                for(int x=-2;x<=2;x++)for(int y=0;y<=3;y++)
                    level.setBlock(V.offset(x,y,-1),barrier.equals("rear-wall")?Blocks.SMOOTH_STONE.defaultBlockState():Blocks.AIR.defaultBlockState(),3);
                for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++)
                    level.setBlock(V.offset(x,2,z),barrier.equals("low-roof")?Blocks.QUARTZ_BLOCK.defaultBlockState():Blocks.AIR.defaultBlockState(),3);
                for(int z:new int[]{5,22})for(int x=-3;x<=3;x++)for(int y=0;y<=5;y++){
                    boolean target=(z==5 && barrier.equals("near-target")) || (z==22 && barrier.equals("far-target"));
                    var b=x==0 && y==1 ? Blocks.REDSTONE_BLOCK : Blocks.QUARTZ_BLOCK;
                    level.setBlock(V.offset(x,y,z),target ? b.defaultBlockState() : Blocks.AIR.defaultBlockState(),3);
                }
                lastBarrier=barrier;
            }
            boolean heavy=current.startsWith("heavy");
            var station=(HeavyMachineGunStation)level.getBlockEntity(heavy?H:V);
            if(player.getVehicle() instanceof GunnerSeat seat && seat.isVulcan()==heavy){player.stopRiding();return;}
            if(!player.isPassenger()){
                if(!station.mount(player))throw new AssertionError("mount "+station.getBlockPos());
            }else if(fire && player.getVehicle() instanceof GunnerSeat seat){
                if(shootTicks++ < 18)seat.shoot(player);
            }else shootTicks=0;
        }catch(Throwable ex){ex.printStackTrace();error=ex.toString();}
    }
    private static List<Double> vec(Vec3 v){return List.of(v.x,v.y,v.z);}
    private static List<Float> vec(Vector3f v){return List.of(v.x,v.y,v.z);}
    // Möller–Trumbore, with both face directions accepted. Distances are in blocks.
    private static double intersect(Vec3 origin,Vec3 forward,Vec3 a,Vec3 b,Vec3 c){
        Vec3 e=b.subtract(a),f=c.subtract(a),h=forward.cross(f);
        double det=e.dot(h);
        if(Math.abs(det)<1e-9)return Double.POSITIVE_INFINITY;
        Vec3 q=origin.subtract(a);double u=q.dot(h)/det;
        if(u<0 || u>1)return Double.POSITIVE_INFINITY;
        Vec3 g=q.cross(e);double v=forward.dot(g)/det;
        if(v<0 || u+v>1)return Double.POSITIVE_INFINITY;
        double t=f.dot(g)/det;
        return t>.05 ? t : Double.POSITIVE_INFINITY;
    }
    private void measure(Minecraft mc, HeavyMachineGunStation station, Sample s) throws Exception {
        var camera=mc.gameRenderer.mainCamera();
        var renderer=mc.getBlockEntityRenderDispatcher().getRenderer(station);
        var state=renderer.createRenderState();
        renderer.extractRenderState(station,state,1f,camera.position(),null);
        var layers=new ArrayList<Map<String,Object>>();
        Vec3 insideBlock=camera.position().subtract(Vec3.atLowerCornerOf(station.getBlockPos()));
        Vec3 direction=new Vec3(camera.forwardVector());
        var projection=camera.getViewRotationProjectionMatrix(new org.joml.Matrix4f());
        SubmitNodeCollector recorder=(SubmitNodeCollector)Proxy.newProxyInstance(SubmitNodeCollector.class.getClassLoader(),
            new Class<?>[]{SubmitNodeCollector.class},(self,method,args)->{
                if(method.getName().equals("order"))return self;
                if(!method.getName().equals("submitItem"))throw new AssertionError(method.toString());
                var mat=((PoseStack)args[0]).last().pose();
                var quads=((ItemQuads)args[6]).all();
                var min=new Vector3f(Float.POSITIVE_INFINITY);
                var max=new Vector3f(Float.NEGATIVE_INFINITY);
                double nearest=Double.POSITIVE_INFINITY;int visibleVertices=0;
                for(var q:quads){
                    Vec3[] face=new Vec3[4];
                    for(int n=0;n<4;n++){
                        var vertex=q.position(n);min.min(vertex);max.max(vertex);
                        face[n]=new Vec3(mat.transformPosition(vertex,new Vector3f()));
                        var eyeLocal=face[n].subtract(insideBlock);
                        var clip=projection.transform(new org.joml.Vector4f((float)eyeLocal.x,(float)eyeLocal.y,(float)eyeLocal.z,1));
                        if(clip.w>.05 && Math.abs(clip.x)<clip.w && Math.abs(clip.y)<clip.w)visibleVertices++;
                    }
                    nearest=Math.min(nearest,intersect(insideBlock,direction,face[0],face[1],face[2]));
                    nearest=Math.min(nearest,intersect(insideBlock,direction,face[0],face[2],face[3]));
                }
                var item=new LinkedHashMap<String,Object>();
                item.put("centre_ray_intersection_blocks",Double.isFinite(nearest)?nearest:null);
                item.put("on_screen_vertices",visibleVertices);
                item.put("quads",quads.size());item.put("local_min",vec(min));item.put("local_max",vec(max));
                item.put("matrix_column_major",mat.get(new float[16]));
                item.put("model_center_in_block",vec(mat.transformPosition(.5f,.5f,.5f,new Vector3f())));
                layers.add(item);return null;
            });
        renderer.submit(state,new PoseStack(),recorder,new CameraRenderState());
        if(layers.isEmpty())throw new AssertionError("no submission");
        var row=new LinkedHashMap<String,Object>();
        row.put("yaw",mc.player.getYRot());row.put("pitch",mc.player.getXRot());row.put("fov",mc.options.fov().get());
        row.put("view",mc.options.getCameraType().name());row.put("camera",vec(camera.position()));
        var eye=mc.player.getEyePosition(1f);
        row.put("player_eye",vec(eye));row.put("view_direction",vec(direction));
        row.put("eye_to_camera_obstructed",mc.level.clip(new net.minecraft.world.level.ClipContext(eye,camera.position(),
            net.minecraft.world.level.ClipContext.Block.VISUAL,net.minecraft.world.level.ClipContext.Fluid.NONE,mc.player)).getType()!=net.minecraft.world.phys.HitResult.Type.MISS);
        row.put("camera_block",mc.level.getBlockState(BlockPos.containing(camera.position())).toString());
        row.put("seat",station.getBlockPos().toShortString());row.put("rounds",station.seat().rounds());
        if(s.fire && station.seat().rounds()>=150)throw new AssertionError("no shot");
        if(station.isVulcan()){
            if(mc.options.getCameraType().isFirstPerson()){
                try{
                    var type=Class.forName("dev.firearms.client.VulcanCamera");
                    Vec3 projected;
                    try{projected=(Vec3)type.getDeclaredMethod("projectedAim").invoke(null);}
                    catch(NoSuchMethodException earlierCandidate){projected=(Vec3)type.getDeclaredMethod("projectedAim",float.class).invoke(null,1f);}
                    row.put("native_crosshair_ndc",vec(projected));
                }catch(ClassNotFoundException previousVersion){}
            }
            if(s.name.contains("-target")){
                int targetZ=V.getZ()+(s.name.startsWith("near-target")?5:22);
                var rayHit=mc.level.clip(new net.minecraft.world.level.ClipContext(eye,eye.add(mc.player.getLookAngle().scale(96)),
                    net.minecraft.world.level.ClipContext.Block.COLLIDER,net.minecraft.world.level.ClipContext.Fluid.NONE,mc.player));
                if(rayHit.getBlockPos().getZ()!=targetZ)throw new AssertionError("eye ray missed target "+rayHit);
                Vec3 aim=rayHit.getLocation().subtract(camera.position());
                var clip=projection.transform(new org.joml.Vector4f((float)aim.x,(float)aim.y,(float)aim.z,1));
                row.put("target_eye_ray_world",vec(rayHit.getLocation()));
                row.put("target_eye_ray_ndc",List.of(clip.x/clip.w,clip.y/clip.w));
                var impactField=Class.forName("dev.firearms.client.ShotEffects").getDeclaredField("marks");
                impactField.setAccessible(true);var hits=new ArrayList<Map<String,Object>>();
                for(Object mark:(Collection<?>)impactField.get(null)){
                    var shotField=mark.getClass().getDeclaredField("shot");shotField.setAccessible(true);
                    var shot=(ShotVisual)shotField.get(mark);
                    if(shot.roundsFired()<=1 || shot.block().getZ()!=targetZ)continue;
                    Vec3 at=shot.end().subtract(camera.position());
                    var h=projection.transform(new org.joml.Vector4f((float)at.x,(float)at.y,(float)at.z,1));
                    hits.add(Map.of("point",vec(shot.end()),"ndc",List.of(h.x/h.w,h.y/h.w),"distance_to_eye_ray_hit",shot.end().distanceTo(rayHit.getLocation())));
                }
                if(s.fire && hits.isEmpty())throw new AssertionError("no server-confirmed hit on target");
                row.put("server_confirmed_target_impacts",hits);
            }
            var modelToWorld=renderer.getClass().getDeclaredMethod("modelToWorld",Minecraft.class,GunnerSeat.class,
                net.minecraft.world.entity.Entity.class,float.class,Vec3.class);
            modelToWorld.setAccessible(true);
            var tip=renderer.getClass().getDeclaredMethod("vulcanTip",float.class);tip.setAccessible(true);
            var angle=state.getClass().getDeclaredField("rotorAngle");angle.setAccessible(true);
            var slot=state.getClass().getDeclaredField("barrelOffset");slot.setAccessible(true);
            var muzzle=(Vec3)modelToWorld.invoke(null,mc,station.seat(),mc.player,1f,
                tip.invoke(null,angle.getFloat(state)+slot.getFloat(state)));
            var port=(Vec3)modelToWorld.invoke(null,mc,station.seat(),mc.player,1f,new Vec3(4.1/16,.35/16,-1./16));
            var origin=Vec3.atLowerCornerOf(station.getBlockPos());
            row.put("effect_muzzle_in_block",vec(muzzle.subtract(origin)));
            row.put("effect_port_in_block",vec(port.subtract(origin)));
            row.put("barrel_slot_degrees",slot.getFloat(state));row.put("spin_degrees",angle.getFloat(state));
        }
        row.put("layers",layers);observations.put(s.name,row);
        Screenshot.grab(mc.gameDirectory,s.name+".png",mc.gameRenderer.mainRenderTarget(),1,m->{});
        Files.writeString(Path.of("samples.json"),new Gson().toJson(observations));
        System.out.println("MOUNT SAMPLE "+s.name+" view="+row.get("view")+" "+row.get("yaw")+","+row.get("pitch")+" parts="+layers.size());
    }
    private void client(ClientTickEvent.Post event){
        var mc=Minecraft.getInstance();
        try{
            if(!opened && mc.gui.overlay()==null && mc.gui.screen() instanceof TitleScreen title){
                opened=true; String world="Mount range";
                mc.createWorldOpenFlows().createFreshLevel(world,new LevelSettings(world,GameType.CREATIVE,LevelSettings.DifficultySettings.DEFAULT,true,WorldDataConfiguration.DEFAULT),new WorldOptions(127101,false,false),WorldPresets::createNormalWorldDimensions,title);
            }
            if(mc.gui.screen() instanceof PauseScreen)mc.gui.setScreen(null);
            if(!finishing && error==null && mc.player!=null && mc.level!=null && mc.gui.screen()==null && index<shots.length){
                Sample s=shots[index]; boolean heavy=s.name.startsWith("heavy");
                if(mc.player.getVehicle() instanceof GunnerSeat seat && seat.isVulcan()!=heavy
                    && mc.level.getBlockEntity(heavy?H:V) instanceof HeavyMachineGunStation station && station.seat()==seat){
                    if(mc.gui.hud.isHidden()!=s.name.endsWith("-hidden"))mc.gui.hud.toggle();
                    mc.options.setCameraType(s.view);mc.options.fov().set(s.fov);
                    mc.player.setYRot(s.yaw);mc.player.setXRot(s.pitch);
                    if(++stepTicks>26 || s.fire && stepTicks>18){
                        measure(mc,station,s);
                        index++; stepTicks=0; fire=false;
                    }else fire=s.fire && stepTicks>=11;
                    idleTicks=0;
                }else if(++idleTicks>500)throw new AssertionError("mount timeout "+s.name);
            }
        }catch(Throwable ex){ex.printStackTrace();error=ex.toString();}
        if(!finishing && (error!=null || index==shots.length && ++ending>15)){
            finishing=true;
            if(error!=null)try{Files.writeString(Path.of("error.txt"),error);}catch(Exception ignored){}
            mc.disconnectWithSavingScreen();mc.stop();
        }
    }
}
