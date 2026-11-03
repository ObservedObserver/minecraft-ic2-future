package ic2.core.gametest;

import ic2.compat.GameTest;
import ic2.core.block.wireless.*;
import ic2.core.ref.*;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

public final class WirelessVisualGameTests {
  private static final String EMPTY = "gametest/empty3x3x3";

  private static List<TileEntityWirelessPower> pair(GameTestHelper h) {
    var a = new BlockPos(0, 1, 0);
    var b = new BlockPos(2, 1, 0);
    h.setBlock(a, Ic2Blocks.WIRELESS_POWER_COIL);
    h.setBlock(b, Ic2Blocks.WIRELESS_POWER_COIL);
    var tx = h.getBlockEntity(a, TileEntityWirelessPower.class);
    var rx = h.getBlockEntity(b, TileEntityWirelessPower.class);
    tx.coreSlot.put(0, new ItemStack(Ic2Items.WIRELESS_COPPER_CORE));
    rx.coreSlot.put(0, new ItemStack(Ic2Items.WIRELESS_COPPER_CORE));
    rx.mode = TileEntityWirelessPower.Mode.RX;
    h.assertTrue(TileEntityWirelessPower.pair(tx, rx, h.makeMockPlayer(GameType.SURVIVAL)), "pair");
    return List.of(tx, rx);
  }

  @GameTest(template = EMPTY, timeoutTicks = 150)
  public static void alternatingFullAndTransferKeepsLampAndMenuStableWithoutChangingEnergy(
      GameTestHelper h) {
    var nodes = pair(h);
    var tx = nodes.get(0);
    var rx = nodes.get(1);
    for (int tick = 5; tick <= 125; tick++) {
      int current = tick;
      h.runAtTickTime(
          tick,
          () -> {
            tx.stored = 100;
            rx.stored = current % 2 == 1 ? 8191 : 8192;
            double before = tx.stored + rx.stored + tx.totalLoss;
            WirelessPowerNetwork.tickNodes(h.getLevel(), nodes);
            h.assertTrue(
                Math.abs(tx.stored + rx.stored + tx.totalLoss - before) < 1e-8, "energy conserved");
            h.assertTrue(
                tx.status.equals(current % 2 == 1 ? "transmitting" : "full"),
                "raw state remains instantaneous");
            h.assertTrue(tx.getActive() && rx.getActive(), "both lamps held");
            h.assertTrue(
                tx.displayStatus.equals("supplying") && rx.displayStatus.equals("supplying"),
                "menus held");
            h.assertTrue(
                tx.downstreamVisualStatus.equals("supplying")
                    && rx.upstreamVisualStatus.equals("supplying"),
                "port labels held");
            h.assertTrue(tx.visualBeam() != null && tx.visualBeam().age() < 2, "beam held");
            if (current == 125) h.succeed();
          });
    }
  }

  @GameTest(template = EMPTY, timeoutTicks = 90)
  public static void holdExpiresAtFortyTicksAndFadesWithoutEnergyMovement(GameTestHelper h) {
    var nodes = pair(h);
    var tx = nodes.get(0);
    var rx = nodes.get(1);
    h.runAtTickTime(
        5,
        () -> {
          tx.stored = 100;
          rx.stored = 8191;
          WirelessPowerNetwork.tickNodes(h.getLevel(), nodes);
        });
    for (int age : new int[] {39, 40, 45, 50})
      h.runAtTickTime(
          5 + age,
          () -> {
            double before = tx.stored + rx.stored + tx.totalLoss;
            WirelessPowerNetwork.tickNodes(h.getLevel(), nodes);
            h.assertTrue(
                tx.getActive() == (age < 40) && rx.getActive() == (age < 40), "lamp expiry " + age);
            h.assertTrue(tx.displayStatus.equals(age < 40 ? "supplying" : "full"), "menu expiry");
            h.assertTrue(tx.visualBeam().age() == age, "beam age " + tx.visualBeam().age());
            h.assertTrue(
                Math.abs(before - tx.stored - rx.stored - tx.totalLoss) < 1e-8,
                "visual decay spends no EU");
            if (age == 50) h.succeed();
          });
  }

  @GameTest(template = EMPTY)
  public static void disabledAndUnlinkedEdgesClearWithoutWaitingForHold(GameTestHelper h) {
    var nodes = pair(h);
    var tx = nodes.get(0);
    var rx = nodes.get(1);
    tx.stored = 100;
    WirelessPowerNetwork.tickNodes(h.getLevel(), nodes);
    h.assertTrue(tx.getActive(), "initial transmission");
    rx.enabled = false;
    double before = tx.stored + rx.stored;
    WirelessPowerNetwork.tickNodes(h.getLevel(), nodes);
    h.assertTrue(
        tx.visualBeam() == null && !tx.getActive() && !rx.getActive(),
        "disabled extinguishes both");
    h.assertTrue(tx.displayStatus.equals("disabled"), "disabled status immediate");
    h.assertTrue(before == tx.stored + rx.stored, "no transfer while disabled");
    rx.enabled = true;
    WirelessPowerNetwork.tickNodes(h.getLevel(), nodes);
    tx.unlink(false);
    WirelessPowerNetwork.tickNodes(h.getLevel(), nodes);
    h.assertTrue(
        tx.visualBeam() == null && !tx.getActive() && !rx.getActive(), "unlink clears both");
    h.succeed();
  }

  @GameTest(template = EMPTY)
  public static void loadedNbtRetainsEnergyAndPairButDoesNotRetainActivity(GameTestHelper h) {
    var nodes = pair(h);
    var tx = nodes.get(0);
    var rx = nodes.get(1);
    tx.stored = 100;
    rx.stored = 8191;
    WirelessPowerNetwork.tickNodes(h.getLevel(), nodes);
    var tag = tx.saveWithFullMetadata(h.getLevel().registryAccess());
    double energy = tx.stored, loss = tx.totalLoss;
    tx.loadWithComponents(tag, h.getLevel().registryAccess());
    WirelessPowerNetwork.tickNodes(h.getLevel(), nodes);
    h.assertTrue(tx.stored == energy && tx.totalLoss == loss, "saved energy unchanged");
    h.assertTrue(!tx.getActive() && tx.displayStatus.equals("full"), "transient activity reset");
    h.assertTrue(
        tx.visualBeam() != null && tx.visualBeam().age() == 50, "paired idle beam survives reload");
    h.succeed();
  }
}
