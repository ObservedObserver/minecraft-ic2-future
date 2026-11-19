package dev.ic2.infrastructure.test;

import dev.ic2.infrastructure.hopper.AdvancedHopper;
import ic2.compat.GameTest;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

/** Run this test alone for whole-server timings. The same rig can load vanilla hoppers instead. */
public final class HopperLoadGameTest {
  private record Lane(BlockPos inlet, Container sink, AbstractContainerMenu upper, AbstractContainerMenu lower) {}

  @GameTest(template = HopperGameTests.ROOM, batch = "hopper_load", timeoutTicks = 1370)
  public static void denseLoadedHoppers(GameTestHelper h) {
    boolean vanilla = Boolean.getBoolean("infrastructure.benchmarkVanilla");
    var lanes = new ArrayList<Lane>();
    var fake = FakePlayerFactory.getMinecraft(h.getLevel());
    for (int x = 0; x < 16; x++) {
      for (int z = 0; z < 16; z++) {
        var p = new BlockPos(x, 5, z);
        var sink = HopperGameTests.barrel(h, p.below(2));
        h.setBlock(p.above(), Blocks.AIR);
        if (vanilla) {
          h.setBlock(p, Blocks.HOPPER);
          h.setBlock(p.below(), Blocks.HOPPER);
        } else {
          HopperGameTests.place(h, p, false, Direction.EAST);
          HopperGameTests.sample(HopperGameTests.place(h, p.below(), true, Direction.DOWN), Items.IRON_INGOT);
        }
        var upper = h.getLevel().getBlockState(h.absolutePos(p)).getMenuProvider(h.getLevel(), h.absolutePos(p));
        var lower = h.getLevel().getBlockState(h.absolutePos(p.below())).getMenuProvider(h.getLevel(), h.absolutePos(p.below()));
        lanes.add(new Lane(p.above(), sink, upper.createMenu(1, fake.getInventory(), fake),
            lower.createMenu(2, fake.getInventory(), fake)));
      }
    }
    measure(h, vanilla, "idle", 80);
    h.runAtTickTime(405, () -> {
      for (var lane : lanes) {
        fill(lane.sink, Items.COBBLESTONE);
        for (int i = 0; i < 5; i++) {
          lane.upper.getSlot(i).setByPlayer(new ItemStack(Items.IRON_INGOT, 64));
          lane.lower.getSlot(i).setByPlayer(new ItemStack(Items.IRON_INGOT, 64));
        }
      }
    });
    measure(h, vanilla, "blocked", 480);
    h.runAtTickTime(805, () -> {
      for (var lane : lanes) {
        for (int i = 0; i < 5; i++) {
          h.assertValueEqual(lane.upper.getSlot(i).getItem().getCount(), 64, "blocked upper cargo");
          h.assertValueEqual(lane.lower.getSlot(i).getItem().getCount(), 64, "blocked lower cargo");
          lane.upper.getSlot(i).setByPlayer(ItemStack.EMPTY);
          lane.lower.getSlot(i).setByPlayer(ItemStack.EMPTY);
        }
        lane.sink.clearContent();
        fill(HopperGameTests.barrel(h, lane.inlet), Items.IRON_INGOT);
      }
    });
    int[] before = {0};
    h.runAtTickTime(880, () -> before[0] = count(lanes));
    measure(h, vanilla, "flow", 880);
    h.runAtTickTime(1180, () -> {
      int delivered = count(lanes) - before[0];
      System.out.printf("HOPPER_DELIVERY vanilla=%s lanes=%d ticks=300 items=%d%n", vanilla, lanes.size(), delivered);
      if (!vanilla) h.assertValueEqual(delivered, lanes.size() * 600, "steady saturated lanes");
      else h.assertTrue(delivered > 0, "vanilla routes active");
      h.succeed();
    });
  }

  private static void measure(GameTestHelper h, boolean vanilla, String phase, int start) {
    var times = new long[300];
    for (int window = 0; window < 3; window++) {
      int offset = window * 100;
      h.runAtTickTime(start + offset + 100, () -> {
        System.arraycopy(h.getLevel().getServer().getTickTimesNanos(), 0, times, offset, 100);
        if (offset == 200) {
          Arrays.sort(times);
          System.out.printf(Locale.ROOT, "HOPPER_TIMING vanilla=%s phase=%s samples=300 median_ms=%.3f p95_ms=%.3f max_ms=%.3f%n",
              vanilla, phase, times[149] / 1e6, times[284] / 1e6, times[299] / 1e6);
        }
      });
    }
  }

  private static int count(List<Lane> lanes) {
    return lanes.stream().mapToInt(l -> l.sink.countItem(Items.IRON_INGOT)).sum();
  }
  private static void fill(Container c, Item item) {
    for (int i = 0; i < c.getContainerSize(); i++) c.setItem(i, new ItemStack(item, 64));
  }
}
