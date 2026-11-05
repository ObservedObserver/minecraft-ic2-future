package tbmverification;

import java.nio.file.*;
import java.util.*;
import com.google.gson.*;
import ic2.api.item.ElectricItem;
import ic2.core.entity.boring.*;
import ic2.core.ref.*;
import net.minecraft.client.*;
import net.minecraft.core.*;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@Mod("boring_client_probe")
public final class BoringClientProbe {
  int ticks,worldTicks;boolean started,setup,working,closing;String last="";volatile String error;
  public BoringClientProbe(){NeoForge.EVENT_BUS.addListener(this::tick);}
  Path file(String name){return Minecraft.getInstance().gameDirectory.toPath().resolve(name);}
  void write(String name,String value){try{Files.writeString(file(name),value);}catch(Exception e){throw new RuntimeException(e);}}
  void capture(String name){var mc=Minecraft.getInstance();Screenshot.grab(mc.gameDirectory,name+".png",mc.gameRenderer.mainRenderTarget(),1,c->{});}
  void tick(ClientTickEvent.Post ev){
    var mc=Minecraft.getInstance();
    try{
      if(error!=null){write("error.txt",error);error=null;}
      if(!started&&++ticks>100&&mc.gui.overlay()==null&&mc.gui.screen() instanceof net.minecraft.client.gui.screens.TitleScreen){
        started=true;
        if(Files.exists(file("saves/BoringDevelopment/level.dat")))mc.createWorldOpenFlows().openWorld("BoringDevelopment",()->{});
        else mc.createWorldOpenFlows().createFreshLevel("BoringDevelopment",new LevelSettings("BoringDevelopment",GameType.CREATIVE,LevelSettings.DifficultySettings.DEFAULT,true,WorldDataConfiguration.DEFAULT),new WorldOptions(42,false,false),WorldPresets::createNormalWorldDimensions,mc.gui.screen());
      }
      if(closing){if(mc.level==null)mc.stop();return;}
      if(mc.player==null||mc.level==null||++worldTicks<100)return;
      if(!setup){setup=true;mc.options.pauseOnLostFocus=false;mc.options.guiScale().set(2);mc.options.languageCode="zh_cn";write("ready.txt","ready");}
      if(!Files.exists(file("request.txt"))||working)return;
      String request=Files.readString(file("request.txt")).trim();if(request.isEmpty()||request.equals(last))return;last=request;
      String[] parts=request.split(" ");String action=parts[0];
      if(action.equals("capture")){capture(parts[1]);write("done.txt",request);return;}
      if(action.equals("quit")){closing=true;mc.disconnectWithSavingScreen();write("done.txt",request);return;}
      if(action.equals("key")){
        boolean down=Boolean.parseBoolean(parts[2]);
        if(parts[1].equals("forward"))mc.options.keyUp.setDown(down);
        if(parts[1].equals("reverse"))mc.options.keyDown.setDown(down);
        write("done.txt",request);return;
      }
      if(action.equals("use")){
        if(mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult hit)mc.gameMode.interact(mc.player,hit.getEntity(),hit,InteractionHand.MAIN_HAND);
        write("done.txt",request);return;
      }
      if(action.equals("menu")){net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new BoringInput(2));write("done.txt",request);return;}
      if(action.equals("button")){mc.gameMode.handleInventoryButtonClick(mc.player.containerMenu.containerId,Integer.parseInt(parts[1]));write("done.txt",request);return;}
      if(action.equals("close")){mc.player.closeContainer();write("done.txt",request);return;}
      if(action.equals("perspective")){mc.options.setCameraType(parts[1].equals("third")?CameraType.THIRD_PERSON_BACK:CameraType.FIRST_PERSON);write("done.txt",request);return;}
      working=true;var server=mc.getSingleplayerServer();
      server.execute(()->{try{
        var p=server.getPlayerList().getPlayers().getFirst();var level=p.level();
        var machines=level.getEntities(Ic2Entities.BORING_MACHINE,e->true);
        if(action.equals("setup")){
          for(var m:machines)m.discard();p.stopRiding();p.closeContainer();
          for(int x=-16;x<=22;x++)for(int z=-20;z<=20;z++){
            level.setBlock(new BlockPos(x,100,z),Blocks.STONE.defaultBlockState(),2|16);
            for(int y=101;y<=110;y++)level.setBlock(new BlockPos(x,y,z),Blocks.AIR.defaultBlockState(),2|16);
          }
          for(int i=0;i<3;i++){
            var m=new BoringMachineEntity(Ic2Entities.BORING_MACHINE,level);m.place(new BlockPos(i*8,101,0),Direction.NORTH,p.getUUID());
            m.inventory.setItem(0,new ItemStack(i==0?Ic2Items.BORING_HEAD_3:i==1?Ic2Items.BORING_HEAD_4:Ic2Items.BORING_HEAD_5));
            m.inventory.setItem(1,new ItemStack(Ic2Items.LAPOTRON_CRYSTAL));ElectricItem.manager.charge(m.inventory.getItem(1),200000,Integer.MAX_VALUE,true,false);
            m.inventory.setItem(2,new ItemStack(Ic2Items.IRIDIUM_DRILL));m.inventory.setItem(3,new ItemStack(Ic2Items.BORING_WATER));m.inventory.setItem(4,new ItemStack(Ic2Items.BORING_COOLING));m.inventory.setItem(5,new ItemStack(Ic2Items.BORING_LINING));m.inventory.setItem(6,new ItemStack(Ic2Items.BORING_CARGO));m.inventory.setItem(7,new ItemStack(Items.STONE_BRICKS,64));m.energy=0;level.addFreshEntity(m);
          }
          p.setGameMode(GameType.CREATIVE);p.getInventory().clearContent();server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"time set day");
          server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"weather clear");
        }
        else if(action.equals("tp"))server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"tp @a "+String.join(" ",Arrays.copyOfRange(parts,1,parts.length)));
        else if(action.equals("ride")){p.closeContainer();p.startRiding(machines.get(Integer.parseInt(parts[1])));}
        else if(action.equals("open")){machines.get(Integer.parseInt(parts[1])).open(p);}
        else if(action.equals("dismount")){p.stopRiding();}
        else if(action.equals("lane")){
          var m=machines.get(Integer.parseInt(parts[1]));m.liningMode=0;
          int lo=-(m.headSize()-1)/2;
          for(int d=3;d<=9;d++)for(int x=lo;x<lo+m.headSize();x++)for(int y=0;y<m.headSize();y++)level.setBlock(m.cell(x,y,d),(d%3==0&&x==0&&y==1?Blocks.DIAMOND_ORE:Blocks.STONE).defaultBlockState(),2|16);
        }
        else if(action.equals("sea")){
          var m=machines.get(Integer.parseInt(parts[1]));m.liningMode=1;
          int n=m.headSize(),lo=-(n-1)/2;for(int d=-1;d<=2;d++)for(int x=lo-1;x<=lo+n;x++)for(int y=-1;y<=n;y++)if(x==lo-1||x==lo+n||y==-1||y==n)level.setBlock(m.cell(x,y,d),Blocks.STONE.defaultBlockState(),2|16);
          m.inventory.setItem(7,new ItemStack(Items.STONE_BRICKS,64));m.inventory.setItem(9,new ItemStack(Items.STONE_BRICKS,64));m.inventory.setItem(10,new ItemStack(Items.STONE_BRICKS,64));
          for(int x=lo;x<lo+n;x++)for(int y=0;y<n;y++)level.setBlock(m.cell(x,y,3),Blocks.STONE.defaultBlockState(),2|16);
          for(int d=4;d<=8;d++)for(int x=-3;x<=3;x++)for(int y=0;y<=4;y++)level.setBlock(m.cell(x,y,d),Blocks.WATER.defaultBlockState(),2|16);
        }
        else if(action.equals("snapshot")){
          var rows=new ArrayList<Map<String,Object>>();
          for(var m:machines){var row=new LinkedHashMap<String,Object>();row.put("id",m.getUUID().toString());row.put("head",m.headSize());row.put("position",m.position().toString());row.put("anchor",m.anchor().toString());row.put("energy",m.energy);row.put("battery",ElectricItem.manager.getCharge(m.inventory.getItem(1)));row.put("status",m.status());row.put("rider",m.isVehicle());row.put("mode",m.liningMode);int wet=0;for(int d=-1;d<=2;d++)for(int x=-(m.headSize()-1)/2;x<-(m.headSize()-1)/2+m.headSize();x++)for(int y=0;y<m.headSize();y++)if(!level.getFluidState(m.cell(x,y,d)).isEmpty())wet++;row.put("wetBodyCells",wet);row.put("frontCap",level.getBlockState(m.cell(0,1,3)).toString());var slots=new ArrayList<String>();for(int i=0;i<36;i++)slots.add(m.inventory.getItem(i).toString());row.put("items",slots);rows.add(row);}
          write(parts[1]+".json",new GsonBuilder().setPrettyPrinting().create().toJson(rows));
        }
        write("done.txt",request);
      }catch(Throwable t){t.printStackTrace();error=t.toString();}finally{working=false;}});
    }catch(Throwable t){write("error.txt",t.toString());}
  }
}
