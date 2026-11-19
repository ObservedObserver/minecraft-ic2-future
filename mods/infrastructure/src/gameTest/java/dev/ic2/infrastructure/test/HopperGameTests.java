package dev.ic2.infrastructure.test;

import dev.ic2.infrastructure.hopper.*;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

import ic2.compat.GameTest;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

public final class HopperGameTests {
  static final String ROOM = "gametest/boring16x10x16";
  static AdvancedHopper place(GameTestHelper h, BlockPos pos, boolean smart, Direction facing) {
    h.setBlock(pos, (smart ? HopperRegistry.SMART : HopperRegistry.ADVANCED).get()
        .defaultBlockState().setValue(HopperBlock.FACING, facing));
    return (AdvancedHopper) h.getLevel().getBlockEntity(h.absolutePos(pos));
  }
  static Container barrel(GameTestHelper h, BlockPos pos) {
    h.setBlock(pos, Blocks.BARREL);
    return (Container) h.getLevel().getBlockEntity(h.absolutePos(pos));
  }
  static AdvancedHopperMenu menu(AdvancedHopper hopper) {
    var player = FakePlayerFactory.getMinecraft((ServerLevel) hopper.getLevel());
    return hopper.createMenu(1, player.getInventory(), player);
  }
  static void sample(AdvancedHopper hopper, Item item) {
    menu(hopper).getSlot(5).setByPlayer(new ItemStack(item));
  }
  static void stock(AdvancedHopper hopper, int slot, Item item, int count) {
    menu(hopper).getSlot(slot).setByPlayer(new ItemStack(item, count));
  }

  @GameTest(template = ROOM, timeoutTicks = 760)
  public static void sortFourStacksEachInBothDirections(GameTestHelper h) {
    for (var dir : new Direction[]{Direction.EAST, Direction.WEST}) {
      var first = new BlockPos(dir == Direction.EAST ? 3 : 10, 5, dir == Direction.EAST ? 3 : 8);
      var source = barrel(h, first.above());
      var sorted = new Container[3];
      Item[] kinds = {Items.IRON_INGOT, Items.COPPER_INGOT, Items.COAL, Items.COBBLESTONE};
      for (int k = 0; k < 3; k++) {
        int i = dir == Direction.EAST ? k : 2 - k;
        var p = first.relative(dir, i);
        sorted[i] = barrel(h, p.below(2));
        sample(place(h, p.below(), true, Direction.DOWN), kinds[i]);
        place(h, p, false, dir);
      }
      var tail = barrel(h, first.relative(dir, 3));
      for (int i = 0; i < 16; i++) source.setItem(i, new ItemStack(kinds[i % 4], 64));
      h.runAtTickTime(720, () -> {
        for (int i = 0; i < 4; i++) {
          Container out = i == 3 ? tail : sorted[i];
          for (int k = 0; k < 4; k++)
            h.assertValueEqual(out.countItem(kinds[k]), k == i ? 256 : 0, "routing " + dir + " " + i);
        }
      });
    }
    h.runAtTickTime(721, h::succeed);
  }

  @GameTest(template = ROOM, timeoutTicks = 330)
  public static void fullSpeedAfterWarmup(GameTestHelper h) {
    var p = new BlockPos(5, 5, 5);
    var source = barrel(h, p.above());
    for (int i=0; i<16; i++) source.setItem(i,new ItemStack(Items.IRON_INGOT,64));
    place(h, p, false, Direction.EAST);
    sample(place(h, p.below(), true, Direction.DOWN), Items.IRON_INGOT);
    var iron = barrel(h, p.below(2));
    var tail = barrel(h, p.east());
    int[] start = {0};
    h.runAtTickTime(100, () -> start[0] = iron.countItem(Items.IRON_INGOT));
    h.runAtTickTime(300, () -> {
      h.assertValueEqual(iron.countItem(Items.IRON_INGOT) - start[0], 400, "eight per four ticks");
      h.assertTrue(tail.isEmpty(), "no overflow");
      h.succeed();
    });
  }

  @GameTest(template = ROOM, timeoutTicks = 175)
  public static void partialBranchAndRedstoneRetainReservedStock(GameTestHelper h) {
    var p = new BlockPos(5, 5, 5);
    var top = place(h, p, false, Direction.EAST);
    var bottom = place(h, p.below(), true, Direction.DOWN);
    sample(bottom, Items.IRON_INGOT);
    for (int i=0;i<5;i++) stock(bottom, i, Items.IRON_INGOT, i == 4 ? 61 : 64);
    var tail = barrel(h, p.east());
    stock(top, 0, Items.IRON_INGOT, 8);
    stock(top, 1, Items.COPPER_INGOT, 8);
    h.runAtTickTime(45, () -> {
      h.assertValueEqual(menu(top).getSlot(0).getItem().getCount(), 5, "partial downward transfer");
      h.assertValueEqual(tail.countItem(Items.COPPER_INGOT), 8, "unmatched cargo passed");
      h.setBlock(p.below().west(), Blocks.REDSTONE_BLOCK);
      stock(bottom, 4, Items.IRON_INGOT, 40);
      var side = h.getLevel().getCapability(Capabilities.Item.BLOCK, h.absolutePos(p), Direction.WEST);
      try (var tx = Transaction.openRoot()) {
        h.assertValueEqual(side.extract(0, ItemResource.of(Items.IRON_INGOT), 8, tx), 0, "side extraction protected");
      }
    });
    h.runAtTickTime(95, () -> {
      h.assertValueEqual(menu(top).getSlot(0).getItem().getCount(), 5, "paused branch retains claim");
      h.setBlock(p.below().west(), Blocks.AIR);
    });
    h.runAtTickTime(150, () -> {
      h.assertValueEqual(menu(bottom).getSlot(4).getItem().getCount(), 45, "resumes after unlocking");
      h.assertValueEqual(tail.countItem(Items.IRON_INGOT), 0, "never skipped");
      h.succeed();
    });
  }

  @GameTest(template = ROOM)
  public static void transactionsFilterComponentsAndHideSample(GameTestHelper h) {
    var p = new BlockPos(5, 5, 5);
    var smart = place(h, p, true, Direction.DOWN);
    var port = h.getLevel().getCapability(Capabilities.Item.BLOCK, h.absolutePos(p), Direction.UP);
    var named = new ItemStack(Items.IRON_INGOT);
    named.set(DataComponents.CUSTOM_NAME, Component.literal("Batch A"));
    var r = ItemResource.of(named);
    h.assertValueEqual(port.size(), 5, "sample is private");
    try (var tx = Transaction.openRoot()) {
      h.assertValueEqual(port.insert(r, 8, tx), 0, "empty sample");
      sample(smart, Items.IRON_INGOT);
      h.assertValueEqual(port.insert(r, 8, tx), 8, "same ID, different components");
    }
    h.assertValueEqual(port.getAmountAsInt(0), 0, "aborted inventory");
    try (var tx = Transaction.openRoot()) {
      h.assertValueEqual(port.insert(ItemResource.of(Items.COAL), 8, tx), 0, "wrong type");
      h.assertValueEqual(port.insert(r, 64, tx), 8, "aborted quota restored");
      h.assertValueEqual(port.insert(r, 64, tx), 0, "shared intake quota");
      h.assertValueEqual(port.extract(0, r, 1, tx), 0, "no same-round relay");
      tx.commit();
    }
    sample(smart, Items.COAL);
    var out = barrel(h, p.below());
    h.runAtTickTime(35, () -> {
      h.assertTrue(ItemStack.isSameItemSameComponents(out.getItem(0), named), "old stock retains components");
      h.assertValueEqual(out.getItem(0).getCount(), 8, "old stock dispatched");
      h.succeed();
    });
  }

  @GameTest(template = ROOM, timeoutTicks = 145)
  public static void restingItemStackWakesSleepingHopper(GameTestHelper h) {
    var p = new BlockPos(4, 4, 4);
    var smart = place(h, p, true, Direction.DOWN);
    sample(smart, Items.COAL);
    var out = barrel(h, p.below());
    h.runAtTickTime(40, () -> {
      var drop = h.spawnItem(Items.COAL, 4.5f, 5.3f, 4.5f);
      drop.setItem(new ItemStack(Items.COAL,64));
      drop.setDeltaMovement(0, 0, 0);
      var rim = h.spawnItem(Items.COAL, 4.05f, 5.3f, 4.05f);
      rim.setItem(new ItemStack(Items.COAL, 16));
      rim.setDeltaMovement(0, 0, 0);
    });
    h.runAtTickTime(130, () -> {
      h.assertValueEqual(out.countItem(Items.COAL), 80, "mouth and rim stacks collected");
      h.succeed();
    });
  }
  @GameTest(template = ROOM)
  public static void shiftClickProgramsOnlyOneRealSample(GameTestHelper h) {
    var pos = new BlockPos(4, 4, 4);
    var smart = place(h, pos, true, Direction.DOWN);
    var player = h.makeMockServerPlayerInLevel();
    player.setPos(net.minecraft.world.phys.Vec3.atCenterOf(h.absolutePos(pos.east())));
    player.getInventory().setItem(0, new ItemStack(Items.IRON_INGOT, 32));
    var menu = smart.createMenu(1, player.getInventory(), player);
    menu.clicked(33, 0, net.minecraft.world.inventory.ContainerInput.QUICK_MOVE, player);
    h.assertValueEqual(menu.getSlot(5).getItem().getCount(), 1, "one physical sample");
    h.assertValueEqual(player.getInventory().getItem(0).getCount(), 31, "source remainder");
    for (int i = 0; i < 5; i++) h.assertTrue(!menu.getSlot(i).hasItem(), "no spill into cargo");
    menu.clicked(5, 0, net.minecraft.world.inventory.ContainerInput.QUICK_MOVE, player);
    h.assertTrue(!menu.getSlot(5).hasItem(), "filter cleared");
    h.assertValueEqual(player.getInventory().countItem(Items.IRON_INGOT), 32, "sample returned");
    h.succeed();
  }
}
