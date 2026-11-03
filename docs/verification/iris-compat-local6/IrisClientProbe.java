package irisverification;
import java.nio.file.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.irisshaders.iris.Iris;
@Mod("iris_client_probe")
public class IrisClientProbe {
 int ticks, worldTicks; boolean started, captured;
 public IrisClientProbe(){NeoForge.EVENT_BUS.addListener(this::tick);}
 void tick(ClientTickEvent.Post event){
  var mc=Minecraft.getInstance();
  try {
   if(!started && ++ticks>150 && mc.gui.overlay()==null){
    started=true;
    if(Files.exists(mc.gameDirectory.toPath().resolve("saves/IrisWorld3/level.dat"))) mc.createWorldOpenFlows().openWorld("IrisWorld3",()->{});
    else mc.createWorldOpenFlows().createFreshLevel("IrisWorld3",new LevelSettings("IrisWorld3",GameType.CREATIVE,LevelSettings.DifficultySettings.DEFAULT,true,WorldDataConfiguration.DEFAULT),new WorldOptions(42L,false,false),WorldPresets::createNormalWorldDimensions,mc.gui.screen());
   }
   if(mc.player!=null && mc.level!=null) {
   worldTicks++;
   if(worldTicks==300 || worldTicks==900 || worldTicks==1200){
    var result="dimension="+mc.level.dimension().identifier()+"\npack="+Iris.getCurrentPackName()+"\nactive="+Iris.isPackInUseQuick()+"\nfallback="+Iris.isFallback()+"\nerror="+Iris.getStoredError()+"\n";
    Files.writeString(mc.gameDirectory.toPath().resolve("probe-result-"+worldTicks+".txt"),result);
    Screenshot.grab(mc.gameDirectory,"iris-world-"+worldTicks+".png",mc.gameRenderer.mainRenderTarget(),1,message->{});
   }
   if(worldTicks==400) {
    var server=mc.getSingleplayerServer();
    server.execute(()->server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"execute as @a in twilightforest:twilight_forest run tp @s 0 100 0"));
   }
   if(worldTicks==1000) Iris.toggleShaders(mc,false);
   if(worldTicks==1300) mc.disconnectWithSavingScreen();
   }
  }catch(Exception e){throw new RuntimeException(e);}
 }
}
