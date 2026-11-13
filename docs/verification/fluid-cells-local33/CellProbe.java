package cellprobe;

import ic2.core.ContainerBase;
import ic2.core.Ic2Gui;
import ic2.core.block.comp.Fluids;
import ic2.core.block.tileentity.Ic2TileEntity;
import ic2.core.fluid.Ic2FluidStack;
import ic2.core.ref.Ic2Blocks;
import ic2.core.ref.Ic2Items;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@Mod("cell_probe")
public final class CellProbe {
  private static final BlockPos POS = new BlockPos(0, 120, 0);
  private static final boolean RELOAD = Boolean.getBoolean("cellsReload");
  private boolean launched;
  private boolean finished;
  private int lastOpen = -100;
  private int ticks;
  private boolean clicked;
  private boolean initialized;
  private boolean returned;

  public CellProbe() {
    NeoForge.EVENT_BUS.addListener(this::serverTick);
    NeoForge.EVENT_BUS.addListener(this::clientTick);
  }

  private void serverTick(ServerTickEvent.Post event) {
    if (initialized) return;
    var server = event.getServer();
    var player = server.getPlayerList().getPlayers().stream().findFirst().orElse(null);
    if (player == null) return;
    var level = server.overworld();
    try {
      level.getChunkAt(POS);
      if (!RELOAD) {
        ((net.minecraft.world.level.storage.PrimaryLevelData) server.getWorldData()).withConfirmedWarning(true);
        level.setBlock(POS.below(), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 3);
        level.setBlock(new BlockPos(0, 118, -2), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 3);
        player.teleportTo(0.5, 119, -2.0);
        level.setBlock(POS, Ic2Blocks.TANK.defaultBlockState(), 3);
        tank(level).fillMb(Ic2FluidStack.create(net.minecraft.world.level.material.Fluids.WATER, 137), false);
        player.getInventory().setItem(0, new ItemStack(Ic2Items.EMPTY_CELL));
        player.getInventory().setSelectedSlot(1);
      } else if (tank(level).getFluidAmount() != 0) {
        throw new AssertionError("tank withdrawal did not survive reload");
      }
      initialized = true;
    } catch (Throwable failure) {
      initialized = true;
      reportError(failure);
    }
  }

  private static ic2.core.fluid.Ic2FluidTank tank(Level level) {
    return ((Ic2TileEntity) level.getBlockEntity(POS)).getComponent(Fluids.class)
        .getAllTanks().iterator().next();
  }

  private void clientTick(ClientTickEvent.Post event) {
    var mc = Minecraft.getInstance();
    if (finished) return;
    try {
      if (!launched && mc.gui.overlay() == null && mc.gui.screen() instanceof TitleScreen title) {
        launched = true;
        if (RELOAD) {
          mc.createWorldOpenFlows().openWorld("Cell Verification", mc::disconnectWithSavingScreen);
        } else {
          mc.createWorldOpenFlows().createFreshLevel("Cell Verification",
              new LevelSettings("Cell Verification", GameType.SURVIVAL,
                  LevelSettings.DifficultySettings.DEFAULT, true, WorldDataConfiguration.DEFAULT),
              new WorldOptions(42, false, false), WorldPresets::createNormalWorldDimensions, title);
        }
      }
      if (mc.player == null || mc.level == null || mc.level.getBlockEntity(POS) == null) return;
      ticks++;
      if (!(mc.gui.screen() instanceof Ic2Gui<?> gui) || !(mc.player.containerMenu instanceof ContainerBase<?> menu)) {
        if (ticks - lastOpen >= 30) {
          lastOpen = ticks;
          var interaction = mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
              new BlockHitResult(Vec3.atCenterOf(POS), Direction.NORTH, POS, false));
          System.out.println("CellProbe open " + interaction + " at " + mc.player.position());
        }
        return;
      }
      if (ticks % 40 == 0) {
        System.out.println("CellProbe menu=" + menu.getClass() + " slots=" + menu.slots.size()
            + " tank=" + tank(mc.level).getFluidAmount() + " cursor=" + menu.getCarried()
            + " first=" + mc.player.getInventory().getItem(0) + " clicked=" + clicked);
      }
      if (!RELOAD) {
        if (!clicked) {
          // The open packet creates a new menu. Pick up the fixture from the actual inventory slot.
          var emptySlot = menu.slots.stream().filter(slot -> slot.getItem().is(Ic2Items.EMPTY_CELL)).findFirst();
          if (emptySlot.isEmpty()) return;
          click(gui, emptySlot.get().x + 8, emptySlot.get().y + 8);
          if (!menu.getCarried().is(Ic2Items.EMPTY_CELL)) throw new AssertionError("cell not on cursor");
          clickTank(gui);
          clicked = true;
          System.out.println("CellProbe clicked fluid slot");
        }
        var partial = findPartial(mc);
        if (partial.isEmpty() || tank(mc.level).getFluidAmount() != 0) return;
        String tooltip = partial.getTooltipLines(Item.TooltipContext.EMPTY, mc.player, TooltipFlag.NORMAL).toString();
        if (!tooltip.contains("137")) throw new AssertionError("amount absent from tooltip " + tooltip);
        Files.writeString(Path.of("filled.txt"), "137 mB withdrawn through tank GUI and displayed in tooltip\n");
      } else {
        if (!returned) {
          var slot = menu.slots.stream().filter(s -> hasPartial(s.getItem())).findFirst().orElseThrow();
          click(gui, slot.x + 8, slot.y + 8);
          if (!hasPartial(menu.getCarried())) throw new AssertionError("restored cell not on cursor");
          clickTank(gui);
          returned = true;
        }
        if (tank(mc.level).getFluidAmount() != 137 || !findPartial(mc).isEmpty()) return;
        Files.writeString(Path.of("reloaded.txt"), "Saved tank and 137 mB cell restored in fresh JVM. All 137 mB returned through GUI.\n");
      }
      finished = true;
      mc.player.closeContainer();
      mc.disconnectWithSavingScreen();
      mc.stop();
    } catch (Throwable failure) {
      finished = true;
      reportError(failure);
      mc.stop();
    }
  }

  private static void clickTank(Ic2Gui<?> gui) {
    if (!click(gui, 87, 43)) {
      throw new AssertionError("tank slot did not handle the click");
    }
  }

  private static boolean click(Ic2Gui<?> gui, int x, int y) {
    return gui.mouseClicked(new MouseButtonEvent(gui.getX() + x, gui.getY() + y,
        new MouseButtonInfo(1, 0)), false);
  }

  private static ItemStack findPartial(Minecraft mc) {
    return mc.player.getInventory().getNonEquipmentItems().stream()
        .filter(CellProbe::hasPartial).findFirst().orElse(ItemStack.EMPTY);
  }

  private static boolean hasPartial(ItemStack stack) {
    if (!stack.is(Ic2Items.EMPTY_CELL)) return false;
    var contents = Ic2FluidStack.get(stack);
    return contents.hasExactFluid(net.minecraft.world.level.material.Fluids.WATER) && contents.getAmountMb() == 137;
  }

  private static void reportError(Throwable failure) {
    failure.printStackTrace();
    try { Files.writeString(Path.of("error.txt"), failure.toString()); } catch (Exception ignored) {}
  }
}
