package biomeverification;

import com.google.gson.*;
import ic2.api.item.ElectricItem;
import ic2.core.item.ElectricItemManager;
import ic2.core.item.tool.AbstractItemNanoSaber;
import ic2.core.ref.Ic2Items;
import ic2.forge.NanoSaberCapabilities;
import java.nio.file.*;
import java.util.*;
import net.minecraft.client.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import ic2.api.crops.Crops;
import ic2.core.IC2;
import ic2.core.proxy.EnvProxy.BiomeType;
import ic2.core.crop.TileEntityCrop;
import ic2.core.crop.Ic2Crops;
import ic2.core.ref.Ic2Blocks;
import ic2.core.block.tileentity.Ic2TileEntityBlock;
import ic2.core.block.machine.tileentity.TileEntitySolarDistiller;
import ic2.core.block.generator.tileentity.TileEntitySolarGenerator;
import ic2.core.util.BiomeUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.FarmlandBlock;

/** Temporary final-pack probe, never included in production. */
@Mod("biome_probe")
public final class BiomeClientProbe {
  int ticks, worldTicks; boolean started, closing, working;
  String last = ""; volatile String error;
  final BlockPos cropPos = new BlockPos(1,102,1), distillerPos = new BlockPos(2,102,2);
  Path file(String name) { return Minecraft.getInstance().gameDirectory.toPath().resolve(name); }
  void write(String name, Object value) throws Exception { Files.writeString(file(name),new GsonBuilder().setPrettyPrinting().create().toJson(value)); }
  void check(boolean ok,String message) { if(!ok)throw new AssertionError(message); }
  public BiomeClientProbe() { NeoForge.EVENT_BUS.addListener(this::tick); }
  ResourceKey<Biome> key(String name) { return ResourceKey.create(Registries.BIOME,Identifier.parse(name)); }
  void command(net.minecraft.server.MinecraftServer server,String text) { server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(),text); }
  void setBiome(net.minecraft.server.MinecraftServer server,String name) {
    command(server,"fillbiome -12 88 -12 12 112 12 "+name);
    check(server.overworld().getBiome(cropPos).is(key(name)),"Actual biome volume changed: "+name);
  }
  Map<String,Object> cropState(net.minecraft.server.MinecraftServer server) {
    var level=server.overworld();var crop=(TileEntityCrop)level.getBlockEntity(cropPos);
    var b=level.getBiome(cropPos);
    return Map.of("biome",b.unwrapKey().orElseThrow().identifier().toString(),
        "types",IC2.envProxy.getBiomeTypes(b).stream().map(Enum::name).sorted().toList(),
        "humidity",crop.getTerrainHumidity(),"nutrients",crop.getTerrainNutrients(),
        "water",crop.getStorageWater(),"fertilizer",crop.getStorageNutrients(),"crop",crop.getCrop().getId());
  }
  void server(String[] args) throws Exception {
    var server=Minecraft.getInstance().getSingleplayerServer();var level=server.overworld();
    var p=server.getPlayerList().getPlayers().getFirst();
    if(server.getWorldData() instanceof net.minecraft.world.level.storage.PrimaryLevelData data)data.withConfirmedWarning(true);
    switch(args[0]) {
      case "setup" -> {
        p.setGameMode(GameType.CREATIVE);p.getInventory().clearContent();
        for(int x=-4;x<=4;x++)for(int z=-4;z<=4;z++)for(int y=100;y<=101;y++)level.setBlock(new BlockPos(x,y,z),Blocks.STONE.defaultBlockState(),3);
        command(server,"tp @a 0 102 0 180 15");
        level.setBlock(distillerPos,Ic2Blocks.SOLAR_DISTILLER.defaultBlockState(),3);
      }
      case "check" -> {
        var rows=new ArrayList<Object>();
        for(var row:new Object[][]{
          {"minecraft:swamp",10,10,"SWAMP"},{"minecraft:mangrove_swamp",10,10,"SWAMP"},
          {"minecraft:jungle",10,10,"JUNGLE"},{"minecraft:forest",0,5,"FOREST"},
          {"minecraft:mushroom_fields",0,5,"MUSHROOM"},{"minecraft:river",10,2,"WATER"},
          {"minecraft:desert",0,0,"HOT"},{"minecraft:snowy_plains",0,0,"COLD"},
          {"twilightforest:forest",0,5,"FOREST"},{"twilightforest:swamp",0,10,"SWAMP"},
          {"twilightforest:mushroom_forest",0,5,"MUSHROOM"},{"twilightforest:stream",10,0,"WATER"},
          {"twilightforest:glacier",0,0,"COLD"}}) {
          String name=(String)row[0];var b=level.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(key(name));
          int humidity=Crops.instance.getHumidityBiomeBonus(b),nutrients=Crops.instance.getNutrientBiomeBonus(b);
          check(humidity==(int)row[1]&&nutrients==(int)row[2],"Expected crop bonuses: "+name+" got "+humidity+"/"+nutrients);
          check(IC2.envProxy.biomeHasType(b,BiomeType.valueOf((String)row[3])),"Expected classification: "+name);
          if(name.startsWith("twilightforest:")) {
            check(!b.is(net.minecraft.tags.BiomeTags.IS_FOREST),"No global forest tag leaked to Twilight");
            check(!b.is(net.neoforged.neoforge.common.Tags.Biomes.IS_SWAMP),"No global swamp tag leaked to Twilight");
          }
          rows.add(Map.of("biome",name,"humidity",humidity,"nutrients",nutrients,"types",IC2.envProxy.getBiomeTypes(b).stream().map(Enum::name).sorted().toList()));
        }
        write("classifications.json",rows);
        var machines=new ArrayList<Object>();
        for(var row:new Object[][]{{"minecraft:desert",36,45},{"minecraft:snowy_plains",144,0},{"minecraft:plains",72,25}}) {
          setBiome(server,(String)row[0]);
          int period=((TileEntitySolarDistiller)level.getBlockEntity(distillerPos)).getTickRate();
          int ambient=BiomeUtil.getBiomeTemperature(level,cropPos);
          check(period==(int)row[1]&&ambient==(int)row[2],"Hot/cold consumers: "+row[0]);
          machines.add(Map.of("biome",row[0],"distiller_ticks",period,"steam_ambient",ambient));
        }
        write("machines.json",machines);
      }
      case "weather" -> {
        command(server,"time set noon");level.setRainLevel(0);level.setThunderLevel(0);
        setBiome(server,"minecraft:desert");float clear=TileEntitySolarGenerator.getSkyLight(level,cropPos.above());
        check(clear>0,"Loaded sky light must be nonzero");
        level.setRainLevel(1);level.setThunderLevel(1);
        float desert=TileEntitySolarGenerator.getSkyLight(level,cropPos.above());
        setBiome(server,"minecraft:plains");float plains=TileEntitySolarGenerator.getSkyLight(level,cropPos.above());
        check(Math.abs(desert-clear)<0.0001 && plains<desert,"Sandy weather exemption and ordinary weather penalty");
        write("solar-weather.json",Map.of("clear",clear,"rainy_desert",desert,"rainy_plains",plains));
        level.setRainLevel(0);level.setThunderLevel(0);
      }
      case "prepare" -> {
        setBiome(server,"minecraft:swamp");
        level.setBlock(cropPos.below().east(),Blocks.WATER.defaultBlockState(),3);
        level.setBlock(cropPos.below(),Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE,7),3);
        level.setBlock(cropPos,Ic2Blocks.CROP_STICK.defaultBlockState().setValue(Ic2TileEntityBlock.CROSSING_BASE,false),3);
        var crop=((TileEntityCrop)level.getBlockEntity(cropPos)).transformCropBlock(Ic2Crops.cropWheat,Ic2Crops.cropWheat.getMaxAge());
        crop.updateTerrainHumidity();crop.updateTerrainNutrients();crop.setChanged();
        check(crop.getTerrainHumidity()==12&&crop.getTerrainNutrients()==10,"Real swamp crop environment");
        write("before-restart.json",cropState(server));
      }
      case "checklive" -> {
        var crop=(TileEntityCrop)level.getBlockEntity(cropPos);
        write("prequit-live.json",Map.of("block",level.getBlockState(cropPos).toString(),"biome",level.getBiome(cropPos).unwrapKey().toString(),"saved",crop==null?"null":crop.saveWithFullMetadata(level.registryAccess()).toString(),"below",level.getBlockState(cropPos.below()).toString(),"water",level.getBlockState(cropPos.below().east()).toString()));
        check(crop!=null,"Live planted crop must remain present before saving");
        write("before-restart.json",cropState(server));
        level.getChunkAt(cropPos).markUnsaved();
        boolean saved=server.saveEverything(false,true,true);
        write("save-confirmation.json",Map.of("save_returned",saved,"chunk_unsaved_after_flush",level.getChunkAt(cropPos).isUnsaved(),"crop_present",level.getBlockEntity(cropPos)!=null));
      }
      case "restore" -> {
        var crop=(TileEntityCrop)level.getBlockEntity(cropPos);
        write("restart-diagnostic.json",Map.of("block",level.getBlockState(cropPos).toString(),"biome",level.getBiome(cropPos).unwrapKey().toString(),"saved",crop==null?"null":crop.saveWithFullMetadata(level.registryAccess()).toString(),"below",level.getBlockState(cropPos.below()).toString(),"water",level.getBlockState(cropPos.below().east()).toString()));
        check(crop!=null&&crop.getTerrainHumidity()==12&&crop.getTerrainNutrients()==10,"Saved crop terrain fields persist across JVM restart");
        write("after-restart.json",cropState(server));
        crop.updateTerrainHumidity();crop.updateTerrainNutrients();
        write("after-recompute.json",cropState(server));
      }
      case "override", "restoredtags" -> {
        boolean restored=args[0].equals("restoredtags");
        var crop=(TileEntityCrop)level.getBlockEntity(cropPos);var b=level.getBiome(cropPos);
        check(IC2.envProxy.biomeHasType(b,BiomeType.WET)==restored,"Live holder uses reloaded tags");
        check(Crops.instance.getHumidityBiomeBonus(b)==(restored?10:0),"Reloaded crop biome bonus");
        crop.updateTerrainHumidity();crop.updateTerrainNutrients();
        check(crop.getTerrainHumidity()==(restored?12:2),"Reload reaches actual crop");
        write(args[0]+".json",cropState(server));
      }
      default -> throw new IllegalArgumentException(args[0]);
    }
  }
  void tick(ClientTickEvent.Post event) {
    var mc=Minecraft.getInstance();
    try {
      if(error!=null){write("error.json",error);error=null;}
      if(!started&&++ticks>80&&mc.gui.overlay()==null&&mc.gui.screen() instanceof net.minecraft.client.gui.screens.TitleScreen){
        started=true;
        if(Files.exists(file("saves/BiomeVerification/level.dat")))mc.createWorldOpenFlows().openWorld("BiomeVerification",()->{});
        else mc.createWorldOpenFlows().createFreshLevel("BiomeVerification",new LevelSettings("BiomeVerification",GameType.CREATIVE,LevelSettings.DifficultySettings.DEFAULT,true,WorldDataConfiguration.DEFAULT),new WorldOptions(42,false,false),WorldPresets::createNormalWorldDimensions,mc.gui.screen());
      }
      if(closing){if(mc.level==null)mc.stop();return;}
      if(mc.player==null||mc.level==null||++worldTicks<80)return;
      if(worldTicks==80){mc.options.pauseOnLostFocus=false;mc.gui.setScreen(null);write("ready.json",true);}
      if(!Files.exists(file("request.txt"))||working)return;
      String request=Files.readString(file("request.txt")).trim();if(request.isEmpty()||request.equals(last))return;last=request;
      String[] args=request.split(" ");
      if(args[0].equals("quit")){closing=true;mc.disconnectWithSavingScreen();return;}
      working=true;mc.getSingleplayerServer().execute(()->{
        try {
          if(args[0].startsWith("reload")) {
            var server=mc.getSingleplayerServer();server.getPackRepository().reload();
            var selected=new ArrayList<>(server.getPackRepository().getSelectedIds());
            selected.remove("file/biome-proof");if(args[0].equals("reload-on"))selected.add("file/biome-proof");
            server.reloadResources(selected).whenComplete((v,t)->{try{
              if(t!=null)throw new RuntimeException(t);write("done.json",request);
            }catch(Throwable ex){error=ex.toString();}finally{working=false;}});
          } else {server(args);write("done.json",request);working=false;}
        } catch(Throwable t){t.printStackTrace();error=t.toString();working=false;}
      });
    }catch(Throwable t){t.printStackTrace();try{write("error.json",t.toString());}catch(Exception ignored){}}
  }
}
