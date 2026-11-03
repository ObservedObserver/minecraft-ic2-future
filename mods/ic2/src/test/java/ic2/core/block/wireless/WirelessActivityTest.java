package ic2.core.block.wireless;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class WirelessActivityTest {
  @Test
  void alternatingFullAndTransferNeverFlickers() {
    var activity = new WirelessActivity();
    for (int tick = 0; tick < 240; tick++) {
      String raw = tick % 2 == 0 ? "transmitting" : "full";
      activity.update("edge", raw, tick % 2 == 0, tick);
      assertTrue(activity.active(tick));
      assertEquals("supplying", activity.display(raw, tick));
      assertEquals(1, WirelessActivity.intensity(activity.age(tick)));
    }
  }

  @Test
  void twoSecondHoldThenHalfSecondSmoothFade() {
    var activity = new WirelessActivity();
    activity.update("edge", "transmitting", true, 100);
    activity.update("edge", "full", false, 139);
    assertTrue(activity.active(139));
    assertFalse(activity.active(140));
    assertEquals("full", activity.display("full", 140));
    assertEquals(1, WirelessActivity.intensity(activity.age(140)));
    assertEquals(.5, WirelessActivity.intensity(activity.age(145)), 1e-6);
    assertEquals(0, WirelessActivity.intensity(activity.age(150)));
    float previous = 1;
    for (double t = 40; t <= 50; t += .1) {
      float value = WirelessActivity.intensity(t);
      assertTrue(value <= previous && previous - value < .02);
      previous = value;
    }
  }

  @Test
  void invalidLinksClearImmediatelyAndReconnectionDoesNotReviveActivity() {
    for (String status :
        new String[] {
          "unpaired",
          "disabled",
          "redstone",
          "offline",
          "replaced",
          "tier_mismatch",
          "range",
          "no_core"
        }) {
      var activity = new WirelessActivity();
      activity.update("edge", "transmitting", true, 100);
      activity.update("edge", status, false, 101);
      assertFalse(activity.active(101), status);
      assertEquals(status, activity.display(status, 101));
      activity.update("edge", "full", false, 102);
      assertEquals(0, WirelessActivity.intensity(activity.age(102)));
    }
  }

  @Test
  void rePairAndReloadForgetOldTransferButANewTransferRenewsHold() {
    var activity = new WirelessActivity();
    activity.update("first", "transmitting", true, 100);
    activity.update("second", "full", false, 101);
    assertFalse(activity.active(101));
    activity.update("second", "transmitting", true, 102);
    assertTrue(activity.active(141));
    activity.clear();
    assertFalse(activity.active(142));
  }
}
