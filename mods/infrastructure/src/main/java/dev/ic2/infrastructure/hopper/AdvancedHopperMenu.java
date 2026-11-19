package dev.ic2.infrastructure.hopper;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.item.ResourceHandlerSlot;

public final class AdvancedHopperMenu extends AbstractContainerMenu {
  final boolean smart;
  private final AdvancedHopper hopper;
  public AdvancedHopperMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
    this(id, inv, null, buf.readBoolean());
  }
  AdvancedHopperMenu(int id, Inventory inv, AdvancedHopper hopper, boolean smart) {
    super(HopperRegistry.MENU.get(), id);
    this.hopper = hopper;
    this.smart = smart;
    var client = new SimpleContainer(6);
    for (int i = 0; i < HopperCargo.SIZE; i++) {
      int x = 8 + 18 * i;
      if (hopper == null) addSlot(new Slot(client, i, x, 31));
      else addSlot(new ResourceHandlerSlot(hopper.cargo, hopper.cargo::setFromMenu, i, x, 31) {
        @Override public boolean mayPickup(Player p) { return true; }
      });
    }
    if (smart)
      addSlot(new Slot(hopper == null ? client : hopper.sample, hopper == null ? 5 : 0, 145, 31) {
        @Override public int getMaxStackSize() { return 1; }
      });
    addStandardInventorySlots(inv, 8, 74);
  }
  public boolean stillValid(Player p) {
    return hopper == null || net.minecraft.world.Container.stillValidBlockEntity(hopper, p);
  }
  @Override public ItemStack quickMoveStack(Player player, int index) {
    Slot slot = getSlot(index);
    var original = slot.getItem();
    if (original.isEmpty()) return ItemStack.EMPTY;
    var moving = original.copy();
    int playerStart = smart ? 6 : 5;
    boolean fillingSample = index >= playerStart && smart && !getSlot(5).hasItem();
    boolean moved;
    if (fillingSample) moved = moveItemStackTo(moving, 5, 6, false);
    else if (index < playerStart) moved = moveItemStackTo(moving, playerStart, slots.size(), true);
    else moved = moveItemStackTo(moving, 0, 5, false);
    if (!moved) return ItemStack.EMPTY;
    slot.setByPlayer(moving);
    // Vanilla repeats QUICK_MOVE while the returned item still matches the source.
    return fillingSample ? ItemStack.EMPTY : original;
  }
}
