package infrastructureverification;

import com.google.gson.*;
import java.nio.file.*;
import java.util.*;
import ic2.api.item.ElectricItem;
import ic2.core.ref.*;
import net.minecraft.client.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.Identifier;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.presets.*;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Runs unchanged against local28, standalone local29 and local29 plus the addon. */
@Mod("world_probe")
public final class WorldProbe {
  int ticks,worldTicks; boolean started,working,closing; String last=""; volatile String error;
  public WorldProbe(){NeoForge.EVENT_BUS.addListener(this::tick);}
  Path file(String name){return Minecraft.getInstance().gameDirectory.toPath().resolve(name);}
  void write(String name,Object value)throws Exception{Files.writeString(file(name),new GsonBuilder().setPrettyPrinting().create().toJson(value));}
  void server(String[] parts)throws Exception{
    var server=Minecraft.getInstance().getSingleplayerServer();var p=server.getPlayerList().getPlayers().getFirst();var level=p.level();
    if(server.getWorldData() instanceof net.minecraft.world.level.storage.PrimaryLevelData data)data.withConfirmedWarning(true);
    if(parts[0].equals("setup")){
      p.setPos(0.5,101,4.5);p.getInventory().clearContent();
      var crystal=new ItemStack(Ic2Items.ENERGY_CRYSTAL);ElectricItem.manager.charge(crystal,43210,Integer.MAX_VALUE,true,false);
      crystal.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("Keep IC2 charge"));
      p.getInventory().setItem(0,crystal);p.getInventory().setItem(1,new ItemStack(Ic2Items.IRIDIUM_DRILL));
      p.getInventory().setItem(2,new ItemStack(Ic2Items.CARBON_PLATE,23));
      p.getInventory().setItem(3,new ItemStack(Ic2Items.RE_BATTERY));
      // A legacy addon item next to ordinary IC2 items; only this one may disappear.
      p.getInventory().setItem(8,new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse("ic2:boring_head_5"))));
      for(int x=-3;x<=3;x++)for(int z=-4;z<=6;z++){
        level.setBlock(new BlockPos(x,100,z),Blocks.STONE.defaultBlockState(),2|16);
        for(int y=101;y<108;y++)level.setBlock(new BlockPos(x,y,z),Blocks.AIR.defaultBlockState(),2|16);
      }
      for(int x=-2;x<=2;x++)level.setBlock(new BlockPos(x,101,-3),Blocks.BRICKS.defaultBlockState(),3);
      String[] blocks={"ic2:generator","ic2:macerator","ic2:wooden_storage_box"};
      for(int i=0;i<blocks.length;i++){
        var block=BuiltInRegistries.BLOCK.getValue(Identifier.parse(blocks[i]));
        if(block==Blocks.AIR)throw new AssertionError("Unknown fixture block "+blocks[i]);
        level.setBlock(new BlockPos(2,101,i),block.defaultBlockState(),3);
      }
      // Create a real old vehicle with cargo via reflection, so this probe has no addon-class linkage.
      var type=BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse("ic2:boring_machine"));
      var entity=type.create(level,net.minecraft.world.entity.EntitySpawnReason.COMMAND);
      entity.getClass().getMethod("place",BlockPos.class,Direction.class,java.util.UUID.class).invoke(entity,new BlockPos(0,101,0),Direction.NORTH,p.getUUID());
      var inv=(net.minecraft.world.Container)entity.getClass().getField("inventory").get(entity);
      inv.setItem(0,new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse("ic2:boring_head_3"))));
      inv.setItem(9,new ItemStack(Items.DIAMOND,7));level.addFreshEntity(entity);
    } else if(parts[0].equals("snapshot")){
      var result=new LinkedHashMap<String,Object>();var ops=level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
      var stacks=new ArrayList<String>();for(int i=0;i<4;i++)stacks.add(p.getInventory().getItem(i).isEmpty()?"empty":ItemStack.CODEC.encodeStart(ops,p.getInventory().getItem(i)).getOrThrow().toString());
      result.put("ic2_stacks",stacks);result.put("crystal_charge",ElectricItem.manager.getCharge(p.getInventory().getItem(0)));
      result.put("legacy_head",p.getInventory().getItem(8).toString());
      var blocks=new ArrayList<String>();var entities=new ArrayList<String>();
      for(int i=0;i<3;i++){
        var pos=new BlockPos(2,101,i);blocks.add(level.getBlockState(pos).toString());
        var be=level.getBlockEntity(pos);entities.add(be==null?"none":BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(be.getType()).toString());
      }
      result.put("ic2_blocks",blocks);result.put("ic2_block_entities",entities);
      result.put("wall",level.getBlockState(new BlockPos(0,101,-3)).toString());
      var vehicles=new ArrayList<String>();for(var e:level.getAllEntities()){
        String id=BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString();if(id.contains("boring"))vehicles.add(id);
      }
      result.put("vehicles",vehicles);
      var ids=new TreeSet<String>();BuiltInRegistries.ITEM.keySet().stream().filter(id->id.getNamespace().equals("ic2")&&!id.getPath().startsWith("boring_")).forEach(id->ids.add(id.toString()));
      result.put("ic2_item_ids",ids);
      result.put("addon_installed",net.neoforged.fml.ModList.get().isLoaded("ic2_infrastructure"));
      write(parts[1]+".json",result);
    }
  }
  void tick(ClientTickEvent.Post event){
    var mc=Minecraft.getInstance();try{
      if(worldTicks==0 && ticks%100==0)System.out.println("World probe screen="+(mc.gui.screen()==null?"null":mc.gui.screen().getClass().getName())+" overlay="+mc.gui.overlay());
      if(error!=null){write("error.json",error);error=null;}
      if(!started&&++ticks>80&&mc.gui.overlay()==null&&mc.gui.screen() instanceof net.minecraft.client.gui.screens.TitleScreen){
        started=true;
        if(Files.exists(file("saves/ExtractionVerification/level.dat")))mc.createWorldOpenFlows().openWorld("ExtractionVerification",()->{});
        else mc.createWorldOpenFlows().createFreshLevel("ExtractionVerification",new LevelSettings("ExtractionVerification",GameType.CREATIVE,LevelSettings.DifficultySettings.DEFAULT,true,WorldDataConfiguration.DEFAULT),new WorldOptions(42,false,false),WorldPresets::createNormalWorldDimensions,mc.gui.screen());
      }
      if(closing){if(mc.level==null)mc.stop();return;}
      if(mc.player==null||mc.level==null||++worldTicks<80)return;
      if(worldTicks==80){mc.options.pauseOnLostFocus=false;write("ready.json",true);}
      if(!Files.exists(file("request.txt"))||working)return;
      String request=Files.readString(file("request.txt")).trim();if(request.isEmpty()||request.equals(last))return;last=request;
      if(request.startsWith("quit")){closing=true;mc.disconnectWithSavingScreen();return;}
      var parts=request.split(" ");working=true;mc.getSingleplayerServer().execute(()->{try{server(parts);write("done.json",request);}catch(Throwable t){t.printStackTrace();error=t.toString();}finally{working=false;}});
    }catch(Throwable t){t.printStackTrace();try{write("error.json",t.toString());}catch(Exception ignored){}}
  }
}
