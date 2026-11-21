package dev.ic2.infrastructure.quarry;

import static dev.ic2.infrastructure.quarry.QuarryStorage.*;

import com.mojang.authlib.GameProfile;
import dev.ic2.infrastructure.InfrastructureConfig;
import ic2.api.energy.EnergyNet;
import ic2.api.energy.tile.*;
import ic2.api.item.ElectricItem;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;

/**
 * Fixed inventory/energy owner; the articulated beam and head follow persisted server coordinates.
 */
public final class QuarryEntity extends BlockEntity implements IEnergySink {
  public static final List<String> STATUSES =
      List.of(
          "idle",
          "running",
          "energy",
          "tnt",
          "cargo",
          "water",
          "cooling",
          "fluid",
          "protected",
          "occupied",
          "unloaded",
          "changed",
          "track",
          "core",
          "complete",
          "inflow",
          "blocked",
          "main_axis",
          "beam_axis",
          "main_gap",
          "beam_gap",
          "track_limit",
          "block_entity",
          "unbreakable",
          "wrong_tool",
          "moving",
          "lining_material",
          "lining_invalid",
          "lining_blocked",
          "lining_denied",
          "water_above");

  public record Failure(BlockPos position, Block block) {}

  public final QuarryStorage storage = new QuarryStorage(this);
  public final boolean controller;
  public UUID owner;
  public double energy;
  public int credits, width = 3, depth = 3, workY, stopY, cellX, cellZ, timer, fluidPass;
  public boolean running, assembled, busy, layerPending;
  public boolean liningEnabled;
  // 0 disables automatic output; 1..6 select Direction.values() in world coordinates.
  public int outputSide;
  public boolean discardEnabled;
  private final ItemStack[] discardSamples = new ItemStack[9];

  public ItemStack discardSample(int slot) {
    var sample = discardSamples[slot];
    return sample == null ? ItemStack.EMPTY : sample.copy();
  }

  public void setDiscardSample(int slot, ItemStack sample) {
    if (busy) return;
    discardSamples[slot] = sample.isEmpty() ? ItemStack.EMPTY : sample.copyWithCount(1);
    changed();
  }

  public boolean discards(ItemStack stack) {
    if (!discardEnabled || stack.isEmpty()) return false;
    for (int i = 0; i < 9; i++)
      if (ItemStack.isSameItemSameComponents(stack, discardSample(i))) return true;
    return false;
  }

  /** Transfer buffered products even while mining is paused. Never request an unloaded chunk. */
  public void outputProducts() {
    if (busy || outputSide < 1 || outputSide > 6 || !(level instanceof ServerLevel server)) return;
    var side = Direction.values()[outputSide - 1];
    var target = worldPosition.relative(side);
    if (!server.hasChunkAt(target)
        || !server.shouldTickBlocksAt(net.minecraft.world.level.ChunkPos.pack(target))) return;
    var destination = server.getCapability(
        net.neoforged.neoforge.capabilities.Capabilities.Item.BLOCK, target, side.getOpposite());
    if (destination == null) return;
    busy = true;
    try {
      // Only our transfer may extract while callbacks are locked out of the machine.
      net.neoforged.neoforge.transfer.ResourceHandlerUtil.move(
          storage.outputPort(), destination, r -> true, 64, null);
    } finally {
      busy = false;
    }
  }
  private double renderFromX, renderFromZ;
  private long renderTick;
  public double headX, headZ;
  public String status = "idle";
  private Failure failure;
  private boolean energyRegistered;
  public final Map<BlockPos, QuarryWork.Loot> lootCache = new HashMap<>();

  public QuarryEntity(BlockPos pos, BlockState state) {
    super(QuarryRegistry.TILE.get(), pos, state);
    controller = ((QuarryBlock) state.getBlock()).controller;
    workY = pos.getY() - 1;
    stopY = -64;
  }

  public Direction forward() {
    return getBlockState().getValue(QuarryBlock.FACING);
  }

  public Direction right() {
    return forward().getClockWise();
  }

  public BlockPos relative(int x, int z, int y) {
    return worldPosition.relative(right(), x).relative(forward(), z).atY(y);
  }

  public BlockPos workPos(int x, int z) {
    return controller
        ? relative(x + 1, z + 1, workY)
        : worldPosition.offset(x - 1, workY - worldPosition.getY(), z - 1);
  }

  public boolean allowed(Player p) {
    return p.isAlive()
        && p.mayBuild()
        && (owner == null || owner.equals(p.getUUID()))
        && p.level().mayInteract(p, worldPosition);
  }

  public boolean validMenu(Player p) {
    return !isRemoved()
        && level != null
        && level.hasChunkAt(worldPosition)
        && level.getBlockEntity(worldPosition) == this
        && p.isWithinBlockInteractionRange(worldPosition, 0)
        && allowed(p);
  }

  public Player operator() {
    return FakePlayerFactory.get(
        (ServerLevel) level,
        new GameProfile(owner == null ? new UUID(0, 0) : owner, "BlastQuarry"));
  }

  public void changed() {
    setChanged();
    if (level != null && !level.isClientSide() && !isRemoved())
      level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
  }

  public boolean fail(String s) {
    return fail(s, null, null);
  }

  public boolean fail(String s, BlockPos pos, BlockState state) {
    var next = pos == null ? null : new Failure(pos.immutable(), state == null ? null : state.getBlock());
    if (!status.equals(s) || !Objects.equals(failure, next)) {
      status = s;
      failure = next;
      changed();
    }
    return false;
  }

  public Failure failure() {
    return failure;
  }

  private void setStatus(String s) {
    status = s;
    failure = null;
  }

  public boolean structure() {
    if (!controller) return true;
    if (!assembled || storage.stack(CORE).isEmpty()) return fail("core");
    for (int i = 1; i <= width; i++) {
      BlockPos p = relative(i, 0, worldPosition.getY());
      if (!level.hasChunkAt(p)) return fail("unloaded", p, null);
      BlockState s = level.getBlockState(p);
      if (!s.is(QuarryRegistry.RAIL.get())) return fail("main_gap", p, s);
      if (s.getValue(QuarryTrack.AXIS) != right().getAxis()) return fail("main_axis", p, s);
    }
    return true;
  }

  public boolean assemble(Player player) {
    if (!controller || assembled || running || busy || !validMenu(player)) return false;
    if (storage.stack(CORE).isEmpty()) return fail("core");
    int max = InfrastructureConfig.quarry.maxSpan.get();
    Map<BlockPos, BlockState> observed = new LinkedHashMap<>();
    int w = scanTrack(worldPosition.relative(right()), right(), QuarryRegistry.RAIL.get(), max, observed);
    if (w < 0) return false;
    int d = scanTrack(relative(1, 1, worldPosition.getY()), forward(), QuarryRegistry.BEAM.get(), max, observed);
    if (d < 0) return false;
    var before = storage.snapshot();
    var ownerBefore = owner;
    busy = true;
    try {
      for (int z = 1; z <= d; z++) {
        var p = relative(1, z, worldPosition.getY());
        if (!level.mayInteract(player, p)
            || !player.mayUseItemAt(p, Direction.UP, ItemStack.EMPTY)
            || NeoForge.EVENT_BUS
                .post(new BreakBlockEvent(level, p, observed.get(p), player))
                .isCanceled()) return fail("protected", p, observed.get(p));
      }
      if (isRemoved()
          || level.getBlockEntity(worldPosition) != this
          || !Objects.equals(ownerBefore, owner)
          || !storage.matches(before)) return fail("changed");
      for (var e : observed.entrySet())
        if (!level.hasChunkAt(e.getKey()) || !level.getBlockState(e.getKey()).equals(e.getValue()))
          return fail("changed");
      List<BlockPos> removed = new ArrayList<>();
      for (int z = 1; z <= d; z++) {
        var p = relative(1, z, worldPosition.getY());
        if (!level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16)) {
          for (var old : removed) level.setBlock(old, observed.get(old), 2 | 16);
          return fail("changed");
        }
        removed.add(p);
      }
      width = w;
      depth = d;
      assembled = true;
      cellX = cellZ = 0;
      headX = 1;
      headZ = 1;
      workY = worldPosition.getY() - 2;
      lootCache.clear();
      owner = player.getUUID();
      setStatus("idle");
      changed();
      for (var p : removed) level.updateNeighborsAt(p, Blocks.AIR);
      return true;
    } finally {
      busy = false;
    }
  }

  private int scanTrack(
      BlockPos start, Direction direction, Block track, int max, Map<BlockPos, BlockState> observed) {
    String part = track == QuarryRegistry.RAIL.get() ? "main" : "beam";
    for (int length = 0; ; length++) {
      var pos = start.relative(direction, length);
      if (!level.hasChunkAt(pos)) {
        fail("unloaded", pos, null);
        return -1;
      }
      var state = level.getBlockState(pos);
      observed.put(pos, state);
      if (state.is(track)) {
        if (state.getValue(QuarryTrack.AXIS) != direction.getAxis()) {
          fail(part + "_axis", pos, state);
          return -1;
        }
        if (length == max) {
          fail("track_limit", pos, state);
          return -1;
        }
        continue;
      }
      if (length < 3 || state.getBlock() instanceof QuarryTrack
          || length < max && state.canBeReplaced() && trackAfterGap(pos.relative(direction), track, observed)) {
        fail(part + "_gap", pos, state);
        return -1;
      }
      return length;
    }
  }

  private boolean trackAfterGap(BlockPos next, Block track, Map<BlockPos, BlockState> observed) {
    if (!level.hasChunkAt(next)) return false;
    var state = level.getBlockState(next);
    observed.put(next, state);
    return state.is(track);
  }

  public boolean start(Player p) {
    if (!validMenu(p) || busy) return false;
    if (running) {
      running = false;
      setStatus("idle");
      changed();
      return true;
    }
    if (owner == null) owner = p.getUUID();
    if (!structure()) return false;
    if (workY < stopY) return fail("complete");
    running = true;
    fluidPass = 0;
    setStatus("running");
    changed();
    return true;
  }

  public void tick() {
    if (level == null || level.isClientSide() || isRemoved() || busy) return;
    if (!energyRegistered && EnergyNet.instance != null) {
      EnergyNet.instance.addBlockEntityTile(this);
      energyRegistered = true;
    }
    var battery = storage.stack(BATTERY);
    if (!battery.isEmpty() && energy < InfrastructureConfig.quarry.capacity.get()) {
      double amount =
          ElectricItem.manager.discharge(
              battery,
              Math.min(32, InfrastructureConfig.quarry.capacity.get() - energy),
              4,
              false,
              true,
              false);
      if (amount > 0) {
        var plan = storage.snapshot();
        plan[BATTERY] = battery;
        energy += amount;
        storage.replace(plan);
      }
    }
    if (level.getGameTime() % 4 == 0) outputProducts();
    if (!running) return;
    if (!structure()) return;
    if (layerPending) {
      if (!finishLayer()) return;
    }
    if (controller && !motionClear(headX, headZ)) return;
    if (workY < stopY || workY < level.getMinY()) {
      running = false;
      fail("complete");
      return;
    }
    double tx = cellX + 1 + Math.min(3, width - cellX) / 2.0 - .5,
        tz = cellZ + 1 + Math.min(3, depth - cellZ) / 2.0 - .5;
    if (controller && (Math.abs(headX - tx) > .001 || Math.abs(headZ - tz) > .001)) {
      double nx = approach(headX, tx, .125),
          nz = Math.abs(headX - tx) > .001 ? headZ : approach(headZ, tz, .125);
      if (!motionClear(nx, nz)) return;
      if (energy < 2) {
        fail("energy");
        return;
      }
      energy -= 2;
      headX = nx;
      headZ = nz;
      setStatus("moving");
      changed();
      return;
    }
    if (status.equals("moving")) {
      setStatus("running");
      changed();
    }
    if (++timer < InfrastructureConfig.quarry.interval.get()) return;
    timer = 0;
    if (new QuarryWork(this).run()) {
      setStatus("running");
      advance();
      changed();
    }
  }

  private static double approach(double a, double b, double step) {
    return a < b ? Math.min(b, a + step) : Math.max(b, a - step);
  }

  private boolean motionClear(double x, double z) {
    // Scan the swept beam/head region without requesting chunks. The current and next positions
    // are less than one block apart, so expanding their union prevents tunneling.
    int lo = (int) Math.floor(Math.min(headX, x)), hi = (int) Math.ceil(Math.max(headX, x));
    for (int ix = lo; ix <= hi; ix++)
      for (int iz = 1; iz <= depth; iz++) {
        BlockPos p = relative(ix, iz, worldPosition.getY());
        if (!level.hasChunkAt(p)) return fail("unloaded", p, null);
        var state = level.getBlockState(p);
        if (obstructsMotion(state)) return fail("blocked", p, state);
      }
    int side = storage.stack(WATER).isEmpty() && storage.stack(COOLING).isEmpty() ? 0 : 1;
    for (int ix = lo - side; ix <= hi + side; ix++)
      for (int iz = (int) Math.floor(Math.min(headZ, z));
          iz <= Math.ceil(Math.max(headZ, z));
          iz++) {
        BlockPos p = relative(ix, iz, worldPosition.getY() - 1);
        if (!level.hasChunkAt(p)) return fail("unloaded", p, null);
        var state = level.getBlockState(p);
        if (obstructsMotion(state)) return fail("blocked", p, state);
        if (!level
            .getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, new AABB(p))
            .isEmpty()) return fail("occupied", p, null);
      }
    return true;
  }

  private static boolean obstructsMotion(BlockState state) {
    // A single vanilla snow layer has no collision. Ground removal handles its support normally.
    return !state.isAir() && !(state.is(Blocks.SNOW) && state.getValue(SnowLayerBlock.LAYERS) == 1);
  }

  private void advance() {
    cellX += 3;
    if (cellX >= width) {
      cellX = 0;
      cellZ += 3;
    }
    if (cellZ >= depth) {
      cellZ = 0;
      layerPending = true;
    }
    lootCache.clear();
  }

  private boolean finishLayer() {
    boolean remains = false;
    for (int x = 0; x < width; x++)
      for (int z = 0; z < depth; z++) {
        var p = workPos(x, z);
        if (!level.hasChunkAt(p)) return fail("unloaded");
        var state = level.getBlockState(p);
        if (!state.isAir() && !state.is(Blocks.BEDROCK)) remains = true;
      }
    if (remains && ++fluidPass > 2) {
      running = false;
      changed();
      return fail("inflow");
    }
    if (!remains) {
      workY--;
      fluidPass = 0;
    }
    layerPending = false;
    changed();
    return true;
  }

  public double renderX(float partial) {
    return renderFromX
        + (headX - renderFromX)
            * Math.clamp(level == null ? 1 : level.getGameTime() - renderTick + partial, 0, 1);
  }

  public double renderZ(float partial) {
    return renderFromZ
        + (headZ - renderFromZ)
            * Math.clamp(level == null ? 1 : level.getGameTime() - renderTick + partial, 0, 1);
  }

  public void onChunkUnloaded() {
    unregister();
    super.onChunkUnloaded();
  }

  public void setRemoved() {
    unregister();
    super.setRemoved();
  }

  private void unregister() {
    if (energyRegistered && level != null && !level.isClientSide() && EnergyNet.instance != null) {
      EnergyNet.instance.removeTile(this);
      energyRegistered = false;
    }
  }

  public boolean acceptsEnergyFrom(IEnergyEmitter e, Direction side) {
    return true;
  }

  public int getSinkTier() {
    return 1;
  }

  public double getDemandedEnergy() {
    return busy ? 0 : Math.max(0, InfrastructureConfig.quarry.capacity.get() - energy);
  }

  public double injectEnergy(Direction side, double amount, double voltage) {
    if (busy || !Double.isFinite(amount) || amount <= 0) return amount;
    double accepted = Math.min(amount, getDemandedEnergy());
    energy += accepted;
    setChanged();
    return amount - accepted;
  }

  protected void saveAdditional(ValueOutput out) {
    super.saveAdditional(out);
    storage.save(out);
    out.putInt("OutputSide", outputSide);
    out.putBoolean("DiscardEnabled", discardEnabled);
    for (int i = 0; i < 9; i++)
      if (!discardSample(i).isEmpty()) out.store("DiscardSample" + i, ItemStack.CODEC, discardSample(i));
    if (owner != null) out.putString("Owner", owner.toString());
    out.putDouble("EU", energy);
    out.putInt("Credits", credits);
    out.putBoolean("Assembled", assembled);
    out.putInt("Width", width);
    out.putInt("Depth", depth);
    out.putInt("WorkY", workY);
    out.putInt("StopY", stopY);
    out.putInt("CellX", cellX);
    out.putInt("CellZ", cellZ);
    out.putDouble("HeadX", headX);
    out.putDouble("HeadZ", headZ);
    out.putInt("Timer", timer);
    out.putString("Status", status);
    if (failure != null) {
      out.store("FailurePosition", BlockPos.CODEC, failure.position());
      if (failure.block() != null)
        out.store("FailureBlock", BuiltInRegistries.BLOCK.byNameCodec(), failure.block());
    }
    out.putBoolean("Running", running);
    out.putBoolean("LiningEnabled", liningEnabled);
    out.putBoolean("LayerPending", layerPending);
    out.putInt("FluidPass", fluidPass);
    QuarryWork.saveCache(lootCache, out);
  }

  protected void loadAdditional(ValueInput in) {
    super.loadAdditional(in);
    double oldX = renderX(0), oldZ = renderZ(0), oldHeadX = headX, oldHeadZ = headZ;
    storage.load(in);
    outputSide = Math.clamp(in.getIntOr("OutputSide", 0), 0, 6);
    discardEnabled = in.getBooleanOr("DiscardEnabled", false);
    for (int i = 0; i < 9; i++) {
      var sample = in.read("DiscardSample" + i, ItemStack.CODEC).orElse(ItemStack.EMPTY);
      discardSamples[i] = sample.isEmpty() ? ItemStack.EMPTY : sample.copyWithCount(1);
    }
    try {
      owner = UUID.fromString(in.getStringOr("Owner", ""));
    } catch (IllegalArgumentException e) {
      owner = null;
    }
    energy = Math.clamp(in.getDoubleOr("EU", 0), 0, InfrastructureConfig.quarry.capacity.get());
    credits = Math.max(0, in.getIntOr("Credits", 0));
    assembled = controller && in.getBooleanOr("Assembled", false);
    width = controller ? Math.clamp(in.getIntOr("Width", 3), 3, 64) : 3;
    depth = controller ? Math.clamp(in.getIntOr("Depth", 3), 3, 64) : 3;
    workY = in.getIntOr("WorkY", worldPosition.getY() - 1);
    stopY = in.getIntOr("StopY", -64);
    cellX = Math.clamp(in.getIntOr("CellX", 0), 0, width - 1);
    cellZ = Math.clamp(in.getIntOr("CellZ", 0), 0, depth - 1);
    headX = in.getDoubleOr("HeadX", 1);
    headZ = in.getDoubleOr("HeadZ", 1);
    timer = Math.max(0, in.getIntOr("Timer", 0));
    running = in.getBooleanOr("Running", false);
    liningEnabled = in.getBooleanOr("LiningEnabled", false);
    layerPending = in.getBooleanOr("LayerPending", false);
    fluidPass = in.getIntOr("FluidPass", 0);
    if (oldHeadX != headX || oldHeadZ != headZ) {
      renderFromX = oldX;
      renderFromZ = oldZ;
      renderTick = level == null ? 0 : level.getGameTime();
    }
    status = in.getStringOr("Status", "idle");
    failure = in.read("FailurePosition", BlockPos.CODEC)
        .map(p -> new Failure(p, in.read("FailureBlock", BuiltInRegistries.BLOCK.byNameCodec()).orElse(null)))
        .orElse(null);
    QuarryWork.loadCache(lootCache, in);
  }

  public CompoundTag getUpdateTag(HolderLookup.Provider r) {
    return saveWithoutMetadata(r);
  }

  public ClientboundBlockEntityDataPacket getUpdatePacket() {
    return ClientboundBlockEntityDataPacket.create(this);
  }

  public void preRemoveSideEffects(BlockPos p, BlockState s) {
    if (level != null && !level.isClientSide()) {
      running = false;
      for (int i = 0; i < SIZE; i++) Block.popResource(level, p, storage.stack(i));
      if (assembled)
        Block.popResource(level, p, new ItemStack(QuarryRegistry.BEAM_ITEM.get(), depth));
      assembled = false;
    }
    super.preRemoveSideEffects(p, s);
  }
}
