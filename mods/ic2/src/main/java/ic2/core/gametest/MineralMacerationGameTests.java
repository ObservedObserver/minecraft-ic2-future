package ic2.core.gametest;

import ic2.api.recipe.Recipes;
import ic2.compat.GameTest;
import ic2.core.block.machine.tileentity.TileEntityMacerator;
import ic2.core.item.ElectricItemManager;
import ic2.core.ref.Ic2Blocks;
import ic2.core.ref.Ic2Items;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Loaded mineral recipes exercised through powered production macerators. */
public final class MineralMacerationGameTests {
  private static final String EMPTY = "gametest/empty3x3x3";
  private static final BlockPos POS = new BlockPos(1, 1, 1);

  @GameTest(template = EMPTY, timeoutTicks = 750)
  public static void cobbledDeepslateProducesStoneDust(GameTestHelper h) {
    grind(h, Items.COBBLED_DEEPSLATE, 2, Ic2Items.STONE_DUST, 2);
  }

  @GameTest(template = EMPTY, timeoutTicks = 750)
  public static void tuffProducesStoneDust(GameTestHelper h) {
    grind(h, Items.TUFF, 2, Ic2Items.STONE_DUST, 2);
  }

  @GameTest(template = EMPTY, timeoutTicks = 750)
  public static void basaltProducesStoneDust(GameTestHelper h) {
    grind(h, Items.BASALT, 2, Ic2Items.STONE_DUST, 2);
  }

  @GameTest(template = EMPTY, timeoutTicks = 750)
  public static void smoothBasaltProducesStoneDust(GameTestHelper h) {
    grind(h, Items.SMOOTH_BASALT, 2, Ic2Items.STONE_DUST, 2);
  }

  @GameTest(template = EMPTY, timeoutTicks = 750)
  public static void blackstoneProducesStoneDust(GameTestHelper h) {
    grind(h, Items.BLACKSTONE, 2, Ic2Items.STONE_DUST, 2);
  }

  @GameTest(template = EMPTY, timeoutTicks = 750)
  public static void graniteProducesStoneDust(GameTestHelper h) {
    grind(h, Items.GRANITE, 2, Ic2Items.STONE_DUST, 2);
  }

  @GameTest(template = EMPTY, timeoutTicks = 750)
  public static void dioriteProducesStoneDust(GameTestHelper h) {
    grind(h, Items.DIORITE, 2, Ic2Items.STONE_DUST, 2);
  }

  @GameTest(template = EMPTY, timeoutTicks = 750)
  public static void andesiteProducesStoneDust(GameTestHelper h) {
    grind(h, Items.ANDESITE, 2, Ic2Items.STONE_DUST, 2);
  }

  @GameTest(template = EMPTY, timeoutTicks = 750)
  public static void deepslateProcessesThroughCobbledDeepslate(GameTestHelper h) {
    var machine = machine(h, true);
    machine.inputSlot.put(0, new ItemStack(Items.DEEPSLATE));
    h.runAtTickTime(350, () -> {
      assertStack(h, machine.outputSlot.get(0), Items.COBBLED_DEEPSLATE, 1);
      h.assertTrue(machine.inputSlot.get(0).isEmpty(), "deepslate consumed once");
      machine.inputSlot.put(0, machine.outputSlot.get(0).copy());
      machine.outputSlot.put(0, ItemStack.EMPTY);
    });
    h.succeedWhen(() -> {
      h.assertTrue(h.getTick() > 350, "wait for second operation");
      assertStack(h, machine.outputSlot.get(0), Ic2Items.STONE_DUST, 1);
      h.assertTrue(machine.inputSlot.get(0).isEmpty(), "cobbled deepslate consumed once");
    });
  }

  @GameTest(template = EMPTY, timeoutTicks = 1400)
  public static void fourAmethystShardsProduceFourSilica(GameTestHelper h) {
    grind(h, Items.AMETHYST_SHARD, 4, Ic2Items.SILICON_DIOXIDE_DUST, 4);
  }

  @GameTest(template = EMPTY, timeoutTicks = 400)
  public static void amethystBlockProducesFourSilica(GameTestHelper h) {
    grind(h, Items.AMETHYST_BLOCK, 1, Ic2Items.SILICON_DIOXIDE_DUST, 4);
  }

  @GameTest(template = EMPTY, timeoutTicks = 750)
  public static void amethystBlockWaitsForFourOutputSpaces(GameTestHelper h) {
    var machine = machine(h, true);
    machine.inputSlot.put(0, new ItemStack(Items.AMETHYST_BLOCK));
    machine.outputSlot.put(0, new ItemStack(Ic2Items.SILICON_DIOXIDE_DUST, 61));
    h.runAtTickTime(350, () -> {
      assertStack(h, machine.inputSlot.get(0), Items.AMETHYST_BLOCK, 1);
      assertStack(h, machine.outputSlot.get(0), Ic2Items.SILICON_DIOXIDE_DUST, 61);
      machine.outputSlot.put(0, new ItemStack(Ic2Items.SILICON_DIOXIDE_DUST, 60));
    });
    h.succeedWhen(() -> {
      h.assertTrue(h.getTick() > 350, "wait for sufficient capacity");
      assertStack(h, machine.outputSlot.get(0), Ic2Items.SILICON_DIOXIDE_DUST, 64);
      h.assertTrue(machine.inputSlot.get(0).isEmpty(), "one block consumed exactly once");
    });
  }

  @GameTest(template = EMPTY, timeoutTicks = 400)
  public static void unpoweredMaceratorRetainsAmethyst(GameTestHelper h) {
    var machine = machine(h, false);
    machine.inputSlot.put(0, new ItemStack(Items.AMETHYST_BLOCK));
    h.runAtTickTime(350, () -> {
      assertStack(h, machine.inputSlot.get(0), Items.AMETHYST_BLOCK, 1);
      h.assertTrue(machine.outputSlot.get(0).isEmpty(), "no output without power");
      h.succeed();
    });
  }

  @GameTest(template = EMPTY)
  public static void mineralInputsHaveExactlyOneRecipeAndExcludeCalcite(GameTestHelper h) {
    var manager = Recipes.macerator.get(h.getLevel());
    for (Item item : List.of(Items.COBBLED_DEEPSLATE, Items.TUFF, Items.BASALT,
        Items.SMOOTH_BASALT, Items.BLACKSTONE, Items.GRANITE, Items.DIORITE, Items.ANDESITE,
        Items.DEEPSLATE, Items.AMETHYST_SHARD, Items.AMETHYST_BLOCK)) {
      int matches = 0;
      for (var recipe : manager.getRecipes()) {
        if (recipe.getInput().matches(new ItemStack(item))) matches++;
      }
      h.assertValueEqual(matches, 1, "exactly one macerator recipe for " + item);
    }
    for (Item excluded : List.of(Items.CALCITE, Items.BUDDING_AMETHYST, Items.DEEPSLATE_BRICKS)) {
      h.assertTrue(manager.apply(new ItemStack(excluded), false) == null,
          "no new processing for " + excluded);
    }
    h.succeed();
  }

  @GameTest(template = EMPTY)
  public static void existingSandDripstoneAndSilicaRoutesRemain(GameTestHelper h) {
    var grinder = Recipes.macerator.get(h.getLevel());
    assertOutput(h, grinder.apply(new ItemStack(Items.COBBLESTONE), false).getOutput(), Items.SAND, 1);
    assertOutput(h, grinder.apply(new ItemStack(Items.SANDSTONE), false).getOutput(), Items.SAND, 1);
    assertOutput(h, grinder.apply(new ItemStack(Items.DRIPSTONE_BLOCK), false).getOutput(),
        Items.POINTED_DRIPSTONE, 4);
    var centrifuge = Recipes.centrifuge.get(h.getLevel());
    assertOutput(h, centrifuge.apply(new ItemStack(Ic2Items.CLAY_DUST, 4), false).getOutput(),
        Ic2Items.SILICON_DIOXIDE_DUST, 1);
    var compressor = Recipes.compressor.get(h.getLevel());
    assertOutput(h, compressor.apply(new ItemStack(Items.AMETHYST_SHARD, 4), false).getOutput(),
        Items.AMETHYST_BLOCK, 1);
    h.succeed();
  }

  private static void assertOutput(GameTestHelper h, java.util.Collection<ItemStack> output,
      Item item, int count) {
    h.assertValueEqual(output.size(), 1, "single output only");
    assertStack(h, output.iterator().next(), item, count);
  }

  private static void grind(GameTestHelper h, Item input, int inputCount, Item output, int outputCount) {
    var machine = machine(h, true);
    machine.inputSlot.put(0, new ItemStack(input, inputCount));
    h.succeedWhen(() -> {
      assertStack(h, machine.outputSlot.get(0), output, outputCount);
      h.assertTrue(machine.inputSlot.get(0).isEmpty(), "all input consumed exactly once");
    });
  }

  private static TileEntityMacerator machine(GameTestHelper h, boolean powered) {
    h.setBlock(POS, Ic2Blocks.MACERATOR);
    var machine = h.getBlockEntity(POS, TileEntityMacerator.class);
    if (powered) machine.dischargeSlot.put(0,
        ElectricItemManager.getCharged(Ic2Items.RE_BATTERY, Double.POSITIVE_INFINITY));
    return machine;
  }

  private static void assertStack(GameTestHelper h, ItemStack stack, Item item, int count) {
    h.assertTrue(stack.is(item), "expected " + item + ", got " + stack);
    h.assertValueEqual(stack.getCount(), count, "output or retained input count");
  }
}
