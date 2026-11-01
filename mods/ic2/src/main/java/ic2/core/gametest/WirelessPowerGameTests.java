package ic2.core.gametest;

import ic2.compat.GameTest;
import ic2.core.block.wireless.*;
import ic2.core.ref.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;

public final class WirelessPowerGameTests {
  private static final String EMPTY = "gametest/empty3x3x3";
  private static final BlockPos A = new BlockPos(0, 1, 0),
      B = new BlockPos(2, 1, 2),
      C = new BlockPos(2, 1, 0);

  private static TileEntityWirelessPower node(
      GameTestHelper h, BlockPos pos, Item core, boolean receiver) {
    h.setBlock(pos, Ic2Blocks.WIRELESS_POWER_COIL);
    var n = (TileEntityWirelessPower) h.getLevel().getBlockEntity(h.absolutePos(pos));
    n.coreSlot.put(0, new ItemStack(core));
    n.mode = receiver ? TileEntityWirelessPower.Mode.RX : TileEntityWirelessPower.Mode.TX;
    return n;
  }

  private static TileEntityWirelessPower[] pair(GameTestHelper h) {
    var a = node(h, A, Ic2Items.WIRELESS_COPPER_CORE, false);
    var b = node(h, B, Ic2Items.WIRELESS_COPPER_CORE, true);
    h.assertTrue(
        TileEntityWirelessPower.pair(a, b, h.makeMockPlayer(GameType.SURVIVAL)), "pair accepted");
    return new TileEntityWirelessPower[] {a, b};
  }

  private static void near(GameTestHelper h, double actual, double expected, String what) {
    h.assertTrue(
        Math.abs(actual - expected) < 1e-8, what + ": expected " + expected + ", actual " + actual);
  }

  @GameTest(template = EMPTY)
  public static void copperCommitsLossAndCapsOneTick(GameTestHelper h) {
    var p = pair(h);
    p[0].stored = 100;
    p[0].transfer();
    near(h, p[0].stored, 68, "sender");
    near(h, p[1].stored, 25.6, "receiver");
    near(h, p[0].totalLoss, 6.4, "loss");
    h.succeed();
  }

  @GameTest(template = EMPTY)
  public static void fullAndPartialReceiverSpaceNeverWastePower(GameTestHelper h) {
    var p = pair(h);
    p[0].stored = 100;
    p[1].stored = 8192;
    p[0].transfer();
    near(h, p[0].stored, 100, "full target costs nothing");
    p[1].stored = 8190.4;
    p[0].transfer();
    near(h, p[0].stored, 98, "only enough input for available space");
    near(h, p[1].stored, 8192, "no overflow");
    near(h, p[0].totalLoss, .4, "partial loss");
    h.succeed();
  }

  @GameTest(template = EMPTY)
  public static void fractionalEnergyConservesBalance(GameTestHelper h) {
    var p = pair(h);
    p[0].stored = .125;
    p[0].transfer();
    near(h, p[0].stored, 0, "small input drained");
    near(h, p[1].stored, .1, "fractional receipt");
    near(h, p[0].totalLoss, .025, "fractional loss");
    h.succeed();
  }

  @GameTest(template = EMPTY)
  public static void allFourTiersUseTheirOwnLossAndBudget(GameTestHelper h) {
    var p = pair(h);
    Item[] cores = {
      Ic2Items.WIRELESS_COPPER_CORE,
      Ic2Items.WIRELESS_GOLD_CORE,
      Ic2Items.WIRELESS_COMPOSITE_CORE,
      Ic2Items.WIRELESS_LAPOTRON_CORE
    };
    double[] amount = {32, 128, 512, 2048}, received = {25.6, 108.8, 460.8, 1945.6};
    for (int i = 0; i < 4; i++) {
      p[0].coreSlot.put(0, new ItemStack(cores[i]));
      p[1].coreSlot.put(0, new ItemStack(cores[i]));
      p[0].stored = 8192;
      p[1].stored = 0;
      p[0].transfer();
      near(h, p[0].stored, 8192 - amount[i], "tier input " + i);
      near(h, p[1].stored, received[i], "tier receipt " + i);
      near(h, p[1].getSourceTier(), i + 1, "tier voltage " + i);
    }
    h.succeed();
  }

  @GameTest(template = EMPTY)
  public static void disabledRedstoneMissingCoreAndMismatchPause(GameTestHelper h) {
    var p = pair(h);
    p[0].stored = 100;
    p[1].enabled = false;
    p[0].transfer();
    near(h, p[0].stored, 100, "disabled");
    p[1].enabled = true;
    p[1].coreSlot.clear();
    p[0].transfer();
    near(h, p[0].stored, 100, "missing");
    p[1].coreSlot.put(0, new ItemStack(Ic2Items.WIRELESS_GOLD_CORE));
    p[0].transfer();
    near(h, p[0].stored, 100, "mismatch");
    p[1].coreSlot.put(0, new ItemStack(Ic2Items.WIRELESS_COPPER_CORE));
    h.setBlock(new BlockPos(1, 1, 2), Blocks.REDSTONE_BLOCK);
    p[0].transfer();
    near(h, p[0].stored, 100, "redstone");
    h.succeed();
  }

  @GameTest(template = EMPTY)
  public static void replacementCannotInheritOldPair(GameTestHelper h) {
    var p = pair(h);
    p[0].stored = 100;
    h.setBlock(B, Blocks.AIR);
    var b = node(h, B, Ic2Items.WIRELESS_COPPER_CORE, true);
    p[0].transfer();
    near(h, p[0].stored, 100, "old sender preserved");
    near(h, b.stored, 0, "replacement gets nothing");
    h.succeed();
  }

  @GameTest(template = EMPTY)
  public static void rePairInvalidatesPreviousPartner(GameTestHelper h) {
    var p = pair(h);
    var c = node(h, C, Ic2Items.WIRELESS_COPPER_CORE, false);
    c.stored = 100;
    p[0].stored = 100;
    h.assertFalse(
        TileEntityWirelessPower.pair(c, p[1], h.makeMockPlayer(GameType.SURVIVAL)),
        "occupied port rejected");
    p[1].unlink(true);
    h.assertTrue(
        TileEntityWirelessPower.pair(c, p[1], h.makeMockPlayer(GameType.SURVIVAL)),
        "new pair after explicit unlink");
    p[0].transfer();
    near(h, p[0].stored, 100, "old pair invalidated");
    c.transfer();
    near(h, p[1].stored, 25.6, "new sender only");
    h.succeed();
  }

  @GameTest(template = EMPTY)
  public static void directionAndFullPacketOutputAreEnforced(GameTestHelper h) {
    var p = pair(h);
    p[0].stored = 100;
    p[1].stored = 31.9;
    near(h, p[1].injectEnergy(Direction.DOWN, 100, 32), 100, "RX rejects local input");
    near(h, p[0].getOfferedEnergy(), 0, "TX no local output");
    near(h, p[1].getOfferedEnergy(), 0, "wait for full packet");
    p[1].stored = 100;
    near(h, p[1].getOfferedEnergy(), 32, "one packet offer");
    p[1].drawEnergy(10);
    p[1].drawEnergy(30);
    near(h, p[1].stored, 68, "cannot draw over per-tick budget");
    near(h, p[1].getOfferedEnergy(), 0, "no second packet");
    h.succeed();
  }

  @GameTest(template = EMPTY)
  public static void chargedModeSwitchIsRejectedAndCoreSwapPreservesEnergy(GameTestHelper h) {
    var p = pair(h);
    p[0].stored = 100;
    h.assertFalse(p[0].changeMode(), "charged mode locked");
    p[0].coreSlot.clear();
    near(h, p[0].stored, 100, "removal keeps buffer");
    near(h, p[0].injectEnergy(Direction.UP, 20, 32), 20, "coreless rejects input");
    p[0].stored = 0;
    h.assertTrue(p[0].changeMode(), "empty mode can change");
    h.succeed();
  }

  @GameTest(template = EMPTY)
  public static void saveLoadRestoresBothEndpointsAndFractionalBalance(GameTestHelper h) {
    var p = pair(h);
    p[0].stored = 100.125;
    p[0].transfer();
    var a = p[0].saveWithFullMetadata(h.getLevel().registryAccess());
    var b = p[1].saveWithFullMetadata(h.getLevel().registryAccess());
    var aa = p[0];
    var bb = p[1];
    aa.stored = 0;
    bb.stored = 0;
    aa.loadWithComponents(a, h.getLevel().registryAccess());
    bb.loadWithComponents(b, h.getLevel().registryAccess());
    near(h, aa.stored, 68.125, "sender reload");
    near(h, bb.stored, 25.6, "receiver reload");
    aa.transfer();
    near(h, aa.stored, 36.125, "saved link restored");
    near(h, bb.stored, 51.2, "second receipt");
    near(h, aa.totalLoss, 12.8, "loss persisted");
    h.succeed();
  }

  @GameTest(template = EMPTY)
  public static void droppedBasePreservesEnergyButNotIdentityOrLink(GameTestHelper h) {
    var p = pair(h);
    p[0].stored = 123.125;
    var drop = p[0].adjustDrop(new ItemStack(Ic2Items.WIRELESS_POWER_COIL), true);
    near(
        h,
        drop.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
            .copyTag()
            .getDoubleOr("wirelessEU", 0),
        123.125,
        "drop charge");
    var c = node(h, C, Ic2Items.WIRELESS_COPPER_CORE, false);
    c.onPlaced(drop, null, Direction.NORTH);
    near(h, c.stored, 123.125, "placed charge");
    h.assertFalse(c.identity().equals(p[0].identity()), "new identity");
    c.transfer();
    near(h, c.stored, 123.125, "not paired");
    h.succeed();
  }

  @GameTest(template = EMPTY)
  public static void frequencyToolPairsAndRechecksBothOwners(GameTestHelper h) {
    var a = node(h, A, Ic2Items.WIRELESS_COPPER_CORE, false);
    var b = node(h, B, Ic2Items.WIRELESS_COPPER_CORE, true);
    var player = h.makeMockServerPlayerInLevel();
    player.setGameMode(GameType.SURVIVAL);
    var stack = new ItemStack(Ic2Items.FREQUENCY_TRANSMITTER);
    player.setItemInHand(InteractionHand.MAIN_HAND, stack);
    stack.getItem().useOn(Ic2GameTestUtil.useOn(h, player, A, Direction.UP));
    stack.getItem().useOn(Ic2GameTestUtil.useOn(h, player, B, Direction.UP));
    a.stored = 100;
    a.transfer();
    near(h, b.stored, 25.6, "tool paired");
    var stranger = h.makeMockPlayer(GameType.SURVIVAL);
    a.onPlaced(ItemStack.EMPTY, stranger, Direction.NORTH);
    h.assertFalse(
        TileEntityWirelessPower.pair(a, b, player), "cannot reconfigure someone else's endpoint");
    h.succeed();
  }

  @GameTest(template = EMPTY, timeoutTicks = 100)
  public static void realGridPowersReceiverAndLocalLoad(GameTestHelper h) {
    var p = pair(h);
    h.setBlock(new BlockPos(0, 1, 1), Ic2Blocks.CREATIVE_GENERATOR);
    h.setBlock(new BlockPos(2, 1, 1), Ic2Blocks.BATBOX);
    var sink =
        (ic2.core.block.wiring.tileentity.TileEntityElectricBlock)
            h.getLevel().getBlockEntity(h.absolutePos(new BlockPos(2, 1, 1)));
    h.runAtTickTime(
        35,
        () -> {
          h.assertTrue(
              sink.getComponent(ic2.core.block.comp.Energy.class).getEnergy() > 0,
              "real local energy grid powers batbox beyond wireless hop");
          h.assertTrue(p[0].totalLoss > 0, "wireless loss accumulated");
          h.succeed();
        });
  }

  @GameTest(template = EMPTY)
  public static void recipesRequireCorrectInputsAndUnchargedCrystals(GameTestHelper h) {
    Item[][] grids = {
      {
        Ic2Items.IRON_CASING,
        Items.GLASS,
        Ic2Items.IRON_CASING,
        Ic2Items.RUBBER,
        Ic2Items.MACHINE,
        Ic2Items.RUBBER,
        Ic2Items.IRON_CASING,
        Ic2Items.CIRCUIT,
        Ic2Items.IRON_CASING
      },
      {
        Items.AIR,
        Ic2Items.RUBBER,
        Items.AIR,
        Items.REDSTONE,
        Ic2Items.COIL,
        Items.REDSTONE,
        Items.AIR,
        Ic2Items.RUBBER,
        Items.AIR
      },
      {
        Ic2Items.INSULATED_GOLD_CABLE,
        Items.REDSTONE,
        Ic2Items.INSULATED_GOLD_CABLE,
        Ic2Items.CIRCUIT,
        Ic2Items.WIRELESS_COPPER_CORE,
        Items.REDSTONE,
        Ic2Items.INSULATED_GOLD_CABLE,
        Items.AIR,
        Ic2Items.INSULATED_GOLD_CABLE
      },
      {
        Ic2Items.ALLOY,
        Ic2Items.ADVANCED_CIRCUIT,
        Ic2Items.ALLOY,
        Ic2Items.CARBON_PLATE,
        Ic2Items.WIRELESS_GOLD_CORE,
        Ic2Items.CARBON_PLATE,
        Items.AIR,
        Ic2Items.ENERGY_CRYSTAL,
        Items.AIR
      },
      {
        Ic2Items.GLASS_FIBRE_CABLE,
        Ic2Items.ADVANCED_CIRCUIT,
        Ic2Items.GLASS_FIBRE_CABLE,
        Ic2Items.LAPOTRON_CRYSTAL,
        Ic2Items.WIRELESS_COMPOSITE_CORE,
        Ic2Items.LAPOTRON_CRYSTAL,
        Ic2Items.GLASS_FIBRE_CABLE,
        Items.AIR,
        Ic2Items.GLASS_FIBRE_CABLE
      }
    };
    Item[] outputs = {
      Ic2Items.WIRELESS_POWER_COIL,
      Ic2Items.WIRELESS_COPPER_CORE,
      Ic2Items.WIRELESS_GOLD_CORE,
      Ic2Items.WIRELESS_COMPOSITE_CORE,
      Ic2Items.WIRELESS_LAPOTRON_CORE
    };
    for (int i = 0; i < grids.length; i++) {
      var stacks = new ArrayList<ItemStack>();
      for (var item : grids[i])
        stacks.add(item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item));
      var input = net.minecraft.world.item.crafting.CraftingInput.of(3, 3, stacks);
      var recipe =
          h.getLevel()
              .getServer()
              .getRecipeManager()
              .getRecipeFor(
                  net.minecraft.world.item.crafting.RecipeType.CRAFTING, input, h.getLevel())
              .orElseThrow();
      h.assertTrue(recipe.value().assemble(input).is(outputs[i]), "recipe output " + i);
      h.assertValueEqual(recipe.value().assemble(input).getCount(), 1, "one result");
      if (i >= 3) {
        var crystal = stacks.get(i == 3 ? 7 : 3);
        ic2.api.item.ElectricItem.manager.charge(crystal, 100, 4, true, false);
        h.assertTrue(ic2.api.item.ElectricItem.manager.getCharge(crystal) > 0, "charged fixture");
        h.assertFalse(
            recipe
                .value()
                .matches(
                    net.minecraft.world.item.crafting.CraftingInput.of(3, 3, stacks), h.getLevel()),
            "charged crystal rejected");
      }
    }
    h.succeed();
  }

  @GameTest(template = EMPTY, timeoutTicks = 100)
  public static void higherVoltageReceiverStillExplodesLowTierLoad(GameTestHelper h) {
    var n = node(h, A, Ic2Items.WIRELESS_GOLD_CORE, true);
    n.stored = 512;
    h.setBlock(new BlockPos(0, 1, 1), Ic2Blocks.MACERATOR);
    h.succeedWhen(() -> h.assertBlockPresent(Blocks.AIR, new BlockPos(0, 1, 1)));
  }

  @GameTest(template = EMPTY)
  public static void nativeDestructionDropsOneCoreAndOneChargedBase(GameTestHelper h) {
    var n = node(h, A, Ic2Items.WIRELESS_COPPER_CORE, false);
    n.stored = 12.5;
    h.getLevel().destroyBlock(n.getBlockPos(), true);
    var entities =
        h.getLevel()
            .getEntitiesOfClass(
                net.minecraft.world.entity.item.ItemEntity.class,
                new net.minecraft.world.phys.AABB(n.getBlockPos()).inflate(1));
    int cores = 0, bases = 0;
    double eu = 0;
    for (var e : entities) {
      if (e.getItem().is(Ic2Items.WIRELESS_COPPER_CORE)) cores += e.getItem().getCount();
      if (e.getItem().is(Ic2Items.WIRELESS_POWER_COIL)) {
        bases += e.getItem().getCount();
        eu +=
            e.getItem()
                .getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
                .copyTag()
                .getDoubleOr("wirelessEU", 0);
      }
    }
    h.assertValueEqual(cores, 1, "one core");
    h.assertValueEqual(bases, 1, "one base");
    near(h, eu, 12.5, "drop retains energy");
    h.succeed();
  }

  @GameTest(template = EMPTY)
  public static void clearRequiresOpenMenuDisabledStateAndConfirmation(GameTestHelper h) {
    var n = node(h, A, Ic2Items.WIRELESS_COPPER_CORE, false);
    n.stored = 12.5;
    var player = h.makeMockPlayer(GameType.SURVIVAL);
    player.setPos(net.minecraft.world.phys.Vec3.atCenterOf(n.getBlockPos()));
    n.enabled = false;
    n.onNetworkEvent(player, 3);
    n.onNetworkEvent(player, 4);
    near(h, n.stored, 12.5, "closed menu cannot discard");
    player.containerMenu = new ContainerWirelessPower(12, player.getInventory(), n);
    n.onNetworkEvent(player, 4);
    near(h, n.stored, 12.5, "confirmation without arming rejected");
    n.enabled = true;
    n.onNetworkEvent(player, 3);
    n.onNetworkEvent(player, 4);
    near(h, n.stored, 12.5, "running device cannot clear");
    n.enabled = false;
    n.onNetworkEvent(player, 3);
    n.onNetworkEvent(player, 4);
    near(h, n.stored, 0, "explicit two-step discard works");
    h.succeed();
  }

  @GameTest(template = EMPTY, timeoutTicks = 100)
  public static void loadedButNonTickingEndpointCannotReceiveOrForceTickets(GameTestHelper h) {
    var a = node(h, A, Ic2Items.WIRELESS_GOLD_CORE, false);
    a.stored = 100;
    var pos = h.absolutePos(A).offset(320, 0, 0);
    h.getLevel().setBlockAndUpdate(pos, Ic2Blocks.WIRELESS_POWER_COIL.defaultBlockState());
    var b = (TileEntityWirelessPower) h.getLevel().getBlockEntity(pos);
    b.coreSlot.put(0, new ItemStack(Ic2Items.WIRELESS_GOLD_CORE));
    b.mode = TileEntityWirelessPower.Mode.RX;
    h.assertTrue(
        TileEntityWirelessPower.pair(a, b, h.makeMockPlayer(GameType.SURVIVAL)), "remote pair");
    h.runAtTickTime(
        15,
        () -> {
          h.assertFalse(
              h.getLevel().shouldTickBlocksAt(ChunkPos.pack(pos)), "remote endpoint not simulated");
          a.transfer();
          near(h, a.stored, 100, "offline costs no EU");
          near(h, b.stored, 0, "offline receives no EU");
          h.getLevel().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
          h.succeed();
        });
  }

  @GameTest(template = EMPTY)
  public static void sameModeMismatchAndOutOfRangePairingAreRejected(GameTestHelper h) {
    var a = node(h, A, Ic2Items.WIRELESS_COPPER_CORE, false);
    var b = node(h, B, Ic2Items.WIRELESS_COPPER_CORE, false);
    var player = h.makeMockPlayer(GameType.SURVIVAL);
    h.assertFalse(TileEntityWirelessPower.pair(a, b, player), "two TX rejected");
    b.mode = TileEntityWirelessPower.Mode.RX;
    b.coreSlot.put(0, new ItemStack(Ic2Items.WIRELESS_GOLD_CORE));
    h.assertFalse(TileEntityWirelessPower.pair(a, b, player), "different tiers rejected");
    var pos = h.absolutePos(A).offset(129, 0, 0);
    h.getLevel().setBlockAndUpdate(pos, Ic2Blocks.WIRELESS_POWER_COIL.defaultBlockState());
    var far = (TileEntityWirelessPower) h.getLevel().getBlockEntity(pos);
    far.mode = TileEntityWirelessPower.Mode.RX;
    far.coreSlot.put(0, new ItemStack(Ic2Items.WIRELESS_COPPER_CORE));
    h.assertFalse(TileEntityWirelessPower.pair(a, far, player), "beyond copper range rejected");
    h.getLevel().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
    h.succeed();
  }

  @GameTest(template = EMPTY)
  public static void nativeBlockInteractionLetsPairingToolReachItemUse(GameTestHelper h) {
    var n = node(h, A, Ic2Items.WIRELESS_COPPER_CORE, false);
    var player = h.makeMockPlayer(GameType.SURVIVAL);
    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Ic2Items.FREQUENCY_TRANSMITTER));
    var result =
        n.getBlockState()
            .useWithoutItem(
                h.getLevel(),
                player,
                new net.minecraft.world.phys.BlockHitResult(
                    net.minecraft.world.phys.Vec3.atCenterOf(n.getBlockPos()),
                    Direction.UP,
                    n.getBlockPos(),
                    false));
    h.assertTrue(
        result == net.minecraft.world.InteractionResult.PASS,
        "block must not consume the pairing tool click");
    h.succeed();
  }
}
