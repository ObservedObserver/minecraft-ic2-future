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
@Mod("ore_preview_probe")
public class OrePreviewProbe {
 int ticks,worldTicks;boolean started;
 public OrePreviewProbe(){NeoForge.EVENT_BUS.addListener(this::tick);}
 void tick(ClientTickEvent.Post event){var mc=Minecraft.getInstance();try{
  if(!started && ++ticks>150 && mc.gui.overlay()==null){started=true;Iris.getIrisConfig().setShaderPackName("Complementary-r5.9.3-original");Iris.getIrisConfig().setShadersEnabled(true);Iris.getIrisConfig().save();Iris.reload();mc.options.pauseOnLostFocus=false;mc.options.renderDistance().set(5);mc.options.fov().set(70);
   mc.createWorldOpenFlows().createFreshLevel("IC2OrePreview3",new LevelSettings("IC2OrePreview3",GameType.CREATIVE,LevelSettings.DifficultySettings.DEFAULT,true,WorldDataConfiguration.DEFAULT),new WorldOptions(42L,false,false),WorldPresets::createNormalWorldDimensions,mc.gui.screen());}
  if(mc.player==null||mc.level==null)return;worldTicks++;
  if(worldTicks==60){var server=mc.getSingleplayerServer();server.execute(()->{
   String[] setup={"time set midnight","gamerule minecraft:advance_time false","weather clear","fill -5 98 -4 28 112 22 minecraft:air","fill -5 98 -4 28 98 22 minecraft:black_concrete","fill -2 99 -1 24 109 0 minecraft:black_concrete","fill -1 102 19 25 102 22 minecraft:black_concrete"};
   for(String c:setup)server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),c);
   String[] ores={"ic2:lead_ore","ic2:tin_ore","ic2:uranium_ore","minecraft:iron_ore","minecraft:redstone_ore","minecraft:stone"};
   String[] deep={"ic2:deepslate_lead_ore","ic2:deepslate_tin_ore","ic2:deepslate_uranium_ore","minecraft:deepslate_iron_ore","minecraft:deepslate_redstone_ore","minecraft:deepslate"};
   String[] labels={"IC2 Lead","IC2 Tin","IC2 Uranium","Iron","Redstone","Stone"};
   for(int i=0;i<6;i++){int x=i*4;for(int row=0;row<2;row++) {int y=row==0?105:101;String id=row==0?ores[i]:deep[i];server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"fill "+x+" "+y+" 1 "+(x+2)+" "+(y+2)+" 1 "+id);}
    server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"summon minecraft:text_display "+(x+1.5)+" 108.2 1.6 {text:'"+labels[i]+"',billboard:'center',background:0,shadow:true}");}
   server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"tp @a 11.5 103 20 180 0");
  });}
  if(worldTicks==200){mc.player.setYRot(180);mc.player.setXRot(0);}
  if(worldTicks==400||worldTicks==850){String name=worldTicks==400?"before":"after";
   String result="pack="+Iris.getCurrentPackName()+"\nactive="+Iris.isPackInUseQuick()+"\nfallback="+Iris.isFallback()+"\nerror="+Iris.getStoredError()+"\ntime="+mc.level.getOverworldClockTime()+"\n";
   Files.writeString(mc.gameDirectory.toPath().resolve(name+".txt"),result);
   Screenshot.grab(mc.gameDirectory,"ore-"+name+".png",mc.gameRenderer.mainRenderTarget(),1,message->{});
  }
  if(worldTicks==450){Iris.getIrisConfig().setShaderPackName("Complementary-r5.9.3-IC2-ore-preview");Iris.getIrisConfig().setShadersEnabled(true);Iris.getIrisConfig().save();Iris.reload();mc.levelRenderer.invalidateCompiledGeometry(mc.level,mc.options,mc.gameRenderer.mainCamera(),mc.getBlockColors());}
 }catch(Exception e){throw new RuntimeException(e);}}
}
