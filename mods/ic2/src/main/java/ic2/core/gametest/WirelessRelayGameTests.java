package ic2.core.gametest;

import ic2.compat.GameTest;
import ic2.core.block.wireless.*;
import ic2.core.block.wireless.TileEntityWirelessPower.Mode;
import ic2.core.ref.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

public final class WirelessRelayGameTests {
  private static final String EMPTY = "gametest/empty3x3x3";
  private static final BlockPos[] POS = {
    new BlockPos(0, 1, 0), new BlockPos(2, 1, 0), new BlockPos(2, 1, 2), new BlockPos(0, 1, 2)
  };

  private static List<TileEntityWirelessPower> chain(GameTestHelper h) {
    var nodes = new ArrayList<TileEntityWirelessPower>();
    for (int i = 0; i < 4; i++) {
      h.setBlock(POS[i], Ic2Blocks.WIRELESS_POWER_COIL);
      var n = (TileEntityWirelessPower) h.getLevel().getBlockEntity(h.absolutePos(POS[i]));
      n.coreSlot.put(0, new ItemStack(Ic2Items.WIRELESS_COPPER_CORE));
      n.mode = i == 0 ? Mode.TX : i == 3 ? Mode.RX : Mode.RELAY;
      nodes.add(n);
    }
    var player = h.makeMockPlayer(GameType.SURVIVAL);
    for (int i = 0; i < 3; i++)
      h.assertTrue(
          TileEntityWirelessPower.pair(nodes.get(i), nodes.get(i + 1), player), "chain edge " + i);
    return nodes;
  }

  private static void near(GameTestHelper h, double actual, double expected, String label) {
    h.assertTrue(
        Math.abs(actual - expected) < 1e-8, label + ": " + actual + " expected " + expected);
  }

  @GameTest(template = EMPTY)
  public static void threeHopsUseSeparateTicksAndConserveEnergyInEitherOrder(GameTestHelper h) {
    var n = chain(h);
    for (boolean reverse : new boolean[] {false, true}) {
      for (var node : n) {
        node.stored = 0;
        node.totalLoss = 0;
      }
      n.getFirst().stored = 32;
      var order = new ArrayList<>(n);
      if (reverse) Collections.reverse(order);
      WirelessPowerNetwork.tickNodes(h.getLevel(), order);
      near(h, n.get(1).stored, 25.6, "first hop");
      near(h, n.get(2).stored, 0, "new receipts cannot forward");
      WirelessPowerNetwork.tickNodes(h.getLevel(), order);
      near(h, n.get(2).stored, 20.48, "second hop");
      near(h, n.get(3).stored, 0, "third hop waits");
      WirelessPowerNetwork.tickNodes(h.getLevel(), order);
      near(h, n.get(3).stored, 16.384, "three-hop output");
      near(h, n.stream().mapToDouble(v -> v.stored + v.totalLoss).sum(), 32, "energy plus losses");
    }
    h.succeed();
  }

  @GameTest(template = EMPTY)
  public static void relayHasIndependentWirelessBudgetsAndLocalOutput(GameTestHelper h) {
    var n = chain(h);
    n.get(0).stored = 100;
    n.get(1).stored = 100;
    var relay = n.get(1);
    near(h, relay.injectEnergy(Direction.DOWN, 100, 32), 100, "reject local input");
    near(h, relay.getOfferedEnergy(), 32, "relay offers one local packet");
    relay.drawEnergy(32);
    near(h, relay.stored, 68, "local draw uses shared buffer");
    h.assertFalse(relay.acceptsEnergyFrom(null, Direction.UP), "no sink connection");
    h.assertTrue(relay.emitsEnergyTo(null, Direction.UP), "relay connects as local source");
    WirelessPowerNetwork.tickNodes(h.getLevel(), n);
    near(h, relay.received, 25.6, "receive while sending");
    near(h, relay.sent, 32, "full independent send budget");
    near(h, relay.lost, 6.4, "own outgoing loss only");
    near(h, relay.stored, 61.6, "local output plus wireless net balance");
    h.succeed();
  }

  @GameTest(template = EMPTY)
  public static void fullSnapshotDoesNotBorrowSpaceFreedLater(GameTestHelper h) {
    var n = chain(h);
    n.get(0).stored = 100;
    n.get(1).stored = 8192;
    WirelessPowerNetwork.tickNodes(h.getLevel(), n.reversed());
    near(h, n.get(0).stored, 100, "full at start rejects even if forwarded first");
    near(h, n.get(1).stored, 8160, "relay can drain");
    near(h, n.get(2).stored, 25.6, "one outgoing packet");
    WirelessPowerNetwork.tickNodes(h.getLevel(), n);
    near(h, n.get(0).stored, 68, "space usable next tick");
    h.succeed();
  }

  @GameTest(template = EMPTY)
  public static void unlinkOnlyOnePortAndRebindRequiresFreePorts(GameTestHelper h) {
    var n = chain(h);
    var player = h.makeMockPlayer(GameType.SURVIVAL);
    h.assertTrue(TileEntityWirelessPower.pair(n.get(0), n.get(1), player), "duplicate idempotent");
    h.assertFalse(TileEntityWirelessPower.pair(n.get(0), n.get(2), player), "occupied rejected");
    n.get(1).unlink(true);
    n.get(0).stored = 32;
    n.get(1).stored = 32;
    WirelessPowerNetwork.tickNodes(h.getLevel(), n);
    near(h, n.get(0).stored, 32, "upstream detached");
    near(h, n.get(2).stored, 25.6, "downstream preserved");
    h.assertTrue(TileEntityWirelessPower.pair(n.get(0), n.get(1), player), "ports reusable");
    n.get(1).unlink(false);
    n.get(1).stored = 0;
    n.get(2).stored = 0;
    WirelessPowerNetwork.tickNodes(h.getLevel(), n);
    near(h, n.get(1).stored, 25.6, "upstream preserved after downstream removal");
    near(h, n.get(2).stored, 0, "downstream detached");
    h.succeed();
  }

  @GameTest(template = EMPTY)
  public static void cycleCheckUsesIndexWhenAncestorNotInActiveNetwork(GameTestHelper h) {
    var n = chain(h);
    n.get(0).mode = Mode.RELAY;
    n.get(3).mode = Mode.RELAY;
    WirelessPowerNetwork.remove(n.get(1));
    WirelessPowerNetwork.remove(n.get(2));
    var player = h.makeMockPlayer(GameType.SURVIVAL);
    h.assertFalse(
        TileEntityWirelessPower.pair(n.get(3), n.get(0), player),
        "indexed ancestors prevent cycle");
    h.assertFalse(TileEntityWirelessPower.pair(n.get(1), n.get(1), player), "self link rejected");
    h.succeed();
  }

  @GameTest(template = EMPTY)
  public static void pauseSwapAndReplacementNeverLoseOrDuplicateBufferedEnergy(GameTestHelper h) {
    var n = chain(h);
    n.get(0).stored = 32;
    n.get(1).stored = 12.5;
    n.get(1).enabled = false;
    WirelessPowerNetwork.tickNodes(h.getLevel(), n);
    near(h, n.get(0).stored, 32, "disabled source-side retained");
    near(h, n.get(1).stored, 12.5, "disabled relay retained");
    n.get(1).enabled = true;
    n.get(1).coreSlot.put(0, new ItemStack(Ic2Items.WIRELESS_GOLD_CORE));
    WirelessPowerNetwork.tickNodes(h.getLevel(), n);
    near(h, n.get(1).stored, 12.5, "mismatch retains charge");
    n.get(1).coreSlot.put(0, new ItemStack(Ic2Items.WIRELESS_COPPER_CORE));
    h.assertFalse(n.get(1).changeMode(), "charged relay locked");
    h.setBlock(POS[2], Blocks.AIR);
    h.setBlock(POS[2], Ic2Blocks.WIRELESS_POWER_COIL);
    var replacement = (TileEntityWirelessPower) h.getLevel().getBlockEntity(h.absolutePos(POS[2]));
    replacement.mode = Mode.RELAY;
    replacement.coreSlot.put(0, new ItemStack(Ic2Items.WIRELESS_COPPER_CORE));
    n.set(2, replacement);
    n.get(0).enabled = false;
    WirelessPowerNetwork.tickNodes(h.getLevel(), n);
    near(h, replacement.stored, 0, "replacement cannot inherit link");
    near(h, n.get(1).stored, 12.5, "source retains charge");
    h.succeed();
  }

  @GameTest(template = EMPTY)
  public static void toolPairsBothRelayPortsAndMenuUnlinksIndependently(GameTestHelper h) {
    var n = chain(h);
    for (var node : n) node.unlink();
    var player = h.makeMockServerPlayerInLevel();
    player.setGameMode(GameType.SURVIVAL);
    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Ic2Items.FREQUENCY_TRANSMITTER));
    for (int i = 0; i < 3; i++) {
      var tool = player.getMainHandItem().getItem();
      tool.useOn(Ic2GameTestUtil.useOn(h, player, POS[i], Direction.UP));
      tool.useOn(Ic2GameTestUtil.useOn(h, player, POS[i + 1], Direction.UP));
    }
    n.get(0).stored = 32;
    for (int i = 0; i < 3; i++) WirelessPowerNetwork.tickNodes(h.getLevel(), n);
    near(h, n.get(3).stored, 16.384, "tool forms multi-hop chain");
    var relay = n.get(1);
    player.setPos(net.minecraft.world.phys.Vec3.atCenterOf(relay.getBlockPos()));
    player.containerMenu = new ContainerWirelessPower(31, player.getInventory(), relay);
    relay.onNetworkEvent(player, 2);
    n.get(0).stored = 32;
    relay.stored = 32;
    WirelessPowerNetwork.tickNodes(h.getLevel(), n);
    near(h, n.get(0).stored, 32, "GUI input unlink");
    near(h, n.get(2).stored, 25.6, "GUI keeps output");
    relay.onNetworkEvent(player, 5);
    relay.stored = 32;
    WirelessPowerNetwork.tickNodes(h.getLevel(), n);
    near(h, relay.stored, 32, "GUI output unlink");
    h.succeed();
  }

  @GameTest(template = EMPTY, timeoutTicks = 100)
  public static void realGridRunsThroughTwoRelaysIntoBatbox(GameTestHelper h) {
    var n = chain(h);
    h.setBlock(new BlockPos(0, 1, 1), Ic2Blocks.CREATIVE_GENERATOR);
    // Since local24 a relay can feed adjacent local loads directly. The old position
    // touched relay #2 and drained its buffer before the final wireless hop.
    // Put the load only below RX so this fixture actually exercises both relays.
    h.setBlock(new BlockPos(0, 0, 2), Ic2Blocks.BATBOX);
    h.runAtTickTime(
        40,
        () -> {
          var load =
              (ic2.core.block.wiring.tileentity.TileEntityElectricBlock)
                  h.getLevel().getBlockEntity(h.absolutePos(new BlockPos(0, 0, 2)));
          h.assertTrue(
              load.getComponent(ic2.core.block.comp.Energy.class).getEnergy() > 0,
              "native tick and grid delivered to load; nodes="
                  + n.stream()
                      .map(v -> v.mode + ":" + v.stored + ":" + v.status + ":" + v.totalLoss)
                      .toList());
          h.assertTrue(n.get(1).totalLoss > 0 && n.get(2).totalLoss > 0, "both relays forwarded");
          h.succeed();
        });
  }

  @GameTest(template = EMPTY)
  public static void legacyPairMigratesAndRevokedNBTDoesNotResurrect(GameTestHelper h) {
    var n = chain(h);
    for (var node : n) node.unlink();
    // Independent local19-shaped fixture, with new identities not yet indexed.
    String idA = UUID.randomUUID().toString(),
        idB = UUID.randomUUID().toString(),
        token = UUID.randomUUID().toString();
    for (int i = 0; i < 2; i++) {
      var tag = n.get(i).saveWithFullMetadata(h.getLevel().registryAccess());
      tag.remove("wirelessMode");
      tag.remove("upstream");
      tag.remove("downstream");
      tag.putBoolean("receiver", i == 1);
      tag.putString("identity", i == 0 ? idA : idB);
      tag.putString("partnerIdentity", i == 0 ? idB : idA);
      tag.putString("link", token);
      tag.putLong("partner", n.get(1 - i).getBlockPos().asLong());
      tag.putDouble("wirelessEU", i == 0 ? 32.125 : 0);
      n.get(i).loadWithComponents(tag, h.getLevel().registryAccess());
    }
    WirelessPowerNetwork.tickNodes(h.getLevel(), n);
    near(h, n.get(0).stored, .125, "legacy sender migrated");
    near(h, n.get(1).stored, 25.6, "legacy receiver migrated");
    var stale = n.get(1).saveWithFullMetadata(h.getLevel().registryAccess());
    n.get(0).unlink(false);
    n.get(1).loadWithComponents(stale, h.getLevel().registryAccess());
    n.get(0).stored = 32;
    WirelessPowerNetwork.tickNodes(h.getLevel(), n);
    near(h, n.get(0).stored, 32, "stale NBT cannot revive revoked edge");
    h.succeed();
  }

  @GameTest(template = EMPTY, timeoutTicks = 100)
  public static void nonTickingMiddleStopsChainAndIndexedCycleCheck(GameTestHelper h) {
    var n = chain(h);
    for (var node : n) node.unlink();
    var a = n.get(0);
    var b = n.get(3);
    a.mode = Mode.RELAY;
    b.mode = Mode.RELAY;
    a.coreSlot.put(0, new ItemStack(Ic2Items.WIRELESS_GOLD_CORE));
    b.coreSlot.put(0, new ItemStack(Ic2Items.WIRELESS_GOLD_CORE));
    var pos = a.getBlockPos().offset(320, 0, 0);
    h.getLevel().setBlockAndUpdate(pos, Ic2Blocks.WIRELESS_POWER_COIL.defaultBlockState());
    var middle = (TileEntityWirelessPower) h.getLevel().getBlockEntity(pos);
    middle.mode = Mode.RELAY;
    middle.coreSlot.put(0, new ItemStack(Ic2Items.WIRELESS_GOLD_CORE));
    var player = h.makeMockPlayer(GameType.SURVIVAL);
    h.assertTrue(TileEntityWirelessPower.pair(a, middle, player), "first long hop");
    h.assertTrue(TileEntityWirelessPower.pair(middle, b, player), "second long hop");
    a.stored = 100;
    h.runAtTickTime(
        15,
        () -> {
          h.assertFalse(middle.isTicking(h.getLevel()), "middle loaded but not simulated");
          h.assertFalse(
              TileEntityWirelessPower.pair(b, a, player),
              "cycle through inactive ancestor rejected");
          WirelessPowerNetwork.tickNodes(h.getLevel(), List.of(a, middle, b));
          near(h, a.stored, 100, "no energy spent on inactive middle");
          near(h, middle.stored, 0, "no middle receipt");
          near(h, b.stored, 0, "no end receipt");
          h.assertFalse(middle.isTicking(h.getLevel()), "pair and transfer did not create tickets");
          h.getLevel().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
          h.succeed();
        });
  }
}
