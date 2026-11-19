package hopperverification;

import com.google.gson.Gson;
import dev.ic2.infrastructure.hopper.*;
import java.nio.file.*;
import java.util.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.*;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod("hopper_probe")
public class HopperClientProbe {
  private static final BlockPos SORT = new BlockPos(0, 104, 0);
  private static final String WORLD = System.getProperty("hopper.verificationWorld");
  private int ticks, inWorld;
  private boolean started, closing;
  private volatile boolean busy;
  private String last = "";
  public HopperClientProbe() { NeoForge.EVENT_BUS.addListener(this::tick); }

  private Path file(String name) { return Minecraft.getInstance().gameDirectory.toPath().resolve(name); }
  private void write(String name, Object value) {
    try { Files.writeString(file(name), new Gson().toJson(value)); }
    catch (Exception e) { throw new RuntimeException(e); }
  }

  private void server(String command, ServerPlayer player) {
    var level = player.level();
    if (level.getServer().getWorldData() instanceof net.minecraft.world.level.storage.PrimaryLevelData data)
      data.withConfirmedWarning(true);
    switch (command) {
      case "setup" -> {
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 4; z++) for (int y = 102; y <= 107; y++)
          level.setBlockAndUpdate(new BlockPos(x,y,z), (y == 102 ? Blocks.STONE : Blocks.AIR).defaultBlockState());
        level.setBlockAndUpdate(SORT, HopperRegistry.SMART.get().defaultBlockState());
        level.setBlockAndUpdate(SORT.above(), HopperRegistry.ADVANCED.get().defaultBlockState()
            .setValue(HopperBlock.FACING, Direction.EAST));
        for (var pos : List.of(SORT.above(2),SORT.below(),SORT.above().east()))
          level.setBlockAndUpdate(pos,Blocks.BARREL.defaultBlockState());
        level.setBlockAndUpdate(SORT.west(),Blocks.REDSTONE_BLOCK.defaultBlockState());
        player.setGameMode(GameType.SURVIVAL);
        player.getInventory().clearContent();
        player.getInventory().setItem(0,new ItemStack(Items.IRON_INGOT,32));
        level.getServer().getCommands().performPrefixedCommand(level.getServer().createCommandSourceStack(),
            "tp @a 0.5 103 2.5 180 0");
      }
      case "feed" -> {
        var source = (Container)level.getBlockEntity(SORT.above(2));
        source.setItem(0,new ItemStack(Items.IRON_INGOT,64));
        source.setItem(1,new ItemStack(Items.COPPER_INGOT,64));
      }
      case "unlock" -> level.removeBlock(SORT.west(),false);
      case "snapshot" -> {
        var sorter = (AdvancedHopper)level.getBlockEntity(SORT);
        var menu = sorter.createMenu(1,player.getInventory(),player);
        var upper = ((AdvancedHopper)level.getBlockEntity(SORT.above())).createMenu(2,player.getInventory(),player);
        int retained = 0, sorting = 0;
        for (int i=0;i<5;i++) {
          retained += upper.getSlot(i).getItem().getCount();
          sorting += menu.getSlot(i).getItem().getCount();
        }
        var inlet=(Container)level.getBlockEntity(SORT.above(2));
        var tail = (Container)level.getBlockEntity(SORT.above().east());
        var out = (Container)level.getBlockEntity(SORT.below());
        write("snapshot.json", Map.of("sample", menu.getSlot(5).getItem().toString(),
            "held",player.getInventory().getItem(0).toString(), "retained",retained,
            "inletEmpty",inlet.isEmpty(),"inSorter",sorting,"ironSorted",out.countItem(Items.IRON_INGOT),"ironAtTail",tail.countItem(Items.IRON_INGOT),
            "copperAtTail",tail.countItem(Items.COPPER_INGOT)));
      }
      default -> throw new IllegalArgumentException(command);
    }
  }

  private void tick(ClientTickEvent.Post event) {
    var mc = Minecraft.getInstance();
    try {
      if (!started && ++ticks > 40 && mc.gui.overlay() == null && mc.gui.screen() instanceof TitleScreen) {
        started = true;
        if (Files.exists(file("saves/"+WORLD+"/level.dat")))
          mc.createWorldOpenFlows().openWorld(WORLD, () -> {});
        else mc.createWorldOpenFlows().createFreshLevel(WORLD, new LevelSettings(WORLD,GameType.CREATIVE,
            LevelSettings.DifficultySettings.DEFAULT,true,WorldDataConfiguration.DEFAULT),
            new WorldOptions(42,false,false), WorldPresets::createNormalWorldDimensions,mc.gui.screen());
      }
      if (closing) { if (mc.level == null) mc.stop(); return; }
      if (mc.player == null || mc.level == null || ++inWorld < 70 || busy) return;
      if (inWorld == 70) { mc.options.pauseOnLostFocus=false; mc.options.guiScale().set(2); write("ready.json",true); }
      if (!Files.exists(file("request.txt"))) return;
      String request=Files.readString(file("request.txt")).trim();
      if (last.equals(request) || request.isEmpty()) return;
      last=request;
      var cmd=request.split(" ")[0];
      switch(cmd) {
        case "quit" -> { closing=true; mc.disconnectWithSavingScreen(); }
        case "open" -> {
          mc.gameMode.useItemOn(mc.player,InteractionHand.MAIN_HAND,new BlockHitResult(
              Vec3.atCenterOf(SORT).add(0,0,.5),Direction.SOUTH,SORT,false));
        }
        case "sample" -> {
          if (!(mc.gui.screen() instanceof AdvancedHopperScreen)) throw new AssertionError("smart menu did not open");
          var menu=mc.player.containerMenu;
          mc.gameMode.handleContainerInput(menu.containerId,33,0,ContainerInput.QUICK_MOVE,mc.player);
        }
        case "capture" -> {
          if (!(mc.gui.screen() instanceof AdvancedHopperScreen) || !mc.player.containerMenu.getSlot(5).hasItem())
            throw new AssertionError("sample not synchronized");
          Screenshot.grab(mc.gameDirectory,"smart-hopper.png",mc.gameRenderer.mainRenderTarget(),1,c -> {});
        }
        case "close" -> mc.player.closeContainer();
        default -> {
          busy=true;
          mc.getSingleplayerServer().execute(() -> {
            try {
              server(cmd,mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst());
              write("done.json",request);
            } catch (Throwable e) { write("error.json",e.toString()); }
            finally { busy=false; }
          });
          return;
        }
      }
      write("done.json",request);
    } catch(Throwable e) { write("error.json",e.toString()); }
  }
}
