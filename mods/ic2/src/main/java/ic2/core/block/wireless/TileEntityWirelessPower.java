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
  public boolean receiver;
  public boolean enabled = true;
  public double stored;
  public double sent, received, lost, totalLoss;
  public String status = "unpaired";
  public String partnerDisplay = "—";
  public double distance;
  public int range;
  public double throughput, lossRatio;
  private String identity = UUID.randomUUID().toString();
  private String owner = "";
  private BlockPos partner;
  private String partnerIdentity = "", link = "";
  private WirelessTier registeredTier = WirelessTier.NONE;
  private boolean registeredReceiver;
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
      configureGrid();
      WirelessPowerNetwork.add(this);
      setChanged();
    }
  }

  @Override
  protected void onUnloaded() {
    if (!level.isClientSide()) {
      WirelessPowerNetwork.remove(this);
      if (gridRegistered) EnergyNet.instance.removeTile(this);
      gridRegistered = false;
    }
    super.onUnloaded();
  }

  private void configureGrid() {
    WirelessTier now = tier();
    if (gridRegistered && (now != registeredTier || receiver != registeredReceiver)) {
      EnergyNet.instance.removeTile(this);
      gridRegistered = false;
    }
    registeredTier = now;
    registeredReceiver = receiver;
    if (!gridRegistered && now != WirelessTier.NONE) {
      EnergyNet.instance.addBlockEntityTile(this);
      gridRegistered = true;
    }
    var state =
        getBlockState()
            .setValue(Ic2TileEntityBlock.WIRELESS_CORE, now)
            .setValue(Ic2TileEntityBlock.WIRELESS_MODE, receiver ? Mode.RX : Mode.TX);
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
  }

  public void beginWirelessTick() {
    sent = received = lost = 0;
    status =
        !enabled
            ? "disabled"
            : tier() == WirelessTier.NONE
                ? "no_core"
                : level.hasNeighborSignal(worldPosition)
                    ? "redstone"
                    : partner == null ? "unpaired" : "offline";
  }

  public void finishWirelessTick() {
    if (level instanceof ServerLevel server && isTicking(server))
      setActive(sent > 0 || received > 0);
  }

  public void transfer() {
    if (!(level instanceof ServerLevel server)
        || receiver
        || !isTicking(server)
        || !running()
        || partner == null) return;
    if (!server.hasChunkAt(partner)
        || !server.shouldTickBlocksAt(net.minecraft.world.level.ChunkPos.pack(partner))) return;
    if (!(server.getBlockEntity(partner) instanceof TileEntityWirelessPower target)
        || !target.identity.equals(partnerIdentity)
        || !target.partnerIdentity.equals(identity)
        || !worldPosition.equals(target.partner)
        || link.isEmpty()
        || !link.equals(target.link)
        || !target.receiver) {
      status = "replaced";
      return;
    }
    if (!target.isTicking(server)) return;
    if (!target.running()) {
      status = target.status;
      return;
    }
    if (tier() != target.tier()) {
      status = target.status = "tier_mismatch";
      return;
    }
    double d2 = worldPosition.distSqr(partner);
    distance = target.distance = Math.sqrt(d2);
    if (d2 > (double) tier().range() * tier().range()) {
      status = target.status = "range";
      return;
    }
    double efficiency = 1 - tier().loss();
    double amount =
        Math.min(
            Math.min(stored, tier().throughput()),
            Math.max(0, CAPACITY - target.stored) / efficiency);
    if (!Double.isFinite(amount) || amount <= 0) {
      status = target.status = target.stored >= CAPACITY ? "full" : "no_energy";
      return;
    }
    double delivered = Math.min(CAPACITY - target.stored, amount * efficiency);
    // Commit once on the server thread after validating BOTH endpoints. No third-party callbacks.
    stored -= amount;
    target.stored += delivered;
    sent = amount;
    target.received = delivered;
    lost = target.lost = amount - delivered;
    totalLoss += lost;
    status = target.status = "transmitting";
    setChanged();
    target.setChanged();
  }

  public static boolean pair(
      TileEntityWirelessPower first, TileEntityWirelessPower second, Player player) {
    if (first == second
        || first.level != second.level
        || first.receiver == second.receiver
        || !first.canConfigure(player)
        || !second.canConfigure(player)
        || first.tier() == WirelessTier.NONE
        || first.tier() != second.tier()
        || first.worldPosition.distSqr(second.worldPosition)
            > (double) first.tier().range() * first.tier().range()) return false;
    String token = UUID.randomUUID().toString();
    first.bind(second, token);
    second.bind(first, token);
    return true;
  }

  private void bind(TileEntityWirelessPower other, String token) {
    partner = other.worldPosition.immutable();
    partnerIdentity = other.identity;
    link = token;
    partnerDisplay = partner.getX() + ", " + partner.getY() + ", " + partner.getZ();
    distance = Math.sqrt(worldPosition.distSqr(partner));
    setChanged();
  }

  public void unlink() {
    partner = null;
    partnerIdentity = "";
    link = "";
    partnerDisplay = "—";
    distance = 0;
    setChanged();
  }

  public boolean changeMode() {
    if (stored != 0) return false;
    receiver = !receiver;
    unlink();
    configureGrid();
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
    } else if (event == 2) unlink();
    else if (event == 3 && !enabled) clearArmedUntil = level.getGameTime() + 100;
    else if (event == 4 && !enabled && level.getGameTime() <= clearArmedUntil) {
      stored = 0;
      clearArmedUntil = Long.MIN_VALUE;
      setChanged();
    }
  }

  @Override
  public double getDemandedEnergy() {
    return !receiver && running() ? CAPACITY - stored : 0;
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
    return !receiver && tier() != WirelessTier.NONE;
  }

  @Override
  public boolean emitsEnergyTo(IEnergyAcceptor acceptor, Direction side) {
    return receiver && tier() != WirelessTier.NONE;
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
    return receiver && running() && stored >= tier().packet()
        ? Math.min(stored, outputRemaining())
        : 0;
  }

  @Override
  public void drawEnergy(double amount) {
    if (!Double.isFinite(amount) || amount <= 0 || !receiver) return;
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
    stored = validEnergy(tag.getDoubleOr("wirelessEU", 0));
    totalLoss = tag.getDoubleOr("wirelessLoss", 0);
    if (!Double.isFinite(totalLoss) || totalLoss < 0) totalLoss = 0;
    receiver = tag.getBooleanOr("receiver", false);
    enabled = tag.getBooleanOr("enabled", true);
    identity = tag.getStringOr("identity", identity);
    owner = tag.getStringOr("owner", "");
    partner = tag.contains("partner") ? BlockPos.of(tag.getLongOr("partner", 0)) : null;
    partnerIdentity = tag.getStringOr("partnerIdentity", "");
    link = tag.getStringOr("link", "");
    partnerDisplay =
        partner == null ? "—" : partner.getX() + ", " + partner.getY() + ", " + partner.getZ();
    if (partner != null) distance = Math.sqrt(worldPosition.distSqr(partner));
  }

  @Override
  public void saveAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
    super.saveAdditional(tag, lookup);
    tag.putDouble("wirelessEU", stored);
    tag.putDouble("wirelessLoss", totalLoss);
    tag.putBoolean("receiver", receiver);
    tag.putBoolean("enabled", enabled);
    tag.putString("identity", identity);
    tag.putString("owner", owner);
    if (partner != null) tag.putLong("partner", partner.asLong());
    tag.putString("partnerIdentity", partnerIdentity);
    tag.putString("link", link);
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
    RX;

    public String getSerializedName() {
      return name().toLowerCase(Locale.ROOT);
    }
  }
}
