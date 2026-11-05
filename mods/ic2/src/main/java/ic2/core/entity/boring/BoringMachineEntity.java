package ic2.core.entity.boring;

import static ic2.core.entity.boring.BoringParts.*;

import ic2.api.item.ElectricItem;
import ic2.api.item.IElectricItem;
import ic2.core.init.IC2Config;
import ic2.core.ref.Ic2Items;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.*;

/** A server-owned, cardinal, grid-step vehicle. It never requests chunk tickets. */
public final class BoringMachineEntity extends Entity {
  private static final EntityDataAccessor<Integer> HEAD_DATA =
      SynchedEntityData.defineId(BoringMachineEntity.class, EntityDataSerializers.INT);
  private static final EntityDataAccessor<Integer> PARTS_DATA =
      SynchedEntityData.defineId(BoringMachineEntity.class, EntityDataSerializers.INT);
  private static final EntityDataAccessor<String> STATUS =
      SynchedEntityData.defineId(BoringMachineEntity.class, EntityDataSerializers.STRING);
  public final SimpleContainer inventory =
      new SimpleContainer(SIZE) {
        @Override
        public void setChanged() {
          super.setChanged();
          if (!level().isClientSide() && !loading) syncParts();
        }
      };
  private UUID owner;
  private BlockPos anchor = BlockPos.ZERO;
  private boolean loading;
  private int command, lease, cooldown, fuelTicks;
  public int liningMode = 1;
  public double energy;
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
  }

  public BlockPos anchor() {
    return anchor;
  }

  public boolean owns(Player p) {
    return owner != null && owner.equals(p.getUUID());
  }

  public boolean has(int slot) {
    return !inventory.getItem(slot).isEmpty();
  }

  public int cargoEnd() {
    return inventory.getItem(REAR).is(Ic2Items.BORING_CARGO) ? SIZE : 18;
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
    int size = BoringParts.headSize(inventory.getItem(HEAD));
    entityData.set(HEAD_DATA, size);
    int bits = 0;
    for (int i = 0; i <= REAR; i++) if (has(i)) bits |= 1 << i;
    if (inventory.getItem(REAR).is(Ic2Items.BORING_GENERATOR)) bits |= 128;
    entityData.set(PARTS_DATA, bits);
    setPos(positionFor(anchor, size, getDirection()));
    command = lease = 0;
  }

  public BlockPos cell(int lateral, int height, int forward) {
    return anchor
        .relative(getDirection(), forward)
        .relative(getDirection().getClockWise(), lateral)
        .above(height);
  }

  public List<AABB> shapes(BlockPos at, int size, Direction dir) {
    Vec3 p = positionFor(at, size, dir);
    // Actual accepted model bounds, expressed in forward/right axes.
    return List.of(
        rect(p, dir, -1.5, 1.5, 0, 37 / 16.0, -21 / 16.0, 20 / 16.0),
        rect(p, dir, -size / 2.0, size / 2.0, 0, size, 20 / 16.0, 28 / 16.0));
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
    for (var box : shapes(at, size, facing)) {
      if (!loaded(box)
          || !level().getWorldBorder().isWithinBounds(box)
          || !level().noCollision(this, box.deflate(.001))) return false;
      for (var pos :
          BlockPos.betweenClosed(
              BlockPos.containing(box.minX, box.minY, box.minZ),
              BlockPos.containing(box.maxX - 1e-5, box.maxY - 1e-5, box.maxZ - 1e-5)))
        if (!level().getFluidState(pos).isEmpty()) return false;
      if (!level()
          .getEntities(this, box, e -> e.isAlive() && !hasPassenger(e) && !e.isSpectator())
          .isEmpty()) return false;
    }
    if (ground) {
      var floor = shapes(at, size, facing).getFirst();
      for (var pos :
          BlockPos.betweenClosed(
              BlockPos.containing(floor.minX, at.getY() - 1, floor.minZ),
              BlockPos.containing(floor.maxX - 1e-5, at.getY() - 1, floor.maxZ - 1e-5)))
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

  public boolean clearForPlacement() {
    return fits(anchor, 3, getDirection(), true);
  }

  public boolean canChange(int slot, ItemStack stack) {
    if (isVehicle()) return false;
    if (slot == HEAD) return fits(anchor, BoringParts.headSize(stack), getDirection(), true);
    if (slot == REAR && !stack.is(Ic2Items.BORING_CARGO))
      for (int i = 18; i < SIZE; i++) if (!inventory.getItem(i).isEmpty()) return false;
    return true;
  }

  public void input(Player p, int direction) {
    if (getControllingPassenger() != p
        || !owns(p)
        || p.containerMenu != p.inventoryMenu
        || p.isSpectator()) return;
    command = Math.max(-1, Math.min(1, direction));
    lease = 8;
  }

  @Override
  public void tick() {
    super.tick();
    setDeltaMovement(Vec3.ZERO);
    if (level().isClientSide()) return;
    if (cooldown > 0) cooldown--;
    if (!(getControllingPassenger() instanceof Player p)
        || !owns(p)
        || p.containerMenu != p.inventoryMenu
        || lease-- <= 0) {
      command = 0;
      status("idle");
      return;
    }
    if (command == 0) {
      status("idle");
      return;
    }
    charge();
    if (cooldown == 0) {
      boolean moved = command > 0 ? BoringWork.advance(this, p) : reverse(p);
      if (moved) {
        cooldown =
            IC2Config.balance.boring.stepTicks.get()
                * headSize()
                * headSize()
                * (inventory.getItem(DRILL).is(Ic2Items.IRIDIUM_DRILL)
                    ? 1
                    : inventory.getItem(DRILL).is(Ic2Items.DIAMOND_DRILL) ? 2 : 3)
                / 9;
        status("running");
      }
    }
    if (tickCount % 10 == 0)
      p.sendOverlayMessage(
          Component.translatable(
              "boring.ic2.hud", (int) energy, Component.translatable("boring.ic2." + status())));
  }

  private void charge() {
    var battery = inventory.getItem(BATTERY);
    if (battery.getItem() instanceof IElectricItem electric) {
      double budget = 32 * Math.pow(4, Math.min(3, Math.max(0, electric.getTier(battery) - 1)));
      energy +=
          ElectricItem.manager.discharge(
              battery, Math.min(BUFFER - energy, budget), Integer.MAX_VALUE, true, true, false);
    }
    if (inventory.getItem(REAR).is(Ic2Items.BORING_GENERATOR) && energy < BUFFER) {
      var fuel = inventory.getItem(FUEL);
      if (fuelTicks <= 0 && BoringParts.accepts(FUEL, fuel)) {
        fuelTicks = ic2.compat.FuelCompat.burnTime(fuel);
        fuel.shrink(1);
      }
      if (fuelTicks > 0) {
        energy = Math.min(BUFFER, energy + IC2Config.balance.boring.generatorPower.get());
        fuelTicks--;
      }
    }
  }

  private boolean reverse(Player p) {
    var dest = anchor.relative(getDirection().getOpposite());
    int cost = IC2Config.balance.boring.moveEnergy.get();
    if (energy < cost) {
      status("energy");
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
    anchor = dest.immutable();
    setPos(positionFor(anchor, headSize(), getDirection()));
  }

  public boolean turn(Player p) {
    if (!editable(p)) return false;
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
    command = lease = 0;
    if (p.getVehicle() == this) p.stopRiding();
    p.openMenu(
        new SimpleMenuProvider(
            (id, inv, who) -> new BoringMenu(id, inv, this),
            Component.translatable("entity.ic2.boring_machine")));
  }

  @Override
  public InteractionResult interact(Player p, InteractionHand hand, Vec3 hit) {
    if (!owns(p)) {
      if (!level().isClientSide()) p.sendOverlayMessage(Component.translatable("boring.ic2.owner"));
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
    int size = entityData == null ? 3 : headSize();
    var f = getDirection();
    return rect(pos, f, -1.5, 1.5, 0, 37 / 16.0, -21 / 16.0, 20 / 16.0)
        .minmax(rect(pos, f, -size / 2.0, size / 2.0, 0, size, 20 / 16.0, 28 / 16.0));
  }

  @Override
  public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
    super.onSyncedDataUpdated(key);
    if (key == HEAD_DATA) setBoundingBox(makeBoundingBox(position()));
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
      var chassis = new ItemStack(Ic2Items.BORING_MACHINE);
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
    out.putInt("Lining", liningMode);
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
    liningMode = Math.clamp(in.getIntOr("Lining", 1), 0, 2);
    for (var child : in.childrenListOrEmpty("Items")) {
      int slot = child.getIntOr("Slot", -1);
      if (slot >= 0 && slot < SIZE)
        inventory.setItem(slot, child.read("Stack", ItemStack.CODEC).orElse(ItemStack.EMPTY));
    }
    lootCache.clear();
    for (var child : in.childrenListOrEmpty("PendingLoot")) BoringWork.Loot.load(child, lootCache);
    loading = false;
    syncParts();
    command = lease = cooldown = 0;
    status("idle");
  }
}
