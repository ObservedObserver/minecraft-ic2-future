package irisverification;
import java.nio.file.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.irisshaders.iris.Iris;
import net.irisshaders.iris.uniforms.CelestialUniforms;
@Mod("night_probe")
public class NightProbe {
 int ticks,worldTicks; boolean started,done;
 public NightProbe(){NeoForge.EVENT_BUS.addListener(this::tick);}
 void command(String s){var server=Minecraft.getInstance().getSingleplayerServer();server.execute(()->server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),s));}
 void capture(String name) throws Exception {
  var mc=Minecraft.getInstance();var p=mc.gameRenderer.mainCamera().attributeProbe();
  var method=Class.forName("net.irisshaders.iris.uniforms.WorldTimeUniforms").getDeclaredMethod("getWorldDayTime");method.setAccessible(true);
  String result="dimension="+mc.level.dimension().identifier()+"\npack="+Iris.getCurrentPackName()+"\nactive="+Iris.isPackInUseQuick()+"\nfallback="+Iris.isFallback()+"\nerror="+Iris.getStoredError()+"\nsun="+p.getValue(EnvironmentAttributes.SUN_ANGLE,0)+"\nmoon="+p.getValue(EnvironmentAttributes.MOON_ANGLE,0)+"\nsunAngle="+CelestialUniforms.getSunAngle(true)/360.0f+"\nirisDay="+CelestialUniforms.isDay()+"\nworldTime="+method.invoke(null)+"\nclock="+mc.level.getDefaultClockTime()+"\nskyDarken="+mc.level.getSkyDarken()+"\nposition="+mc.player.position()+"\n";
  Files.writeString(mc.gameDirectory.toPath().resolve(name+".txt"),result);
  Screenshot.grab(mc.gameDirectory,name+".png",mc.gameRenderer.mainRenderTarget(),1,m->{});
 }
 void tick(ClientTickEvent.Post event){var mc=Minecraft.getInstance();try{
  if(done&&mc.level==null){mc.stop();return;}
  if(!started&&++ticks>100&&mc.gui.overlay()==null){started=true;
   if(Files.exists(mc.gameDirectory.toPath().resolve("saves/NightWorld/level.dat")))mc.createWorldOpenFlows().openWorld("NightWorld",()->{});
   else mc.createWorldOpenFlows().createFreshLevel("NightWorld",new LevelSettings("NightWorld",GameType.CREATIVE,LevelSettings.DifficultySettings.DEFAULT,true,WorldDataConfiguration.DEFAULT),new WorldOptions(42L,false,false),WorldPresets::createNormalWorldDimensions,mc.gui.screen());
  }
  if(mc.player!=null&&mc.level!=null){worldTicks++;
   if(worldTicks==100)command("execute as @a in twilightforest:twilight_forest run tp @s 0 142 -6 0 10");
   if(worldTicks==240){
    command("execute in twilightforest:twilight_forest run fill -10 140 -10 10 140 14 minecraft:grass_block");
    command("execute in twilightforest:twilight_forest run fill 3 141 5 3 146 5 minecraft:oak_log");
    command("execute in twilightforest:twilight_forest run fill 0 147 2 6 148 8 minecraft:oak_leaves[persistent=true]");
    command("execute in twilightforest:twilight_forest run weather clear");
    command("execute as @a in twilightforest:twilight_forest run tp @s 0 141 -6 0 10");
   }
   if(worldTicks==400)capture("night-shader");
   if(worldTicks==420)Iris.toggleShaders(mc,false);
   if(worldTicks==500)capture("night-vanilla");
   if(worldTicks==520)Iris.toggleShaders(mc,true);
   if(worldTicks==620)capture("night-reloaded");
   if(worldTicks==640)command("execute as @a in minecraft:overworld run tp @s 0 100 0");
   if(worldTicks==720)capture("overworld-return");
   if(worldTicks==740){done=true;mc.disconnectWithSavingScreen();}
  }
 }catch(Exception e){throw new RuntimeException(e);}}
}
