package ic2.core.gametest;

import ic2.api.item.ElectricItem;
import ic2.compat.GameTest;
import ic2.core.item.ElectricItemManager;
import ic2.core.item.tool.AbstractItemNanoSaber;
import ic2.core.ref.Ic2Items;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

public class NanoSaberGameTests {
  private static final String EMPTY = "gametest/empty3x3x3";

  private static final double MAX_CHARGE = 160000.0;
  private static final double HIT_COST = 400.0;
  private static final double NANO_ARMOR_HIT_COST = 48000.0;

  @GameTest(template = EMPTY)
  public static void nanosaberActivatesWhenCharged(GameTestHelper helper) {
    Player player = helper.makeMockPlayer(GameType.SURVIVAL);
    ItemStack saber = ElectricItemManager.getCharged(Ic2Items.NANO_SABER, Double.POSITIVE_INFINITY);
    player.setItemInHand(InteractionHand.MAIN_HAND, saber);

    helper.assertFalse(AbstractItemNanoSaber.isActive(saber), "saber should start inactive");

    saber.getItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
    helper.assertTrue(
        AbstractItemNanoSaber.isActive(saber), "charged saber should activate on use");

    saber.getItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
    helper.assertFalse(
        AbstractItemNanoSaber.isActive(saber), "second use should deactivate the saber");

    helper.succeed();
  }

  @GameTest(template = EMPTY)
  public static void nanosaberRequiresChargeToActivate(GameTestHelper helper) {
    Player player = helper.makeMockPlayer(GameType.SURVIVAL);
    ItemStack saber = new ItemStack(Ic2Items.NANO_SABER);
    player.setItemInHand(InteractionHand.MAIN_HAND, saber);

    saber.getItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
    helper.assertFalse(AbstractItemNanoSaber.isActive(saber), "empty saber must not activate");

    helper.succeed();
  }

  @GameTest(template = EMPTY)
  public static void nanosaberAttackDrainsEnergy(GameTestHelper helper) {
    Player player = helper.makeMockPlayer(GameType.SURVIVAL);
    ItemStack saber = ElectricItemManager.getCharged(Ic2Items.NANO_SABER, Double.POSITIVE_INFINITY);
    player.setItemInHand(InteractionHand.MAIN_HAND, saber);
    saber.getItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
    helper.assertTrue(
        AbstractItemNanoSaber.isActive(saber), "saber should be active before attacking");

    LivingEntity target =
        helper.spawn(net.minecraft.world.entity.EntityTypes.PIG, new BlockPos(1, 1, 1));
    saber.getItem().hurtEnemy(saber, target, player);

    helper.assertValueEqual(
        ElectricItem.manager.getCharge(saber), MAX_CHARGE - HIT_COST, "charge after one hit");
    helper.assertTrue(
        AbstractItemNanoSaber.isActive(saber), "saber should stay active while charged");

    helper.succeed();
  }

  @GameTest(template = EMPTY)
  public static void activeNanosaberRevealsNanoArmorBreakChargeBoundary(GameTestHelper helper) {
    Player attacker = helper.makeMockPlayer(GameType.SURVIVAL);
    ItemStack saber = ElectricItemManager.getCharged(Ic2Items.NANO_SABER, Double.POSITIVE_INFINITY);
    attacker.setItemInHand(InteractionHand.MAIN_HAND, saber);
    saber.getItem().use(helper.getLevel(), attacker, InteractionHand.MAIN_HAND);

    LivingEntity target =
        helper.spawn(net.minecraft.world.entity.EntityTypes.ZOMBIE, new BlockPos(1, 1, 1));
    target.setItemSlot(EquipmentSlot.FEET, new ItemStack(Ic2Items.NANO_BOOTS));
    target.setItemSlot(
        EquipmentSlot.LEGS,
        ElectricItemManager.getCharged(Ic2Items.NANO_LEGGINGS, NANO_ARMOR_HIT_COST - 1.0));
    target.setItemSlot(
        EquipmentSlot.CHEST,
        ElectricItemManager.getCharged(Ic2Items.NANO_CHESTPLATE, NANO_ARMOR_HIT_COST));
    target.setItemSlot(
        EquipmentSlot.HEAD,
        ElectricItemManager.getCharged(Ic2Items.NANO_HELMET, NANO_ARMOR_HIT_COST + 1.0));

    saber.getItem().hurtEnemy(saber, target, attacker);

    ItemStack boots = target.getItemBySlot(EquipmentSlot.FEET);
    ItemStack leggings = target.getItemBySlot(EquipmentSlot.LEGS);
    ItemStack chestplate = target.getItemBySlot(EquipmentSlot.CHEST);
    ItemStack helmet = target.getItemBySlot(EquipmentSlot.HEAD);
    helper.assertTrue(
        boots.isEmpty(), "an already discharged NanoSuit piece is removed by an active Nano Saber");
    helper.assertTrue(
        !leggings.isEmpty() && leggings.is(Ic2Items.NANO_LEGGINGS),
        "a NanoSuit piece just below the 48000 EU drain cost unexpectedly survives");
    Ic2GameTestAssertions.assertNear(
        helper,
        ElectricItem.manager.getCharge(leggings),
        NANO_ARMOR_HIT_COST - 1.0,
        "charge below the Nano Saber drain threshold");
    helper.assertTrue(
        chestplate.isEmpty(),
        "a NanoSuit piece with exactly 48000 EU is drained to zero and removed");
    helper.assertTrue(
        !helmet.isEmpty() && helmet.is(Ic2Items.NANO_HELMET),
        "a NanoSuit piece with 48001 EU should survive");
    Ic2GameTestAssertions.assertNear(
        helper,
        ElectricItem.manager.getCharge(helmet),
        1.0,
        "charge above the Nano Saber threshold");

    helper.succeed();
  }

  @GameTest(template = EMPTY)
  public static void nanosaberDeactivatesWhenDepleted(GameTestHelper helper) {
    Player player = helper.makeMockPlayer(GameType.SURVIVAL);
    // enough to activate (16 EU), not enough for a hit (400 EU)
    ItemStack saber = ElectricItemManager.getCharged(Ic2Items.NANO_SABER, 300.0);
    player.setItemInHand(InteractionHand.MAIN_HAND, saber);
    saber.getItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
    helper.assertTrue(
        AbstractItemNanoSaber.isActive(saber), "saber with 300 EU should still activate");

    LivingEntity target =
        helper.spawn(net.minecraft.world.entity.EntityTypes.PIG, new BlockPos(1, 1, 1));
    saber.getItem().hurtEnemy(saber, target, player);

    helper.assertFalse(
        AbstractItemNanoSaber.isActive(saber),
        "saber should turn off when it cannot pay the hit cost");

    helper.succeed();
  }

  @GameTest(template = EMPTY)
  public static void nanosaberDamageBoostWhenActive(GameTestHelper helper) {
    Player player = helper.makeMockPlayer(GameType.SURVIVAL);
    ItemStack saber = ElectricItemManager.getCharged(Ic2Items.NANO_SABER, Double.POSITIVE_INFINITY);
    player.setItemInHand(InteractionHand.MAIN_HAND, saber);

    helper.assertValueEqual(getAttackDamageBonus(saber), 4.0, "inactive attack damage bonus");

    saber.getItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
    helper.assertValueEqual(getAttackDamageBonus(saber), 20.0, "active attack damage bonus");

    helper.succeed();
  }


  @GameTest(template = EMPTY)
  public static void nativeInventoryDrainsActiveSaberAtBothCadences(GameTestHelper helper) {
    var player = helper.makeMockServerPlayerInLevel();
    player.setGameMode(GameType.SURVIVAL);
    try {
      for (int index : new int[] {0, 1, 8, 9, 35}) {
        player.getInventory().clearContent();
        ItemStack saber = activeSaber(MAX_CHARGE);
        player.getInventory().setItem(index, saber);
        tickInventory(player, 15);
        assertCharge(helper, saber, MAX_CHARGE);
        tickInventory(player, 1);
        assertCharge(helper, saber, MAX_CHARGE - (index < 9 ? 64 : 0));
        tickInventory(player, 48);
        assertCharge(helper, saber, MAX_CHARGE - (index < 9 ? 256 : 16));
        tickInventory(player, 64);
        assertCharge(helper, saber, MAX_CHARGE - (index < 9 ? 512 : 32));
      }
    } finally {
      player.discard();
    }
    helper.succeed();
  }

  @GameTest(template = EMPTY)
  public static void saberTimerSurvivesQueriesCopiesAndSerialization(GameTestHelper helper) {
    ItemStack saber = activeSaber(MAX_CHARGE);
    ic2.forge.NanoSaberCapabilities.setEnergyTick(saber, 15);
    helper.assertValueEqual(ic2.forge.NanoSaberCapabilities.getEnergyTick(saber), 15,
        "timer must survive a fresh capability query");
    ItemStack copy = saber.copy();
    ic2.forge.NanoSaberCapabilities.setEnergyTick(copy, 31);
    helper.assertValueEqual(ic2.forge.NanoSaberCapabilities.getEnergyTick(saber), 15,
        "copy must not share mutable timer state");
    var ops = helper.getLevel().registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);
    var encoded = ItemStack.CODEC.encodeStart(ops, saber).getOrThrow();
    ItemStack restored = ItemStack.CODEC.parse(ops, encoded).getOrThrow();
    helper.assertTrue(AbstractItemNanoSaber.isActive(restored), "active state survives serialization");
    helper.assertValueEqual(ic2.forge.NanoSaberCapabilities.getEnergyTick(restored), 15,
        "pending idle tick survives serialization");
    var player = helper.makeMockServerPlayerInLevel();
    player.setGameMode(GameType.SURVIVAL);
    try {
      player.setItemInHand(InteractionHand.MAIN_HAND, restored);
      tickInventory(player, 1);
      assertCharge(helper, restored, MAX_CHARGE - 64);
    } finally { player.discard(); }
    helper.succeed();
  }

  @GameTest(template = EMPTY)
  public static void inactiveSaberDoesNotDrainAndToggleResetsTimer(GameTestHelper helper) {
    var player = helper.makeMockServerPlayerInLevel();
    player.setGameMode(GameType.SURVIVAL);
    ItemStack saber = activeSaber(MAX_CHARGE);
    try {
      player.setItemInHand(InteractionHand.MAIN_HAND, saber);
      tickInventory(player, 15);
      saber.getItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
      tickInventory(player, 128);
      assertCharge(helper, saber, MAX_CHARGE);
      helper.assertValueEqual(ic2.forge.NanoSaberCapabilities.getEnergyTick(saber), 0, "off resets timer");
      saber.getItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
      tickInventory(player, 15);
      assertCharge(helper, saber, MAX_CHARGE);
      tickInventory(player, 1);
      assertCharge(helper, saber, MAX_CHARGE - 64);
    } finally { player.discard(); }
    helper.succeed();
  }

  @GameTest(template = EMPTY)
  public static void idleSaberShutsDownWhenItCannotPay(GameTestHelper helper) {
    var player = helper.makeMockServerPlayerInLevel();
    player.setGameMode(GameType.SURVIVAL);
    try {
      for (int index : new int[] {0, 9}) {
        player.getInventory().clearContent();
        int cost = index == 0 ? 64 : 16;
        ItemStack saber = activeSaber(cost - 1);
        player.getInventory().setItem(index, saber);
        tickInventory(player, index == 0 ? 16 : 64);
        helper.assertFalse(AbstractItemNanoSaber.isActive(saber), "insufficient idle power shuts down");
        assertCharge(helper, saber, cost - 1);
        helper.assertValueEqual(ic2.forge.NanoSaberCapabilities.getEnergyTick(saber), 0, "shutdown resets timer");
        tickInventory(player, 64);
        assertCharge(helper, saber, cost - 1);
      }
    } finally { player.discard(); }
    helper.succeed();
  }

  @GameTest(template = EMPTY)
  public static void movingSaberRetainsTimerAndTwoSabersTickIndependently(GameTestHelper helper) {
    var player = helper.makeMockServerPlayerInLevel();
    player.setGameMode(GameType.SURVIVAL);
    try {
      ItemStack first = activeSaber(MAX_CHARGE);
      ItemStack second = activeSaber(MAX_CHARGE);
      player.getInventory().setItem(0, first);
      tickInventory(player, 15);
      player.getInventory().setItem(0, second);
      player.getInventory().setItem(9, first);
      tickInventory(player, 1);
      assertCharge(helper, first, MAX_CHARGE);
      assertCharge(helper, second, MAX_CHARGE);
      tickInventory(player, 15);
      assertCharge(helper, second, MAX_CHARGE - 64);
      player.getInventory().setItem(9, ItemStack.EMPTY);
      player.getInventory().setItem(1, first);
      tickInventory(player, 1);
      assertCharge(helper, first, MAX_CHARGE - 64);
      assertCharge(helper, second, MAX_CHARGE - 64);
    } finally { player.discard(); }
    helper.succeed();
  }

  private static ItemStack activeSaber(double charge) {
    ItemStack saber = ElectricItemManager.getCharged(Ic2Items.NANO_SABER, charge);
    ic2.forge.NanoSaberCapabilities.setActive(saber, true);
    return saber;
  }

  private static void tickInventory(net.minecraft.server.level.ServerPlayer player, int ticks) {
    for (int i = 0; i < ticks; i++) player.getInventory().tick();
  }

  private static void assertCharge(GameTestHelper helper, ItemStack saber, double charge) {
    helper.assertValueEqual(ElectricItem.manager.getCharge(saber), charge, "saber charge");
  }

  private static double getAttackDamageBonus(ItemStack stack) {
    double[] total = {0.0};
    stack.forEachModifier(
        net.minecraft.world.entity.EquipmentSlot.MAINHAND,
        (attribute, modifier) -> {
          if (attribute == Attributes.ATTACK_DAMAGE) {
            total[0] += modifier.amount();
          }
        });

    return total[0];
  }
}
