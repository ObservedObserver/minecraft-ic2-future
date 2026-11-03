package ic2.core.gametest;

import ic2.compat.GameTest;
import ic2.core.ChunkLoaderLogic;
import ic2.core.block.wireless.*;
import ic2.core.block.wireless.TileEntityWirelessPower.Mode;
import ic2.core.event.WorldData;
import ic2.core.ref.*;
import java.util.List;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;

public final class WirelessLoadingGameTests {
  private static final String EMPTY = "gametest/empty3x3x3";
  private static final BlockPos A = new BlockPos(0, 1, 0),
      R = new BlockPos(2, 1, 0),
      B = new BlockPos(2, 1, 2);

  private static TileEntityWirelessPower node(GameTestHelper h, BlockPos pos, Mode mode) {
    h.setBlock(pos, Ic2Blocks.WIRELESS_POWER_COIL);
    var n = (TileEntityWirelessPower) h.getLevel().getBlockEntity(h.absolutePos(pos));
    n.mode = mode;
    n.coreSlot.put(0, new ItemStack(Ic2Items.WIRELESS_COPPER_CORE));
    return n;
  }

  @GameTest(template = EMPTY, batch = "wireless_loading")
  public static void ownChunkOnlyDefaultOffAndIndependentOfEnergyModeAndPause(GameTestHelper h) {
    var n = node(h, A, Mode.TX);
    var data = WorldData.get(h.getLevel());
    h.assertFalse(n.chunkLoading, "new nodes default off");
    h.assertFalse(data.chunkLoaders.containsKey(n.getBlockPos()), "no default ticket owner");
    n.setChunkLoading(true);
    long own = ChunkPos.pack(n.getBlockPos());
    h.assertValueEqual(data.chunkLoaders.get(n.getBlockPos()).size(), 1, "one selected chunk");
    h.assertTrue(data.chunkLoaders.get(n.getBlockPos()).contains(own), "only own chunk selected");
    h.assertTrue(hasTicket(h, own), "native simulation ticket exists");
    n.enabled = false;
    n.coreSlot.clear();
    h.setBlock(new BlockPos(0, 1, 1), Blocks.REDSTONE_BLOCK);
    for (var mode : Mode.values()) {
      n.mode = mode;
      h.assertTrue(n.stored == 0, "loading does not create or require EU");
      h.assertTrue(hasTicket(h, own), "pause/mode/core changes do not release loading");
    }
    n.setChunkLoading(false);
    h.assertFalse(data.chunkLoaders.containsKey(n.getBlockPos()), "switch releases owner");
    h.succeed();
  }

  @GameTest(template = EMPTY, batch = "wireless_loading", timeoutTicks = 100)
  public static void sameChunkOwnersSurviveValidationAndReleaseIndependently(GameTestHelper h) {
    var a = node(h, A, Mode.TX);
    var b = node(h, R, Mode.RELAY);
    // Explicitly use another cell of A's chunk even if the template crosses a chunk boundary.
    var pos = a.getBlockPos().offset(0, 1, 0);
    h.getLevel().setBlockAndUpdate(pos, Ic2Blocks.WIRELESS_POWER_COIL.defaultBlockState());
    var c = (TileEntityWirelessPower) h.getLevel().getBlockEntity(pos);
    a.setChunkLoading(true);
    c.setChunkLoading(true);
    long own = ChunkPos.pack(pos);
    ChunkLoaderLogic.onChunkLoad(h.getLevel().getChunkAt(pos));
    h.runAtTickTime(
        8,
        () -> {
          h.assertTrue(
              WorldData.get(h.getLevel()).chunkLoaders.containsKey(pos),
              "wireless owner survives reload validation");
          a.setChunkLoading(false);
          h.assertTrue(hasTicket(h, own), "other owner retains shared ticket");
          h.getLevel().destroyBlock(pos, true);
          h.assertFalse(
              WorldData.get(h.getLevel()).chunkLoaders.containsKey(pos),
              "break clears saved owner");
          h.assertFalse(hasTicket(h, own), "last owner removes native ticket");
          h.assertFalse(b.chunkLoading, "unrelated node remains default off");
          h.succeed();
        });
  }

  @GameTest(template = EMPTY, batch = "wireless_loading", timeoutTicks = 100)
  public static void saveReloadKeepsFlagButDropsAndLegacyNodesDefaultOff(GameTestHelper h) {
    var n = node(h, A, Mode.RELAY);
    n.setChunkLoading(true);
    var tag = n.saveWithFullMetadata(h.getLevel().registryAccess());
    var reloaded =
        (TileEntityWirelessPower)
            net.minecraft.world.level.block.entity.BlockEntity.loadStatic(
                n.getBlockPos(), n.getBlockState(), tag, h.getLevel().registryAccess());
    h.assertTrue(reloaded.chunkLoading, "saved flag restored without EU");
    var drop = n.adjustDrop(new ItemStack(Ic2Items.WIRELESS_POWER_COIL), true);
    var replacement = node(h, R, Mode.RELAY);
    replacement.onPlaced(drop, null, Direction.NORTH);
    h.assertFalse(
        replacement.chunkLoading, "carried/replaced node does not silently enable loading");
    tag.remove("wirelessChunkLoading");
    n.loadWithComponents(tag, h.getLevel().registryAccess());
    h.runAtTickTime(
        8,
        () -> {
          h.assertFalse(n.chunkLoading, "legacy tag defaults off");
          h.assertFalse(
              WorldData.get(h.getLevel()).chunkLoaders.containsKey(n.getBlockPos()),
              "live reload releases stale request");
          h.succeed();
        });
  }

  @GameTest(template = EMPTY, batch = "wireless_loading")
  public static void onlyOwnerWithOpenMenuCanToggleAndBufferIsUntouched(GameTestHelper h) {
    var n = node(h, A, Mode.RELAY);
    var p = h.makeMockPlayer(GameType.SURVIVAL);
    n.onPlaced(ItemStack.EMPTY, p, Direction.NORTH);
    p.setPos(net.minecraft.world.phys.Vec3.atCenterOf(n.getBlockPos()));
    n.stored = 123.125;
    n.onNetworkEvent(p, 6);
    h.assertFalse(n.chunkLoading, "closed menu cannot toggle");
    p.containerMenu = new ContainerWirelessPower(19, p.getInventory(), n);
    n.onNetworkEvent(p, 6);
    h.assertTrue(n.chunkLoading, "open owner menu toggles");
    var stranger = h.makeMockPlayer(GameType.SURVIVAL);
    stranger.setPos(p.position());
    stranger.containerMenu = new ContainerWirelessPower(20, stranger.getInventory(), n);
    n.onNetworkEvent(stranger, 6);
    h.assertTrue(n.chunkLoading, "stranger cannot toggle");
    n.onNetworkEvent(p, 6);
    h.assertFalse(n.chunkLoading, "owner can release");
    h.assertTrue(n.stored == 123.125, "no fee or buffer mutation");
    h.succeed();
  }

  @GameTest(template = EMPTY, timeoutTicks = 100)
  public static void realGridSuppliesRelayLocalLoadAndStillForwards(GameTestHelper h) {
    var a = node(h, A, Mode.TX);
    var r = node(h, R, Mode.RELAY);
    var b = node(h, B, Mode.RX);
    var p = h.makeMockPlayer(GameType.SURVIVAL);
    h.assertTrue(TileEntityWirelessPower.pair(a, r, p), "first hop");
    h.assertTrue(TileEntityWirelessPower.pair(r, b, p), "second hop");
    r.stored = 4096;
    a.stored = 4096;
    h.setBlock(new BlockPos(1, 1, 0), Ic2Blocks.BATBOX);
    var sink =
        (ic2.core.block.wiring.tileentity.TileEntityElectricBlock)
            h.getLevel().getBlockEntity(h.absolutePos(new BlockPos(1, 1, 0)));
    h.runAtTickTime(
        40,
        () -> {
          double output = sink.getComponent(ic2.core.block.comp.Energy.class).getEnergy();
          h.assertTrue(output > 0, "native energy grid draws from relay");
          h.assertTrue(b.stored > 0 && r.totalLoss > 0, "wireless still forwards");
          h.assertTrue(!r.acceptsEnergyFrom(null, Direction.UP), "relay rejects wired input");
          h.assertTrue(r.injectEnergy(Direction.UP, 32, 32) == 32, "no implicit input");
          double sum = a.stored + r.stored + b.stored + a.totalLoss + r.totalLoss + output;
          h.assertTrue(Math.abs(sum - 8192) < 1e-6, "both outputs and losses conserve EU: " + sum);
          h.succeed();
        });
  }

  @GameTest(template = EMPTY)
  public static void relayLocalPacketsPauseAndShareActualBufferWithWireless(GameTestHelper h) {
    var r = node(h, R, Mode.RELAY);
    var b = node(h, B, Mode.RX);
    h.assertTrue(
        TileEntityWirelessPower.pair(r, b, h.makeMockPlayer(GameType.SURVIVAL)), "relay link");
    r.stored = 31.9;
    h.assertTrue(r.getOfferedEnergy() == 0, "local waits for full voltage packet");
    r.stored = 40;
    r.drawEnergy(10);
    r.drawEnergy(100);
    h.assertTrue(r.stored == 8 && r.getOfferedEnergy() == 0, "local output at most one packet");
    WirelessPowerNetwork.tickNodes(h.getLevel(), List.of(r, b));
    h.assertTrue(
        r.stored >= 0 && Math.abs(b.stored - 6.4) < 1e-8, "wireless uses only remaining eight EU");
    r.enabled = false;
    r.stored = 100;
    r.drawEnergy(32);
    h.assertTrue(r.stored == 100 && r.getOfferedEnergy() == 0, "disabled node cannot output");
    h.succeed();
  }

  private static boolean hasTicket(GameTestHelper h, long chunk) {
    return h
        .getLevel()
        .getDataStorage()
        .computeIfAbsent(TicketStorage.TYPE)
        .getTickets(chunk)
        .stream()
        .anyMatch(ticket -> ticket.getType() == ChunkLoaderLogic.TICKET_TYPE);
  }

  @GameTest(template = EMPTY, batch = "wireless_loading_remote", timeoutTicks = 180)
  public static void remoteEmptyChainKeepsTickingAndRecoversWhenPowerReturns(GameTestHelper h) {
    var origin = ChunkPos.containing(h.absolutePos(A));
    var own = new ChunkPos(origin.x() + 1200, origin.z() + 1200);
    var positions =
        List.of(
            new BlockPos(own.x() * 16 + 2, 100, own.z() * 16 + 2),
            new BlockPos(own.x() * 16 + 4, 100, own.z() * 16 + 2),
            new BlockPos(own.x() * 16 + 6, 100, own.z() * 16 + 2));
    h.getLevel().getChunkSource().updateChunkForced(own, true);
    var nodes = new java.util.ArrayList<TileEntityWirelessPower>();
    for (int i = 0; i < 3; i++) {
      var pos = positions.get(i);
      h.getLevel().setBlockAndUpdate(pos, Ic2Blocks.WIRELESS_POWER_COIL.defaultBlockState());
      var n = (TileEntityWirelessPower) h.getLevel().getBlockEntity(pos);
      n.mode = i == 0 ? Mode.TX : i == 1 ? Mode.RELAY : Mode.RX;
      n.coreSlot.put(0, new ItemStack(Ic2Items.WIRELESS_COPPER_CORE));
      n.setChunkLoading(true);
      nodes.add(n);
    }
    var p = h.makeMockPlayer(GameType.SURVIVAL);
    h.assertTrue(TileEntityWirelessPower.pair(nodes.get(0), nodes.get(1), p), "remote first hop");
    h.assertTrue(TileEntityWirelessPower.pair(nodes.get(1), nodes.get(2), p), "remote second hop");
    h.getLevel().getChunkSource().updateChunkForced(own, false);
    h.runAtTickTime(
        60,
        () -> {
          for (var n : nodes) {
            h.assertTrue(
                n.isTicking(h.getLevel()),
                "empty node remains ticking without players/vanilla force");
            h.assertTrue(n.stored == 0, "no phantom EU during outage");
          }
          nodes.getFirst().stored = 32;
        });
    h.runAtTickTime(
        90,
        () -> {
          h.assertTrue(
              Math.abs(nodes.getLast().stored - 20.48) < 1e-8,
              "native ticks resume two-hop transfer after outage");
          h.assertTrue(nodes.getFirst().stored == 0, "source spent exactly its energy");
          for (var n : nodes) {
            n.setChunkLoading(false);
            h.getLevel().setBlockAndUpdate(n.getBlockPos(), Blocks.AIR.defaultBlockState());
          }
          h.assertFalse(hasTicket(h, own.pack()), "remote last owner releases native ticket");
          h.succeed();
        });
  }

  @GameTest(template = EMPTY, timeoutTicks = 140)
  public static void relayColdStartFeedsLocalLoadBeforeForwardingAndReleasesReserve(
      GameTestHelper h) {
    var a = node(h, A, Mode.TX);
    var r = node(h, R, Mode.RELAY);
    var b = node(h, B, Mode.RX);
    var p = h.makeMockPlayer(GameType.SURVIVAL);
    h.assertTrue(TileEntityWirelessPower.pair(a, r, p), "cold first hop");
    h.assertTrue(TileEntityWirelessPower.pair(r, b, p), "cold second hop");
    var sinkPos = new BlockPos(1, 1, 0);
    h.setBlock(sinkPos, Ic2Blocks.BATBOX);
    h.setBlock(new BlockPos(0, 1, 1), Ic2Blocks.CREATIVE_GENERATOR);
    h.runAtTickTime(
        50,
        () -> {
          var sink =
              (ic2.core.block.wiring.tileentity.TileEntityElectricBlock)
                  h.getLevel().getBlockEntity(h.absolutePos(sinkPos));
          h.assertTrue(
              sink.getComponent(ic2.core.block.comp.Energy.class).getEnergy() > 0,
              "empty relay must accumulate a local voltage packet despite an available wireless downstream");
          h.setBlock(sinkPos, Blocks.AIR);
          h.setBlock(new BlockPos(0, 1, 1), Blocks.AIR);
        });
    h.runAtTickTime(
        90,
        () -> {
          h.assertTrue(
              b.stored > 0, "disconnecting local output releases all buffer for forwarding");
          h.assertTrue(r.stored < 32, "unwired relay must not reserve a local packet");
          h.succeed();
        });
  }
}
