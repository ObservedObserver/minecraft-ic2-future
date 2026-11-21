package sorterplaytest;

import ic2.core.block.comp.Energy;
import ic2.core.block.machine.container.ContainerSortingMachine;
import ic2.core.block.machine.gui.GuiSortingMachine;
import ic2.core.block.machine.tileentity.TileEntitySortingMachine;
import ic2.core.ref.Ic2Blocks;
import ic2.core.slot.SlotHologramSlot;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@Mod("sorterplaytest")
public final class SorterPlaytest {
  private static final String WORLD = "Sorter Upgrade";
  private static final String PHASE = System.getProperty("sorterPhase");
  private static final BlockPos POS = new BlockPos(0, 120, 0);
  private boolean launched, initialized, finished;
  private int ticks, inputClicks;
  private volatile boolean ready, screenshot, released;
  private volatile String result;

  public SorterPlaytest() {
    NeoForge.EVENT_BUS.addListener(this::serverTick);
    NeoForge.EVENT_BUS.addListener(this::clientTick);
  }

  private void serverTick(ServerTickEvent.Post event) {
    var server = event.getServer();
    var player = server.getPlayerList().getPlayers().stream().findFirst().orElse(null);
    if (player == null || result != null || finished) return;
    var level = server.overworld();
    try {
      if (!initialized) {
        if (PHASE.equals("legacy")) {
          ((net.minecraft.world.level.storage.PrimaryLevelData) server.getWorldData()).withConfirmedWarning(true);
          for (int x = -2; x <= 2; x++)
            for (int z = -4; z <= 2; z++)
              level.setBlock(new BlockPos(x, 119, z), Blocks.STONE.defaultBlockState(), 3);
          player.teleportTo(0.5, 120, -2.5);
          level.setBlock(POS, Ic2Blocks.SORTING_MACHINE.defaultBlockState(), 3);
          level.setBlock(POS.west(), Blocks.CHEST.defaultBlockState(), 3);
          level.setBlock(POS.east(), Blocks.CHEST.defaultBlockState(), 3);
          level.setBlock(POS.above(), Blocks.BARREL.defaultBlockState(), 3);
          var sorter = (TileEntitySortingMachine) level.getBlockEntity(POS);
          var iron = new ItemStack(Items.IRON_INGOT, 4);
          var source = (ChestBlockEntity) level.getBlockEntity(POS.west());
          source.setItem(0, iron.copy());
          source.setItem(1, new ItemStack(Items.DIRT, 1));
          var output = (BarrelBlockEntity) level.getBlockEntity(POS.above());
          output.setItem(0, new ItemStack(Items.IRON_INGOT, 63));
          for (int slot = 1; slot < output.getContainerSize(); slot++)
            output.setItem(slot, new ItemStack(Items.DIRT, 64));
          sorter.defaultRoute = Direction.EAST;
          sorter.getFilterSlots(Direction.EAST)[2] = new ItemStack(Items.COPPER_INGOT, 2);
          sorter.buffer.put(0, new ItemStack(Items.GOLD_INGOT, 1));
          sorter.setChanged();
          player.getInventory().setItem(0, iron.copy());
          player.getInventory().setSelectedSlot(1);
          result = "{\"phase\":\"legacy\",\"version\":\"local36\",\"d\":\"east\",\"copper_filter\":2,\"buffered_gold\":1}";
        }
        initialized = true;
      }
      if (!ready) return;
      var sorter = (TileEntitySortingMachine) level.getBlockEntity(POS);
      var source = (ChestBlockEntity) level.getBlockEntity(POS.west());
      var emptyOutput = (ChestBlockEntity) level.getBlockEntity(POS.east());
      var output = (BarrelBlockEntity) level.getBlockEntity(POS.above());
      if (sorter.defaultRoute != Direction.WEST || !rule(sorter, Direction.WEST, Items.IRON_INGOT, 4)
          || !rule(sorter, Direction.UP, Items.IRON_INGOT, 4)) return;
      if (!sorter.getFilterSlots(Direction.EAST)[2].is(Items.COPPER_INGOT)
          || sorter.getFilterSlots(Direction.EAST)[2].getCount() != 2)
        throw new AssertionError("legacy sparse filter lost");
      if (PHASE.equals("upgrade") && sorter.getEnergy() == 0)
        sorter.getComponent(Energy.class).addEnergy(1000);
      int iron = 0, gold = 0;
      for (var stack : sorter.buffer) {
        if (stack != null && stack.is(Items.IRON_INGOT)) iron += stack.getCount();
        if (stack != null && stack.is(Items.GOLD_INGOT)) gold += stack.getCount();
      }
      if (!source.getItem(0).isEmpty() || output.getItem(0).getCount() != 64) return;
      if (!source.getItem(1).is(Items.DIRT) || source.getItem(1).getCount() != 1 || !emptyOutput.isEmpty() || gold != 1)
        throw new AssertionError("unlisted items moved or old buffer lost");
      if (!released) {
        if (iron != 3 || sorter.getEnergy() != 980)
          throw new AssertionError("partial batch should save 3 remaining and 980 EU");
        if (PHASE.equals("upgrade")) {
          result = "{\"phase\":\"upgrade\",\"d\":\"west\",\"buffered_iron\":3,\"buffered_gold\":1,\"source_unlisted_dirt\":1,\"iron_sent\":1,\"energy\":980,\"menu_slots\":93,\"ghost_slots\":42}";
        } else {
          output.removeItemNoUpdate(0);
          output.setChanged();
          released = true;
        }
      }
    } catch (Throwable error) { fail(error); }
  }

  private void reloadedTick(ServerTickEvent.Post event) {
    if (!released || result != null || finished) return;
    var level = event.getServer().overworld();
    try {
      var output = (BarrelBlockEntity) level.getBlockEntity(POS.above());
      if (output.getItem(0).getCount() != 3) return;
      var sorter = (TileEntitySortingMachine) level.getBlockEntity(POS);
      if (sorter.getEnergy() != 920) throw new AssertionError("wrong cost for remaining 3 items");
      for (var stack : sorter.buffer)
        if (stack != null && stack.is(Items.IRON_INGOT)) throw new AssertionError("undrained iron");
      result = "{\"phase\":\"restart\",\"d\":\"west\",\"buffered_iron\":0,\"buffered_gold\":1,\"source_unlisted_dirt\":1,\"iron_sent_after_restart\":3,\"energy\":920,\"menu_slots\":93,\"ghost_slots\":42}";
    } catch (Throwable error) { fail(error); }
  }

  private void clientTick(ClientTickEvent.Post event) {
    var mc = Minecraft.getInstance();
    if (finished) return;
    try {
      if (Files.exists(Path.of(PHASE + "-error.txt"))) { finished = true; mc.stop(); return; }
      if (!launched && mc.gui.overlay() == null && mc.gui.screen() instanceof TitleScreen title) {
        launched = true;
        if (PHASE.equals("legacy")) {
          mc.createWorldOpenFlows().createFreshLevel(WORLD,
              new LevelSettings(WORLD, GameType.CREATIVE, LevelSettings.DifficultySettings.DEFAULT,
                  true, WorldDataConfiguration.DEFAULT), new WorldOptions(42, false, false),
              WorldPresets::createNormalWorldDimensions, title);
        } else {
          NeoForge.EVENT_BUS.addListener(this::reloadedTick);
          mc.createWorldOpenFlows().openWorld(WORLD, mc::disconnectWithSavingScreen);
        }
      }
      if (mc.player == null || mc.level == null || mc.level.getBlockEntity(POS) == null) return;
      if (PHASE.equals("legacy")) { if (result != null) quit(mc); return; }
      if (!(mc.gui.screen() instanceof GuiSortingMachine gui)
          || !(mc.player.containerMenu instanceof ContainerSortingMachine menu)) {
        if (++ticks % 15 == 0) mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(POS), Direction.NORTH, POS, false));
        return;
      }
      if (menu.slots.size() != 93 || menu.slots.stream().filter(s -> s instanceof SlotHologramSlot && s.isActive()).count() != 42)
        throw new AssertionError("legacy slot indices or six editable filter rows changed");
      if (PHASE.equals("upgrade") && !ready) {
        if (inputClicks == 0) {
          if (menu.base.defaultRoute != Direction.EAST || !rule(menu.base, Direction.EAST, Items.COPPER_INGOT, 0)) return;
          click(gui, 51, 27 + 20 * Direction.WEST.ordinal());
          inputClicks++;
          return;
        }
        if (menu.base.defaultRoute != Direction.WEST) return;
        var iron = menu.slots.stream().filter(s -> s.index < 36 && s.getItem().is(Items.IRON_INGOT)).findFirst().orElseThrow();
        click(gui, iron.x + 8, iron.y + 8);
        click(gui, 88, 27 + 20 * Direction.WEST.ordinal());
        click(gui, 88, 27 + 20 * Direction.UP.ordinal());
        click(gui, iron.x + 8, iron.y + 8);
        ready = true;
      } else if (PHASE.equals("restart")) {
        ready = menu.base.defaultRoute == Direction.WEST
            && rule(menu.base, Direction.WEST, Items.IRON_INGOT, 4)
            && rule(menu.base, Direction.UP, Items.IRON_INGOT, 4);
      }
      if (result == null || !ready) return;
      if (!screenshot) {
        screenshot = true;
        Screenshot.grab(mc.gameDirectory, PHASE + ".png", mc.gameRenderer.mainRenderTarget(), 1,
            msg -> mc.execute(() -> {
              try { quit(mc); } catch (Exception e) { fail(e); mc.stop(); }
            }));
      }
    } catch (Throwable error) { fail(error); finished = true; mc.stop(); }
  }

  private void quit(Minecraft mc) throws Exception {
    Files.writeString(Path.of(PHASE + ".json"), result + "\n");
    finished = true;
    mc.player.closeContainer();
    mc.disconnectWithSavingScreen();
    mc.stop();
  }

  private static boolean rule(TileEntitySortingMachine sorter, Direction face, net.minecraft.world.item.Item item, int count) {
    var slot = sorter.getFilterSlots(face)[item == Items.COPPER_INGOT ? 2 : 0];
    return slot != null && slot.is(item) && (count == 0 || slot.getCount() == count);
  }

  private static void click(GuiSortingMachine gui, int x, int y) {
    var event = new MouseButtonEvent(gui.getX() + x, gui.getY() + y, new MouseButtonInfo(1, 0));
    gui.mouseClicked(event, false);
    gui.mouseReleased(event);
  }

  private static void fail(Throwable error) {
    error.printStackTrace();
    try { Files.writeString(Path.of(PHASE + "-error.txt"), error.toString()); } catch (Exception ignored) {}
  }
}
