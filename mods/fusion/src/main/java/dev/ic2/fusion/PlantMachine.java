package dev.ic2.fusion;

import ic2.api.energy.EnergyNet;
import ic2.api.energy.tile.*;
import ic2.core.ref.*;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.*;

public class PlantMachine extends BlockEntity implements IEnergySink, WorldlyContainer {
  static final int IN = 0, BOXES = 1, OUT = 2, SHELL = 3;
  private final NonNullList<ItemStack> items = NonNullList.withSize(4, ItemStack.EMPTY);
  public final Reactor reactor;
  private double energy;
  private int concentration, tritium;
  private boolean registered;
  Component status = msg("idle");

  static PlantMachine create(BlockPos pos, BlockState state) {
    return state.is(Fusion.DESK.get())
        ? new FusionConsole(pos, state)
        : new PlantMachine(pos, state);
  }

  PlantMachine(BlockPos pos, BlockState state) {
    super(Fusion.TILE.get(), pos, state);
    reactor = state.is(Fusion.DESK.get()) ? new Reactor(this) : null;
  }

  static net.minecraft.network.chat.MutableComponent msg(String key, Object... values) {
    return Component.translatable("fusion." + key, values);
  }

  Direction front() {
    return getBlockState().getValue(MachineBlock.FRONT);
  }

  ServerLevel world() {
    return (ServerLevel) getLevel();
  }

  private boolean bench() {
    return getBlockState().is(Fusion.BENCH.get());
  }

  int storedEU() {
    return (int) energy;
  }

  boolean powered(int eu) {
    return energy >= eu;
  }

  void spend(int eu) {
    energy -= eu;
    setChanged();
  }

  public int getSinkTier() {
    return 4;
  }

  public boolean acceptsEnergyFrom(IEnergyEmitter from, Direction side) {
    return true;
  }

  public double getDemandedEnergy() {
    return Math.max(0, 262144 - energy);
  }

  public double injectEnergy(Direction side, double amount, double voltage) {
    if (!Double.isFinite(amount) || amount <= 0) return amount;
    double accepted = Math.min(amount, getDemandedEnergy());
    energy += accepted;
    if (reactor != null) reactor.receivedEU += accepted;
    setChanged();
    return amount - accepted;
  }

  private void unregister() {
    if (registered) {
      EnergyNet.instance.removeTile(this);
      registered = false;
    }
  }

  @Override
  public void onChunkUnloaded() {
    unregister();
    if (reactor != null) reactor.unloaded();
    super.onChunkUnloaded();
  }

  @Override
  public void setRemoved() {
    unregister();
    super.setRemoved();
  }

  void tick() {
    if (!registered && EnergyNet.instance != null) {
      EnergyNet.instance.addBlockEntityTile(this);
      registered = true;
    }
    if (reactor != null) {
      reactor.sampleSignal();
      reactor.sampleMeters();
    }
    if (Math.floorMod(level.getGameTime() + worldPosition.asLong(), 10) != 0) return;
    if (reactor != null) reactor.step();
    else if (bench()) prepare();
    else concentrate();
  }

  private void concentrate() {
    var in = PlantTanks.at(level, worldPosition.below());
    var out = PlantTanks.at(level, worldPosition.above());
    if (!PlantTanks.supplies(in, Ic2Fluids.DISTILLED_WATER.still(), 1000)) {
      status = msg("water");
      return;
    }
    if (!PlantTanks.accepts(out, Ic2Fluids.HEAVY_WATER.still(), 100)) {
      status = msg("heavy");
      return;
    }
    if (!powered(160)) {
      status = msg("power", 160);
      return;
    }
    spend(160);
    concentration += 10;
    if (concentration >= 500) {
      in.take(1000);
      out.put(Ic2Fluids.HEAVY_WATER.still(), 100);
      concentration = 0;
    }
    status = msg("concentrating", concentration * 100 / 500);
  }

  private void prepare() {
    if (tritium == 0) {
      if (!getItem(IN).is(Ic2Items.TRITIUM_FUEL_ROD)) {
        status = msg("rod");
        return;
      }
      if (!room(SHELL, Ic2Items.FUEL_ROD)) {
        status = msg("outputs");
        return;
      }
      if (!powered(640)) {
        status = msg("power", 640);
        return;
      }
      spend(640);
      getItem(IN).shrink(1);
      add(SHELL, Ic2Items.FUEL_ROD);
      tritium = 40;
    }
    var tank = PlantTanks.at(level, worldPosition.relative(front().getOpposite()));
    if (!PlantTanks.supplies(tank, Fusion.deuterium(), 100)) {
      status = msg("gas");
      return;
    }
    if (!getItem(BOXES).is(Fusion.EMPTY.get())) {
      status = msg("empty");
      return;
    }
    if (!room(OUT, Fusion.FUEL.get())) {
      status = msg("outputs");
      return;
    }
    if (!powered(320)) {
      status = msg("power", 320);
      return;
    }
    spend(320);
    tank.take(100);
    tritium--;
    getItem(BOXES).shrink(1);
    add(OUT, Fusion.FUEL.get());
    status = msg("packed");
  }

  boolean room(int slot, Item item) {
    var stack = getItem(slot);
    return stack.isEmpty()
        || ItemStack.isSameItemSameComponents(stack, new ItemStack(item))
            && stack.getCount() < stack.getMaxStackSize();
  }

  void add(int slot, Item item) {
    if (getItem(slot).isEmpty()) items.set(slot, new ItemStack(item));
    else getItem(slot).grow(1);
    setChanged();
  }

  void use(Player player, ItemStack hand) {
    if (reactor != null
        && hand.isEmpty()
        && !player.isShiftKeyDown()
        && player instanceof net.minecraft.server.level.ServerPlayer server) {
      ConsoleMenu.open(server, this);
      return;
    }
    if (reactor != null && hand.is(Items.BLAZE_ROD)) {
      reactor.toggle();
    } else if (reactor != null && hand.is(Items.CLOCK)) {
      reactor.requestPulse();
    } else if (reactor != null && hand.is(Items.STICK)) {
      reactor.setNextRate();
    } else if (reactor != null && hand.is(Items.REDSTONE_TORCH)) {
      reactor.testRing();
    } else if (hand.isEmpty() && player.isShiftKeyDown()) {
      for (int slot : new int[] {OUT, SHELL, IN, BOXES}) {
        if (getItem(slot).isEmpty()) continue;
        player
            .getInventory()
            .placeItemBackInInventory(
                removeItemNoUpdate(slot), net.minecraft.util.Prediction.SERVER_ONLY);
        setChanged();
        break;
      }
    } else if (!hand.isEmpty()) {
      for (int slot : new int[] {IN, BOXES}) {
        if (!canPlaceItem(slot, hand)) continue;
        var old = getItem(slot);
        if (!old.isEmpty() && !ItemStack.isSameItemSameComponents(old, hand)) continue;
        int count = Math.min(hand.getCount(), hand.getMaxStackSize() - old.getCount());
        if (count > 0) {
          if (old.isEmpty()) items.set(slot, hand.copyWithCount(count));
          else old.grow(count);
          hand.shrink(count);
          setChanged();
        }
        break;
      }
    }
    player.sendSystemMessage(
        msg("display", getBlockState().getBlock().getName(), (int) energy, status));
    if (reactor != null) player.sendSystemMessage(reactor.readout());
    else if (bench())
      player.sendSystemMessage(
          msg("bench_stock", tritium, getItem(OUT).getCount(), getItem(SHELL).getCount()));
  }

  public int getContainerSize() {
    return items.size();
  }

  public boolean isEmpty() {
    return items.stream().allMatch(ItemStack::isEmpty);
  }

  public ItemStack getItem(int i) {
    return items.get(i);
  }

  public void setItem(int i, ItemStack s) {
    items.set(i, s);
    setChanged();
  }

  public ItemStack removeItem(int i, int n) {
    var s = ContainerHelper.removeItem(items, i, n);
    setChanged();
    return s;
  }

  public ItemStack removeItemNoUpdate(int i) {
    return ContainerHelper.takeItem(items, i);
  }

  public boolean stillValid(Player p) {
    return Container.stillValidBlockEntity(this, p);
  }

  public void clearContent() {
    items.clear();
    setChanged();
  }

  public boolean canPlaceItem(int i, ItemStack s) {
    if (reactor != null) return i == IN && s.is(Fusion.FUEL.get());
    return bench()
        && ((i == IN && s.is(Ic2Items.TRITIUM_FUEL_ROD))
            || (i == BOXES && s.is(Fusion.EMPTY.get())));
  }

  public int[] getSlotsForFace(Direction d) {
    if (d == Direction.DOWN) return new int[] {OUT, SHELL};
    return new int[] {IN, BOXES};
  }

  public boolean canPlaceItemThroughFace(int i, ItemStack s, Direction d) {
    return d != Direction.DOWN && canPlaceItem(i, s);
  }

  public boolean canTakeItemThroughFace(int i, ItemStack s, Direction d) {
    return d == Direction.DOWN && (i == OUT || i == SHELL);
  }

  @Override
  protected void saveAdditional(ValueOutput out) {
    super.saveAdditional(out);
    ContainerHelper.saveAllItems(out, items);
    out.putDouble("EU", energy);
    out.putInt("Concentration", concentration);
    out.putInt("Tritium", tritium);
    if (reactor != null) reactor.save(out);
  }

  @Override
  protected void loadAdditional(ValueInput in) {
    super.loadAdditional(in);
    items.clear();
    ContainerHelper.loadAllItems(in, items);
    energy = Math.clamp(in.getDoubleOr("EU", 0), 0, 262144);
    concentration = Math.clamp(in.getIntOr("Concentration", 0), 0, 499);
    tritium = Math.clamp(in.getIntOr("Tritium", 0), 0, 40);
    if (reactor != null) reactor.load(in);
  }
}
