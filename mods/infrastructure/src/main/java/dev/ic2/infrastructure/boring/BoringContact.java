package dev.ic2.infrastructure.boring;

import static dev.ic2.infrastructure.boring.BoringParts.*;

import dev.ic2.infrastructure.InfrastructureConfig;
import java.util.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;

/** Contact damage is a separate stopped action, never part of the terrain/inventory transaction. */
final class BoringContact {
  static boolean blocks(BoringMachineEntity machine, Entity entity) {
    return entity.isAlive()
        && !machine.hasPassenger(entity)
        && !entity.isSpectator()
        && !(entity instanceof ItemEntity)
        && !(entity instanceof ExperienceOrb);
  }

  static boolean attackable(Entity entity) {
    return entity instanceof Mob
        && !entity.hasCustomName()
        && !(entity instanceof TamableAnimal pet && pet.isTame())
        && !(entity instanceof AbstractHorse horse && horse.isTamed())
        && !(entity instanceof OwnableEntity owned && owned.getOwnerReference() != null);
  }

  static List<Entity> blockers(BoringMachineEntity machine, List<AABB> boxes) {
    Map<Integer, Entity> unique = new LinkedHashMap<>();
    for (var box : boxes)
      for (var entity : machine.level().getEntities(machine, box, e -> blocks(machine, e)))
        unique.put(entity.getId(), entity);
    return new ArrayList<>(unique.values());
  }

  static boolean protectedOccupant(BoringMachineEntity machine, List<AABB> boxes) {
    return blockers(machine, boxes).stream().anyMatch(e -> !attackable(e));
  }

  /** Null means clear. Any other result forbids moving or placing blocks this tick. */
  static String check(
      BoringMachineEntity machine, Player player, List<AABB> boxes, boolean attack) {
    var occupants = blockers(machine, boxes);
    if (occupants.isEmpty()) return null;
    // Scan everyone first: a nearby protected occupant takes precedence over an ordinary mob.
    if (!attack || occupants.stream().anyMatch(e -> !attackable(e))) return "occupied";
    if (!machine.forwardInputActive(player)
        || !machine.has(HEAD)
        || !machine.has(DRILL)
        || !machine.has(BATTERY)) return "equipment";
    if (machine.contactCooldown > 0) return "contact";
    int cost = InfrastructureConfig.boring.contactEnergy.get();
    if (machine.energy < cost) return machine.energyShortage(cost);
    var target =
        (Mob)
            occupants.stream()
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(machine)))
                .orElseThrow();
    // Wait out vanilla hurt immunity instead of mistaking it for a protection rejection.
    if (target.damageCooldownTime > 10) return "contact";
    if (machine.contactBusy) return "occupied";
    machine.contactBusy = true;
    try {
      if (NeoForge.EVENT_BUS.post(new AttackEntityEvent(player, target)).isCanceled())
        return "occupied";
      // Attack hooks can rename/tame/move entities or dismount the driver. Recheck before damage.
      if (!machine.forwardInputActive(player)
          || machine.isRemoved()
          || !attackable(target)
          || !blocks(machine, target)
          || boxes.stream().noneMatch(b -> b.intersects(target.getBoundingBox()))
          || protectedOccupant(machine, boxes)) return "occupied";
      if (!machine.has(HEAD) || !machine.has(DRILL) || !machine.has(BATTERY)) return "equipment";
      if (machine.energy < cost) return machine.energyShortage(cost);
      if (target.damageCooldownTime > 10) return "contact";
      machine.contactCooldown = InfrastructureConfig.boring.contactInterval.get();
      // Reserve energy before native damage callbacks; do not overwrite their inventory/EU changes.
      machine.energy -= cost;
      var level = (ServerLevel) machine.level();
      var source =
          new DamageSource(
              level.damageSources().playerAttack(player).typeHolder(), machine, player);
      boolean hurt =
          target.hurtServer(
              level, source, InfrastructureConfig.boring.contactDamage.get().floatValue());
      if (!hurt) {
        machine.energy = Math.min(BoringMachineEntity.BUFFER, machine.energy + cost);
        return "occupied"; // Native damage protection/invulnerability is respected; no forced kill.
      }
      return "contact"; // Even a lethal hit waits for the next complete preflight.
    } finally {
      machine.contactBusy = false;
    }
  }
}
