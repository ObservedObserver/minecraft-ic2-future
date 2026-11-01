package wirelessverification;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.*;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import ic2.core.block.wireless.*;

/** Disposable test mod: production interaction controller, menu clicks and network packets. */
@Mod("wireless_client_probe")
public class WirelessClientProbe {
  private String active="",done=""; private int ticks;
  public WirelessClientProbe(){ NeoForge.EVENT_BUS.addListener(this::tick); }
  private void tick(ClientTickEvent.Post event) {
    var mc=Minecraft.getInstance();if(mc.player==null||mc.level==null||mc.gameMode==null)return;
    var dir=mc.gameDirectory.toPath().resolve("probe");
    try {
      Files.createDirectories(dir);Files.writeString(dir.resolve("ready"),mc.player.getName().getString());
      var request=dir.resolve("request.json");if(!Files.exists(request))return;
      var a=JsonParser.parseString(Files.readString(request)).getAsJsonObject();var id=a.get("id").getAsString();
      if(id.equals(done))return;if(!id.equals(active)){active=id;ticks=0;}ticks++;
      String kind=a.get("action").getAsString();
      if(ticks==10) {
        if(kind.equals("use")){
          var pos=new BlockPos(a.get("x").getAsInt(),a.get("y").getAsInt(),a.get("z").getAsInt());
          mc.gameMode.useItemOn(mc.player,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(pos),Direction.UP,pos,false));
        } else if(kind.equals("click") && mc.gui.screen() instanceof GuiWirelessPower gui){
          gui.mouseClicked(gui.getX()+a.get("x").getAsInt(),gui.getY()+a.get("y").getAsInt(),0);
        } else if(kind.equals("slot") && mc.player.containerMenu instanceof ContainerWirelessPower menu){
          int slot=a.get("slot").getAsInt();
          mc.gameMode.handleContainerInput(menu.containerId,slot,0,net.minecraft.world.inventory.ContainerInput.QUICK_MOVE,mc.player);
        } else if(kind.equals("close")){ mc.player.closeContainer(); }
      }
      if(ticks>=30) {
        var result=new JsonObject();result.addProperty("ok",true);result.addProperty("screen",mc.gui.screen()==null?"none":mc.gui.screen().getClass().getName());
        if(mc.player.containerMenu instanceof ContainerWirelessPower menu){
          var b=menu.base;result.addProperty("mode",b.mode.name());result.addProperty("enabled",b.enabled);result.addProperty("stored",b.stored);result.addProperty("status",b.status);result.addProperty("core",b.tier().name());result.addProperty("loss",b.totalLoss);result.addProperty("upstream",b.upstreamDisplay);result.addProperty("downstream",b.downstreamDisplay);result.addProperty("upStatus",b.upstreamStatus);result.addProperty("downStatus",b.downstreamStatus);result.addProperty("sent",b.sent);result.addProperty("received",b.received);
          var slots=new com.google.gson.JsonArray();for(var slot:menu.slots){var entry=new JsonObject();entry.addProperty("index",slot.index);entry.addProperty("item",slot.getItem().toString());slots.add(entry);}result.add("slots",slots);
        }
        if(kind.equals("screenshot"))Screenshot.grab(mc.gameDirectory,"wireless-"+id+".png",mc.gameRenderer.mainRenderTarget(),1,c->{});
        Files.writeString(dir.resolve(id+".json"),result.toString());done=id;
      }
    }catch(Exception e){throw new RuntimeException("Wireless verification failed",e);}
  }
}
