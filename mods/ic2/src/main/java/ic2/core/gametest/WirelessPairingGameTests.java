package ic2.core.gametest;

import ic2.compat.GameTest;
import ic2.core.block.wireless.TileEntityWirelessPower;
import ic2.core.block.wireless.TileEntityWirelessPower.Mode;
import ic2.core.block.wireless.WirelessPowerNetwork;
import ic2.core.ref.Ic2Blocks;
import ic2.core.ref.Ic2Items;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Pairing recovery through the server's real block/item interaction dispatcher. */
public final class WirelessPairingGameTests {
  private static final String EMPTY = "gametest/empty3x3x3";
  private static final BlockPos A = new BlockPos(0, 1, 0);
  private static final BlockPos R = new BlockPos(2, 1, 0);
  private static final BlockPos B = new BlockPos(2, 1, 2);

  private static TileEntityWirelessPower node(GameTestHelper h, BlockPos pos, Mode mode) {
    h.setBlock(pos, Ic2Blocks.WIRELESS_POWER_COIL);
    var node = (TileEntityWirelessPower) h.getLevel().getBlockEntity(h.absolutePos(pos));
    node.mode = mode;
    node.coreSlot.put(0, new ItemStack(Ic2Items.WIRELESS_COPPER_CORE));
    return node;
  }

  private static ServerPlayer player(GameTestHelper h) {
    var player = h.makeMockServerPlayerInLevel();
    player.setGameMode(GameType.SURVIVAL);
    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Ic2Items.FREQUENCY_TRANSMITTER));
    player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
    return player;
  }

  private static InteractionResult click(GameTestHelper h, ServerPlayer player, BlockPos relative) {
    var pos = h.absolutePos(relative);
    player.setPos(Vec3.atCenterOf(pos).add(0, 0, 1));
    return player.gameMode.useItemOn(
        player,
        h.getLevel(),
        player.getMainHandItem(),
        InteractionHand.MAIN_HAND,
        new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
  }

  private static CompoundTag selection(ServerPlayer player) {
    return player
        .getMainHandItem()
        .getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
        .copyTag()
        .getCompoundOrEmpty("wirelessTarget");
  }

  @GameTest(template = EMPTY)
  public static void nativeDispatchPairsRelayInTwoSeparateSteps(GameTestHelper h) {
    var a = node(h, A, Mode.TX);
    var r = node(h, R, Mode.RELAY);
    var b = node(h, B, Mode.RX);
    var p = player(h);
    h.assertTrue(click(h, p, A).consumesAction(), "source selected");
    h.assertValueEqual(selection(p).getStringOr("identity", ""), a.identity(), "selected A");
    h.assertTrue(click(h, p, R).consumesAction(), "first hop paired");
    h.assertFalse(selection(p).contains("identity"), "success clears tool selection");
    h.assertValueEqual(a.downstreamDisplay, r.getBlockPos().toShortString(), "A to relay");
    h.assertTrue(click(h, p, R).consumesAction(), "relay selected as next source");
    h.assertValueEqual(selection(p).getStringOr("identity", ""), r.identity(), "selected relay");
    h.assertTrue(click(h, p, B).consumesAction(), "second hop paired");
    h.assertFalse(selection(p).contains("identity"), "second success clears tool selection");
    a.stored = 32;
    WirelessPowerNetwork.tickNodes(h.getLevel(), List.of(a, r, b));
    WirelessPowerNetwork.tickNodes(h.getLevel(), List.of(a, r, b));
    h.assertTrue(Math.abs(b.stored - 20.48) < 1e-8, "two-hop energy delivered");
    h.succeed();
  }

  @GameTest(template = EMPTY)
  public static void threeConsecutiveClicksDoNotAutomaticallyContinueFromRelay(GameTestHelper h) {
    var a = node(h, A, Mode.TX);
    var r = node(h, R, Mode.RELAY);
    var b = node(h, B, Mode.RX);
    var p = player(h);
    click(h, p, A);
    click(h, p, R);
    h.assertTrue(click(h, p, B) == InteractionResult.FAIL, "RX cannot start another pair");
    h.assertFalse(selection(p).contains("identity"), "no implicit relay selection");
    a.stored = 32;
    WirelessPowerNetwork.tickNodes(h.getLevel(), List.of(a, r, b));
    WirelessPowerNetwork.tickNodes(h.getLevel(), List.of(a, r, b));
    h.assertTrue(Math.abs(r.stored - 25.6) < 1e-8, "first hop remains connected");
    h.assertTrue(b.stored == 0, "second hop has not been paired");
    h.succeed();
  }

  @GameTest(template = EMPTY)
  public static void missingSourceClearsSelectionAndNextClickCanStartAgain(GameTestHelper h) {
    node(h, A, Mode.TX);
    var r = node(h, R, Mode.RELAY);
    var b = node(h, B, Mode.RX);
    var p = player(h);
    click(h, p, A);
    var saved = selection(p);
    h.setBlock(A, Blocks.AIR);
    h.assertTrue(click(h, p, R) == InteractionResult.FAIL, "missing source rejects pair");
    h.assertFalse(selection(p).contains("identity"), "failed pair clears old selection");
    click(h, p, R);
    click(h, p, B);
    r.stored = 32;
    WirelessPowerNetwork.tickNodes(h.getLevel(), List.of(r, b));
    h.assertTrue(Math.abs(b.stored - 25.6) < 1e-8, "same relay and receiver recover");
    h.succeed();
  }

  @GameTest(template = EMPTY)
  public static void unloadedSelectionClearsWithoutLoadingChunksAndKeepsExistingLink(
      GameTestHelper h) {
    var a = node(h, A, Mode.TX);
    var r = node(h, R, Mode.RELAY);
    var b = node(h, B, Mode.RX);
    var p = player(h);
    click(h, p, A);
    click(h, p, R);
    var far = new BlockPos(20000000, 100, 20000000);
    h.assertFalse(h.getLevel().hasChunkAt(far), "saved selection chunk is not loaded");
    // Independent saved-tool fixture. Never generate the unavailable source chunk.
    var saved = new CompoundTag();
    saved.putString("dimension", h.getLevel().dimension().identifier().toString());
    saved.putLong("pos", far.asLong());
    saved.putString("identity", "unloaded-pairing-audit-fixture");
    for (var pos : List.of(B, A, R)) {
      CustomData.update(
          DataComponents.CUSTOM_DATA,
          p.getMainHandItem(),
          tag -> tag.put("wirelessTarget", saved.copy()));
      h.assertTrue(click(h, p, pos) == InteractionResult.FAIL, "offline source blocks retries");
      h.assertFalse(selection(p).contains("identity"), "unavailable selection cleared");
      h.assertFalse(h.getLevel().hasChunkAt(far), "pairing must not load source chunk");
    }
    h.assertFalse(selection(p).contains("identity"), "no manual reset required");
    click(h, p, R);
    click(h, p, B);
    a.stored = 32;
    WirelessPowerNetwork.tickNodes(h.getLevel(), List.of(a, r, b));
    WirelessPowerNetwork.tickNodes(h.getLevel(), List.of(a, r, b));
    h.assertTrue(Math.abs(b.stored - 20.48) < 1e-8, "reset preserves relay upstream link");
    h.succeed();
  }

  @GameTest(template = EMPTY)
  public static void rejectedPairAndAirCancelPermitImmediateRetry(GameTestHelper h) {
    var a = node(h, A, Mode.TX);
    var r = node(h, R, Mode.RELAY);
    var b = node(h, B, Mode.RX);
    var p = player(h);
    click(h, p, A);
    click(h, p, A);
    h.assertFalse(selection(p).contains("identity"), "self-pair failure clears selection");
    click(h, p, R);
    p.gameMode.useItem(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
    h.assertFalse(selection(p).contains("identity"), "air use cancels wireless selection");
    click(h, p, A);
    b.coreSlot.put(0, new ItemStack(Ic2Items.WIRELESS_GOLD_CORE));
    click(h, p, B);
    h.assertFalse(selection(p).contains("identity"), "tier failure clears selection");
    b.coreSlot.put(0, new ItemStack(Ic2Items.WIRELESS_COPPER_CORE));
    click(h, p, R);
    click(h, p, B);
    r.stored = 32;
    WirelessPowerNetwork.tickNodes(h.getLevel(), List.of(a, r, b));
    h.assertTrue(Math.abs(b.stored - 25.6) < 1e-8, "retry with different source succeeds");
    h.succeed();
  }
}
