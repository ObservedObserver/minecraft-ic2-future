package dev.ic2.infrastructure.boring;

import dev.ic2.infrastructure.Infrastructure;

import static dev.ic2.infrastructure.boring.BoringParts.*;

import ic2.api.item.ElectricItem;
import ic2.api.item.IElectricItem;
import dev.ic2.infrastructure.InfrastructureConfig;
import ic2.core.ref.Ic2Items;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Server-owned cardinal construction, followed by continuous travel. Never requests tickets. */
public final class BoringMachineEntity extends Entity {
  private static final EntityDataAccessor<Integer> HEAD_DATA =
      SynchedEntityData.defineId(BoringMachineEntity.class, EntityDataSerializers.INT);
  private static final EntityDataAccessor<Integer> PARTS_DATA =
      SynchedEntityData.defineId(BoringMachineEntity.class, EntityDataSerializers.INT);
  private static final EntityDataAccessor<String> STATUS =
      SynchedEntityData.defineId(BoringMachineEntity.class, EntityDataSerializers.STRING);
  private static final EntityDataAccessor<Boolean> AUTOMATIC =
      SynchedEntityData.defineId(BoringMachineEntity.class, EntityDataSerializers.BOOLEAN);
  private ItemStack liningMaterial = ItemStack.EMPTY;
  public final SimpleContainer inventory =
      new SimpleContainer(SIZE) {
        @Override
        public void setChanged() {
          super.setChanged();
          if (!level().isClientSide() && !loading) {
            if (liningMaterial.isEmpty())
              for (int i = 0; i < 54; i++) {
                var stack = getItem(supplySlot(i));
                if (!stack.isEmpty()) { liningMaterial = stack.copyWithCount(1); break; }
              }
            syncParts();
          }
        }
      };
  private UUID owner;
  private BlockPos anchor = BlockPos.ZERO;
  private boolean loading;
  private int command, lease, fuelTicks;
  int contactCooldown;
  boolean contactBusy;
  private BlockPos travelTarget;
  private int travelTicks, travelProgress, travelGear, travelSign = 1;
  private boolean travelForward;
  public int speedGear;
  private BlockPos lightOrigin = BlockPos.ZERO;
  private int lightSpacing = 8;
  public int liningMode = 1;
  public double energy;
  private int energyRequired, energyDeficit;
  private String lastHudStatus = "";
  public static final double BUFFER = 65536;
  final Map<BlockPos, BoringWork.Loot> lootCache = new HashMap<>();

  public BoringMachineEntity(EntityType<? extends BoringMachineEntity> type, Level level) {
    super(type, level);
    setNoGravity(true);
  }

  @Override
  protected void defineSynchedData(SynchedEntityData.Builder b) {
    b.define(HEAD_DATA, 3);
    b.define(PARTS_DATA, 0);
    b.define(STATUS, "idle");
    b.define(AUTOMATIC, false);
  }

  public int headSize() {
    return entityData.get(HEAD_DATA);
  }

  public int parts() {
    return entityData.get(PARTS_DATA);
  }

  public String status() {
    return entityData.get(STATUS);
  }

  public void status(String reason) {
    entityData.set(STATUS, reason);
    if (!reason.equals("charging") && !reason.equals("energy") && !reason.equals("energy_capacity")) {
      energyRequired = energyDeficit = 0;
    }
  }

  int energyRequired() { return energyRequired; }

  int energyDeficit() { return energyDeficit; }

  static Component statusMessage(String reason, int required, int deficit) {
    return Component.translatable("boring.ic2_infrastructure." + reason, required, deficit);
  }

  public BlockPos anchor() {
    return anchor;
  }

  public boolean inTransit() { return travelTarget != null; }

  public int travelTicks() { return travelTicks; }

  public int travelProgress() { return travelProgress; }

  public int workEnergy(int base) {
    return (int) Math.ceil(base * InfrastructureConfig.boring.gearEnergy[speedGear].get());
  }

  public int headWear(int minedBlocks) {
    return (int) Math.ceil(minedBlocks * InfrastructureConfig.boring.gearWear[speedGear].get());
  }

  public boolean owns(Player p) {
    return owner != null && owner.equals(p.getUUID());
  }

  public boolean has(int slot) {
    return !inventory.getItem(slot).isEmpty();
  }

  public int cargoEnd() {
    return CARGO + (inventory.getItem(REAR).is(Infrastructure.BORING_CARGO.get()) ? 108 : 54);
  }

  public int supplyCapacity() {
    return inventory.getItem(LINING).is(Infrastructure.BORING_LINING_ADVANCED.get()) ? 54 : has(LINING) ? 27 : 0;
  }

  public int lightSpacing() { return lightSpacing; }

  void cycleLightSpacing() { lightSpacing = (lightSpacing + 4) % 16; }

  boolean atLightStation() {
    // Anchor-relative coordinates keep the first lamp and every later station in place on a retry.
    int distance = getDirection().getAxis() == Direction.Axis.X
        ? anchor.getX() - lightOrigin.getX() : anchor.getZ() - lightOrigin.getZ();
    return lightSpacing > 0 && distance % lightSpacing == 0;
  }

  public ItemStack liningMaterial() { return liningMaterial.copy(); }

  public void selectMaterial(ItemStack stack) {
    if (stack.isEmpty() || stack.getItem() instanceof BlockItem)
      liningMaterial = stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1);
  }

  public int materialCount() {
    int count = 0;
    for (int i = 0; i < supplyCapacity(); i++) {
      var stack = inventory.getItem(supplySlot(i));
      if (ItemStack.isSameItemSameComponents(stack, liningMaterial)) count += stack.getCount();
    }
    return count;
  }

  public int cargoUsed() {
    int used = 0;
    for (int i = CARGO; i < cargoEnd(); i++) if (!inventory.getItem(i).isEmpty()) used++;
    return used;
  }

  public boolean automatic() { return entityData.get(AUTOMATIC); }

  public void stopDriving() {
    entityData.set(AUTOMATIC, false);
    command = lease = 0;
    clearActiveStatus();
  }

  private void clearActiveStatus() {
    if (status().equals("running") || status().equals("charging")) status("idle");
  }

  public void toggleAutomatic(Player p) {
    if (!validDriver(p)) return;
    boolean enabled = !automatic();
    entityData.set(AUTOMATIC, enabled);
    command = enabled ? 1 : 0;
    lease = 8;
    status(enabled ? "running" : "idle");
  }

  private boolean validDriver(Player p) {
    return getControllingPassenger() == p && owns(p) && p.isAlive()
        && p.containerMenu == p.inventoryMenu && !p.isSpectator();
  }

  public boolean editable(Player p) {
    return owns(p) && !isRemoved() && getPassengers().isEmpty() && distanceToSqr(p) < 100;
  }

  public void restoreChassis(ItemStack stack) {
    var data =
        stack
            .getOrDefault(
                net.minecraft.core.component.DataComponents.CUSTOM_DATA,
                net.minecraft.world.item.component.CustomData.EMPTY)
            .copyTag();
    double stored = data.getDoubleOr("BoringEnergy", 0);
    energy = Double.isFinite(stored) ? Math.clamp(stored, 0, BUFFER) : 0;
    fuelTicks = Math.clamp(data.getIntOr("BoringFuel", 0), 0, 1000000);
  }

  public void place(BlockPos pos, Direction facing, UUID owner) {
    this.owner = owner;
    anchor = pos.immutable();
    lightOrigin = anchor;
    setYRot(facing.toYRot());
    syncParts();
  }

  public Vec3 positionFor(BlockPos at, int size, Direction facing) {
    var right = facing.getClockWise();
    double offset = size % 2 == 0 ? .5 : 0;
    return new Vec3(
        at.getX() + .5 + right.getStepX() * offset,
        at.getY(),
        at.getZ() + .5 + right.getStepZ() * offset);
  }

  private void syncParts() {
    // A broken/removed shield preserves the mount's alignment until another size is installed.
    int size = has(HEAD) ? BoringParts.headSize(inventory.getItem(HEAD)) : headSize();
    entityData.set(HEAD_DATA, size);
    int bits = 0;
    for (int i = 0; i <= REAR; i++) if (has(i)) bits |= 1 << i;
    if (inventory.getItem(REAR).is(Infrastructure.BORING_GENERATOR.get())) bits |= 128;
    entityData.set(PARTS_DATA, bits);
    if (!inTransit()) setPos(positionFor(anchor, size, getDirection()));
    stopDriving();
  }

  public BlockPos cell(int lateral, int height, int forward) {
    return anchor
        .relative(getDirection(), forward)
        .relative(getDirection().getClockWise(), lateral)
        .above(height);
  }

  public List<AABB> shapes(BlockPos at, int size, Direction dir) {
    return shapesAt(positionFor(at, size, dir), size, dir);
  }

  private static AABB chassisBox(Vec3 pos, Direction dir) {
    return rect(pos, dir, -1.5, 1.5, 0, 37 / 16.0, -21 / 16.0, 20 / 16.0);
  }

  private static AABB shieldBox(Vec3 pos, int size, Direction dir) {
    return rect(pos, dir, -size / 2.0, size / 2.0, 0, size, 20 / 16.0, 28 / 16.0);
  }

  private static AABB rect(
      Vec3 p,
      Direction f,
      double l,
      double r,
      double bottom,
      double top,
      double back,
      double front) {
    var side = f.getClockWise();
    double x1 = p.x + side.getStepX() * l + f.getStepX() * back,
        z1 = p.z + side.getStepZ() * l + f.getStepZ() * back;
    double x2 = p.x + side.getStepX() * r + f.getStepX() * front,
        z2 = p.z + side.getStepZ() * r + f.getStepZ() * front;
    return new AABB(
        Math.min(x1, x2),
        p.y + bottom,
        Math.min(z1, z2),
        Math.max(x1, x2),
        p.y + top,
        Math.max(z1, z2));
  }

  public boolean loaded(AABB box) {
    if (!(level() instanceof ServerLevel l)) return false;
    for (var p :
        BlockPos.betweenClosed(
            (int) Math.floor(box.minX),
            (int) Math.floor(box.minY),
            (int) Math.floor(box.minZ),
            (int) Math.floor(box.maxX - 1e-5),
            (int) Math.floor(box.maxY - 1e-5),
            (int) Math.floor(box.maxZ - 1e-5)))
      if (!l.isInWorldBounds(p)
          || !l.hasChunkAt(p)
          || !l.shouldTickBlocksAt(
              net.minecraft.world.level.ChunkPos.pack(p.getX() >> 4, p.getZ() >> 4))) return false;
    return true;
  }

  public boolean fits(BlockPos at, int size, Direction facing, boolean ground) {
    return fitsPosition(positionFor(at, size, facing), size, facing, ground, true);
  }

  private static List<AABB> shapesAt(Vec3 pos, int size, Direction facing) {
    return List.of(chassisBox(pos, facing), shieldBox(pos, size, facing));
  }

  // Water can flow in from an open entrance during a paid step. The pump handles the
  // advancing face in BoringWork, so touching water behind it need not stop the drive.
  boolean blocksTravel(FluidState fluid, boolean excavating) {
    return !fluid.isEmpty() && !(excavating && has(WATER) && fluid.is(FluidTags.WATER));
  }

  private boolean fitsPosition(Vec3 at, int size, Direction facing, boolean ground, boolean entities) {
    for (var box : shapesAt(at, size, facing)) {
      if (!loaded(box)
          || !level().getWorldBorder().isWithinBounds(box)
          || level().getBlockCollisions(this, box.deflate(.001)).iterator().hasNext()) return false;
      for (var pos :
          BlockPos.betweenClosed(
              BlockPos.containing(box.minX, box.minY, box.minZ),
              BlockPos.containing(box.maxX - 1e-5, box.maxY - 1e-5, box.maxZ - 1e-5))) {
        if (blocksTravel(level().getFluidState(pos), inTransit() && travelForward)) return false;
      }
      if (entities && !level()
          .getEntities(this, box, e -> BoringContact.blocks(this, e))
          .isEmpty()) return false;
    }
    if (ground) {
      var floor = shapesAt(at, size, facing).getFirst();
      for (var pos :
          BlockPos.betweenClosed(
              BlockPos.containing(floor.minX, at.y - 1, floor.minZ),
              BlockPos.containing(floor.maxX - 1e-5, at.y - 1, floor.maxZ - 1e-5)))
        if (!level().hasChunkAt(pos)
            || !level().getBlockState(pos).isFaceSturdy(level(), pos, Direction.UP)) return false;
    }
    return true;
  }

  void replaceAfterWork(ItemStack[] contents) {
    loading = true;
    for (int i = 0; i < SIZE; i++) inventory.setItem(i, contents[i]);
    loading = false;
  }

  void refreshWorkParts() {
    if (!has(HEAD)) entityData.set(PARTS_DATA, parts() & ~1);
  }

  public boolean clearForPlacement() {
    return fits(anchor, 3, getDirection(), true);
  }

  public boolean canChange(int slot, ItemStack stack) {
    if (isVehicle()) return false;
    if (slot == HEAD && inTransit()) return false;
    if (slot == HEAD) return stack.isEmpty() || fits(anchor, BoringParts.headSize(stack), getDirection(), true);
    if (slot == REAR && !stack.is(Infrastructure.BORING_CARGO.get()))
      for (int i = CARGO + 54; i < CARGO_LIMIT; i++) if (!inventory.getItem(i).isEmpty()) return false;
    if (slot == LINING) {
      int capacity = stack.is(Infrastructure.BORING_LINING_ADVANCED.get()) ? 54 : stack.is(Infrastructure.BORING_LINING.get()) ? 27 : 0;
      if (capacity == 0)
        for (int i = LIGHTS; i < SIZE; i++) if (!inventory.getItem(i).isEmpty()) return false;
      for (int i = capacity; i < 54; i++) if (!inventory.getItem(supplySlot(i)).isEmpty()) return false;
    }
    return true;
  }

  public void input(Player p, int direction) {
    if (!validDriver(p)) return;
    if (direction < 0) entityData.set(AUTOMATIC, false);
    if (direction == 0 && !automatic()) clearActiveStatus();
    command = direction == 0 && automatic() ? 1 : Math.max(-1, Math.min(1, direction));
    lease = 8;
  }

  boolean forwardInputActive(Player player) {
    return command > 0 && lease > 0 && player.mayBuild() && validDriver(player) && getControllingPassenger() == player;
  }

  @Override
  public void tick() {
    if (contactBusy) return;
    super.tick();
    setDeltaMovement(Vec3.ZERO);
    if (level().isClientSide()) return;
    if (contactCooldown > 0) contactCooldown--;
    if (!(getControllingPassenger() instanceof Player p) || !validDriver(p) || lease-- <= 0) {
      stopDriving();
      return;
    }
    if (command == 0) { sendStatus(p); return; }
    charge();
    if (!inTransit()) {
      boolean moved = command > 0 ? BoringWork.advance(this, p) : reverse(p);
      if (!moved) {
        if (automatic() && !waitingToResume()) stopDriving();
        sendStatus(p); return;
      }
      if (!inTransit()) { stopDriving(); status("head_broken"); sendStatus(p); return; }
    }
    travel();
    if (automatic() && !status().equals("running") && !waitingToResume()) stopDriving();
    sendStatus(p);
  }

  private boolean waitingToResume() {
    return status().equals("contact") || status().equals("charging");
  }

  private void sendStatus(Player p) {
    String reason = status();
    if (tickCount % 10 != 0 && reason.equals(lastHudStatus)) return;
    lastHudStatus = reason;
    p.sendOverlayMessage(Component.translatable(
        "boring.ic2_infrastructure.hud", (int) energy,
        statusMessage(reason, energyRequired, energyDeficit), materialCount(), cargoUsed(),
        cargoEnd() - CARGO, Component.translatable(automatic()
            ? "boring.ic2_infrastructure.auto.running" : "boring.ic2_infrastructure.auto.manual")));
  }

  private void charge() {
    var battery = inventory.getItem(BATTERY);
    if (battery.getItem() instanceof IElectricItem electric) {
      double budget = 32 * Math.pow(4, Math.min(3, Math.max(0, electric.getTier(battery) - 1)));
      energy +=
          ElectricItem.manager.discharge(
              battery, Math.min(BUFFER - energy, budget), Integer.MAX_VALUE, true, true, false);
    }
    if (inventory.getItem(REAR).is(Infrastructure.BORING_GENERATOR.get()) && energy < BUFFER) {
      var fuel = inventory.getItem(FUEL);
      if (fuelTicks <= 0 && BoringParts.accepts(FUEL, fuel)) {
        fuelTicks = ic2.compat.FuelCompat.burnTime(fuel);
        fuel.shrink(1);
      }
      if (fuelTicks > 0) {
        energy = Math.min(BUFFER, energy + InfrastructureConfig.boring.generatorPower.get());
        fuelTicks--;
      }
    }
  }

  // Simulate usable reserve here; actual transfer still happens at the per-tick limit.
  String energyShortage(int cost) {
    energyRequired = cost;
    if (cost > BUFFER) {
      energyDeficit = cost - (int) BUFFER;
      return "energy_capacity";
    }
    double missing = cost - energy;
    var battery = inventory.getItem(BATTERY);
    if (battery.getItem() instanceof IElectricItem) {
      missing -= ElectricItem.manager.discharge(battery, missing, Integer.MAX_VALUE, true, true, true);
    }
    if (missing > 0 && inventory.getItem(REAR).is(Infrastructure.BORING_GENERATOR.get())) {
      long burnTicks = fuelTicks;
      var fuel = inventory.getItem(FUEL);
      if (BoringParts.accepts(FUEL, fuel)) {
        burnTicks += (long) fuel.getCount() * ic2.compat.FuelCompat.burnTime(fuel);
      }
      missing -= burnTicks * InfrastructureConfig.boring.generatorPower.get();
    }
    if (missing > 0) {
      energyDeficit = (int) Math.ceil(missing);
      return "energy";
    }
    energyDeficit = (int) Math.ceil(cost - energy);
    return "charging";
  }

  private boolean reverse(Player p) {
    var dest = anchor.relative(getDirection().getOpposite());
    int cost = workEnergy(InfrastructureConfig.boring.moveEnergy.get());
    if (energy < cost) {
      status(energyShortage(cost));
      return false;
    }
    if (!fits(dest, headSize(), getDirection(), true)) {
      status("space");
      return false;
    }
    energy -= cost;
    advanceAnchor(dest);
    return true;
  }

  void advanceAnchor(BlockPos dest) {
    if (inTransit()) throw new IllegalStateException("A construction step is already in progress");
    travelTarget = dest.immutable();
    travelForward = dest.equals(anchor.relative(getDirection()));
    travelProgress = 0;
    travelSign = 1;
    travelGear = speedGear;
    int drillFactor = inventory.getItem(DRILL).is(Ic2Items.IRIDIUM_DRILL) ? 1
        : inventory.getItem(DRILL).is(Ic2Items.DIAMOND_DRILL) ? 2 : 3;
    travelTicks = Math.max(4, (int) Math.ceil((double) InfrastructureConfig.boring.stepTicks.get()
        * headSize() * drillFactor / 3 / InfrastructureConfig.boring.gearSpeed[speedGear].get()));
  }

  private void travel() {
    int sign = command == (travelForward ? 1 : -1) ? 1 : -1;
    int progress = Math.clamp(travelProgress + sign, 0, travelTicks);
    Vec3 from = positionFor(anchor, headSize(), getDirection());
    Vec3 to = positionFor(travelTarget, headSize(), getDirection());
    Vec3 next = from.lerp(to, (double) progress / travelTicks);
    if (!fitsPosition(next, headSize(), getDirection(), true, false)) { status("space"); return; }
    if (!(getControllingPassenger() instanceof Player player)) { stopDriving(); return; }
    String contact = BoringContact.check(this, player, shapesAt(next, headSize(), getDirection()), command > 0);
    if (contact != null) { status(contact); return; }
    if (progress == 0 && travelProgress == 0) {
      travelTarget = null; // Cancelling before any travel is not a paid reversal.
      status("idle");
      return;
    }
    if (sign != travelSign) {
      int cost = (int) Math.ceil(InfrastructureConfig.boring.moveEnergy.get()
          * InfrastructureConfig.boring.gearEnergy[travelGear].get());
      if (energy < cost) { status(energyShortage(cost)); return; }
      energy -= cost;
      travelSign = sign;
    }
    travelProgress = progress;
    setPos(next);
    status("running");
    if (progress == travelTicks || progress == 0) {
      if (progress == travelTicks) anchor = travelTarget;
      travelTarget = null;
      travelProgress = 0;
      if (!has(HEAD)) { command = lease = 0; status("head_broken"); }
    }
  }

  public boolean turn(Player p) {
    if (!editable(p)) return false;
    if (inTransit()) { status("finish_step"); return false; }
    var dir = getDirection().getClockWise();
    // Turning requires the full swept square, not just the destination silhouette.
    Vec3 center = positionFor(anchor, headSize(), getDirection());
    double radius = Math.sqrt(Math.pow(headSize() / 2.0, 2) + Math.pow(1.75, 2));
    var sweep =
        new AABB(
            center.x - radius,
            center.y,
            center.z - radius,
            center.x + radius,
            center.y + headSize(),
            center.z + radius);
    if (!loaded(sweep)
        || !level().noCollision(this, sweep.deflate(.001))
        || !fits(anchor, headSize(), dir, true)) {
      status("space");
      return false;
    }
    setYRot(dir.toYRot());
    syncParts();
    return true;
  }

  public void open(Player p) {
    if (!owns(p)) return;
    stopDriving();
    if (p.getVehicle() == this) p.stopRiding();
    p.openMenu(
        new SimpleMenuProvider(
            (id, inv, who) -> new BoringMenu(id, inv, this),
            Component.translatable("entity.ic2_infrastructure.boring_machine")));
  }

  @Override
  public InteractionResult interact(Player p, InteractionHand hand, Vec3 hit) {
    if (!owns(p)) {
      if (!level().isClientSide()) p.sendOverlayMessage(Component.translatable("boring.ic2_infrastructure.owner"));
      return InteractionResult.SUCCESS;
    }
    if (!level().isClientSide()) {
      if (p.isSecondaryUseActive()) open(p);
      else if (!isVehicle()) p.startRiding(this);
    }
    return InteractionResult.SUCCESS;
  }

  @Override
  public LivingEntity getControllingPassenger() {
    return getFirstPassenger() instanceof Player p ? p : null;
  }

  @Override
  protected boolean canAddPassenger(Entity e) {
    return getPassengers().isEmpty() && e instanceof Player p && owns(p);
  }

  @Override
  protected void positionRider(Entity p, MoveFunction move) {
    var f = getDirection();
    move.accept(p, getX() - f.getStepX() * .1, getY() + 1.08, getZ() - f.getStepZ() * .1);
  }

  @Override
  public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
    for (int distance = 2; distance <= 5; distance++)
      for (var dir :
          List.of(
              getDirection().getOpposite(),
              getDirection().getClockWise(),
              getDirection().getCounterClockWise())) {
        Vec3 candidate = position().add(dir.getStepX() * distance, 0, dir.getStepZ() * distance);
        AABB box = passenger.getBoundingBox().move(candidate.subtract(passenger.position()));
        BlockPos floor = BlockPos.containing(candidate).below();
        if (!level().hasChunkAt(floor)
            || !level().getBlockState(floor).isFaceSturdy(level(), floor, Direction.UP)) continue;
        boolean safe = true;
        for (var p :
            BlockPos.betweenClosed(
                BlockPos.containing(box.minX, box.minY, box.minZ),
                BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
          if (!level().hasChunkAt(p) || !level().getFluidState(p).isEmpty()) {
            safe = false;
            break;
          }
          for (var shape : level().getBlockState(p).getCollisionShape(level(), p).toAabbs())
            if (shape.move(p).intersects(box)) safe = false;
        }
        if (safe
            && level()
                .getEntities(this, box, e -> e != passenger && e.isAlive() && !e.isSpectator())
                .isEmpty()) return candidate;
      }
    // The seat already has player clearance. Never invent a point above a low tunnel ceiling.
    // Exiting here can overlap our non-pushing vehicle, but cannot put the rider into its roof.
    return passenger.position();
  }

  @Override
  protected AABB makeBoundingBox(Vec3 pos) {
    var dir = getDirection();
    var chassis = chassisBox(pos, dir);
    return hasInstalledShield() ? chassis.minmax(shieldBox(pos, headSize(), dir)) : chassis;
  }

  private boolean hasInstalledShield() {
    return entityData != null && (parts() & (1 << HEAD)) != 0;
  }

  public boolean intersectsCollision(AABB area) {
    var pos = position();
    var dir = getDirection();
    return chassisBox(pos, dir).intersects(area)
        || (hasInstalledShield() && shieldBox(pos, headSize(), dir).intersects(area));
  }

  public VoxelShape collisionShape() {
    var pos = position();
    var dir = getDirection();
    var chassis = Shapes.create(chassisBox(pos, dir));
    return hasInstalledShield()
        ? Shapes.joinUnoptimized(chassis, Shapes.create(shieldBox(pos, headSize(), dir)), BooleanOp.OR)
        : chassis;
  }

  @Override
  public void setYRot(float yaw) {
    var previous = getDirection();
    super.setYRot(yaw);
    if (entityData != null && getDirection() != previous) setBoundingBox(makeBoundingBox());
  }

  @Override
  protected InterpolationHandler createInterpolationHandler() {
    return LinearInterpolationHandler.create(this, 2);
  }

  @Override
  public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
    super.onSyncedDataUpdated(key);
    if (key == HEAD_DATA || key == PARTS_DATA) setBoundingBox(makeBoundingBox());
  }

  @Override
  public boolean isClientAuthoritative() {
    return false;
  }

  @Override
  protected boolean isLocalClientAuthoritative() {
    return false;
  }

  @Override
  public boolean isPickable() {
    return !isRemoved();
  }

  @Override
  public boolean canBeCollidedWith(Entity e) {
    return !isRemoved();
  }

  @Override
  public boolean isPushable() {
    return false;
  }

  @Override
  public boolean hurtServer(ServerLevel l, DamageSource source, float amount) {
    if (source.getEntity() instanceof Player p && p.isShiftKeyDown() && editable(p)) {
      // Real construction blocks, including the sealed end face, stay in the world.
      var chassis = new ItemStack(Infrastructure.BORING_MACHINE.get());
      var data = new net.minecraft.nbt.CompoundTag();
      data.putDouble("BoringEnergy", energy);
      data.putInt("BoringFuel", fuelTicks);
      chassis.set(
          net.minecraft.core.component.DataComponents.CUSTOM_DATA,
          net.minecraft.world.item.component.CustomData.of(data));
      spawnAtLocation(l, chassis);
      for (int i = 0; i < SIZE; i++)
        if (!inventory.getItem(i).isEmpty()) spawnAtLocation(l, inventory.removeItemNoUpdate(i));
      discard();
      return true;
    }
    return false;
  }

  @Override
  protected void addAdditionalSaveData(ValueOutput out) {
    if (owner != null) out.putString("Owner", owner.toString());
    out.store("Anchor", BlockPos.CODEC, anchor);
    out.putInt("Facing", getDirection().get2DDataValue());
    out.putDouble("Energy", energy);
    out.putInt("Fuel", fuelTicks);
    out.putInt("ContactCooldown", contactCooldown);
    out.putInt("StorageVersion", 2);
    if (!liningMaterial.isEmpty()) out.store("LiningMaterial", ItemStack.CODEC, liningMaterial);
    out.putInt("Lining", liningMode);
    out.putInt("LightSpacing", lightSpacing);
    out.store("LightOrigin", BlockPos.CODEC, lightOrigin);
    out.putInt("Gear", speedGear);
    out.putInt("MountSize", headSize());
    if (inTransit()) {
      out.store("TravelTarget", BlockPos.CODEC, travelTarget);
      out.putInt("TravelTicks", travelTicks);
      out.putInt("TravelProgress", travelProgress);
      out.putInt("TravelSign", travelSign);
      out.putInt("TravelGear", travelGear);
    }
    var items = out.childrenList("Items");
    for (int i = 0; i < SIZE; i++)
      if (!inventory.getItem(i).isEmpty()) {
        var child = items.addChild();
        child.putInt("Slot", i);
        child.store("Stack", ItemStack.CODEC, inventory.getItem(i));
      }
    var cache = out.childrenList("PendingLoot");
    lootCache.forEach((pos, loot) -> loot.save(cache.addChild(), pos));
  }

  @Override
  protected void readAdditionalSaveData(ValueInput in) {
    loading = true;
    inventory.clearContent();
    try {
      owner = UUID.fromString(in.getStringOr("Owner", ""));
    } catch (IllegalArgumentException e) {
      owner = null;
    }
    anchor = in.read("Anchor", BlockPos.CODEC).orElse(blockPosition());
    setYRot(Direction.from2DDataValue(in.getIntOr("Facing", 2)).toYRot());
    double savedEnergy = in.getDoubleOr("Energy", 0);
    energy = Double.isFinite(savedEnergy) ? Math.clamp(savedEnergy, 0, BUFFER) : 0;
    fuelTicks = Math.clamp(in.getIntOr("Fuel", 0), 0, 1000000);
    contactCooldown = Math.clamp(in.getIntOr("ContactCooldown", 0), 0, InfrastructureConfig.boring.contactInterval.get());
    lightOrigin = in.read("LightOrigin", BlockPos.CODEC).orElse(anchor);
    lightSpacing = switch (in.getIntOr("LightSpacing", 8)) {
      case 0 -> 0;
      case 4 -> 4;
      case 12 -> 12;
      default -> 8;
    };
    liningMode = Math.clamp(in.getIntOr("Lining", 1), 0, 2);
    speedGear = Math.clamp(in.getIntOr("Gear", 0), 0, 2);
    int mount = in.getIntOr("MountSize", 3);
    entityData.set(HEAD_DATA, mount == 4 || mount == 5 || mount == 7 ? mount : 3);
    for (var child : in.childrenListOrEmpty("Items")) {
      int slot = child.getIntOr("Slot", -1);
      if (slot >= 0 && slot < SIZE)
        inventory.setItem(slot, child.read("Stack", ItemStack.CODEC).orElse(ItemStack.EMPTY));
    }
    liningMaterial = in.read("LiningMaterial", ItemStack.CODEC).orElse(ItemStack.EMPTY);
    if (in.getIntOr("StorageVersion", 1) < 2) {
      liningMaterial = inventory.getItem(MATERIAL).copyWithCount(1);
      // Retain all old cargo IDs. Move matching building supplies into the new dedicated store.
      if (has(LINING) && !liningMaterial.isEmpty())
        for (int slot = CARGO; slot < 36; slot++) {
          var stack = inventory.getItem(slot);
          if (ItemStack.isSameItemSameComponents(stack, liningMaterial))
            for (int i = 0; i < supplyCapacity() && !stack.isEmpty(); i++) {
              int target = supplySlot(i); var dst = inventory.getItem(target);
              if (dst.isEmpty() || ItemStack.isSameItemSameComponents(dst, stack)) {
                int amount = Math.min(stack.getCount(), Math.min(64, stack.getMaxStackSize()) - dst.getCount());
                if (amount > 0) {
                  if (dst.isEmpty()) inventory.setItem(target, stack.copyWithCount(amount));
                  else dst.grow(amount);
                  stack.shrink(amount);
                }
              }
            }
        }
    }
    lootCache.clear();
    for (var child : in.childrenListOrEmpty("PendingLoot")) BoringWork.Loot.load(child, lootCache);
    loading = false;
    travelTarget = in.read("TravelTarget", BlockPos.CODEC).orElse(null);
    if (travelTarget != null && (!travelTarget.equals(anchor.relative(getDirection()))
        && !travelTarget.equals(anchor.relative(getDirection().getOpposite())))) travelTarget = null;
    travelTicks = Math.clamp(in.getIntOr("TravelTicks", 4), 4, 1000000);
    travelProgress = Math.clamp(in.getIntOr("TravelProgress", 0), 0, travelTicks);
    travelSign = in.getIntOr("TravelSign", 1) == -1 ? -1 : 1;
    travelGear = Math.clamp(in.getIntOr("TravelGear", speedGear), 0, 2);
    travelForward = travelTarget != null && travelTarget.equals(anchor.relative(getDirection()));
    syncParts();
    if (inTransit()) setPos(positionFor(anchor, headSize(), getDirection()).lerp(
        positionFor(travelTarget, headSize(), getDirection()), (double) travelProgress / travelTicks));
    stopDriving();
    status("idle");
  }
}
