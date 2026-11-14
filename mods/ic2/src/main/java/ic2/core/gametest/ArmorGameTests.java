package ic2.core.gametest;

import ic2.api.item.ElectricItem;
import ic2.compat.ArmorItem;
import ic2.compat.GameTest;
import ic2.core.item.ElectricItemManager;
import ic2.core.ref.Ic2Items;
import ic2.core.util.StackUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

public final class ArmorGameTests {
  private static final String EMPTY = "gametest/empty3x3x3";
  private static final double NIGHT_VISION_GOGGLES_MAX_CHARGE = 200000.0;

  private ArmorGameTests() {}

  @GameTest(template = EMPTY)
  public static void bronzeArmorHasExpectedDurability(GameTestHelper helper) {
    assertMaxDamage(helper, Ic2Items.BRONZE_HELMET.getDefaultInstance(), 165, "bronze helmet");
    assertMaxDamage(
        helper, Ic2Items.BRONZE_CHESTPLATE.getDefaultInstance(), 240, "bronze chestplate");
    assertMaxDamage(helper, Ic2Items.BRONZE_LEGGINGS.getDefaultInstance(), 225, "bronze leggings");
    assertMaxDamage(helper, Ic2Items.BRONZE_BOOTS.getDefaultInstance(), 195, "bronze boots");
    helper.succeed();
  }

  @GameTest(template = EMPTY)
  public static void bronzeArmorConsumesDurabilityWhenPlayerIsDamaged(GameTestHelper helper) {
    Player player = helper.makeMockPlayer(GameType.SURVIVAL);
    player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Ic2Items.BRONZE_HELMET));
    player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Ic2Items.BRONZE_CHESTPLATE));
    player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Ic2Items.BRONZE_LEGGINGS));
    player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Ic2Items.BRONZE_BOOTS));
    LivingEntity attacker =
        helper.spawn(net.minecraft.world.entity.EntityTypes.PIG, new BlockPos(1, 1, 1));
    DamageSource source = helper.getLevel().damageSources().mobAttack(attacker);

    helper.assertTrue(
        player.hurtServer(helper.getLevel(), source, 4.0F), "the test player should take damage");
    assertDamageConsumed(helper, player.getItemBySlot(EquipmentSlot.HEAD), "helmet");
    assertDamageConsumed(helper, player.getItemBySlot(EquipmentSlot.CHEST), "chestplate");
    assertDamageConsumed(helper, player.getItemBySlot(EquipmentSlot.LEGS), "leggings");
    assertDamageConsumed(helper, player.getItemBySlot(EquipmentSlot.FEET), "boots");
    helper.succeed();
  }

  @GameTest(template = EMPTY)
  public static void hazmatArmorHasExpectedProtectionAndDurability(GameTestHelper helper) {
    assertMaxDamage(helper, Ic2Items.HAZMAT_HELMET.getDefaultInstance(), 64, "hazmat helmet");
    assertMaxDamage(
        helper, Ic2Items.HAZMAT_CHESTPLATE.getDefaultInstance(), 64, "hazmat chestplate");
    assertMaxDamage(helper, Ic2Items.HAZMAT_LEGGINGS.getDefaultInstance(), 64, "hazmat leggings");
    assertMaxDamage(helper, Ic2Items.RUBBER_BOOTS.getDefaultInstance(), 64, "rubber boots");

    assertArmorProtection(helper, (ArmorItem) Ic2Items.RUBBER_BOOTS, 1, "rubber boots");
    assertArmorProtection(helper, (ArmorItem) Ic2Items.BRONZE_BOOTS, 2, "bronze boots");
    helper.succeed();
  }

  @GameTest(template = EMPTY)
  public static void chargedArmorAddsProtectionFromEverySlot(GameTestHelper helper) {
    Player player = helper.makeMockPlayer(GameType.SURVIVAL);
    player.setPos(Vec3.atCenterOf(helper.absolutePos(new BlockPos(1, 1, 1))));

    player.setItemSlot(EquipmentSlot.HEAD, chargedArmor(Ic2Items.NANO_HELMET));
    player.setItemSlot(EquipmentSlot.CHEST, chargedArmor(Ic2Items.NANO_CHESTPLATE));
    player.setItemSlot(EquipmentSlot.LEGS, chargedArmor(Ic2Items.NANO_LEGGINGS));
    player.setItemSlot(EquipmentSlot.FEET, chargedArmor(Ic2Items.NANO_BOOTS));
    player.tick();
    helper.assertValueEqual(player.getArmorValue(), 20, "charged nano suit armor");

    player.setItemSlot(EquipmentSlot.HEAD, chargedArmor(Ic2Items.QUANTUM_HELMET));
    player.tick();
    helper.assertValueEqual(player.getArmorValue(), 20, "mixed nano and quantum armor");

    ItemStack quantumChest = chargedArmor(Ic2Items.QUANTUM_CHESTPLATE);
    player.setItemSlot(EquipmentSlot.CHEST, quantumChest);
    player.setItemSlot(EquipmentSlot.LEGS, chargedArmor(Ic2Items.QUANTUM_LEGGINGS));
    player.setItemSlot(EquipmentSlot.FEET, chargedArmor(Ic2Items.QUANTUM_BOOTS));
    player.tick();
    helper.assertValueEqual(player.getArmorValue(), 20, "charged quantum suit armor");

    double charge = ElectricItem.manager.getCharge(quantumChest);
    ElectricItem.manager.discharge(quantumChest, charge - 19999.0, 4, true, false, false);
    player.tick();
    helper.assertValueEqual(player.getArmorValue(), 12, "quantum chest below its armor threshold");

    ElectricItem.manager.charge(quantumChest, 1.0, 4, true, false);
    player.tick();
    helper.assertValueEqual(player.getArmorValue(), 20, "quantum chest back at its armor threshold");

    player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
    player.tick();
    helper.assertValueEqual(player.getArmorValue(), 17, "quantum boots removed");
    helper.succeed();
  }

  @GameTest(template = EMPTY)
  public static void nightVisionGogglesRunFromEquippedHelmetSlot(GameTestHelper helper) {
    Player player = helper.makeMockPlayer(GameType.SURVIVAL);
    ItemStack goggles =
        ElectricItemManager.getCharged(Ic2Items.NIGHT_VISION_GOGGLES, Double.POSITIVE_INFINITY);
    StackUtil.setTagValue(goggles, "active", net.minecraft.nbt.ByteTag.valueOf(true));
    player.setItemSlot(EquipmentSlot.HEAD, goggles);

    // Keep the real equipment tick isolated from other tests' entities at the default origin.
    player.setPos(
        net.minecraft.world.phys.Vec3.atCenterOf(
            helper.absolutePos(new net.minecraft.core.BlockPos(1, 1, 1))));
    // Equipment now ticks through LivingEntity.aiStep rather than Inventory.tick.
    player.aiStep();

    Ic2GameTestAssertions.assertNear(
        helper,
        ElectricItem.manager.getCharge(goggles),
        NIGHT_VISION_GOGGLES_MAX_CHARGE - 1.0,
        "goggles charge after equipped inventory tick");
    helper.succeed();
  }

  private static void assertMaxDamage(
      GameTestHelper helper, ItemStack stack, int expected, String piece) {
    helper.assertValueEqual(stack.getMaxDamage(), expected, piece + " max durability");
  }

  private static ItemStack chargedArmor(Item item) {
    return ElectricItemManager.getCharged(item, Double.POSITIVE_INFINITY);
  }

  private static void assertArmorProtection(
      GameTestHelper helper, ArmorItem armor, int expected, String piece) {
    helper.assertValueEqual(armor.getDefense(), expected, piece + " armor protection");
  }

  private static void assertDamageConsumed(GameTestHelper helper, ItemStack stack, String piece) {
    helper.assertTrue(stack.getDamageValue() > 0, "bronze " + piece + " should lose durability");
  }
}
