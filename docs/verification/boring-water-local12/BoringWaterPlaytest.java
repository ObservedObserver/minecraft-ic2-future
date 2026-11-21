package boringwatertest;

import dev.ic2.infrastructure.Infrastructure;
import dev.ic2.infrastructure.boring.*;
import static dev.ic2.infrastructure.boring.BoringParts.*;
import ic2.core.ref.Ic2Items;
import java.nio.file.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.AABB;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

@Mod("boringwatertest")
public class BoringWaterPlaytest {
  static final String PHASE = System.getProperty("boringPhase"), WORLD = "Open water drive";
  static final BlockPos ORIGIN = new BlockPos(4, 180, 4);
  boolean opened, mounted;
  volatile String result;
  BoringMachineEntity m;
  public BoringWaterPlaytest() {
    NeoForge.EVENT_BUS.addListener(this::client);
    NeoForge.EVENT_BUS.addListener(this::server);
  }
  static void check(boolean ok, String message) {
    if (!ok) throw new AssertionError(message);
  }
  void server(ServerTickEvent.Post e) {
    var srv = e.getServer(); var level = srv.overworld();
    var p = srv.getPlayerList().getPlayers().stream().findFirst().orElse(null);
    if (p == null || result != null) return;
    try {
      if (m == null && PHASE.equals("legacy")) {
        ((net.minecraft.world.level.storage.PrimaryLevelData) srv.getWorldData()).withConfirmedWarning(true);
        p.teleportTo(4.5, 180, 4.5);
        if (!level.shouldTickBlocksAt(ChunkPos.pack(0,0))) return;
        for (int x=-5;x<=5;x++) for (int d=-3;d<=8;d++) {
          level.setBlock(ORIGIN.offset(x,-1,-d),Blocks.STONE.defaultBlockState(),3);
          for (int y=0;y<8;y++) level.setBlock(ORIGIN.offset(x,y,-d),Blocks.AIR.defaultBlockState(),18);
        }
        m = new BoringMachineEntity(Infrastructure.BORING_ENTITY.get(), level);
        m.place(ORIGIN, Direction.NORTH, p.getUUID());
        m.inventory.setItem(HEAD, new ItemStack(Infrastructure.BORING_HEAD_7.get()));
        m.inventory.setItem(WATER, new ItemStack(Infrastructure.BORING_WATER.get()));
        m.inventory.setItem(LINING, new ItemStack(Infrastructure.BORING_LINING.get()));
        m.inventory.setItem(DRILL, new ItemStack(Ic2Items.DIAMOND_DRILL));
        m.inventory.setItem(BATTERY, new ItemStack(Ic2Items.ENERGY_CRYSTAL));
        m.selectMaterial(new ItemStack(Items.STONE_BRICKS));
        for(int i=0;i<4;i++) m.inventory.setItem(supplySlot(i),new ItemStack(Items.STONE_BRICKS,64));
        m.energy=65536;
        level.addFreshEntity(m);
        for (int x=-5;x<=5;x++) for (int d=-3;d<=8;d++)
          for(int y=0;y<2;y++) level.setBlock(m.cell(x,y,d), Blocks.WATER.defaultBlockState(),3);
      }
      if (m == null) {
        var list = level.getEntitiesOfClass(BoringMachineEntity.class,new AABB(ORIGIN).inflate(12));
        if(list.isEmpty()) return;
        check(list.size()==1,"duplicate vehicle"); m=list.getFirst();
      }
      if (!mounted) {
        check(m.headSize()==7 && m.has(WATER) && m.has(LINING),"equipment");
        if(PHASE.equals("upgrade")) check(m.energy==65536 && m.materialCount()==256 && m.anchor().equals(ORIGIN),"legacy resources");
        if(PHASE.equals("restart")) {
          var prev=com.google.gson.JsonParser.parseString(Files.readString(Path.of("upgrade.json"))).getAsJsonObject();
          check(m.anchor().equals(ORIGIN.north(2)) && m.materialCount()==prev.get("bricks").getAsInt()
             && m.energy==prev.get("energy").getAsDouble(),"saved step");
          check(level.getBlockState(ORIGIN.north(5).above()).is(Blocks.STONE_BRICKS),"saved cap");
          result=snapshot(); return;
        }
        if(p.getVehicle()!=m) p.startRiding(m); check(p.getVehicle()==m,"driver"); mounted=true;
      }
      if(PHASE.equals("legacy") && m.status().equals("rear_seal")) {
        check(m.energy==65536 && m.anchor().equals(ORIGIN),"legacy moved");
        result=snapshot(); p.stopRiding();
      }
      if(PHASE.equals("upgrade") && m.anchor().equals(ORIGIN.north(2))) {
        check(level.getBlockState(ORIGIN.north(5).above()).is(Blocks.STONE_BRICKS),"cap");
        check(level.getBlockState(ORIGIN.north(4).east(4).above()).is(Blocks.STONE_BRICKS),"wall");
        check(!level.getFluidState(ORIGIN.above()).isEmpty(),"open entrance stayed wet");
        check(m.materialCount()<256 && m.energy<65536,"construction paid");
        m.stopDriving(); p.stopRiding(); result=snapshot();
      }
    } catch(Throwable err) { result="ERROR "+err; err.printStackTrace(); }
  }
  String snapshot() {
    return "{\"phase\":\""+PHASE+"\",\"status\":\""+m.status()+"\",\"anchor_z\":"+m.anchor().getZ()
      +",\"bricks\":"+m.materialCount()+",\"energy\":"+m.energy+"}";
  }
  void client(ClientTickEvent.Post event) {
    var mc=Minecraft.getInstance();
    if(!opened && mc.gui.overlay()==null && mc.gui.screen() instanceof TitleScreen title) {
      opened=true;
      if(PHASE.equals("legacy")) mc.createWorldOpenFlows().createFreshLevel(WORLD,
        new LevelSettings(WORLD,GameType.CREATIVE,LevelSettings.DifficultySettings.DEFAULT,true,WorldDataConfiguration.DEFAULT),
        new WorldOptions(42,false,false), WorldPresets::createNormalWorldDimensions,title);
      else mc.createWorldOpenFlows().openWorld(WORLD,mc::disconnectWithSavingScreen);
    }
    if(mc.player != null && result==null && mc.player.getVehicle() instanceof BoringMachineEntity)
      ClientPacketDistributor.sendToServer(new BoringInput(1));
    if(result!=null) {
      try { Files.writeString(Path.of(PHASE+".json"),result); } catch(Exception err) {throw new RuntimeException(err);}
      mc.disconnectWithSavingScreen(); mc.stop();
    }
  }
}
