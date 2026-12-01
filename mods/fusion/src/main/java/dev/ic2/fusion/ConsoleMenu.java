package dev.ic2.fusion;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

public final class ConsoleMenu extends AbstractContainerMenu {
  private final PlantMachine machine;
  private final ServerPlayer viewer;
  public ConsoleReading reading;

  public ConsoleMenu(int id, PlantMachine machine, ServerPlayer viewer) {
    super(Fusion.PANEL.get(), id);
    this.machine = machine;
    this.viewer = viewer;
  }

  static void open(ServerPlayer player, PlantMachine machine) {
    machine.reactor.inspect();
    player.openMenu(
        new SimpleMenuProvider(
            (id, inv, p) -> new ConsoleMenu(id, machine, player),
            machine.getBlockState().getBlock().getName()));
  }

  public boolean stillValid(Player p) {
    return machine == null
        ? p.level().isClientSide()
        : p == viewer
            && machine.stillValid(p)
            && p.mayBuild()
            && p.level().mayInteract(p, machine.getBlockPos());
  }

  public ItemStack quickMoveStack(Player p, int slot) {
    return ItemStack.EMPTY;
  }

  public void broadcastChanges() {
    super.broadcastChanges();
    if (machine == null || viewer.containerMenu != this) return;
    var next = machine.reactor.reading(containerId);
    if (!next.equals(reading)) {
      reading = next;
      PacketDistributor.sendToPlayer(viewer, next);
    }
  }

  public boolean clickMenuButton(Player p, int id) {
    if (machine == null || !stillValid(p)) return false;
    var r = machine.reactor;
    switch (id) {
      case 0 -> r.testRing();
      case 1 -> {
        if (r.active()) return false;
        r.toggle();
      }
      case 2 -> {
        if (r.burning()) r.toggle();
        else return false;
      }
      case 3 -> r.setNextRate();
      case 4 -> r.requestPulse();
      default -> {
        return false;
      }
    }
    broadcastChanges();
    return true;
  }
}
