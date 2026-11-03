package com.heishandashu.teacraft.test;

import com.heishandashu.teacraft.block.ClayKilnBlockEntity;
import com.heishandashu.teacraft.item.TeaItems;
import com.heishandashu.teacraft.menu.ClayKilnMenu;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Investigation controls. Full cycles explicitly drive the registered production ticker. */
final class TeaKilnAuditTests {
    static Map<String, Consumer<GameTestHelper>> cases() {
        var cases = new LinkedHashMap<String, Consumer<GameTestHelper>>();
        for (int count : new int[] {1, 6}) {
            for (int fuel : new int[] {8, 64}) {
                cases.put("kiln_cycle_" + count + "_fuel_" + fuel, h -> cycle(h, count, fuel));
            }
        }
        cases.put("kiln_native_scheduler", TeaKilnAuditTests::nativeScheduler);
        cases.put("kiln_save_reload_six", TeaKilnAuditTests::saveReload);
        cases.put("kiln_reopen_and_refuel_six", TeaKilnAuditTests::reopen);
        cases.put("kiln_full_output_observation", TeaKilnAuditTests::fullOutput);
        return cases;
    }

    private static ClayKilnBlockEntity setup(GameTestHelper h, int count, int fuel) {
        var pos = h.absolutePos(new BlockPos(2, 2, 2));
        h.getLevel().setBlock(pos, TeaItems.CLAY_KILN.get().defaultBlockState(), 3);
        var kiln = (ClayKilnBlockEntity) h.getLevel().getBlockEntity(pos);
        for (int i = 0; i < count; i++) {
            var item = switch (i % 3) {
                case 0 -> TeaItems.TEA_CUP.get();
                case 1 -> TeaItems.GAIWAN.get();
                default -> TeaItems.TEA_KETTLE_ITEM.get();
            };
            h.assertTrue(kiln.addBlank(new ItemStack(item)), "blank accepted before ignition");
        }
        kiln.setItem(0, new ItemStack(Items.COAL, fuel));
        h.assertTrue(kiln.remainingTicks() == 24000 && kiln.isLit(), "one game day starts");
        h.assertTrue(kiln.getItem(0).getCount() == fuel - 8, "exactly eight fuel consumed per batch");
        return kiln;
    }

    private static void advance(GameTestHelper h, ClayKilnBlockEntity kiln, int ticks) {
        var state = kiln.getBlockState();
        var ticker = ((EntityBlock) state.getBlock()).getTicker(h.getLevel(), state, ClayKilnBlockEntity.TYPE);
        h.assertTrue(ticker != null, "registered kiln ticker exists");
        int initial = kiln.remainingTicks();
        for (int i = 0; i < ticks; i++) {
            ticker.tick(h.getLevel(), kiln.getBlockPos(), state, kiln);
            h.assertTrue(kiln.remainingTicks() == Math.max(0, initial - i - 1), "timer strictly decreases without reset");
        }
    }

    private static ItemStack[] snapshot(ClayKilnBlockEntity kiln, int count) {
        var result = new ItemStack[count];
        for (int i = 0; i < count; i++) result[i] = kiln.blankAt(i).copy();
        return result;
    }

    private static void outputs(GameTestHelper h, ClayKilnBlockEntity kiln, ItemStack[] expected) {
        h.assertTrue(!kiln.isLit() && !kiln.hasBlanks(), "batch finished and blanks cleared");
        for (int i = 0; i < 6; i++) {
            var actual = kiln.getItem(7 + i);
            h.assertTrue(i < expected.length ? ItemStack.matches(actual, expected[i]) : actual.isEmpty(), "exact output stack at " + i);
        }
    }

    private static void cycle(GameTestHelper h, int count, int fuel) {
        var kiln = setup(h, count, fuel);
        var expected = snapshot(kiln, count);
        advance(h, kiln, 24000);
        outputs(h, kiln, expected);
        h.assertTrue(kiln.getItem(0).getCount() == fuel - 8, "no repeated fuel charge");
        h.succeed();
    }

    private static void nativeScheduler(GameTestHelper h) {
        var kiln = setup(h, 6, 64);
        long start = h.getLevel().getGameTime();
        h.runAfterDelay(80, () -> {
            long elapsed = h.getLevel().getGameTime() - start;
            h.assertTrue(elapsed >= 79 && elapsed <= 81, "scheduled real server ticks elapsed");
            h.assertTrue(kiln.remainingTicks() == 24000 - elapsed, "world scheduler invokes kiln exactly once per tick");
            h.assertTrue(kiln.getItem(0).getCount() == 56, "scheduler does not reignite");
            h.succeed();
        });
    }

    private static void saveReload(GameTestHelper h) {
        var kiln = setup(h, 6, 64);
        var expected = snapshot(kiln, 6);
        advance(h, kiln, 4321);
        var tag = kiln.saveWithFullMetadata(h.getLevel().registryAccess());
        var restored = (ClayKilnBlockEntity) BlockEntity.loadStatic(kiln.getBlockPos(), kiln.getBlockState(), tag, h.getLevel().registryAccess());
        h.assertTrue(restored != null && restored.remainingTicks() == 19679, "serialized remaining ticks retained");
        restored.setLevel(h.getLevel());
        h.getLevel().setBlockEntity(restored);
        h.assertTrue(restored.isLit() && restored.getItem(0).getCount() == 56, "burning flag and fuel retained");
        for (int i = 0; i < 6; i++) h.assertTrue(ItemStack.matches(restored.blankAt(i), expected[i]), "saved blank retained");
        advance(h, restored, 19679);
        outputs(h, restored, expected);
        h.succeed();
    }

    private static void reopen(GameTestHelper h) {
        var kiln = setup(h, 6, 64);
        var expected = snapshot(kiln, 6);
        advance(h, kiln, 2345);
        var player = h.makeMockServerPlayerInLevel();
        for (int i = 0; i < 8; i++) {
            var menu = new ClayKilnMenu(i + 1, player.getInventory(), kiln);
            menu.broadcastChanges();
            h.assertTrue(!menu.clickMenuButton(player, ClayKilnMenu.BUTTON_IGNITE), "duplicate ignition rejected");
            menu.removed(player);
        }
        kiln.setItem(0, new ItemStack(Items.COAL, 64));
        h.assertTrue(kiln.remainingTicks() == 21655, "server menu reopen and refueling preserve progress");
        advance(h, kiln, 21655);
        outputs(h, kiln, expected);
        h.succeed();
    }

    /** Records an existing separate failure, not the intended future behavior. */
    private static void fullOutput(GameTestHelper h) {
        var kiln = setup(h, 6, 64);
        for (int i = 7; i < 13; i++) kiln.setItem(i, new ItemStack(TeaItems.TEA_CUP.get()));
        advance(h, kiln, 24000);
        h.assertTrue(kiln.hasBlanks() && !kiln.isLit(), "blocked output leaves blanks but loses completed progress");
        for (int i = 7; i < 13; i++) kiln.removeItem(i, 1);
        advance(h, kiln, 10);
        h.assertTrue(kiln.hasBlanks() && kiln.getItem(7).isEmpty(), "freeing output does not retry completed blanks");
        h.assertTrue(kiln.tryStartBurning() && kiln.remainingTicks() == 24000, "manual reignition restarts a full cycle");
        h.assertTrue(kiln.getItem(0).getCount() == 48, "reignition charges eight more fuel");
        h.succeed();
    }
}
