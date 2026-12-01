package dev.ic2.fusion.test;

import dev.ic2.fusion.*;
import ic2.core.block.machine.tileentity.TileEntityCanner;
import ic2.core.block.wiring.tileentity.TileEntityElectricMFSU;
import ic2.core.ref.*;
import java.util.List;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;

final class PanelTest {
  private static void use(GameTestHelper h, ServerPlayer p, BlockPos pos, Item item) {
    p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
    var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
    var result =
        p.gameMode.useItemOn(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
    h.assertTrue(result.consumesAction(), "accepted control item " + item);
  }

  static void pulse(GameTestHelper h) {
    var r = FusionTests.rig(h, Direction.SOUTH);
    var desk = r.m().getBlockPos();
    h.getLevel()
        .setBlockAndUpdate(
            Ring.at(desk, Direction.SOUTH, 4, 2, 2), Fusion.RECOVERY.get().defaultBlockState());
    var loadPos = new BlockPos(8, 4, 12);
    FactoryTest.face(h, loadPos, Ic2Blocks.MFSU, Direction.SOUTH);
    var load = h.getBlockEntity(loadPos, TileEntityElectricMFSU.class);
    var p = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(h.getLevel());
    p.setGameMode(GameType.SURVIVAL);
    p.setPos(Vec3.atCenterOf(desk.above()));
    use(h, p, desk, Items.REDSTONE_TORCH);
    h.assertValueEqual(
        r.gas().contents().getFluidAmount(), 100, "torch runs console instead of placing");
    r.hot().take(10);
    r.cold().put(Ic2Fluids.COOLANT.still(), 10);
    h.runAtTickTime(
        55,
        () -> {
          use(h, p, desk, Items.BLAZE_ROD);
          use(h, p, desk, Items.STICK);
          use(h, p, desk, Items.STICK);
          h.assertTrue(r.m().reactor.active(), "ignited through survival interaction");
          h.getLevel().setBlockAndUpdate(desk.above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        });
    h.runAtTickTime(
        276,
        () -> {
          h.assertValueEqual(
              (int) load.energy.getEnergy(), 25500, "requested rated pulse delivered to MFSU");
          h.assertTrue(
              r.hot().contents().getFluidAmount() >= 6000
                  && r.hot().contents().getFluidAmount() <= 6900,
              "only three segments made heat");
        });
    h.runAtTickTime(
        475,
        () -> {
          h.assertValueEqual(
              (int) load.energy.getEnergy(), 25500, "held signal does not request another window");
          h.succeed();
        });
  }

  static void permit(GameTestHelper h) {
    var r = FusionTests.rig(h, Direction.SOUTH);
    FusionTests.tested(r);
    var left = r.m().getBlockPos().west();
    h.runAtTickTime(
        10, () -> h.getLevel().setBlockAndUpdate(left, Blocks.REDSTONE_BLOCK.defaultBlockState()));
    h.runAtTickTime(
        35,
        () -> {
          h.assertTrue(r.m().reactor.active(), "left signal ignites");
          h.getLevel().removeBlock(left, false);
        });
    h.runAtTickTime(
        60,
        () -> {
          h.assertFalse(r.m().reactor.active(), "left falling edge stops injection");
          var data = r.m().saveWithFullMetadata(h.getLevel().registryAccess());
          h.assertTrue(data.getIntOr("Fuel", 0) > 0, "normal stop preserves fuel");
          h.succeed();
        });
  }

  static void backpressure(GameTestHelper h) {
    var r = FusionTests.rig(h, Direction.SOUTH);
    var desk = r.m().getBlockPos();
    for (var cell : Ring.CELLS)
      if (cell.symbol() == 'B' && cell.row() == 4)
        h.getLevel()
            .setBlockAndUpdate(
                Ring.at(desk, Direction.SOUTH, cell.column(), 2, 4),
                Fusion.RECOVERY.get().defaultBlockState());
    FusionTests.tested(r);
    r.m().reactor.toggle();
    h.runAtTickTime(
        10,
        () ->
            h.getLevel()
                .setBlockAndUpdate(desk.above(), Blocks.REDSTONE_BLOCK.defaultBlockState()));
    h.runAtTickTime(
        425,
        () -> {
          var load = new BlockPos(8, 4, 12);
          FactoryTest.face(h, load, Ic2Blocks.MFSU, Direction.SOUTH);
        });
    h.runAtTickTime(
        650,
        () -> {
          var load = h.getBlockEntity(new BlockPos(8, 4, 12), TileEntityElectricMFSU.class);
          h.assertValueEqual(
              (int) load.energy.getEnergy(),
              12750,
              "one requested two-segment quarter-power window, despite missing load");
          h.succeed();
        });
  }

  static void reload(GameTestHelper h) {
    var r = FusionTests.rig(h, Direction.SOUTH);
    FusionTests.tested(r);
    r.m().reactor.toggle();
    r.m().reactor.step();
    var access = h.getLevel().registryAccess();
    var saved = r.m().saveWithFullMetadata(access);
    h.assertValueEqual(saved.getIntOr("Fuel", 0), 2390, "partial box");
    r.m()
        .loadWithComponents(
            net.minecraft.world.level.storage.TagValueInput.create(
                net.minecraft.util.ProblemReporter.DISCARDING, access, saved));
    r.m().reactor.step();
    h.assertFalse(r.m().reactor.active(), "reload leaves fuel paused");
    var after = r.m().saveWithFullMetadata(access);
    h.assertValueEqual(after.getIntOr("Fuel", 0), 2390, "no replay");
    h.assertValueEqual(r.m().getItem(0).getCount(), 1, "pending full box kept");
    h.succeed();
  }

  static void console(GameTestHelper h) {
    var rig = FusionTests.rig(h, Direction.SOUTH);
    ConsoleAssertions.controls(h, rig.m(), rig.hot(), rig.cold(), rig.gas());
  }

  static void recipes(GameTestHelper h) {
    var level = h.getLevel();
    var input =
        CraftingInput.of(
            2, 1, List.of(new ItemStack(Items.BOOK), new ItemStack(Ic2Items.COPPER_PLATE)));
    var recipe =
        level
            .getServer()
            .getRecipeManager()
            .getRecipeFor(RecipeType.CRAFTING, input, level)
            .orElseThrow();
    var book = recipe.value().assemble(input);
    h.assertTrue(
        book.is(Items.WRITTEN_BOOK)
            && book.get(DataComponents.WRITTEN_BOOK_CONTENT).pages().size() >= 10,
        "in-game guide craftable with layer diagrams");
    var p = new BlockPos(4, 2, 4);
    h.setBlock(p, Ic2Blocks.CANNER);
    var canner = h.getBlockEntity(p, TileEntityCanner.class);
    canner.setMode(TileEntityCanner.Mode.BottleSolid);
    canner.getComponent(ic2.core.block.comp.Energy.class).addEnergy(10000);
    canner.canInputSlot.put(0, new ItemStack(Ic2Items.FUEL_ROD));
    canner.inputSlot.put(0, new ItemStack(Ic2Items.LITHIUM_DUST));
    h.succeedWhen(
        () ->
            h.assertTrue(
                canner.outputSlot.get(0).is(Ic2Items.LITHIUM_FUEL_ROD), "canned lithium rod"));
  }
}
