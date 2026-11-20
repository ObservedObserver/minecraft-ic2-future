package ic2.core.entity.boat;

import ic2.api.entity.boat.AbstractBoatEntity;
import ic2.api.entity.boat.BoatType;
import ic2.api.item.ElectricItem;
import ic2.core.ref.Ic2BoatTypes;
import ic2.core.util.StackUtil;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class ElectricBoatEntity extends AbstractBoatEntity {
  private static final int POWER_COST = 4;
  private static final EntityDataAccessor<Boolean> POWERED =
      SynchedEntityData.defineId(ElectricBoatEntity.class, EntityDataSerializers.BOOLEAN);

  public ElectricBoatEntity(EntityType<? extends AbstractBoatEntity> entityType, Level world) {
    super(entityType, world);
  }

  @SuppressWarnings("unused")
  public ElectricBoatEntity(
      EntityType<? extends AbstractBoatEntity> entityType,
      Level world,
      double x,
      double y,
      double z) {
    /* This method are used by reflection. */
    super(entityType, world, x, y, z);
  }

  @Override
  public BoatType getOverrideBoatType() {
    return Ic2BoatTypes.ELECTRIC;
  }

  @Override
  public boolean brokenByFalling() {
    return false;
  }

  public boolean fireImmune() {
    return true;
  }

  public boolean isOnFire() {
    return false;
  }

  @Override
  protected void defineSynchedData(SynchedEntityData.Builder builder) {
    super.defineSynchedData(builder);
    builder.define(POWERED, false);
  }

  @Override
  public float getPaddleThrustMultiplier() {
    return this.getEntityData().get(POWERED) ? 1.5F : 0.25F;
  }

  @Override
  public void tick() {
    if (!this.level().isClientSide()) {
      this.getEntityData().set(
          POWERED, this.getControllingPassenger() instanceof Player player && consumePower(player));
    }

    super.tick();

    if (!this.level().isClientSide()
        && this.level().getFluidState(this.blockPosition()).is(FluidTags.LAVA)) {
      Entity rider = this.getControllingPassenger();
      if (rider != null) {
        rider.igniteForSeconds(5);
      }
    }
  }

  private static boolean consumePower(Player player) {
    for (var slot : ic2.core.slot.ArmorSlot.getAll()) {
      ItemStack stack = player.getItemBySlot(slot);
      if (!StackUtil.isEmpty(stack)
          && ElectricItem.manager.discharge(stack, POWER_COST, Integer.MAX_VALUE, true, true, true)
              == POWER_COST) {
        return ElectricItem.manager.discharge(
                stack, POWER_COST, Integer.MAX_VALUE, true, true, false)
            == POWER_COST;
      }
    }
    return false;
  }
}
