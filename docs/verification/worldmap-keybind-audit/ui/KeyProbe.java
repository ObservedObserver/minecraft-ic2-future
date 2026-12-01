package keyaudit;
import java.nio.file.*;
import java.util.*;
import net.minecraft.client.*;
import com.mojang.blaze3d.platform.InputConstants;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.event.ClientTickEvent;
@Mod("key_probe") public class KeyProbe {
 int ticks; boolean done;
 public KeyProbe(){NeoForge.EVENT_BUS.addListener(this::tick);}
 void tick(ClientTickEvent.Post event){
  var mc=Minecraft.getInstance(); if(done||++ticks<100||mc.gui.overlay()!=null||!(mc.gui.screen() instanceof net.minecraft.client.gui.screens.TitleScreen))return;
  done=true;
  try{
   var dir=mc.gameDirectory.toPath();boolean second=Files.exists(dir.resolve("first.txt"));StringBuilder out=new StringBuilder();
   for(var k:mc.options.keyMappings)if(k.getName().startsWith("gui.xaero_")||k.getName().equals("key.inventory")){
    out.append(k.getName()).append('=').append(k.saveString()).append('\n');
    if(!second&&(k.getName().startsWith("gui.xaero_map_")||k.getName().equals("gui.xaero_open_map")||k.getName().equals("gui.xaero_open_settings")||k.getName().equals("gui.xaero_quick_confirm")||k.getName().equals("gui.xaero_world_map_server_settings")||k.getName().equals("gui.xaero_toggle_dimension")||k.getName().equals("key.inventory")||k.getName().equals("gui.xaero_new_waypoint"))){
var screen=new net.minecraft.client.gui.screens.options.controls.KeyBindsScreen(mc.gui.screen(),mc.options);
mc.gui.setScreen(screen);screen.selectedKey=k;
var input=new net.minecraft.client.input.KeyEvent(InputConstants.getKey("key.keyboard.f10").getValue(),0,0);
screen.keyPressed(input);screen.keyReleased(input);screen.onClose();
}
   }
   Files.writeString(dir.resolve(second?"second.txt":"first.txt"),out.toString());mc.stop();
  }catch(Exception e){throw new RuntimeException(e);}
 }
}
