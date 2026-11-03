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
        cases.put("kiln_fuel_first_batch", h -> fuelFirst(h, false));
        cases.put("kiln_leftover_fuel_batch", h -> fuelFirst(h, true));
        cases.put("kiln_menu_rejects_missing_inputs", TeaKilnAuditTests::missingInputs);
        cases.put("kiln_inventory_sync_does_not_ignite_detached", TeaKilnAuditTests::detachedSync);
        cases.put("kiln_shift_fuel_observation", TeaKilnAuditTests::shiftFuel);
        cases.put("kiln_shift_first_output_observation", TeaKilnAuditTests::shiftOutput);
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

    /** Reviews the actual potter-wheel menu path, rather than inserting blanks after ignition. */
    private static void fuelFirst(GameTestHelper h, boolean leftover) {
        ClayKilnBlockEntity kiln;
        if (leftover) {
            kiln = setup(h, 1, 64);
            advance(h, kiln, 24000);
            kiln.removeItem(7, 1);
        } else {
            var pos = h.absolutePos(new BlockPos(2, 2, 2));
            h.getLevel().setBlock(pos, TeaItems.CLAY_KILN.get().defaultBlockState(), 3);
            kiln = (ClayKilnBlockEntity) h.getLevel().getBlockEntity(pos);
            kiln.setItem(0, new ItemStack(Items.COAL, 64));
        }
        var wheelPos = kiln.getBlockPos().east();
        h.getLevel().setBlock(wheelPos, TeaItems.POTTER_WHEEL.get().defaultBlockState(), 3);
        var wheel = (com.heishandashu.teacraft.block.PotterWheelBlockEntity) h.getLevel().getBlockEntity(wheelPos);
        wheel.setItem(0, new ItemStack(Items.CLAY_BALL, 6));
        var player = h.makeMockServerPlayerInLevel();
        var menu = new com.heishandashu.teacraft.menu.ClayPotterWheelMenu(31, player.getInventory(), wheel);
        for (int i = 0; i < 6; i++) h.assertTrue(menu.clickMenuButton(player, 0), "production wheel menu accepts six orders");
        h.assertTrue(wheel.clayCount() == 0 && kiln.hasBlanks(), "clay consumed and blanks present");
        h.assertTrue(!kiln.isLit() && kiln.remainingTicks() == 0, "batch remains editable until explicit ignition");
        var expected = snapshot(kiln, 6);
        var kilnMenu = new ClayKilnMenu(34, player.getInventory(), kiln);
        h.assertTrue(kilnMenu.clickMenuButton(player, ClayKilnMenu.BUTTON_IGNITE), "server menu starts complete pre-fueled batch");
        h.assertTrue(kiln.remainingTicks() == 24000 && kiln.isLit(), "full batch starts together");
        h.assertTrue(!kilnMenu.clickMenuButton(player, ClayKilnMenu.BUTTON_IGNITE), "repeated start rejected");
        h.assertTrue(!kiln.addBlank(new ItemStack(TeaItems.TEA_CUP.get())) && kiln.cancelBlank(0).isEmpty(), "burning batch remains locked");
        h.assertTrue(kiln.getItem(0).getCount() == (leftover ? 48 : 56), "exactly eight coal consumed for six blanks");
        advance(h, kiln, 24000);
        outputs(h, kiln, expected);
        h.assertTrue(kiln.getItem(0).getCount() == (leftover ? 48 : 56), "no extra fuel charge on completion");
        h.succeed();
    }

    private static void missingInputs(GameTestHelper h) {
        var kiln = idle(h);
        var player = h.makeMockServerPlayerInLevel();
        var menu = new ClayKilnMenu(35, player.getInventory(), kiln);
        kiln.setItem(0, new ItemStack(Items.COAL, 64));
        h.assertTrue(!menu.clickMenuButton(player, ClayKilnMenu.BUTTON_IGNITE), "fuel without blanks does not ignite");
        kiln.setItem(0, new ItemStack(Items.COAL, 7));
        kiln.addBlank(new ItemStack(TeaItems.TEA_CUP.get()));
        h.assertTrue(!menu.clickMenuButton(player, ClayKilnMenu.BUTTON_IGNITE), "seven coal does not ignite");
        h.assertTrue(kiln.remainingTicks() == 0 && kiln.getItem(0).getCount() == 7, "rejected start has no side effects");
        kiln.setItem(0, new ItemStack(Items.COAL, 8));
        h.assertTrue(kiln.remainingTicks() == 24000 && kiln.getItem(0).isEmpty(), "adding enough fuel still starts automatically");
        h.succeed();
    }

    private static void detachedSync(GameTestHelper h) {
        var detached = new ClayKilnBlockEntity(BlockPos.ZERO, TeaItems.CLAY_KILN.get().defaultBlockState());
        var player = h.makeMockServerPlayerInLevel();
        var menu = new ClayKilnMenu(36, player.getInventory(), detached);
        var contents = new java.util.ArrayList<ItemStack>();
        for (int i = 0; i < menu.slots.size(); i++) contents.add(ItemStack.EMPTY);
        for (int i = 0; i < 6; i++) contents.set(i, new ItemStack(TeaItems.TEA_CUP.get()));
        contents.set(12, new ItemStack(Items.COAL, 64));
        menu.initializeContents(0, contents, ItemStack.EMPTY);
        h.assertTrue(detached.remainingTicks() == 0 && !detached.isLit() && detached.getItem(0).getCount() == 64,
                "native inventory initialization does not ignite outside a server world");
        h.assertTrue(!detached.tryStartBurning(), "unbound entity cannot start processing");
        h.succeed();
    }

    private static ClayKilnBlockEntity idle(GameTestHelper h) {
        var pos = h.absolutePos(new BlockPos(2, 2, 2));
        h.getLevel().setBlock(pos, TeaItems.CLAY_KILN.get().defaultBlockState(), 3);
        return (ClayKilnBlockEntity) h.getLevel().getBlockEntity(pos);
    }

    private static void shiftFuel(GameTestHelper h) {
        var kiln = idle(h);
        var player = h.makeMockServerPlayerInLevel();
        player.getInventory().clearContent();
        player.getInventory().setItem(9, new ItemStack(Items.COAL, 64));
        var menu = new ClayKilnMenu(32, player.getInventory(), kiln);
        menu.clicked(13, 0, net.minecraft.world.inventory.ContainerInput.QUICK_MOVE, player);
        h.assertTrue(kiln.getItem(0).isEmpty() && player.getInventory().getItem(9).getCount() == 64, "shift-click coal fails to reach fuel slot due to menu/container index mismatch");
        h.succeed();
    }

    private static void shiftOutput(GameTestHelper h) {
        var kiln = idle(h);
        var player = h.makeMockServerPlayerInLevel();
        player.getInventory().clearContent();
        kiln.setItem(7, new ItemStack(TeaItems.TEA_CUP.get()));
        kiln.setItem(8, new ItemStack(TeaItems.GAIWAN.get()));
        var menu = new ClayKilnMenu(33, player.getInventory(), kiln);
        menu.clicked(6, 0, net.minecraft.world.inventory.ContainerInput.QUICK_MOVE, player);
        h.assertTrue(kiln.getItem(7).is(TeaItems.TEA_CUP.get()), "first output incorrectly treated as a blank by quick-move");
        menu.clicked(7, 0, net.minecraft.world.inventory.ContainerInput.QUICK_MOVE, player);
        h.assertTrue(kiln.getItem(8).isEmpty(), "second output quick-move works as control");
        h.succeed();
    }
}
