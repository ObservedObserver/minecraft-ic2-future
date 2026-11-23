package dev.ic2.infrastructure.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.ic2.infrastructure.boring.BoringMachineEntity;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.EntityGetter;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EntityGetter.class)
public interface BoringCollisionMixin {
  @WrapOperation(
      method = "getEntityCollisions",
      at = @At(value = "INVOKE",
          target = "Lnet/minecraft/world/level/EntityGetter;getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;"),
      require = 1)
  private List<Entity> infrastructure$findCollisionCandidates(
      EntityGetter level, Entity source, AABB area, Predicate<? super Entity> canCollide,
      Operation<List<Entity>> original) {
    // Vanilla searches for origins up to 2 blocks sideways and 4 below the query.
    // The largest shield extends 3.5 sideways and 7 upward, even across section boundaries.
    var search = area.inflate(1.5, 0, 1.5).expandTowards(0, -3, 0);
    Predicate<Entity> overlaps = entity -> entity instanceof BoringMachineEntity machine
        ? machine.intersectsCollision(area)
        : entity.getBoundingBox().intersects(area);
    return original.call(level, source, search, overlaps.and(canCollide));
  }

  @WrapOperation(
      method = "getEntityCollisions",
      at = @At(value = "INVOKE",
          target = "Lnet/minecraft/world/phys/shapes/Shapes;create(Lnet/minecraft/world/phys/AABB;)Lnet/minecraft/world/phys/shapes/VoxelShape;"),
      require = 1)
  private VoxelShape infrastructure$collisionShape(
      AABB bounds, Operation<VoxelShape> original, @Local(ordinal = 1) Entity entity) {
    return entity instanceof BoringMachineEntity machine
        ? machine.collisionShape()
        : original.call(bounds);
  }
}
