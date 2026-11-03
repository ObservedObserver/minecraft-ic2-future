package ic2.core.block.wireless;

import ic2.api.energy.EnergyNet;
import ic2.api.energy.tile.*;
import ic2.api.network.INetworkClientTileEntityEventListener;
import ic2.core.ContainerBase;
import ic2.core.IHasGui;
import ic2.core.block.invslot.InvSlot;
import ic2.core.block.tileentity.Ic2TileEntityBlock;
import ic2.core.block.tileentity.TileEntityInventory;
import ic2.core.network.GrowingBuffer;
import ic2.core.ref.Ic2BlockEntities;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public final class TileEntityWirelessPower extends TileEntityInventory
    implements IEnergySink, IEnergySource, IHasGui, INetworkClientTileEntityEventListener {
  public static final double CAPACITY = 8192;
  public final InvSlot coreSlot;
  public Mode mode = Mode.TX;
  public boolean enabled = true;
  public boolean chunkLoading;
  private boolean loadingRegistered;
  public double stored;
  public double sent, received, lost, totalLoss;
  public String status = "unpaired";
  public String upstreamDisplay = "—", downstreamDisplay = "—";
  public String upstreamStatus = "unpaired", downstreamStatus = "unpaired";
  public String displayStatus = "unpaired";
  public String upstreamVisualStatus = "unpaired", downstreamVisualStatus = "unpaired";
  private final WirelessActivity inputActivity = new WirelessActivity();
  private final WirelessActivity outputActivity = new WirelessActivity();
  private final WirelessActivity localActivity = new WirelessActivity();
  public double upstreamDistance, downstreamDistance;
  public int range;
  public double throughput, lossRatio;
  private String identity = UUID.randomUUID().toString();
  private String owner = "";
  WirelessConnections.Link upstream, downstream;
  private WirelessTier registeredTier = WirelessTier.NONE;
  private Mode registeredMode;
  private boolean gridRegistered;
  private long outputTick = Long.MIN_VALUE;
  private double drawnThisTick;
  private long clearArmedUntil = Long.MIN_VALUE;

  public TileEntityWirelessPower(BlockPos pos, BlockState state) {
    super(Ic2BlockEntities.WIRELESS_POWER_COIL, pos, state);
    coreSlot =
        new InvSlot(this, "core", InvSlot.Access.NONE, 1) {
          @Override
          public boolean accepts(ItemStack stack) {
            return WirelessTier.of(stack) != WirelessTier.NONE;
          }
        };
    coreSlot.setStackSizeLimit(1);
  }

  @Override
  protected net.minecraft.world.InteractionResult onActivated(
      Player player,
      net.minecraft.world.InteractionHand hand,
      Direction side,
      net.minecraft.world.phys.Vec3 hit) {
    // Let the pairing tool reach Item.useOn instead of consuming the click by opening the menu.
    if (player.getItemInHand(hand).is(ic2.core.ref.Ic2Items.FREQUENCY_TRANSMITTER))
      return net.minecraft.world.InteractionResult.PASS;
    if (!canConfigure(player)) return net.minecraft.world.InteractionResult.FAIL;
    return super.onActivated(player, hand, side, hit);
  }

  public WirelessTier tier() {
    return WirelessTier.of(coreSlot.get());
  }

  public String identity() {
    return identity;
  }

  public boolean canConfigure(Player player) {
    return level != null
        && !player.isSpectator()
        && player.mayBuild()
        && level.mayInteract(player, worldPosition)
        && (owner.isEmpty() || owner.equals(player.getUUID().toString()));
  }

  @Override
  public boolean stillValid(Player player) {
    return super.stillValid(player) && canConfigure(player);
  }

  public boolean isTicking(ServerLevel world) {
    return !isRemoved()
        && level == world
        && world.hasChunkAt(worldPosition)
        && world.shouldTickBlocksAt(net.minecraft.world.level.ChunkPos.pack(worldPosition))
        && world.getBlockEntity(worldPosition) == this;
  }

  private boolean running() {
    return enabled && tier() != WirelessTier.NONE && !level.hasNeighborSignal(worldPosition);
  }

  @Override
  protected void onLoaded() {
    super.onLoaded();
    if (!level.isClientSide()) {
      WirelessConnections.get((ServerLevel) level).register(this);
      configureGrid();
      updateChunkLoading();
      WirelessPowerNetwork.add(this);
      setChanged();
    }
  }

  @Override
  protected void onUnloaded() {
    inputActivity.clear();
    outputActivity.clear();
    localActivity.clear();
    if (!level.isClientSide()) {
      WirelessPowerNetwork.remove(this);
      if (gridRegistered) EnergyNet.instance.removeTile(this);
      gridRegistered = false;
    }
    super.onUnloaded();
  }

  private void configureGrid() {
    WirelessTier now = tier();
    if (gridRegistered && (now != registeredTier || mode != registeredMode)) {
      EnergyNet.instance.removeTile(this);
      gridRegistered = false;
    }
    registeredTier = now;
    registeredMode = mode;
    if (!gridRegistered && now != WirelessTier.NONE) {
      EnergyNet.instance.addBlockEntityTile(this);
      gridRegistered = true;
    }
    var state =
        getBlockState()
            .setValue(Ic2TileEntityBlock.WIRELESS_CORE, now)
            .setValue(Ic2TileEntityBlock.WIRELESS_MODE, mode);
    if (state != getBlockState()) {
      level.setBlock(worldPosition, state, 3);
      setChanged();
    }
    range = now.range();
    throughput = now.throughput();
    lossRatio = now.loss();
  }

  @Override
  protected void updateEntityServer() {
    super.updateEntityServer();
    configureGrid();
    updateChunkLoading();
  }

  public void setChunkLoading(boolean value) {
    if (!(level instanceof ServerLevel)) return;
    chunkLoading = value;
    updateChunkLoading();
    setChanged();
  }

  private void updateChunkLoading() {
    if (!(level instanceof ServerLevel server) || chunkLoading == loadingRegistered) return;
    if (chunkLoading) {
      ic2.core.ChunkLoaderLogic.updateChunkLoader(
          server,
          worldPosition,
          new it.unimi.dsi.fastutil.longs.LongOpenHashSet(
              new long[] {net.minecraft.world.level.ChunkPos.pack(worldPosition)}));
    } else {
      ic2.core.ChunkLoaderLogic.removeChunkLoader(server, worldPosition);
    }
    loadingRegistered = chunkLoading;
  }

  public boolean sendsWireless() {
    return mode != Mode.RX;
  }

  public boolean receivesWireless() {
    return mode != Mode.TX;
  }

  private String pauseReason() {
    return !enabled
        ? "disabled"
        : tier() == WirelessTier.NONE
            ? "no_core"
            : level.hasNeighborSignal(worldPosition) ? "redstone" : "";
  }

  public void beginWirelessTick() {
    WirelessConnections.get((ServerLevel) level).register(this);
    sent = received = lost = 0;
    String pause = pauseReason();
    upstreamStatus = !pause.isEmpty() ? pause : upstream == null ? "unpaired" : "offline";
    downstreamStatus = !pause.isEmpty() ? pause : downstream == null ? "unpaired" : "offline";
    status = !pause.isEmpty() ? pause : "unpaired";
  }

  public void finishWirelessTick() {
    boolean localOutput = outputTick == level.getGameTime() && drawnThisTick > 0;
    status =
        sent > 0 || received > 0 || localOutput
            ? "transmitting"
            : mode == Mode.RX ? upstreamStatus : downstreamStatus;
    long now = level.getGameTime();
    inputActivity.update(
        upstream == null ? "" : upstream.token(), upstreamStatus, received > 0, now);
    outputActivity.update(
        downstream == null ? "" : downstream.token(), downstreamStatus, sent > 0, now);
    upstreamVisualStatus = inputActivity.display(upstreamStatus, now);
    downstreamVisualStatus = outputActivity.display(downstreamStatus, now);
    localActivity.update("local", running() ? "no_energy" : pauseReason(), localOutput, now);
    boolean active =
        inputActivity.active(now) || outputActivity.active(now) || localActivity.active(now);
    displayStatus = active ? "supplying" : status;
    if (level instanceof ServerLevel server && isTicking(server)) setActive(active);
  }

  public WirelessBeamPayload.Beam visualBeam() {
    if (downstream == null || !WirelessActivity.available(downstreamStatus)) return null;
    return new WirelessBeamPayload.Beam(
        worldPosition, downstream.pos(), tier().ordinal(), outputActivity.age(level.getGameTime()));
  }

  // Also used by single-hop regression fixtures. Production always supplies the whole tick
  // snapshot.
  public void transfer() {
    if (!(level instanceof ServerLevel server)) return;
    var snapshots = new HashMap<TileEntityWirelessPower, Double>();
    snapshots.put(this, stored);
    if (downstream != null
        && server.hasChunkAt(downstream.pos())
        && server.getBlockEntity(downstream.pos()) instanceof TileEntityWirelessPower target)
      snapshots.put(target, target.stored);
    transfer(snapshots);
  }

  void transfer(Map<TileEntityWirelessPower, Double> snapshots) {
    if (!(level instanceof ServerLevel server)
        || !sendsWireless()
        || !isTicking(server)
        || !running()
        || downstream == null) return;
    var pos = downstream.pos();
    if (!server.hasChunkAt(pos)
        || !server.shouldTickBlocksAt(net.minecraft.world.level.ChunkPos.pack(pos))) return;
    if (!(server.getBlockEntity(pos) instanceof TileEntityWirelessPower target)
        || !target.receivesWireless()
        || !WirelessConnections.get(server).matches(this, target)) {
      downstreamStatus = status = "replaced";
      return;
    }
    if (!target.isTicking(server) || !snapshots.containsKey(target)) return;
    if (!target.running()) {
      downstreamStatus = target.pauseReason();
      return;
    }
    if (tier() != target.tier()) {
      edgeStatus(target, "tier_mismatch");
      return;
    }
    if (worldPosition.distSqr(pos) > (double) tier().range() * tier().range()) {
      edgeStatus(target, "range");
      return;
    }
    // A wired relay must be able to accumulate a whole local voltage packet from cold.
    // Without this reserve, each sub-packet wireless receipt is forwarded forever before
    // the local grid can offer anything. Unwired relays keep the original pure forwarding path.
    double reserve =
        mode == Mode.RELAY && EnergyNet.instance.getAdjacentConnections(this) != 0
            ? tier().packet()
            : 0;
    double available = Math.max(0, snapshots.getOrDefault(this, 0.0) - reserve);
    double efficiency = 1 - tier().loss();
    double free = Math.max(0, CAPACITY - snapshots.get(target));
    double amount =
        Math.min(
            Math.min(available, tier().throughput()),
            Math.min(free, target.tier().throughput()) / efficiency);
    if (!Double.isFinite(amount) || amount <= 0) {
      edgeStatus(target, free <= 0 ? "full" : "no_energy");
      return;
    }
    double delivered = amount * efficiency;
    stored -= amount;
    target.stored += delivered;
    sent = amount;
    target.received = delivered;
    lost = amount - delivered;
    totalLoss += lost;
    edgeStatus(target, "transmitting");
    setChanged();
    target.setChanged();
  }

  private void edgeStatus(TileEntityWirelessPower target, String value) {
    downstreamStatus = status = value;
    target.upstreamStatus = value;
  }

  public static boolean pair(
      TileEntityWirelessPower first, TileEntityWirelessPower second, Player player) {
    if (first == second
        || !(first.level instanceof ServerLevel server)
        || first.level != second.level
        || !first.sendsWireless()
        || !second.receivesWireless()
        || !first.canConfigure(player)
        || !second.canConfigure(player)
        || first.tier() == WirelessTier.NONE
        || first.tier() != second.tier()
        || first.worldPosition.distSqr(second.worldPosition)
            > (double) first.tier().range() * first.tier().range()) return false;
    return WirelessConnections.get(server).connect(first, second);
  }

  void updateConnections(WirelessConnections.Link up, WirelessConnections.Link down) {
    if (!Objects.equals(upstream, up) || !Objects.equals(downstream, down)) {
      upstream = up;
      downstream = down;
      setChanged();
    }
    upstreamDisplay = display(up);
    downstreamDisplay = display(down);
    upstreamDistance = up == null ? 0 : Math.sqrt(worldPosition.distSqr(up.pos()));
    downstreamDistance = down == null ? 0 : Math.sqrt(worldPosition.distSqr(down.pos()));
  }

  private static String display(WirelessConnections.Link link) {
    return link == null
        ? "—"
        : link.pos().getX() + ", " + link.pos().getY() + ", " + link.pos().getZ();
  }

  public void unlink(boolean upstream) {
    if (level instanceof ServerLevel server) WirelessConnections.get(server).unlink(this, upstream);
  }

  public void unlink() {
    unlink(true);
    unlink(false);
  }

  @Override
  protected void onBlockBreak() {
    if (level instanceof ServerLevel server) {
      ic2.core.ChunkLoaderLogic.removeChunkLoader(server, worldPosition);
      loadingRegistered = false;
      WirelessConnections.get(server).retire(this);
    }
    super.onBlockBreak();
  }

  public boolean changeMode() {
    if (stored != 0) return false;
    unlink();
    mode = Mode.values()[(mode.ordinal() + 1) % Mode.values().length];
    configureGrid();
    setChanged();
    return true;
  }

  @Override
  public void onNetworkEvent(Player player, int event) {
    if (!stillValid(player)
        || !(player.containerMenu instanceof ContainerWirelessPower menu)
        || menu.base != this) return;
    if (event == 0) changeMode();
    else if (event == 1) {
      enabled = !enabled;
      clearArmedUntil = Long.MIN_VALUE;
      setChanged();
    } else if (event == 2) unlink(true);
    else if (event == 5) unlink(false);
    else if (event == 6) setChunkLoading(!chunkLoading);
    else if (event == 3 && !enabled) clearArmedUntil = level.getGameTime() + 100;
    else if (event == 4 && !enabled && level.getGameTime() <= clearArmedUntil) {
      stored = 0;
      clearArmedUntil = Long.MIN_VALUE;
      setChanged();
    }
  }

  @Override
  public double getDemandedEnergy() {
    return mode == Mode.TX && running() ? CAPACITY - stored : 0;
  }

  @Override
  public int getSinkTier() {
    return Math.max(1, tier().voltageTier);
  }

  @Override
  public int getSourceTier() {
    return Math.max(1, tier().voltageTier);
  }

  @Override
  public boolean acceptsEnergyFrom(IEnergyEmitter emitter, Direction side) {
    return mode == Mode.TX && tier() != WirelessTier.NONE;
  }

  @Override
  public boolean emitsEnergyTo(IEnergyAcceptor acceptor, Direction side) {
    return mode != Mode.TX && tier() != WirelessTier.NONE;
  }

  @Override
  public double injectEnergy(Direction side, double amount, double voltage) {
    if (!Double.isFinite(amount) || amount < 0) return amount;
    double accepted = Math.min(amount, getDemandedEnergy());
    if (accepted > 0) {
      stored += accepted;
      setChanged();
    }
    return amount - accepted;
  }

  private double outputRemaining() {
    if (outputTick != level.getGameTime()) {
      outputTick = level.getGameTime();
      drawnThisTick = 0;
    }
    return Math.max(0, tier().packet() - drawnThisTick);
  }

  @Override
  public double getOfferedEnergy() {
    return mode != Mode.TX && running() && stored >= tier().packet()
        ? Math.min(stored, outputRemaining())
        : 0;
  }

  @Override
  public void drawEnergy(double amount) {
    if (!Double.isFinite(amount) || amount <= 0 || mode == Mode.TX || !running()) return;
    double drawn = Math.min(Math.min(amount, stored), outputRemaining());
    stored -= drawn;
    drawnThisTick += drawn;
    if (drawn > 0) setChanged();
  }

  @Override
  public void onPlaced(ItemStack stack, LivingEntity placer, Direction facing) {
    super.onPlaced(stack, placer, facing);
    owner = placer instanceof Player ? placer.getUUID().toString() : "";
    stored =
        validEnergy(
            stack
                .getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
                .copyTag()
                .getDoubleOr("wirelessEU", 0));
    setChanged();
  }

  @Override
  public void appendItemTooltip(
      ItemStack stack,
      List<net.minecraft.network.chat.Component> tooltip,
      net.minecraft.world.item.TooltipFlag flag) {
    double charge =
        validEnergy(
            stack
                .getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
                .copyTag()
                .getDoubleOr("wirelessEU", 0));
    tooltip.add(
        net.minecraft.network.chat.Component.translatable(
            "ic2.wireless.buffer", String.format(Locale.ROOT, "%.1f", charge), "8192"));
    tooltip.add(net.minecraft.network.chat.Component.translatable("ic2.wireless.pair_hint"));
  }

  @Override
  public ItemStack adjustDrop(ItemStack drop, boolean wrench) {
    ItemStack result = drop.copy();
    if (stored > 0)
      CustomData.update(
          DataComponents.CUSTOM_DATA, result, tag -> tag.putDouble("wirelessEU", stored));
    return result;
  }

  private static double validEnergy(double value) {
    return Double.isFinite(value) ? Math.clamp(value, 0, CAPACITY) : 0;
  }

  @Override
  protected void loadAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
    super.loadAdditional(tag, lookup);
    inputActivity.clear();
    outputActivity.clear();
    localActivity.clear();
    stored = validEnergy(tag.getDoubleOr("wirelessEU", 0));
    totalLoss = tag.getDoubleOr("wirelessLoss", 0);
    if (!Double.isFinite(totalLoss) || totalLoss < 0) totalLoss = 0;
    try {
      mode =
          Mode.valueOf(
              tag.getStringOr("wirelessMode", tag.getBooleanOr("receiver", false) ? "RX" : "TX"));
    } catch (IllegalArgumentException e) {
      mode = Mode.TX;
    }
    enabled = tag.getBooleanOr("enabled", true);
    chunkLoading = tag.getBooleanOr("wirelessChunkLoading", false);
    identity = tag.getStringOr("identity", identity);
    owner = tag.getStringOr("owner", "");
    var up = WirelessConnections.Link.read(tag, "upstream");
    var down = WirelessConnections.Link.read(tag, "downstream");
    if (!tag.contains("wirelessMode") && tag.contains("partner")) {
      String id = tag.getStringOr("partnerIdentity", ""), token = tag.getStringOr("link", "");
      if (!id.isEmpty() && !token.isEmpty()) {
        var legacy =
            new WirelessConnections.Link(BlockPos.of(tag.getLongOr("partner", 0)), id, token);
        if (mode == Mode.RX) up = legacy;
        else down = legacy;
      }
    }
    updateConnections(up, down);
  }

  @Override
  public void saveAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
    super.saveAdditional(tag, lookup);
    tag.putDouble("wirelessEU", stored);
    tag.putDouble("wirelessLoss", totalLoss);
    tag.putString("wirelessMode", mode.name());
    tag.putBoolean("enabled", enabled);
    tag.putBoolean("wirelessChunkLoading", chunkLoading);
    tag.putString("identity", identity);
    tag.putString("owner", owner);
    WirelessConnections.Link.write(tag, "upstream", upstream);
    WirelessConnections.Link.write(tag, "downstream", downstream);
  }

  @Override
  protected List<AABB> getAabbs(boolean collision) {
    return List.of(new AABB(.1, 0, .1, .9, .41, .9), new AABB(.2, .41, .2, .8, .99, .8));
  }

  @Override
  public ContainerBase<?> createServerScreenHandler(int id, Player player) {
    return new ContainerWirelessPower(id, player.getInventory(), this);
  }

  @Override
  public ContainerBase<?> createClientScreenHandler(int id, Inventory inv, GrowingBuffer data) {
    return new ContainerWirelessPower(id, inv, this);
  }

  public enum Mode implements net.minecraft.util.StringRepresentable {
    TX,
    RX,
    RELAY;

    public String getSerializedName() {
      return name().toLowerCase(Locale.ROOT);
    }
  }
}
