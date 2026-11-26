package dev.firearms.test;

import dev.firearms.*;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;
import net.minecraft.util.ProblemReporter;
import static dev.firearms.test.CarbineTests.*;

final class VulcanTests {
    private static final InteractionHand HAND = InteractionHand.MAIN_HAND;

    static void install(Map<String, Consumer<GameTestHelper>> tests) {
        tests.put("vulcan_recipe_storage_drops", VulcanTests::recipeStorageDrops);
        tests.put("vulcan_sustained_rate", VulcanTests::sustainedRate);
        tests.put("vulcan_partial_batch_box_reload", VulcanTests::partialBatchReload);
        tests.put("vulcan_per_round_obstruction", VulcanTests::perRoundObstruction);
    }

    private static HeavyMachineGunStation station(GameTestHelper h) {
        // Put the firing lane above the surrounding GameTest structures.
        var pos = h.absolutePos(new BlockPos(2, 2, 2)).atY(285);
        h.getLevel().setBlockAndUpdate(pos, Firearms.VULCAN_GUN.get().defaultBlockState());
        return (HeavyMachineGunStation) h.getLevel().getBlockEntity(pos);
    }

    private static ItemStack belt(int rounds) {
        var stack = new ItemStack(Firearms.AMMO_BELT.get());
        stack.set(Firearms.ROUNDS.get(), rounds);
        return stack;
    }

    private static GunnerSeat mount(ServerPlayer player, HeavyMachineGunStation station, int rounds) {
        player.setItemInHand(HAND, belt(rounds));
        check(station.swapBelt(player, HAND) && station.mount(player), "load belt and mount");
        var seat = station.seat();
        check(seat.isVulcan() && station.isVulcan(), "block and seat identify the Vulcan");
        return seat;
    }

    private static void recipeStorageDrops(GameTestHelper h) {
        var barrel = Firearms.BARREL.get();
        var kit = AmmunitionTests.craft(h, barrel, barrel, barrel, Items.COPPER_INGOT,
                Firearms.HEAVY_GUN_ITEM.get(), Items.COPPER_INGOT, Items.AIR, Items.REDSTONE_BLOCK, Items.AIR);
        check(kit.is(Firearms.VULCAN_GUN_ITEM.get()) && !GunDefinitions.isGun(kit), "craft placement kit");
        var station = station(h);
        var player = player(h);
        var original = belt(127);
        original.set(DataComponents.CUSTOM_NAME, Component.literal("127"));
        player.setItemInHand(HAND, original);
        check(station.swapBelt(player, HAND), "load named belt");
        var registry = h.getLevel().registryAccess();
        var onWatch = station.getUpdateTag(registry);
        check(onWatch.size() == 1 && onWatch.getByteOr("VisibleRounds", (byte) -1) == 6,
                "chunk watch sends six exposed links without the named belt");
        var observer = new HeavyMachineGunStation(station.getBlockPos(), station.getBlockState());
        observer.handleUpdateTag(TagValueInput.create(ProblemReporter.DISCARDING, registry, onWatch));
        check(observer.visibleRounds() == 6 && observer.rounds() == 0, "unoccupied replica displays loaded belt");
        check(station.swapBelt(player, HAND), "remove belt");
        var empty = station.getUpdatePacket().getTag();
        observer.onDataPacket(player.connection.getConnection(),
                TagValueInput.create(ProblemReporter.DISCARDING, registry, empty));
        check(observer.visibleRounds() == 0 && station.swapBelt(player, HAND), "live update clears links, reinsert belt");
        var saved = station.saveWithFullMetadata(h.getLevel().registryAccess());
        var copy = new HeavyMachineGunStation(station.getBlockPos(), station.getBlockState());
        copy.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING,h.getLevel().registryAccess(),saved));
        check(copy.visibleRounds() == 6 && copy.rounds() == 127 && copy.swapBelt(player, HAND) && ItemStack.matches(player.getMainHandItem(), original),
                "block entity saves full belt item");
        var pos = station.getBlockPos();
        h.getLevel().destroyBlock(pos, true);
        var drops = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1));
        check(drops.stream().filter(e -> ItemStack.matches(e.getItem(), original)).count() == 1, "one named belt drop");
        check(drops.stream().filter(e -> e.getItem().is(Firearms.VULCAN_GUN_ITEM.get())).count() == 1, "one Vulcan kit drop");
        h.succeed();
    }

    private static void sustainedRate(GameTestHelper h) {
        var operator = player(h);
        var intruder = player(h);
        var station = station(h);
        var seat = mount(operator, station, 150);
        check(!station.mount(intruder) && !seat.shoot(intruder), "exclusive operator");
        for (int tick = 1; tick <= 20; tick++) {
            final int index = tick;
            h.runAfterDelay(tick, () -> {
                check(seat.shoot(operator) && !seat.shoot(operator), "only one batch in tick " + index);
                check(seat.rounds() == 150 - 4 * index && station.rounds() == seat.rounds(), "four rounds per tick");
            });
        }
        h.runAfterDelay(27, () -> {
            check(seat.shoot(operator) && station.rounds() == 66, "idle ticks do not stockpile accepted shots");
            operator.stopRiding();
            check(!seat.shoot(operator) && station.rounds() == 66, "dismount stops firing");
            h.succeed();
        });
    }

    private static void partialBatchReload(GameTestHelper h) {
        var player = player(h);
        var station = station(h);
        var seat = mount(player, station, 6);
        var boxPos = station.getBlockPos().west();
        h.getLevel().setBlockAndUpdate(boxPos, Firearms.AMMO_BOX.get().defaultBlockState());
        var box = (AmmoBoxEntity) h.getLevel().getBlockEntity(boxPos);
        box.setItem(0, belt(27));
        check(seat.shoot(player) && seat.rounds() == 2 && station.visibleRounds() == 2 && seat.reloadEnd() == 0, "leave two rounds");
        h.runAfterDelay(1, () -> {
            check(seat.shoot(player) && seat.rounds() == 0 && station.visibleRounds() == 0 && seat.reloadEnd() > 0, "spend final two and start reload");
            check(!seat.shoot(player) && Firearms.rounds(box.getItem(0)) == 27, "no extra shot or early exchange");
        });
        h.runAfterDelay(HeavyMachineGunStation.RELOAD_TICKS + 3, () -> {
            check(seat.rounds() == 27 && station.visibleRounds() == 6 && box.getItem(0).is(Firearms.AMMO_BELT.get())
                    && Firearms.rounds(box.getItem(0)) == 0, "exchange once after reload");
            check(seat.shoot(player) && seat.rounds() == 23, "mounted operator resumes fire");
            h.succeed();
        });
    }

    private static void perRoundObstruction(GameTestHelper h) {
        var operator = player(h);
        var station = station(h);
        var seat = mount(operator, station, 8);
        var eye = operator.getEyePosition();
        var wall = BlockPos.containing(eye.add(0, 0, 3));
        var victim = EntityTypes.COW.create(h.getLevel(), EntitySpawnReason.COMMAND);
        victim.setNoAi(true);
        victim.setNoGravity(true);
        victim.getAttribute(Attributes.MAX_HEALTH).setBaseValue(40);
        victim.setHealth(40);
        victim.setPos(eye.add(0, -.6, 5));
        h.getLevel().addFreshEntity(victim);
        h.getLevel().setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
        check(seat.shoot(operator) && victim.getHealth() == 40, "stone blocks all four rays");
        h.getLevel().setBlockAndUpdate(wall, Blocks.GLASS.defaultBlockState());
        h.runAfterDelay(1, () -> {
            check(seat.shoot(operator) && h.getLevel().getBlockState(wall).isAir(), "first round breaks glass");
            check(victim.getHealth() == 28, "three independent body hits behind the glass, health=" + victim.getHealth());
            victim.discard();
            h.succeed();
        });
    }
}
