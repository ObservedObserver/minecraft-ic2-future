package dev.ic2.infrastructure.hopper;

import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.MenuProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.*;
import net.neoforged.neoforge.capabilities.*;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

public final class AdvancedHopper extends BlockEntity implements MenuProvider {
  final HopperCargo cargo = new HopperCargo(this);
  private final boolean smart;
  final SimpleContainer sample = new SimpleContainer(1) {
    @Override public void setChanged() { super.setChanged(); inventoryChanged(); }
    @Override public int getMaxStackSize() { return 1; }
  };
  private final BlockPos above, below;
  private final int phase;
  private int retry = 1, sourceSlot, sendSlot, lastSignal;
  private boolean working;
  private BlockCapabilityCache<ResourceHandler<ItemResource>, Direction> intake, outlet;

  public AdvancedHopper(BlockPos pos, BlockState state) {
    super(HopperRegistry.TILE.get(), pos, state);
    above = pos.above();
    below = pos.below();
    phase = (int) Mth.getSeed(pos);
    smart = ((AdvancedHopperBlock)state.getBlock()).smart;
  }

  @Override public Component getDisplayName() {
    return getBlockState().getBlock().getName();
  }

  @Override public AdvancedHopperMenu createMenu(int id, Inventory inv,
      Player player) {
    return new AdvancedHopperMenu(id, inv, this, smart);
  }

  boolean enabled() { return getBlockState().getValue(HopperBlock.ENABLED); }
  boolean accepts(ItemResource r) {
    return !r.isEmpty() && (!smart || r.is(sample.getItem(0).getItem()));
  }
  private Direction facing() { return getBlockState().getValue(HopperBlock.FACING); }

  private AdvancedHopper sorter() {
    if (facing() == Direction.DOWN || !level.getBlockState(below).is(HopperRegistry.SMART.get())) return null;
    return level.getBlockEntity(below) instanceof AdvancedHopper h ? h : null;
  }

  boolean reserved(ItemResource r) {
    var sorter = sorter();
    return sorter != null && sorter.accepts(r);
  }

  @Override public void onLoad() { super.onLoad(); wake(); }

  void wake() {
    if (!(level instanceof ServerLevel server) || working || isRemoved() || !enabled()) return;
    retry = 1;
    schedule(server, 1);
  }

  private void schedule(ServerLevel world, int rounds) {
    long now = world.getGameTime();
    int interval = rounds * HopperCargo.PERIOD;
    int delay = 1 + Math.floorMod(phase - now - 1, interval);
    world.scheduleTick(worldPosition, getBlockState().getBlock(), delay);
  }

  void inventoryChanged() {
    if (!(level instanceof ServerLevel server)) return;
    int signal = signal();
    if (signal != lastSignal) {
      lastSignal = signal;
      setChanged();
    } else server.blockEntityChanged(worldPosition);
    wake();
  }
  int signal() { return cargo.signal(); }

  void work(ServerLevel world) {
    working = true;
    try {
      int before = signal();
      int moved = before > 0 ? dispatch(world) : 0;
      // Other advanced hoppers feed the line by pushing. Empty stretches have no work to schedule.
      var top = world.getBlockState(above);
      boolean poll = (!smart || !sample.isEmpty()) && !top.isAir()
          && !(top.getBlock() instanceof AdvancedHopperBlock
               && (smart || top.getValue(HopperBlock.FACING) == Direction.DOWN));
      if (poll && cargo.hasRoom() && cargo.receiveRoom() > 0) {
        if (intake == null)
          intake = BlockCapabilityCache.create(Capabilities.Item.BLOCK, world, above, Direction.DOWN);
        var source = intake.getCapability();
        if (source != null) moved += pull(source);
        // Blocks can expose a capability after placement, even without a block-state change.
        else poll = top.hasBlockEntity();
      }
      if (poll || signal() > 0) {
        // Freshly arrived stock is eligible next round, even if it was the only stock in this pass.
        retry = moved > 0 || cargo.receiveRoom() < HopperCargo.BATCH ? 1 : Math.min(8, retry * 2);
        schedule(world, retry);
      }
    } finally { working = false; }
  }

  private int dispatch(ServerLevel world) {
    var sorter = sorter();
    Direction side = facing();
    var target = worldPosition.relative(side);
    ResourceHandler<ItemResource> forward = null;
    if (world.shouldTickBlocksAt(ChunkPos.pack(target))) {
      if (outlet == null || outlet.context() != side.getOpposite())
        outlet = BlockCapabilityCache.create(Capabilities.Item.BLOCK, world, target, side.getOpposite());
      forward = outlet.getCapability();
    }
    int moved = 0, start = sendSlot;
    for (int offset = 0; offset < HopperCargo.SIZE; offset++) {
      int i = (start + offset) % HopperCargo.SIZE;
      int limit = cargo.available(i);
      if (limit <= 0) continue;
      var r = cargo.getResource(i);
      ResourceHandler<ItemResource> dest = forward;
      if (sorter != null && sorter.accepts(r)) {
        if (!sorter.enabled() || sorter.lastSignal == 15 || sorter.cargo.receiveRoom() == 0) continue;
        dest = sorter.cargo;
      }
      if (dest == null) continue;
      try (var tx = Transaction.openRoot()) {
        int n = dest.insert(r, limit, tx);
        if (n > 0 && cargo.take(i, n, tx) == n) {
          tx.commit();
          moved += n;
          sendSlot = (i + 1) % HopperCargo.SIZE;
        }
      }
    }
    return moved;
  }

  private int pull(ResourceHandler<ItemResource> source) {
    int moved = 0, size = source.size();
    for (int visits = 0; visits < Math.min(32, size) && cargo.receiveRoom() > 0; visits++) {
      int i = sourceSlot % size;
      sourceSlot = (i + 1) % size;
      var r = source.getResource(i);
      if (!accepts(r)) continue;
      try (var tx = Transaction.openRoot()) {
        int limit = Math.min(source.getAmountAsInt(i), cargo.receiveRoom());
        try (var probe = Transaction.open(tx)) { limit = source.extract(i, r, limit, probe); }
        int n = cargo.insert(r, limit, tx);
        if (n > 0 && source.extract(i, r, n, tx) == n) {
          tx.commit();
          moved += n;
        }
      }
    }
    return moved;
  }

  void collect(ItemEntity item) {
    if (cargo.receiveRoom() == 0 || !cargo.hasRoom()) return;
    var stack = item.getItem();
    var r = ItemResource.of(stack);
    if (!accepts(r)) return;
    try (var tx = Transaction.openRoot()) {
      int n = cargo.insert(r, stack.getCount(), tx);
      if (n == 0) return;
      tx.commit();
      if (n == stack.getCount()) item.discard();
      else item.setItem(stack.copyWithCount(stack.getCount() - n));
    }
  }

  @Override protected void saveAdditional(ValueOutput out) {
    super.saveAdditional(out);
    cargo.save(out);
    if (!sample.isEmpty()) out.store("Sample", ItemStack.CODEC, sample.getItem(0));
  }

  @Override protected void loadAdditional(ValueInput in) {
    super.loadAdditional(in);
    cargo.load(in);
    if (smart) sample.setItem(0, in.read("Sample", ItemStack.CODEC).orElse(ItemStack.EMPTY));
    lastSignal = signal();
  }

  @Override public void preRemoveSideEffects(BlockPos pos, BlockState state) {
    if (level instanceof ServerLevel) {
      for (int i = 0; i < HopperCargo.SIZE; i++) Block.popResource(level, pos, cargo.stack(i));
      Block.popResource(level, pos, sample.getItem(0));
    }
    super.preRemoveSideEffects(pos, state);
  }
}
