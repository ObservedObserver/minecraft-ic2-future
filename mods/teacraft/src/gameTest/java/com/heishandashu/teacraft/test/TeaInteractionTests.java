package com.heishandashu.teacraft.test;

import com.heishandashu.teacraft.block.TeaBushBlock;
import com.heishandashu.teacraft.climate.TeaClimate;
import com.heishandashu.teacraft.config.TeaConfig;
import com.heishandashu.teacraft.core.TeaComponents;
import com.heishandashu.teacraft.core.TeaOrigin;
import com.heishandashu.teacraft.item.TeaItems;
import java.util.*;
import java.util.function.Consumer;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

/** Exercises native player dispatch, never calls the protected harvest method directly. */
@Mod("teacraft_tests")
public class TeaInteractionTests {
    private static final Map<String, Consumer<GameTestHelper>> CASES = new LinkedHashMap<>();
    static {
        CASES.put("ripe_empty_hand", h -> harvest(h, false, false));
        CASES.put("ripe_held_stick", h -> harvest(h, true, false));
        CASES.put("ripe_full_inventory", h -> harvest(h, true, true));
        CASES.put("ripe_shears_mainhand", h -> branch(h, InteractionHand.MAIN_HAND, false, false));
        CASES.put("ripe_shears_offhand", h -> branch(h, InteractionHand.OFF_HAND, false, false));
        CASES.put("ripe_shears_full_inventory", h -> branch(h, InteractionHand.MAIN_HAND, true, false));
        CASES.put("ripe_last_shears_durability", h -> branch(h, InteractionHand.MAIN_HAND, false, true));
        for (int age = 0; age < 3; age++) {
            int a = age;
            CASES.put("unripe_empty_age_" + a, h -> unripe(h, a, false));
            CASES.put("unripe_shears_age_" + a, h -> unripe(h, a, true));
        }
        CASES.putAll(TeaKilnAuditTests.cases());
    }

    public TeaInteractionTests(IEventBus bus) {
        bus.addListener(this::functions);
        bus.addListener(this::tests);
    }
    private static Identifier id(String path) { return Identifier.fromNamespaceAndPath("teacraft", path); }
    void functions(RegisterEvent e) {
        if (e.getRegistryKey() == Registries.TEST_FUNCTION)
            CASES.forEach((name, test) -> e.register(Registries.TEST_FUNCTION, id(name), () -> test));
    }
    void tests(RegisterGameTestsEvent e) {
        var env = e.registerEnvironment(id("interaction"), new TestEnvironmentDefinition.AllOf(List.of()));
        CASES.forEach((name, test) -> e.registerTest(id(name), new FunctionGameTestInstance(
            ResourceKey.create(Registries.TEST_FUNCTION, id(name)), new TestData<>(env, id("interaction_empty"), 100, 0, true))));
    }
    private static final BlockPos RELATIVE = new BlockPos(2, 2, 2);
    private static ServerPlayer setup(GameTestHelper h, int age) {
        var level = h.getLevel();
        var pos = h.absolutePos(RELATIVE);
        level.setBlock(pos.below(), Blocks.DIRT.defaultBlockState(), 3);
        level.setBlock(pos, TeaItems.TEA_BUSH.get().defaultBlockState().setValue(TeaBushBlock.AGE, age), 3);
        var player = h.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.getInventory().clearContent();
        player.setShiftKeyDown(false);
        player.setPos(Vec3.atCenterOf(pos).add(0, 0, 2));
        return player;
    }
    private static InteractionResult click(GameTestHelper h, ServerPlayer player, InteractionHand hand) {
        var pos = h.absolutePos(RELATIVE);
        return player.gameMode.useItemOn(player, h.getLevel(), player.getItemInHand(hand), hand,
            new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }
    private static List<ItemStack> items(GameTestHelper h, ServerPlayer player) {
        var items = new ArrayList<ItemStack>();
        for (int i = 0; i < player.getInventory().getContainerSize(); i++)
            if (!player.getInventory().getItem(i).isEmpty()) items.add(player.getInventory().getItem(i).copy());
        h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(RELATIVE)).inflate(2))
            .forEach(entity -> items.add(entity.getItem().copy()));
        return items;
    }
    private static int count(List<ItemStack> items, Item item) {
        return items.stream().filter(s -> s.is(item)).mapToInt(ItemStack::getCount).sum();
    }
    private static void full(ServerPlayer player) {
        for (int i = 0; i < 36; i++) player.getInventory().setItem(i, new ItemStack(Items.COBBLESTONE, 64));
    }
    private static void resetCountdown(GameTestHelper h, int age) {
        var pos = h.absolutePos(RELATIVE);
        h.assertTrue(h.getLevel().getBlockState(pos).getValue(TeaBushBlock.AGE) == age, "resulting bush age");
        var entity = TeaBushBlock.bushEntityAt(h.getLevel(), pos);
        long total = TeaClimate.growthTicks(h.getLevel(), pos);
        h.assertTrue(entity != null && entity.remainingTicks(h.getLevel().getGameTime()) == total, "new full growth countdown");
    }
    static void harvest(GameTestHelper h, boolean stick, boolean full) {
        var player = setup(h, 3);
        if (full) full(player);
        if (stick) player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        h.assertTrue(click(h, player, InteractionHand.MAIN_HAND).consumesAction(), "ripe harvest handled by native dispatch");
        var origin = TeaClimate.originAt(h.getLevel(), h.absolutePos(RELATIVE));
        var leaf = TeaItems.freshLeaf(origin);
        var all = items(h, player);
        int leaves = count(all, leaf);
        var cfg = TeaConfig.get();
        h.assertTrue(leaves >= cfg.minLeaves && leaves <= cfg.maxLeaves, "configured leaf yield in inventory plus drops");
        for (var s : all) if (s.is(leaf)) h.assertTrue(TeaComponents.originOf(s, null) == origin, "leaf origin component retained");
        h.assertTrue(count(all, TeaItems.TEA_BUSH_ITEM.get()) == 0, "harvest does not create seedlings");
        if (stick) h.assertTrue(player.getMainHandItem().is(Items.STICK) && player.getMainHandItem().getCount() == 1, "held item unchanged");
        if (full) h.assertTrue(count(all, Items.COBBLESTONE) == 35 * 64, "full inventory filler unchanged");
        resetCountdown(h, 2);
        click(h, player, InteractionHand.MAIN_HAND);
        h.assertTrue(count(items(h, player), leaf) == leaves, "immediate repeat does not duplicate leaves");
        resetCountdown(h, 2);
        h.succeed();
    }
    static void branch(GameTestHelper h, InteractionHand hand, boolean full, boolean lastDurability) {
        var player = setup(h, 3);
        if (full) full(player);
        var shears = new ItemStack(Items.SHEARS);
        int damage = lastDurability ? shears.getMaxDamage() - 1 : 0;
        shears.setDamageValue(damage);
        player.setItemInHand(hand, shears);
        h.assertTrue(click(h, player, hand).consumesAction(), "ripe branch handled");
        var all = items(h, player);
        h.assertTrue(count(all, TeaItems.TEA_BUSH_ITEM.get()) == 2, "exactly two seedlings in inventory plus drops");
        for (TeaOrigin origin : TeaOrigin.values()) h.assertTrue(count(all, TeaItems.freshLeaf(origin)) == 0, "branch produces no leaves");
        if (lastDurability) h.assertTrue(player.getItemInHand(hand).isEmpty(), "last durability breaks shears");
        else h.assertTrue(player.getItemInHand(hand).is(Items.SHEARS) && player.getItemInHand(hand).getDamageValue() == damage + 1, "exactly one durability used");
        if (full) h.assertTrue(count(all, Items.COBBLESTONE) == 35 * 64, "inventory filler unchanged");
        resetCountdown(h, 0);
        click(h, player, hand);
        h.assertTrue(count(items(h, player), TeaItems.TEA_BUSH_ITEM.get()) == 2, "repeat does not duplicate seedlings");
        if (!lastDurability) h.assertTrue(player.getItemInHand(hand).getDamageValue() == 1, "unripe repeat uses no durability");
        h.succeed();
    }
    static void unripe(GameTestHelper h, int age, boolean shears) {
        var player = setup(h, age);
        if (shears) player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
        click(h, player, InteractionHand.MAIN_HAND);
        var all = items(h, player);
        h.assertTrue(h.getLevel().getBlockState(h.absolutePos(RELATIVE)).getValue(TeaBushBlock.AGE) == age, "unripe age unchanged");
        h.assertTrue(count(all, TeaItems.TEA_BUSH_ITEM.get()) == 0, "no unripe seedlings");
        for (TeaOrigin origin : TeaOrigin.values()) h.assertTrue(count(all, TeaItems.freshLeaf(origin)) == 0, "no unripe leaves");
        h.assertTrue(player.getMainHandItem().getDamageValue() == 0, "no unripe durability cost");
        h.succeed();
    }
}
