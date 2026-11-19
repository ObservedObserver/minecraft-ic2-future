package dev.ic2.infrastructure.hopper;

import java.util.Arrays;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.*;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.*;

/** Only the five cargo slots are exposed to automation. Counts and quotas roll back together. */
final class HopperCargo extends SnapshotJournal<HopperCargo.Snapshot> implements ResourceHandler<ItemResource> {
  static final int SIZE = 5, BATCH = 8, PERIOD = 4;
  private final AdvancedHopper owner;
  private ItemResource[] kinds = new ItemResource[SIZE];
  private int[] counts = new int[SIZE], fresh = new int[SIZE];
  private long round = Long.MIN_VALUE;
  private int received, sent;

  HopperCargo(AdvancedHopper owner) {
    this.owner = owner;
    Arrays.fill(kinds, ItemResource.EMPTY);
  }

  private void refresh() {
    long now = owner.getLevel().getGameTime() / PERIOD;
    if (round != now) {
      round = now;
      received = sent = 0;
      Arrays.fill(fresh, 0);
    }
  }

  int receiveRoom() { refresh(); return BATCH - received; }
  int available(int slot) {
    refresh();
    return Math.min(BATCH - sent, counts[slot] - fresh[slot]);
  }

  public int size() { return SIZE; }
  public ItemResource getResource(int slot) { return kinds[slot]; }
  public long getAmountAsLong(int slot) { return counts[slot]; }
  public long getCapacityAsLong(int slot, ItemResource r) { return r.isEmpty() ? 64 : r.getMaxStackSize(); }
  public boolean isValid(int slot, ItemResource r) { return owner.accepts(r); }

  public int insert(int slot, ItemResource r, int amount, TransactionContext tx) {
    if (amount < 0) throw new IllegalArgumentException();
    if (!owner.enabled() || !owner.accepts(r) || counts[slot] != 0 && !r.equals(kinds[slot])) return 0;
    int n = Math.min(amount, Math.min(receiveRoom(), r.getMaxStackSize() - counts[slot]));
    if (n <= 0) return 0;
    updateSnapshots(tx);
    kinds[slot] = r;
    counts[slot] += n;
    fresh[slot] += n;
    received += n;
    return n;
  }

  public int extract(int slot, ItemResource r, int amount, TransactionContext tx) {
    if (!r.equals(kinds[slot]) || owner.reserved(r)) return 0;
    return take(slot, amount, tx);
  }

  // Used after the owning hopper has selected the legal destination for this slot.
  int take(int slot, int amount, TransactionContext tx) {
    if (amount < 0) throw new IllegalArgumentException();
    int n = Math.min(amount, available(slot));
    if (n <= 0) return 0;
    updateSnapshots(tx);
    counts[slot] -= n;
    sent += n;
    if (counts[slot] == 0) kinds[slot] = ItemResource.EMPTY;
    return n;
  }

  void setFromMenu(int slot, ItemResource r, int n) {
    refresh();
    kinds[slot] = n == 0 ? ItemResource.EMPTY : r;
    counts[slot] = fresh[slot] = n;
    owner.inventoryChanged();
  }

  boolean hasRoom() {
    for (int i = 0; i < SIZE; i++)
      if (counts[i] == 0 || counts[i] < kinds[i].getMaxStackSize()) return true;
    return false;
  }

  int signal() {
    float fullness = 0;
    for (int i = 0; i < SIZE; i++)
      if (counts[i] > 0) fullness += (float) counts[i] / kinds[i].getMaxStackSize();
    return fullness == 0 ? 0 : 1 + (int)(14 * fullness / SIZE);
  }

  ItemStack stack(int slot) { return kinds[slot].toStack(counts[slot]); }

  void save(ValueOutput out) {
    for (int i = 0; i < SIZE; i++)
      if (counts[i] != 0) out.store("Cargo" + i, ItemStack.CODEC, stack(i));
  }

  void load(ValueInput in) {
    for (int i = 0; i < SIZE; i++) {
      var stack = in.read("Cargo" + i, ItemStack.CODEC).orElse(ItemStack.EMPTY);
      kinds[i] = ItemResource.of(stack);
      counts[i] = stack.getCount();
    }
    round = Long.MIN_VALUE;
  }

  record Snapshot(ItemResource[] kinds, int[] counts, int[] fresh, int received, int sent) {}
  protected Snapshot createSnapshot() {
    return new Snapshot(kinds.clone(), counts.clone(), fresh.clone(), received, sent);
  }
  protected void revertToSnapshot(Snapshot s) {
    kinds = s.kinds; counts = s.counts; fresh = s.fresh;
    received = s.received; sent = s.sent;
  }
  protected void onRootCommit(Snapshot ignored) { owner.inventoryChanged(); }
}
