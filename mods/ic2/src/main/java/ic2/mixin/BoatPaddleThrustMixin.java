package ic2.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import ic2.api.entity.boat.AbstractBoatEntity;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AbstractBoat.class)
public abstract class BoatPaddleThrustMixin {
  @WrapOperation(
      method = "controlBoat",
      at =
          @At(
              value = "INVOKE",
              target = "Lnet/minecraft/world/phys/Vec3;add(DDD)Lnet/minecraft/world/phys/Vec3;"),
      require = 1)
  private Vec3 ic2$applyPaddleThrust(
      Vec3 movement, double x, double y, double z, Operation<Vec3> add) {
    if ((Object) this instanceof AbstractBoatEntity boat) {
      float thrust = boat.getPaddleThrustMultiplier();
      return add.call(movement, x * thrust, y, z * thrust);
    }
    return add.call(movement, x, y, z);
  }
}
