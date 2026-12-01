package dev.ic2.infrastructure.quarry;

import static dev.ic2.infrastructure.quarry.QuarryStorage.*;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.transfer.item.ResourceHandlerSlot;

public final class QuarryMenu extends AbstractContainerMenu {
  public static final int LINING_MODE = 15, TNT_COUNT = 16, LINING_COUNT = 17, WASTE_PRESETS = 18;
  public static final int NO_EMPTY_SAMPLE = 4;
  public static final Item COBBLESTONE_PRESET = Items.COBBLESTONE;
  public static final Item DEEPSLATE_PRESET = Items.COBBLED_DEEPSLATE;
  public final ContainerData data = new SimpleContainerData(WASTE_PRESETS + 1);
  private final QuarryEntity q;
  private final BlockPos pos;
  public static final int FILTERS = 9, PLAYER_START = SIZE + FILTERS;
  private final SimpleContainer samples = new SimpleContainer(FILTERS);

  public boolean workPage() { return data.get(14) == 0; }
  public boolean outputPage() { return data.get(14) == 1; }
  public boolean supplyPage() { return data.get(14) == 2; }
  public BlockPos controllerPosition() { return pos; }
  private boolean visible(int slot) {
    return isSupply(slot) ? supplyPage() : workPage() && (slot != CORE || data.get(8) == 1);
  }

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
      boolean input = isInput(i);
      int x, y;
      if (isSupply(i)) {
        boolean explosive = isExplosive(i);
        int supplyIndex = i == TNT ? 0 : explosive ? i - TNT_RESERVE + 1 : i - LINING;
        x = 47 + supplyIndex % 9 * 18;
        y = explosive ? 67 : 115 + supplyIndex / 9 * 18;
      } else {
        x = input ? 12 + (i - BATTERY) * 40 : 47 + (i - OUTPUT) % 9 * 18;
        y = input ? 60 : 158 + (i - OUTPUT) / 9 * 18;
      }
      if (q == null)
        addSlot(
            new Slot(client, i, x, y) {
              public boolean isActive() { return visible(index); }
              public boolean mayPlace(ItemStack s) {
                return isActive() && input;
              }
            });
      else
        addSlot(
            new ResourceHandlerSlot(q.storage, q.storage::setStack, i, x, y) {
              public boolean isActive() { return visible(index); }
              public boolean mayPlace(ItemStack s) {
                return isActive() && input && !(index == CORE && q.assembled) && super.mayPlace(s);
              }

              public boolean mayPickup(Player p) {
                return isActive() && q.validMenu(p) && !q.busy && !(index == CORE && q.assembled);
              }
            });
    }
    for (int i = 0; i < FILTERS; i++)
      addSlot(new Slot(samples, i, 47 + i * 18, 146) {
        public boolean isActive() { return outputPage(); }
        public boolean mayPlace(ItemStack s) { return false; }
        public boolean mayPickup(Player p) { return false; }
      });
    addStandardInventorySlots(inv, 47, 250);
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
      data.set(12, q.outputSide);
      data.set(13, q.discardEnabled ? 1 : 0);
      data.set(LINING_MODE, q.liningEnabled ? 1 : 0);
      data.set(TNT_COUNT, q.storage.supplyCount(true));
      data.set(LINING_COUNT, q.storage.supplyCount(false));
      int presets = NO_EMPTY_SAMPLE;
      var cobble = new ItemStack(COBBLESTONE_PRESET);
      var deepslate = new ItemStack(DEEPSLATE_PRESET);
      for (int i = 0; i < FILTERS; i++) {
        var sample = q.discardSample(i);
        samples.setItem(i, sample);
        if (sample.isEmpty()) presets &= ~NO_EMPTY_SAMPLE;
        if (ItemStack.isSameItemSameComponents(sample, cobble)) presets |= 1;
        if (ItemStack.isSameItemSameComponents(sample, deepslate)) presets |= 2;
      }
      data.set(WASTE_PRESETS, presets);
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
    if (id >= 10 && id <= 12) {
      data.set(14, id - 10);
      broadcastChanges();
      return true;
    }
    if (outputPage()) {
      if (id == 7 || id == 8) return toggleWastePreset(id == 7 ? COBBLESTONE_PRESET : DEEPSLATE_PRESET);
      if (id == 4) q.outputSide = (q.outputSide + 1) % 7;
      else if (id == 5) q.discardEnabled = !q.discardEnabled;
      else return false;
      q.changed();
      broadcastChanges();
      return true;
    }
    if (!workPage()) return false;
    if (id == 0) return q.start(p);
    if (id == 1) return q.assemble(p);
    if (id == 6 && !q.running) {
      q.liningEnabled = !q.liningEnabled;
      q.changed();
      broadcastChanges();
      return true;
    }
    if ((id == 2 || id == 3) && !q.running) {
      q.stopY =
          Math.clamp(
              q.stopY + (id == 2 ? -16 : 16), p.level().getMinY(), q.getBlockPos().getY() - 1);
      q.changed();
      return true;
    }
    return false;
  }

  private boolean toggleWastePreset(Item item) {
    var preset = new ItemStack(item);
    boolean removed = false;
    int empty = -1;
    for (int i = 0; i < FILTERS; i++) {
      var sample = q.discardSample(i);
      if (ItemStack.isSameItemSameComponents(sample, preset)) {
        q.setDiscardSample(i, ItemStack.EMPTY);
        removed = true;
      } else if (empty == -1 && sample.isEmpty()) {
        empty = i;
      }
    }
    if (!removed) {
      if (empty == -1) return false;
      q.discardEnabled = true;
      q.setDiscardSample(empty, preset);
    }
    broadcastChanges();
    return true;
  }

  public void clicked(int slot, int button, ContainerInput type, Player p) {
    if (!stillValid(p) || q != null && q.busy) return;
    if (slot >= SIZE && slot < PLAYER_START) {
      if (q != null && outputPage() && type == ContainerInput.PICKUP && (button == 0 || button == 1)) {
        q.setDiscardSample(slot - SIZE, button == 1 ? ItemStack.EMPTY : getCarried());
        broadcastChanges();
      }
      return;
    }
    if (slot >= 0 && slot < SIZE && !visible(slot)) return;
    super.clicked(slot, button, type, p);
  }

  public ItemStack quickMoveStack(Player p, int index) {
    if (!stillValid(p) || index < 0 || index >= slots.size()) return ItemStack.EMPTY;
    var slot = slots.get(index);
    if (!slot.isActive() || !slot.hasItem() || !slot.mayPickup(p)) return ItemStack.EMPTY;
    var stack = slot.getItem();
    var original = stack.copy();
    if (index < SIZE) {
      if (!moveItemStackTo(stack, PLAYER_START, PLAYER_START + 36, true)) return ItemStack.EMPTY;
    } else {
      if (index < PLAYER_START || outputPage()) return ItemStack.EMPTY;
      if (supplyPage()) {
        boolean moved;
        if (stack.is(Items.TNT)) {
          moved = moveItemStackTo(stack, TNT, TNT + 1, false);
          if (!stack.isEmpty()) moved |= moveItemStackTo(stack, TNT_RESERVE, SIZE, false);
        } else {
          moved = moveItemStackTo(stack, LINING, TNT_RESERVE, false);
        }
        if (!moved) return ItemStack.EMPTY;
      } else if (!moveItemStackTo(stack, BATTERY, OUTPUT, false)) return ItemStack.EMPTY;
    }
    if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
    else slot.setChanged();
    slot.onTake(p, stack);
    return original;
  }
}
