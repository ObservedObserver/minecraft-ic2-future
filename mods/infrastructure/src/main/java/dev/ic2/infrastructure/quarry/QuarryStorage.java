package dev.ic2.infrastructure.quarry;

import dev.ic2.infrastructure.Infrastructure;
import ic2.api.item.IElectricItem;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.*;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.storage.*;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.*;

public final class QuarryStorage extends SnapshotJournal<ItemStack[]>
    implements ResourceHandler<ItemResource> {
  public static final int TNT = 0,
      BATTERY = 1,
      WATER = 2,
      COOLING = 3,
      CORE = 4,
      OUTPUT = 5,
      LINING = 32,
      TNT_RESERVE = LINING + 27,
      SIZE = TNT_RESERVE + 8;
  private static final int[] INPUT_PORT = inputSlots(false), COMBINED_PORT = inputSlots(true);

  private static int[] inputSlots(boolean outputs) {
    return java.util.stream.IntStream.range(0, SIZE)
        .filter(slot -> isSupply(slot) || outputs && isOutput(slot)).toArray();
  }

  static boolean isSupply(int slot) {
    return slot == TNT || slot >= LINING;
  }

  static boolean isExplosive(int slot) {
    return slot == TNT || slot >= TNT_RESERVE;
  }

  static boolean isOutput(int slot) {
    return slot >= OUTPUT && slot < LINING;
  }

  static int remaining(ItemStack[] inventory, boolean explosives) {
    int count = explosives ? inventory[TNT].getCount() : 0;
    for (int i = explosives ? TNT_RESERVE : LINING; i < (explosives ? SIZE : TNT_RESERVE); i++)
      count += inventory[i].getCount();
    return count;
  }

  static void spendTnt(ItemStack[] plan, int amount) {
    for (int i = TNT; amount > 0 && i < SIZE; i = i == TNT ? TNT_RESERVE : i + 1) {
      int taken = Math.min(amount, plan[i].getCount());
      plan[i] = plan[i].copyWithCount(plan[i].getCount() - taken);
      amount -= taken;
    }
  }

  static boolean isInput(int slot) {
    return !isOutput(slot);
  }
  private ItemStack[] stacks = empty();
  private final QuarryEntity owner;

  public QuarryStorage(QuarryEntity q) {
    owner = q;
  }

  static ItemStack[] empty() {
    ItemStack[] a = new ItemStack[SIZE];
    Arrays.fill(a, ItemStack.EMPTY);
    return a;
  }

  public ItemStack stack(int i) {
    return stacks[Objects.checkIndex(i, SIZE)].copy();
  }

  int supplyCount(boolean explosives) {
    return remaining(stacks, explosives);
  }

  public int size() {
    return SIZE;
  }

  public ItemResource getResource(int i) {
    return ItemResource.of(stack(i));
  }

  public long getAmountAsLong(int i) {
    return stacks[Objects.checkIndex(i, SIZE)].getCount();
  }

  public long getCapacityAsLong(int i, ItemResource r) {
    return i >= BATTERY && i <= CORE ? 1 : r.isEmpty() ? 64 : Math.min(64, r.getMaxStackSize());
  }

  public boolean isValid(int i, ItemResource r) {
    Objects.checkIndex(i, SIZE);
    if (r.isEmpty()) return false;
    if (isExplosive(i)) return r.is(Items.TNT);
    if (i >= LINING) return !r.is(Items.TNT) && r.toStack().getItem() instanceof BlockItem;
    return switch (i) {
      case BATTERY -> r.toStack().getItem() instanceof IElectricItem;
      case WATER -> r.is(Infrastructure.BORING_WATER.get());
      case COOLING -> r.is(Infrastructure.BORING_COOLING.get());
      case CORE -> owner.controller && r.is(QuarryRegistry.MINER_ITEM.get());
      default -> true;
    };
  }

  public int insert(int i, ItemResource r, int amount, TransactionContext tx) {
    if (amount < 0) throw new IllegalArgumentException();
    if (amount == 0
        || !isValid(i, r)
        || !stacks[i].isEmpty() && !getResource(i).equals(r)
        || owner.busy) return 0;
    if (i == CORE && owner.assembled) return 0;
    int n = Math.min(amount, (int) getCapacityAsLong(i, r) - stacks[i].getCount());
    if (n <= 0) return 0;
    updateSnapshots(tx);
    stacks[i] = r.toStack(stacks[i].getCount() + n);
    return n;
  }

  public int extract(int i, ItemResource r, int amount, TransactionContext tx) {
    Objects.checkIndex(i, SIZE);
    if (amount < 0) throw new IllegalArgumentException();
    if (owner.busy
        || i == CORE && owner.assembled
        || amount == 0
        || r.isEmpty()
        || !getResource(i).equals(r)) return 0;
    int n = Math.min(amount, stacks[i].getCount());
    if (n > 0) {
      updateSnapshots(tx);
      stacks[i] = stacks[i].copyWithCount(stacks[i].getCount() - n);
    }
    return n;
  }

  public void setStack(int i, ItemResource r, int n) {
    if (owner.busy || i == CORE && owner.assembled) return;
    if (n < 0 || n > getCapacityAsLong(i, r) || n > 0 && !isValid(i, r)) return;
    try (var tx = Transaction.openRoot()) {
      updateSnapshots(tx);
      stacks[i] = r.toStack(n);
      tx.commit();
    }
  }

  protected ItemStack[] createSnapshot() {
    return Arrays.stream(stacks).map(ItemStack::copy).toArray(ItemStack[]::new);
  }

  protected void revertToSnapshot(ItemStack[] s) {
    stacks = s;
  }

  protected void onRootCommit(ItemStack[] before) {
    owner.changed();
  }

  public ItemStack[] snapshot() {
    return createSnapshot();
  }

  public boolean matches(ItemStack[] copy) {
    for (int i = 0; i < SIZE; i++) if (!ItemStack.matches(stacks[i], copy[i])) return false;
    return true;
  }

  public void replace(ItemStack[] copy) {
    stacks = Arrays.stream(copy).map(ItemStack::copy).toArray(ItemStack[]::new);
    owner.changed();
  }

  public boolean insertDrops(ItemStack[] plan, List<ItemStack> drops) {
    for (var drop : drops) {
      if (owner.discards(drop)) continue;
      var remaining = drop.copy();
      for (int pass = 0; pass < 2; pass++)
        for (int i = OUTPUT; i < LINING && !remaining.isEmpty(); i++) {
          var s = plan[i];
          if (pass == 0
              ? s.isEmpty() || !ItemStack.isSameItemSameComponents(s, remaining)
              : !s.isEmpty()) continue;
          int n =
              Math.min(
                  remaining.getCount(), Math.min(64, remaining.getMaxStackSize()) - s.getCount());
          if (n > 0) {
            plan[i] = remaining.copyWithCount(s.getCount() + n);
            remaining.shrink(n);
          }
        }
      if (!remaining.isEmpty()) return false;
    }
    return true;
  }

  ResourceHandler<ItemResource> outputPort() {
    return new ResourceHandler<>() {
      public int size() { return LINING - OUTPUT; }
      private int slot(int i) { return OUTPUT + Objects.checkIndex(i, size()); }
      public ItemResource getResource(int i) { return QuarryStorage.this.getResource(slot(i)); }
      public long getAmountAsLong(int i) { return QuarryStorage.this.getAmountAsLong(slot(i)); }
      public long getCapacityAsLong(int i, ItemResource r) { return 64; }
      public boolean isValid(int i, ItemResource r) { return false; }
      public int insert(int i, ItemResource r, int n, TransactionContext t) { return 0; }
      public int extract(int i, ItemResource r, int n, TransactionContext t) {
        int s = slot(i);
        if (n < 0) throw new IllegalArgumentException();
        if (n == 0 || r.isEmpty() || !getResource(i).equals(r)) return 0;
        int taken = Math.min(n, stacks[s].getCount());
        if (taken > 0) {
          updateSnapshots(t);
          stacks[s] = stacks[s].copyWithCount(stacks[s].getCount() - taken);
        }
        return taken;
      }
    };
  }

  private static final int[] OUTPUT_PORT = java.util.stream.IntStream.range(OUTPUT, LINING).toArray();

  public ResourceHandler<ItemResource> port(Direction side) {
    int[] slots = side == Direction.DOWN ? OUTPUT_PORT : side == null ? COMBINED_PORT : INPUT_PORT;
    return new ResourceHandler<>() {
      private int slot(int i) {
        return slots[Objects.checkIndex(i, slots.length)];
      }

      public int size() {
        return slots.length;
      }

      public ItemResource getResource(int i) {
        return QuarryStorage.this.getResource(slot(i));
      }

      public long getAmountAsLong(int i) {
        return QuarryStorage.this.getAmountAsLong(slot(i));
      }

      public long getCapacityAsLong(int i, ItemResource r) {
        return QuarryStorage.this.getCapacityAsLong(slot(i), r);
      }

      public boolean isValid(int i, ItemResource r) {
        int target = slot(i);
        if (!isSupply(target) || !QuarryStorage.this.isValid(target, r)) return false;
        return isExplosive(target) || QuarryLining.isSeal(
            ((BlockItem) r.toStack().getItem()).getBlock().defaultBlockState(),
            EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
      }

      public int insert(int i, ItemResource r, int n, TransactionContext t) {
        return isValid(i, r) ? QuarryStorage.this.insert(slot(i), r, n, t) : 0;
      }

      public int extract(int i, ItemResource r, int n, TransactionContext t) {
        return isOutput(slot(i)) ? QuarryStorage.this.extract(slot(i), r, n, t) : 0;
      }
    };
  }

  public void save(ValueOutput out) {
    for (int i = 0; i < SIZE; i++)
      if (!stacks[i].isEmpty()) out.store("Slot" + i, ItemStack.CODEC, stacks[i]);
  }

  public void load(ValueInput in) {
    stacks = empty();
    for (int i = 0; i < SIZE; i++)
      stacks[i] = in.read("Slot" + i, ItemStack.CODEC).orElse(ItemStack.EMPTY);
  }
}
