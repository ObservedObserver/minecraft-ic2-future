package dev.ic2.infrastructure.quarry;

import static dev.ic2.infrastructure.quarry.QuarryStorage.*;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.item.ResourceHandlerSlot;

public final class QuarryMenu extends AbstractContainerMenu {
  public final ContainerData data = new SimpleContainerData(12);
  private final QuarryEntity q;
  private final BlockPos pos;

  public QuarryMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
    this(id, inv, buf.readBlockPos(), null);
  }

  public QuarryMenu(int id, Inventory inv, BlockPos p, QuarryEntity q) {
    super(QuarryRegistry.MENU.get(), id);
    this.q = q;
    pos = p;
    var client = new SimpleContainer(SIZE);
    for (int i = 0; i < SIZE; i++) {
      final int index = i;
      int x = i < OUTPUT ? 8 + i * 34 : 8 + (i - OUTPUT) % 9 * 18,
          y = i < OUTPUT ? 45 : 105 + (i - OUTPUT) / 9 * 18;
      if (q == null)
        addSlot(
            new Slot(client, i, x, y) {
              public boolean mayPlace(ItemStack s) {
                return index < OUTPUT;
              }
            });
      else
        addSlot(
            new ResourceHandlerSlot(q.storage, q.storage::setStack, i, x, y) {
              public boolean mayPlace(ItemStack s) {
                return index < OUTPUT && !(index == CORE && q.assembled) && super.mayPlace(s);
              }

              public boolean mayPickup(Player p) {
                return q.validMenu(p) && !q.busy && !(index == CORE && q.assembled);
              }
            });
    }
    addStandardInventorySlots(inv, 8, 193);
    addDataSlots(data);
    broadcastChanges();
  }

  public static void open(Player p, QuarryEntity q) {
    if (p instanceof ServerPlayer s)
      s.openMenu(
          new SimpleMenuProvider(
              (id, inv, player) -> new QuarryMenu(id, inv, q.getBlockPos(), q),
              Component.translatable(
                  q.controller
                      ? "block.ic2_infrastructure.quarry_controller"
                      : "block.ic2_infrastructure.blast_miner")),
          buf -> buf.writeBlockPos(q.getBlockPos()));
  }

  public boolean stillValid(Player p) {
    return p.level().isClientSide() || q != null && q.validMenu(p);
  }

  public void broadcastChanges() {
    if (q != null) {
      data.set(0, ((int) q.energy) & 65535);
      data.set(11, ((int) q.energy) >>> 16);
      data.set(1, q.credits);
      data.set(2, Math.max(0, QuarryEntity.STATUSES.indexOf(q.status)));
      data.set(3, q.running ? 1 : 0);
      data.set(4, q.width);
      data.set(5, q.depth);
      data.set(6, q.workY);
      data.set(7, q.stopY);
      data.set(8, q.controller ? 1 : 0);
      data.set(9, q.assembled ? 1 : 0);
      data.set(10, q.cellX + q.cellZ * q.width);
    }
    super.broadcastChanges();
  }

  public boolean clickMenuButton(Player p, int id) {
    if (q == null || !stillValid(p) || q.busy) return false;
    if (id == 0) return q.start(p);
    if (id == 1) return q.assemble(p);
    if ((id == 2 || id == 3) && !q.running) {
      q.stopY =
          Math.clamp(
              q.stopY + (id == 2 ? -16 : 16), p.level().getMinY(), q.getBlockPos().getY() - 1);
      q.changed();
      return true;
    }
    return false;
  }

  public ItemStack quickMoveStack(Player p, int index) {
    if (!stillValid(p) || index < 0 || index >= slots.size()) return ItemStack.EMPTY;
    var slot = slots.get(index);
    if (!slot.hasItem() || !slot.mayPickup(p)) return ItemStack.EMPTY;
    var stack = slot.getItem();
    var original = stack.copy();
    if (index < SIZE) {
      if (!moveItemStackTo(stack, SIZE, SIZE + 36, true)) return ItemStack.EMPTY;
    } else {
      boolean moved = false;
      for (int i = 0; i < OUTPUT; i++)
        if (slots.get(i).mayPlace(stack) && moveItemStackTo(stack, i, i + 1, false)) {
          moved = true;
          break;
        }
      if (!moved) return ItemStack.EMPTY;
    }
    if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
    else slot.setChanged();
    slot.onTake(p, stack);
    return original;
  }
}
