package ic2.core.gametest;

import ic2.api.item.ElectricItem;
import ic2.compat.GameTest;
import ic2.core.item.ElectricItemManager;
import ic2.core.ref.Ic2Entities;
import ic2.core.ref.Ic2Items;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class BoatGameTests {
  private static final String BASIN = "gametest/empty7x7x7";

  private BoatGameTests() {}

  @GameTest(template = BASIN)
  public static void carbonBoatCoastsWithVanillaWaterDrag(GameTestHelper helper) {
    assertWaterDrag(helper, spawnInWater(helper, Ic2Entities.CARBON_BOAT));
    helper.succeed();
  }

  @GameTest(template = BASIN)
  public static void rubberBoatCoastsWithVanillaWaterDrag(GameTestHelper helper) {
    assertWaterDrag(helper, spawnInWater(helper, Ic2Entities.RUBBER_BOAT));
    helper.succeed();
  }

  @GameTest(template = BASIN)
  public static void rubberBoatDoesNotGainSpeedOnBlueIce(GameTestHelper helper) {
    for (int x = 1; x <= 5; x++) {
      for (int z = 1; z <= 5; z++) {
        helper.setBlock(new BlockPos(x, 1, z), Blocks.BLUE_ICE);
      }
    }
    var boat = helper.spawn(Ic2Entities.RUBBER_BOAT, new Vec3(3.5, 2, 3.5));
    boat.setDeltaMovement(0.1, 0.0, 0.0);
    boat.tick();
    Ic2GameTestAssertions.assertNear(
        helper, boat.getDeltaMovement().x, 0.0989, "coasting speed after one tick on blue ice");
    helper.succeed();
  }

  @GameTest(template = BASIN)
  public static void electricBoatCoastsThroughPowerLoss(GameTestHelper helper) {
    var boat = spawnInWater(helper, Ic2Entities.ELECTRIC_BOAT);
    var rider = helper.makeMockPlayer(GameType.SURVIVAL);
    rider.setPos(boat.position());
    var battery = ElectricItemManager.getCharged(Ic2Items.BATPACK, 7);
    rider.setItemSlot(EquipmentSlot.CHEST, battery);
    helper.assertTrue(rider.startRiding(boat, true, false), "mock rider could not board");

    assertWaterDrag(helper, boat);
    helper.assertValueEqual(ElectricItem.manager.getCharge(battery), 3.0, "powered tick cost");
    helper.assertValueEqual(boat.getPaddleThrustMultiplier(), 1.5F, "powered thrust");
    assertWaterDrag(helper, boat);
    helper.assertValueEqual(ElectricItem.manager.getCharge(battery), 3.0, "insufficient charge");
    helper.assertValueEqual(boat.getPaddleThrustMultiplier(), 0.25F, "unpowered thrust");
    helper.succeed();
  }

  private static <T extends AbstractBoat> T spawnInWater(
      GameTestHelper helper, EntityType<T> type) {
    for (int x = 1; x <= 5; x++) {
      for (int z = 1; z <= 5; z++) {
        helper.setBlock(new BlockPos(x, 1, z), Blocks.WATER);
        helper.setBlock(new BlockPos(x, 2, z), Blocks.WATER);
      }
    }
    return helper.spawn(type, new Vec3(3.5, 2.75, 3.5));
  }

  private static void assertWaterDrag(GameTestHelper helper, AbstractBoat boat) {
    boat.setDeltaMovement(0.1, 0.0, 0.0);
    boat.tick();
    Ic2GameTestAssertions.assertNear(
        helper, boat.getDeltaMovement().x, 0.09, "coasting speed after one tick in water");
  }
}
