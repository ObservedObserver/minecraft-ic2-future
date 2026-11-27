package dev.firearms;

import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.Vec3;

public final class GunnerSeat extends Entity {
    private static final double OPERATOR_DISTANCE = .77;
    private static final EntityDataAccessor<Integer> ROUNDS = SynchedEntityData.defineId(GunnerSeat.class,EntityDataSerializers.INT);

    private static final EntityDataAccessor<Long> RELOAD_END = SynchedEntityData.defineId(GunnerSeat.class, EntityDataSerializers.LONG);
    // -1 means no accessible adjacent ammo box. The mounted belt is reported separately.
    private static final EntityDataAccessor<Integer> BOX_ROUNDS = SynchedEntityData.defineId(GunnerSeat.class, EntityDataSerializers.INT);
    public long reloadEnd() { return entityData.get(RELOAD_END); }
    void setReloadEnd(long end) { entityData.set(RELOAD_END, end); }
    public boolean reload(ServerPlayer player) {
        return level().getBlockEntity(blockPosition()) instanceof HeavyMachineGunStation station && station.manualReload(player, this);
    }

    public GunnerSeat(EntityType<? extends GunnerSeat> type, Level level) {
        super(type,level);
        noPhysics=true;
        setNoGravity(true);
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder data) {
        data.define(ROUNDS, 0);
        data.define(RELOAD_END, 0L);
        data.define(BOX_ROUNDS, -1);
    }
    public int rounds() { return entityData.get(ROUNDS); }
    public int boxRounds() { return entityData.get(BOX_ROUNDS); }
    public int availableRounds() { return rounds() + Math.max(0, boxRounds()); }
    void setBoxRounds(int count) { entityData.set(BOX_ROUNDS, count); }
    public boolean isVulcan() { return level().getBlockState(blockPosition()).is(Firearms.VULCAN_GUN.get()); }
    void setRounds(int count) { entityData.set(ROUNDS,count); }

    @Override public void tick() {
        super.tick();
        if (level().getBlockEntity(blockPosition()) instanceof HeavyMachineGunStation station
                && getFirstPassenger() instanceof net.minecraft.world.entity.player.Player player && player.isAlive()
                && !player.isSpectator() && station.attach(this)) {
            if (player instanceof ServerPlayer operator) station.tickOperator(operator, this);
        } else if (!level().isClientSide()) discard();
    }
    @Override protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (!level().isClientSide() && level().hasChunkAt(blockPosition())
                && level().getBlockEntity(blockPosition()) instanceof HeavyMachineGunStation station) station.detach(this);
    }
    @Override protected void positionRider(Entity passenger, Entity.MoveFunction move) {
        Vec3 pivot = position();
        Vec3 behind = Vec3.directionFromRotation(0, passenger.getYRot()).scale(-OPERATOR_DISTANCE);
        var boundsAtPivot = passenger.getBoundingBox().move(pivot.subtract(passenger.position()));
        // Keep the seat on the gun and clip the operator's movement against nearby blocks.
        Vec3 offset = Entity.collideBoundingBox(passenger, behind, boundsAtPivot, level(), List.of());
        Vec3 operator = pivot.add(offset);
        move.accept(passenger, operator.x, operator.y, operator.z);
    }
    @Override public Vec3 getDismountLocationForPassenger(LivingEntity rider) {
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            Vec3 landing=DismountHelper.findSafeDismountLocation(rider.getType(),level(),blockPosition().relative(dir),true);
            if (landing!=null) return landing;
        }
        return Vec3.atBottomCenterOf(blockPosition().above());
    }
    public boolean shoot(ServerPlayer player) {
        return level().getBlockEntity(blockPosition()) instanceof HeavyMachineGunStation station && station.shoot(player,this);
    }
    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) { return false; }
    @Override protected void readAdditionalSaveData(ValueInput input) {}
    @Override protected void addAdditionalSaveData(ValueOutput output) {}
}
