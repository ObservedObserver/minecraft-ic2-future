package dev.firearms;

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
    private static final EntityDataAccessor<Integer> ROUNDS = SynchedEntityData.defineId(GunnerSeat.class,EntityDataSerializers.INT);

    public GunnerSeat(EntityType<? extends GunnerSeat> type, Level level) {
        super(type,level);
        noPhysics=true;
        setNoGravity(true);
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder data) { data.define(ROUNDS,0); }
    public int rounds() { return entityData.get(ROUNDS); }
    void setRounds(int count) { entityData.set(ROUNDS,count); }

    @Override public void tick() {
        super.tick();
        if (level().getBlockEntity(blockPosition()) instanceof HeavyMachineGunStation station
                && getFirstPassenger() instanceof net.minecraft.world.entity.player.Player player && player.isAlive()
                && !player.isSpectator() && station.attach(this)) {
            if (!level().isClientSide()) setRounds(station.rounds());
        } else if (!level().isClientSide()) discard();
    }
    @Override protected void positionRider(Entity passenger, Entity.MoveFunction move) {
        // Fixed pivot lets the player turn a full circle without sweeping through adjacent blocks.
        move.accept(passenger,getX(),getY(),getZ());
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
