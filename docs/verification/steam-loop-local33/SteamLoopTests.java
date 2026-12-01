package steamloop;

import ic2.core.block.comp.Energy;
import ic2.core.block.comp.Fluids;
import ic2.core.block.heatgenerator.tileentity.TileEntityElectricHeatGenerator;
import ic2.core.block.invslot.InvSlotUpgrade;
import ic2.core.block.kineticgenerator.tileentity.TileEntitySteamKineticGenerator;
import ic2.core.block.machine.tileentity.TileEntityCondenser;
import ic2.core.block.machine.tileentity.TileEntitySteamGenerator;
import ic2.core.block.machine.tileentity.TileEntityTank;
import ic2.core.block.tileentity.Ic2TileEntityBlock;
import ic2.core.fluid.Ic2FluidStack;
import ic2.core.item.upgrade.ItemUpgradeModule;
import ic2.core.ref.Ic2Blocks;
import ic2.core.ref.Ic2Fluids;
import ic2.core.ref.Ic2Items;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

@Mod("steamloop")
public final class SteamLoopTests {
  private static final BlockPos BOILER = new BlockPos(3, 3, 3);
  private static final Identifier STRUCTURE = Identifier.parse("ic2:gametest/empty7x7x7");

  public SteamLoopTests(IEventBus bus) {
    register(bus, "ordinary_steam_stops_at_first_turbine", SteamLoopTests::ordinarySteam);
    register(bus, "superheated_steam_and_two_water_returns", SteamLoopTests::closedLoop);
    register(bus, "compact_loop_from_cold_start", SteamLoopTests::compactLoop);
    register(bus, "adjacent_condenser_can_bypass_turbines", SteamLoopTests::directCondenser);
  }

  private static void register(IEventBus bus, String name, Consumer<GameTestHelper> test) {
    Identifier id = Identifier.fromNamespaceAndPath("steamloop", name);
    bus.addListener(
        (RegisterEvent event) -> {
          if (event.getRegistryKey() == Registries.TEST_FUNCTION) {
            event.register(Registries.TEST_FUNCTION, id, () -> test);
          }
        });
    bus.addListener(
        (RegisterGameTestsEvent event) -> {
          var environment = event.registerEnvironment(
              id, new TestEnvironmentDefinition.AllOf(List.of()));
          event.registerTest(
              id,
              new FunctionGameTestInstance(
                  ResourceKey.create(Registries.TEST_FUNCTION, id),
                  new TestData<>(environment, STRUCTURE, 5000, 0, true)));
        });
  }

  private static void ordinarySteam(GameTestHelper helper) {
    var boiler = boiler(helper, 0, 100, 300);
    var first = turbine(helper, BOILER.below());
    var second = turbine(helper, BOILER.below().north());
    var condenser = condenser(helper, BOILER.below().east());
    heat(helper, BOILER.west(), Direction.EAST);
    heat(helper, BOILER.north(), Direction.SOUTH);

    helper.runAtTickTime(
        130,
        () -> {
          helper.assertValueEqual(
              boiler.getOutputFluidName(),
              "ic2.SteamGenerator.output.steam", "boiler produces ordinary steam");
          helper.assertTrue(first.getKUoutput() > 0, "first turbine runs on ordinary steam");
          helper.assertValueEqual(second.getKUoutput(), 0, "second turbine does not run");
          helper.assertTrue(
              second.getComponent(Fluids.class).getFluidTank("steamTank").isEmpty(),
              "second turbine did not receive ordinary exhaust");
          helper.assertValueEqual(condenser.getOutputTank().getFluidAmount(), 100,
              "condenser touching the first turbine produces water");
          helper.assertTrue(first.getDistilledWaterTankFill() > 0, "first turbine retains condensate");
          report("ordinary", "firstKU=" + first.getKUoutput() + " secondKU=" + second.getKUoutput()
              + " condenserWater=" + condenser.getOutputTank().getFluidAmount()
              + " turbineWater=" + first.getDistilledWaterTankFill());
          helper.succeed();
        });
  }

  private static void closedLoop(GameTestHelper helper) {
    var boiler = boiler(helper, 220, 374, 200);
    var first = turbine(helper, BOILER.below());
    BlockPos secondPos = BOILER.below().east();
    var second = turbine(helper, secondPos);
    BlockPos condenserPos = secondPos.north();
    var condenser = condenser(helper, condenserPos);
    var condenserReturn = tank(helper, condenserPos.above());
    var commonReturn = tank(helper, secondPos.above());
    var condenserReturnFluid = condenserReturn.getComponent(Fluids.class).getFluidTank("fluid");
    var commonReturnFluid = commonReturn.getComponent(Fluids.class).getFluidTank("fluid");

    eject(helper, condenser.upgradeSlot, Direction.UP);
    eject(helper, second.upgradeSlot, Direction.UP);
    eject(helper, condenserReturn.upgradeSlot, Direction.SOUTH);
    eject(helper, commonReturn.upgradeSlot, Direction.WEST);
    heat(helper, BOILER.west(), Direction.EAST);
    heat(helper, BOILER.south(), Direction.NORTH);

    int[] producingTicks = {0};
    int[] peakKu = {0, 0};
    boolean[] sawCondenserReturn = {false};
    helper.onEachTick(
        () -> {
          helper.assertTrue(!first.isVentingSteam() && !second.isVentingSteam(), "no steam venting");
          if (boiler.getHeatInput() > 0 && boiler.getOutputMB() == 100) {
            helper.assertValueEqual(
                boiler.getOutputFluidName(),
                "ic2.SteamGenerator.output.hotsteam", "boiler produces superheated steam");
            producingTicks[0]++;
          }
          peakKu[0] = Math.max(peakKu[0], first.getKUoutput());
          peakKu[1] = Math.max(peakKu[1], second.getKUoutput());
          sawCondenserReturn[0] |= condenser.getOutputTank().getFluidAmount() > 0
              || condenserReturnFluid.getFluidAmount() > 0;
        });

    helper.runAtTickTime(
        360,
        () -> {
          helper.assertTrue(producingTicks[0] > 300, "200 mB charge sustained by returned water");
          helper.assertTrue(peakKu[0] > 0 && peakKu[1] > 0, "both turbines delivered KU");
          helper.assertTrue(sawCondenserReturn[0], "saw a batch of condensed water");
          helper.setBlock(BOILER.west(), Blocks.AIR);
          helper.setBlock(BOILER.south(), Blocks.AIR);
        });

    helper.runAtTickTime(
        400,
        () -> {
          helper.assertTrue(boiler.waterTank.hasExactFluid(Ic2Fluids.DISTILLED_WATER.still()),
              "boiler receives distilled water");
          helper.assertTrue(
              condenser.getInputTank().isEmpty() && condenser.getOutputTank().isEmpty(),
              "condenser finished processing and ejecting");
          helper.assertTrue(first.getDistilledWaterTank().isEmpty(), "hot stage produced no water");
          helper.assertTrue(second.getDistilledWaterTank().isEmpty(), "cold stage ejected its water");
          helper.assertTrue(
              condenserReturnFluid.isEmpty() && commonReturnFluid.isEmpty(),
              "return tanks drained back into boiler");
          int residual = second.saveWithFullMetadata(helper.getLevel().registryAccess())
              .getIntOr("condensationprogress", 0);
          int recovered = boiler.waterTank.getFluidAmount();
          helper.assertValueEqual(
              100 * recovered + residual + condenser.progress, 20000,
              "initial water equals recovered water plus unfinished condensation");
          report("loop", "producingTicks=" + producingTicks[0] + " peakKU=" + peakKu[0]
              + "/" + peakKu[1] + " boilerWater=" + recovered
              + " turbineProgress=" + residual + " condenserProgress=" + condenser.progress);
          helper.succeed();
        });
  }

  private static void compactLoop(GameTestHelper helper) {
    var boiler = boiler(helper, 220, 0, 200);
    var first = turbine(helper, BOILER.below());
    var second = turbine(helper, BOILER.below().east());
    var condenser = condenser(helper, BOILER.east());
    eject(helper, condenser.upgradeSlot, Direction.WEST);
    eject(helper, second.upgradeSlot, Direction.WEST);
    eject(helper, first.upgradeSlot, Direction.UP);
    heat(helper, BOILER.west(), Direction.EAST);
    heat(helper, BOILER.south(), Direction.NORTH);

    int[] producingTicks = {0};
    int[] firstSteamTick = {0};
    helper.onEachTick(
        () -> {
          helper.assertTrue(!first.isVentingSteam() && !second.isVentingSteam(), "no steam venting");
          if (boiler.getOutputMB() != 100) {
            return;
          }
          helper.assertValueEqual(
              boiler.getOutputFluidName(),
              "ic2.SteamGenerator.output.hotsteam", "compact boiler produces superheated steam");
          if (producingTicks[0]++ == 0) {
            firstSteamTick[0] = (int) helper.getTick();
          }
        });

    helper.succeedWhen(
        () -> {
          helper.assertTrue(producingTicks[0] >= 1000, "operated past the starting water charge");
          helper.assertTrue(
              first.getConnectionBandwidth(Direction.NORTH) > 0
                  && second.getConnectionBandwidth(Direction.NORTH) > 0,
              "both turbines supply KU through their free north faces");
          helper.assertTrue(boiler.waterTank.getFluidAmount() > 0, "boiler has returned water");
          helper.assertTrue(condenser.progress > 0, "condenser has processed exhaust");
          report("compact", "firstSteamTick=" + firstSteamTick[0]
              + " producingTicks=" + producingTicks[0] + " boilerWater=" + boiler.waterTank.getFluidAmount()
              + " KU=" + first.getKUoutput() + "/" + second.getKUoutput());
        });
  }

  private static void directCondenser(GameTestHelper helper) {
    var boiler = boiler(helper, 220, 374, 200);
    var first = turbine(helper, BOILER.east());
    var second = turbine(helper, BOILER.east().below());
    var condenser = condenser(helper, BOILER.below());
    eject(helper, condenser.upgradeSlot, Direction.UP);
    heat(helper, BOILER.west(), Direction.EAST);
    heat(helper, BOILER.south(), Direction.NORTH);

    helper.runAtTickTime(
        140,
        () -> {
          helper.assertValueEqual(
              boiler.getOutputFluidName(),
              "ic2.SteamGenerator.output.hotsteam", "boiler produces superheated steam");
          helper.assertValueEqual(first.getKUoutput(), 0, "first turbine is bypassed");
          helper.assertValueEqual(second.getKUoutput(), 0, "second turbine is bypassed");
          helper.assertTrue(boiler.waterTank.getFluidAmount() > 120, "condenser returned water");
          report("bypass", "boilerWater=" + boiler.waterTank.getFluidAmount()
              + " firstKU=" + first.getKUoutput() + " secondKU=" + second.getKUoutput());
          helper.succeed();
        });
  }

  private static TileEntitySteamGenerator boiler(
      GameTestHelper helper, int pressure, float temperature, int water) {
    helper.setBlock(BOILER, Ic2Blocks.STEAM_GENERATOR);
    var boiler = helper.getBlockEntity(BOILER, TileEntitySteamGenerator.class);
    if (temperature > 0) {
      var registries = helper.getLevel().registryAccess();
      var data = boiler.saveWithFullMetadata(registries);
      data.putFloat("systemheat", temperature);
      boiler.loadWithComponents(data, registries);
    }
    boiler.onNetworkEvent(null, 1);
    if (pressure > 0) {
      boiler.onNetworkEvent(null, 2000 + pressure);
    }
    helper.assertValueEqual(
        boiler.waterTank.fillMb(Ic2FluidStack.create(Ic2Fluids.DISTILLED_WATER.still(), water), false),
        water, "initial distilled water");
    return boiler;
  }

  private static void heat(GameTestHelper helper, BlockPos pos, Direction facing) {
    face(helper, pos, Ic2Blocks.ELECTRIC_HEAT_GENERATOR, facing);
    var heater = helper.getBlockEntity(pos, TileEntityElectricHeatGenerator.class);
    for (int i = 0; i < heater.coilSlot.size(); i++) {
      heater.coilSlot.put(i, new ItemStack(Ic2Items.COIL));
    }
    helper.onEachTick(() -> heater.getComponent(Energy.class).addEnergy(100));
  }

  private static TileEntitySteamKineticGenerator turbine(GameTestHelper helper, BlockPos pos) {
    face(helper, pos, Ic2Blocks.STEAM_KINETIC_GENERATOR, Direction.NORTH);
    var turbine = helper.getBlockEntity(pos, TileEntitySteamKineticGenerator.class);
    turbine.turbineSlot.put(0, new ItemStack(Ic2Items.STEAM_TURBINE));
    return turbine;
  }

  private static TileEntityCondenser condenser(GameTestHelper helper, BlockPos pos) {
    helper.setBlock(pos, Ic2Blocks.CONDENSER);
    return helper.getBlockEntity(pos, TileEntityCondenser.class);
  }

  private static TileEntityTank tank(GameTestHelper helper, BlockPos pos) {
    helper.setBlock(pos, Ic2Blocks.TANK);
    return helper.getBlockEntity(pos, TileEntityTank.class);
  }

  private static void face(GameTestHelper helper, BlockPos pos, Block block, Direction direction) {
    helper.setBlock(
        pos, block.defaultBlockState().setValue(Ic2TileEntityBlock.anyFacingProperty, direction));
  }

  private static void eject(
      GameTestHelper helper, InvSlotUpgrade slot, Direction direction) {
    var player = helper.makeMockServerPlayerInLevel();
    var stack = new ItemStack(Ic2Items.FLUID_EJECTOR_UPGRADE);
    player.setItemInHand(InteractionHand.MAIN_HAND, stack);
    Ic2Items.FLUID_EJECTOR_UPGRADE.useOn(
        new UseOnContext(
            player,
            InteractionHand.MAIN_HAND,
            new BlockHitResult(
                Vec3.atCenterOf(helper.absolutePos(BOILER)),
                direction,
                helper.absolutePos(BOILER),
                false)));
    helper.assertValueEqual(ItemUpgradeModule.getDirection(stack), direction, "ejector direction");
    slot.put(0, stack);
    player.discard();
  }

  private static void report(String scenario, String measurements) {
    System.out.println("STEAM_LOOP " + scenario + " " + measurements);
  }
}
