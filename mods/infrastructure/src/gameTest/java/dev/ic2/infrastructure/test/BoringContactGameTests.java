package dev.ic2.infrastructure.test;

import static dev.ic2.infrastructure.boring.BoringParts.*;
import static dev.ic2.infrastructure.test.BoringMachineGameTests.*;

import dev.ic2.infrastructure.boring.*;
import ic2.compat.GameTest;
import java.util.function.Consumer;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;

public final class BoringContactGameTests {
  static final String ROOM = "gametest/boring16x10x16";

  static <T extends Mob> T mob(GameTestHelper h, Rig r, EntityType<T> type, int d) {
    var e = type.create(h.getLevel(), EntitySpawnReason.COMMAND);
    e.setPos(Vec3.atBottomCenterOf(r.m().cell(0, 1, d)));
    e.setNoAi(true);
    e.setNoGravity(true);
    h.getLevel().addFreshEntity(e);
    return e;
  }

  static void sea(Rig r) {
    environmental(r);
    for (int d = 3; d <= 5; d++)
      for (int x = -3; x <= 3; x++)
        for (int y = 0; y < 5; y++)
          r.m().level().setBlock(r.m().cell(x, y, d), Blocks.WATER.defaultBlockState(), 2 | 16);
  }

  static void drive(Rig r) {
    r.m().input(r.p(), 1);
    r.m().tick();
  }

  static void stop(GameTestHelper h, Rig r, Entity... entities) {
    for (var e : entities) e.discard();
    r.m().discard();
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void looseItemsAndExperienceDoNotBlockOpeningOrTravel(GameTestHelper h) {
    var r = rig(h, 3);
    layer(r, Blocks.STONE, 3);
    var pos = Vec3.atCenterOf(r.m().cell(0, 1, 3));
    var item = new ItemEntity(h.getLevel(), pos.x, pos.y, pos.z, new ItemStack(Items.DIAMOND, 3));
    var xp = new ExperienceOrb(h.getLevel(), pos.x, pos.y, pos.z, 5);
    h.getLevel().addFreshEntity(item);
    h.getLevel().addFreshEntity(xp);
    var start = r.m().anchor();
    h.assertTrue(advance(r), "items and XP do not block");
    h.assertTrue(r.m().anchor().equals(start.north()), "complete step");
    h.assertTrue(
        !item.isRemoved() && item.getItem().getCount() == 3, "no deletion or auto collection");
    stop(h, r, item, xp);
  }

  @GameTest(template = ROOM, timeoutTicks = 200)
  public static void seaFishInOpeningDiesNormallyThenVehicleAdvances(GameTestHelper h) {
    fishAdvance(h, 3);
  }

  @GameTest(template = ROOM, timeoutTicks = 200)
  public static void seaFishAtFrontSealDiesBeforeBlocksArePlaced(GameTestHelper h) {
    fishAdvance(h, 4);
  }

  static void fishAdvance(GameTestHelper h, int d) {
    var r = rig(h, 3);
    sea(r);
    var fish = mob(h, r, EntityTypes.COD, d);
    var start = r.m().anchor();
    double eu = r.m().energy;
    var cap = r.m().cell(0, 1, 4);
    drive(r);
    h.assertTrue(!fish.isAlive(), "4 damage kills vanilla cod through native hurt");
    h.assertTrue(r.m().energy == eu - 20, "only contact charge, no construction yet");
    h.assertTrue(
        h.getLevel().getBlockState(cap).is(Blocks.WATER), "no wall placed through living fish");
    h.assertTrue(r.m().anchor().equals(start), "hit never teleports vehicle");
    h.onEachTick(
        () -> {
          if (r.m().anchor().equals(start)) drive(r);
          else r.m().stopDriving();
        });
    h.runAfterDelay(
        70,
        () -> {
          h.assertTrue(r.m().anchor().equals(start.north()), "one complete underwater step");
          h.assertTrue(
              h.getLevel().getFluidState(r.m().cell(0, 1, 2)).isEmpty(),
              "tunnel stays dry after water ticks");
          h.assertTrue(
              h.getLevel().getBlockState(cap).is(Blocks.STONE_BRICKS),
              "front cap installed after fish clears");
          stop(h, r, fish);
        });
  }

  @GameTest(template = ROOM)
  public static void namedFishStopsWithoutDamagePaymentOrWall(GameTestHelper h) {
    var r = rig(h, 3);
    sea(r);
    var fish = mob(h, r, EntityTypes.COD, 4);
    fish.setCustomName(Component.literal("pet fish"));
    var before = r.m().energy;
    r.m().toggleAutomatic(r.p());
    drive(r);
    h.assertTrue(
        fish.getHealth() == fish.getMaxHealth() && r.m().energy == before, "named fish safe");
    h.assertTrue(
        !r.m().automatic() && r.m().status().equals("occupied"), "protected stop disables auto");
    h.assertTrue(h.getLevel().getBlockState(r.m().cell(0, 1, 4)).is(Blocks.WATER), "no cap");
    stop(h, r, fish);
  }

  @GameTest(template = ROOM)
  public static void tamedWolfWithAbsentOwnerAndTamedHorseAreProtected(GameTestHelper h) {
    var r = rig(h, 3);
    var wolf = mob(h, r, EntityTypes.WOLF, 3);
    wolf.setTame(true, false);
    double before = r.m().energy;
    drive(r);
    h.assertTrue(
        wolf.getHealth() == wolf.getMaxHealth()
            && r.m().energy == before
            && r.m().status().equals("occupied"),
        "owner need not be loaded");
    wolf.discard();
    var horse = mob(h, r, EntityTypes.HORSE, 3);
    horse.setTamed(true);
    drive(r);
    h.assertTrue(
        horse.getHealth() == horse.getMaxHealth() && r.m().energy == before, "tamed horse safe");
    stop(h, r, horse);
  }

  @GameTest(template = ROOM)
  public static void playerTakesPrecedenceOverNearbyOrdinaryMob(GameTestHelper h) {
    var r = rig(h, 3);
    var pig = mob(h, r, EntityTypes.PIG, 3);
    var other = h.makeMockServerPlayerInLevel();
    other.setGameMode(GameType.SURVIVAL);
    other.setPos(Vec3.atBottomCenterOf(r.m().cell(1, 1, 3)));
    double before = r.m().energy;
    drive(r);
    h.assertTrue(
        pig.getHealth() == pig.getMaxHealth()
            && other.getHealth() == other.getMaxHealth()
            && r.m().energy == before,
        "scan protected occupant before any hit");
    stop(h, r, pig, other);
  }

  @GameTest(template = ROOM)
  public static void repeatedAdvanceDoesNotBypassContactCooldown(GameTestHelper h) {
    var r = rig(h, 3);
    var pig = mob(h, r, EntityTypes.PIG, 3);
    r.m().input(r.p(), 1);
    h.assertTrue(!BoringWork.advance(r.m(), r.p()), "waiting after hit");
    float health = pig.getHealth();
    double eu = r.m().energy;
    pig.damageCooldownTime = 0;
    for (int i = 0; i < 5; i++) BoringWork.advance(r.m(), r.p());
    h.assertTrue(
        health == pig.getMaxHealth() - 4 && pig.getHealth() == health && r.m().energy == eu,
        "at most one hit within cooldown");
    stop(h, r, pig);
  }

  @GameTest(template = ROOM, timeoutTicks = 200)
  public static void automaticDriveWaitsAttacksAgainAndResumes(GameTestHelper h) {
    var r = rig(h, 3);
    var pig = mob(h, r, EntityTypes.PIG, 3);
    var start = r.m().anchor();
    pig.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE)
        .setBaseValue(1);
    r.m().toggleAutomatic(r.p());
    drive(r);
    h.assertTrue(
        r.m().automatic() && r.m().status().equals("contact"),
        "ordinary contact keeps auto enabled");
    h.onEachTick(
        () -> {
          if (r.m().anchor().equals(start)) {
            r.m().input(r.p(), 0);
          } else r.m().stopDriving();
        });
    h.runAfterDelay(
        100,
        () -> {
          h.assertTrue(
              !pig.isAlive() && r.m().anchor().equals(start.north()),
              "native ticks kill then advance: health="
                  + pig.getHealth()
                  + ", auto="
                  + r.m().automatic()
                  + ", status="
                  + r.m().status()
                  + ", start="
                  + start
                  + ", actual="
                  + r.m().anchor());
          stop(h, r, pig);
        });
  }

  @GameTest(template = ROOM)
  public static void mobLeavingWorkAreaIsNotChasedOrTeleported(GameTestHelper h) {
    var r = rig(h, 3);
    var pig = mob(h, r, EntityTypes.PIG, 3);
    drive(r);
    float health = pig.getHealth();
    var escape = Vec3.atBottomCenterOf(r.m().cell(5, 1, 3));
    pig.setPos(escape);
    h.assertTrue(advance(r), "continues once mob leaves");
    h.assertTrue(
        pig.getHealth() == health && pig.position().equals(escape),
        "no target pursuit or relocation");
    stop(h, r, pig);
  }

  @GameTest(template = ROOM)
  public static void attackEventCancellationPreservesEntityAndResources(GameTestHelper h) {
    var r = rig(h, 3);
    var pig = mob(h, r, EntityTypes.PIG, 3);
    double before = r.m().energy;
    Consumer<AttackEntityEvent> listener =
        e -> {
          if (e.getTarget() == pig) e.setCanceled(true);
        };
    NeoForge.EVENT_BUS.addListener(listener);
    try {
      r.m().toggleAutomatic(r.p());
      drive(r);
      h.assertTrue(
          pig.getHealth() == pig.getMaxHealth() && r.m().energy == before && !r.m().automatic(),
          "attack event cancelled without forced damage");
    } finally {
      NeoForge.EVENT_BUS.unregister(listener);
    }
    stop(h, r, pig);
  }

  @GameTest(template = ROOM)
  public static void damageEventCancellationRefundsContactEnergy(GameTestHelper h) {
    var r = rig(h, 3);
    var pig = mob(h, r, EntityTypes.PIG, 3);
    double before = r.m().energy;
    Consumer<LivingIncomingDamageEvent> listener =
        e -> {
          if (e.getEntity() == pig) e.setCanceled(true);
        };
    NeoForge.EVENT_BUS.addListener(listener);
    try {
      drive(r);
      h.assertTrue(
          pig.getHealth() == pig.getMaxHealth() && r.m().energy == before,
          "native hurt cancellation no forced kill or payment");
    } finally {
      NeoForge.EVENT_BUS.unregister(listener);
    }
    stop(h, r, pig);
  }

  @GameTest(template = ROOM)
  public static void attackHookRenamingTargetPreventsDamage(GameTestHelper h) {
    var r = rig(h, 3);
    var pig = mob(h, r, EntityTypes.PIG, 3);
    Consumer<AttackEntityEvent> listener =
        e -> {
          if (e.getTarget() == pig) pig.setCustomName(Component.literal("now protected"));
        };
    NeoForge.EVENT_BUS.addListener(listener);
    try {
      drive(r);
      h.assertTrue(
          pig.getHealth() == pig.getMaxHealth() && r.m().energy == 65536,
          "protection rechecked after callback");
    } finally {
      NeoForge.EVENT_BUS.unregister(listener);
    }
    stop(h, r, pig);
  }

  @GameTest(template = ROOM)
  public static void bedrockAndProtectionStillBlockBeforeContactDamage(GameTestHelper h) {
    var r = rig(h, 3);
    var pig = mob(h, r, EntityTypes.PIG, 3);
    h.getLevel().setBlockAndUpdate(r.m().cell(1, 0, 3), Blocks.BEDROCK.defaultBlockState());
    drive(r);
    h.assertTrue(
        pig.getHealth() == pig.getMaxHealth() && r.m().energy == 65536,
        "bedrock cannot turn vehicle into idle turret");
    h.getLevel().setBlockAndUpdate(r.m().cell(1, 0, 3), Blocks.STONE.defaultBlockState());
    Consumer<BreakBlockEvent> listener =
        e -> {
          if (e.getPos().equals(r.m().cell(1, 0, 3))) e.setCanceled(true);
        };
    NeoForge.EVENT_BUS.addListener(listener);
    try {
      drive(r);
      h.assertTrue(pig.getHealth() == pig.getMaxHealth(), "protected construction cannot attack");
    } finally {
      NeoForge.EVENT_BUS.unregister(listener);
    }
    stop(h, r, pig);
  }

  @GameTest(template = ROOM)
  public static void noEnergyOrFullCargoDoesNotAttack(GameTestHelper h) {
    var r = rig(h, 3);
    var pig = mob(h, r, EntityTypes.PIG, 3);
    r.m().energy = 0;
    drive(r);
    h.assertTrue(pig.getHealth() == pig.getMaxHealth(), "no free attack");
    r.m().energy = 65536;
    layer(r, Blocks.STONE, 3);
    for (int i = CARGO; i < r.m().cargoEnd(); i++)
      r.m().inventory.setItem(i, new ItemStack(Items.DIRT, 64));
    drive(r);
    h.assertTrue(
        pig.getHealth() == pig.getMaxHealth() && r.m().energy == 65536,
        "full inventory stops before attack");
    stop(h, r, pig);
  }

  @GameTest(template = ROOM)
  public static void entityEnteringDuringMovementStopsBeforeDamageAndPreservesPaidStep(
      GameTestHelper h) {
    var r = rig(h, 3);
    layer(r, Blocks.STONE, 3);
    drive(r);
    h.assertTrue(r.m().inTransit(), "paid moving step");
    var head = r.m().shapes(r.m().anchor(), 3, r.m().getDirection()).get(1);
    var pig = mob(h, r, EntityTypes.PIG, 3);
    pig.setPos(head.getCenter());
    var position = r.m().position();
    int progress = r.m().travelProgress();
    double eu = r.m().energy;
    drive(r);
    h.assertTrue(
        r.m().position().equals(position)
            && r.m().travelProgress() == progress
            && pig.getHealth() == pig.getMaxHealth() - 4,
        "paused fraction with real damage");
    h.assertTrue(r.m().energy == eu - 20, "no repeated excavation charge");
    pig.discard();
    for (int i = 0; i < 80 && r.m().inTransit(); i++) drive(r);
    h.assertTrue(
        !r.m().inTransit() && r.m().inventory.getItem(HEAD).getDamageValue() == 9,
        "paid step completes once");
    stop(h, r);
  }

  @GameTest(template = ROOM)
  public static void releasingInputOrDismountingStopsAttacks(GameTestHelper h) {
    var r = rig(h, 3);
    var pig = mob(h, r, EntityTypes.PIG, 3);
    drive(r);
    float health = pig.getHealth();
    r.m().input(r.p(), 0);
    for (int i = 0; i < 20; i++) r.m().tick();
    h.assertTrue(pig.getHealth() == health, "released input");
    r.p().stopRiding();
    r.m().input(r.p(), 1);
    for (int i = 0; i < 20; i++) r.m().tick();
    h.assertTrue(pig.getHealth() == health, "dismounted");
    stop(h, r, pig);
  }

  @GameTest(template = ROOM)
  public static void reentrantAttackHookCannotHitTwice(GameTestHelper h) {
    var r = rig(h, 3);
    var pig = mob(h, r, EntityTypes.PIG, 3);
    int[] calls = {0};
    Consumer<AttackEntityEvent> listener =
        e -> {
          if (e.getTarget() == pig) {
            calls[0]++;
            h.assertTrue(!BoringWork.advance(r.m(), r.p()), "no recursive construction");
            r.m().tick();
          }
        };
    NeoForge.EVENT_BUS.addListener(listener);
    try {
      drive(r);
      h.assertTrue(
          calls[0] == 1 && pig.getHealth() == pig.getMaxHealth() - 4 && r.m().energy == 65516,
          "one hit and one debit");
    } finally {
      NeoForge.EVENT_BUS.unregister(listener);
    }
    stop(h, r, pig);
  }

  @GameTest(template = ROOM)
  public static void minecartStillBlocksWithoutBeingDamaged(GameTestHelper h) {
    var r = rig(h, 3);
    var cart = EntityTypes.MINECART.create(h.getLevel(), EntitySpawnReason.COMMAND);
    cart.setPos(Vec3.atBottomCenterOf(r.m().cell(0, 1, 3)));
    h.getLevel().addFreshEntity(cart);
    drive(r);
    h.assertTrue(
        r.m().status().equals("occupied") && r.m().energy == 65536 && !cart.isRemoved(),
        "non-mob vehicle protected");
    stop(h, r, cart);
  }

  @GameTest(template = ROOM)
  public static void contactCooldownPersistsButDrivingDoesNotResumeOnLoad(GameTestHelper h) {
    var r = rig(h, 3);
    var pig = mob(h, r, EntityTypes.PIG, 3);
    drive(r);
    var out =
        net.minecraft.world.level.storage.TagValueOutput.createWithContext(
            net.minecraft.util.ProblemReporter.DISCARDING, h.getLevel().registryAccess());
    r.m().save(out);
    var tag = out.buildResult();
    h.assertTrue(tag.getIntOr("ContactCooldown", 0) == 10, "cooldown saved");
    var copy =
        new BoringMachineEntity(
            dev.ic2.infrastructure.Infrastructure.BORING_ENTITY.get(), h.getLevel());
    copy.load(
        net.minecraft.world.level.storage.TagValueInput.create(
            net.minecraft.util.ProblemReporter.DISCARDING, h.getLevel().registryAccess(), tag));
    h.assertTrue(
        copy.energy == r.m().energy && !copy.automatic(),
        "energy kept; unattended restart forbidden");
    var again =
        net.minecraft.world.level.storage.TagValueOutput.createWithContext(
            net.minecraft.util.ProblemReporter.DISCARDING, h.getLevel().registryAccess());
    copy.save(again);
    h.assertTrue(again.buildResult().getIntOr("ContactCooldown", 0) == 10, "cooldown restored");
    stop(h, r, pig);
  }
}
