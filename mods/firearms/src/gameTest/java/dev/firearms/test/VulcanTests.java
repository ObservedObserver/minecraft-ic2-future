package dev.firearms.test;

import dev.firearms.*;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.advancements.predicates.ItemPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.LockCode;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;
import net.minecraft.util.ProblemReporter;
import static dev.firearms.test.CarbineTests.*;

final class VulcanTests {
    private static final InteractionHand HAND = InteractionHand.MAIN_HAND;

    static void install(Map<String, Consumer<GameTestHelper>> tests) {
        tests.put("vulcan_recipe_storage_drops", VulcanTests::recipeStorageDrops);
        tests.put("vulcan_sustained_rate", VulcanTests::sustainedRate);
        for (int tail : new int[]{1, 2, 3}) {
            tests.put("vulcan_box_continues_after_" + tail, h -> crossBeltBoundary(h, tail));
        }
        tests.put("vulcan_shared_box_last_rounds", VulcanTests::sharedBox);
        tests.put("vulcan_multiple_boxes_exhausted_and_removed", VulcanTests::multipleBoxes);
        tests.put("vulcan_locked_and_diagonal_boxes", VulcanTests::lockedAndDiagonalBoxes);
        tests.put("vulcan_manual_reload_no_box", VulcanTests::manualWithoutBox);
        tests.put("vulcan_link_cancels_pocket_reload", VulcanTests::linkCancelsPocketReload);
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

    private static AmmoBoxEntity placeBox(GameTestHelper h, BlockPos pos, Block type) {
        h.getLevel().setBlockAndUpdate(pos, type.defaultBlockState());
        return (AmmoBoxEntity) h.getLevel().getBlockEntity(pos);
    }

    private static ItemStack namedBelt(int rounds, String name) {
        ItemStack stack = belt(rounds);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return stack;
    }

    private static void crossBeltBoundary(GameTestHelper h, int tail) {
        var operator = player(h);
        var station = station(h);
        var box = placeBox(h, station.getBlockPos().west(), Firearms.AMMO_BOX.get());
        box.setItem(25, namedBelt(1, "short"));
        box.setItem(26, namedBelt(10, "long"));
        var seat = mount(operator, station, tail);
        operator.getInventory().setItem(2, belt(99));
        check(seat.availableRounds() == tail + 11 && !seat.reload(operator) && seat.reloadEnd() == 0,
                "linked stock is visible and blocks a needless pocket swap");
        check(seat.shoot(operator) && !seat.shoot(operator), "one four-round batch across belts");
        check(station.rounds() == 0 && seat.reloadEnd() == 0, "local tail spent without reload");
        check(ItemStack.matches(box.getItem(25), namedBelt(0, "short"))
                && ItemStack.matches(box.getItem(26), namedBelt(7 + tail, "long")), "box debited exact shortfall");
        check(Firearms.rounds(operator.getInventory().getItem(2)) == 99, "pocket belt was not consumed");
        h.runAfterDelay(1, () -> {
            check(seat.shoot(operator) && seat.reloadEnd() == 0, "following tick also fires");
            check(ItemStack.matches(box.getItem(26), namedBelt(3 + tail, "long")), "second batch spent exactly four");
            h.succeed();
        });
    }

    private static void sharedBox(GameTestHelper h) {
        var left = station(h);
        var center = left.getBlockPos().east();
        var box = placeBox(h, center, Firearms.LARGE_AMMO_BOX.get());
        box.setItem(53, namedBelt(5, "shared"));
        h.getLevel().setBlockAndUpdate(center.east(), Firearms.VULCAN_GUN.get().defaultBlockState());
        var right = (HeavyMachineGunStation) h.getLevel().getBlockEntity(center.east());
        var one = player(h);
        var two = player(h);
        check(left.mount(one) && right.mount(two), "mount both empty stations");
        check(left.seat().shoot(one) && Firearms.rounds(box.getItem(53)) == 1, "first station takes four");
        check(right.seat().shoot(two) && ItemStack.matches(box.getItem(53), namedBelt(0, "shared")), "second station gets only last round");
        h.runAfterDelay(1, () -> {
            check(!left.seat().shoot(one) && !right.seat().shoot(two), "neither station reuses progress or ammo");
            check(left.rounds() == 0 && right.rounds() == 0, "empty stations keep no virtual belts");
            h.succeed();
        });
    }

    private static void multipleBoxes(GameTestHelper h) {
        var station = station(h);
        var west = placeBox(h, station.getBlockPos().west(), Firearms.AMMO_BOX.get());
        var east = placeBox(h, station.getBlockPos().east(), Firearms.LARGE_AMMO_BOX.get());
        var operator = player(h);
        west.setItem(26, namedBelt(2,"west"));
        east.setItem(53, namedBelt(2,"east"));
        check(station.mount(operator) && station.seat().shoot(operator), "empty station can start from two boxes");
        check(ItemStack.matches(west.getItem(26),namedBelt(0,"west"))
                && ItemStack.matches(east.getItem(53),namedBelt(0,"east")), "both end slots contribute to one batch");
        east.setItem(53, namedBelt(13,"removed"));
        h.getLevel().destroyBlock(east.getBlockPos(),true);
        h.runAfterDelay(1, () -> {
            check(!station.seat().shoot(operator) && station.seat().reloadEnd()==0, "removed stock is unavailable");
            var drops=h.getLevel().getEntitiesOfClass(ItemEntity.class,new AABB(east.getBlockPos()).inflate(1));
            check(drops.stream().filter(e->ItemStack.matches(e.getItem(),namedBelt(13,"removed"))).count()==1, "removed box drops its full named belt once");
            west.setItem(26, namedBelt(3,"restocked"));
            check(!station.seat().shoot(operator) && station.seat().boxRounds() == 0
                    && ItemStack.matches(west.getItem(26), namedBelt(3, "restocked")),
                    "a second request in the dry tick neither refreshes stock nor consumes it");
        });
        h.runAfterDelay(2, () -> {
            check(station.seat().shoot(operator) && ItemStack.matches(west.getItem(26),namedBelt(0,"restocked")), "next tick fires the restocked partial batch");
            h.succeed();
        });
    }

    private static void lockedAndDiagonalBoxes(GameTestHelper h) {
        var station = station(h);
        var operator = player(h);
        var diagonal = placeBox(h, station.getBlockPos().west().north(), Firearms.LARGE_AMMO_BOX.get());
        diagonal.setItem(53, namedBelt(17, "diagonal"));
        var locked = placeBox(h, station.getBlockPos().east(), Firearms.AMMO_BOX.get());
        var boxItem = new ItemStack(Firearms.AMMO_BOX_ITEM.get());
        var keys = ItemPredicate.Builder.item().of(h.getLevel().registryAccess().lookupOrThrow(Registries.ITEM), Items.TRIAL_KEY);
        boxItem.set(DataComponents.LOCK, new LockCode(keys.build()));
        locked.applyComponentsFromItemStack(boxItem);
        locked.setItem(26, namedBelt(9, "locked"));

        check(station.mount(operator), "mount without key");
        var seat = station.seat();
        check(seat.boxRounds() == -1 && !seat.shoot(operator), "ignore locked and diagonal boxes");
        h.runAfterDelay(1, () -> {
            operator.setItemInHand(HAND, new ItemStack(Items.TRIAL_KEY));
            check(seat.shoot(operator) && seat.boxRounds() == 5, "main-hand key enables only the adjacent box");
        });
        h.runAfterDelay(2, () -> {
            operator.setItemInHand(HAND, ItemStack.EMPTY);
            check(!seat.shoot(operator) && seat.boxRounds() == -1, "removing key blocks the next batch");
            check(ItemStack.matches(locked.getItem(26), namedBelt(5, "locked"))
                    && ItemStack.matches(diagonal.getItem(53), namedBelt(17, "diagonal")), "restricted stock stays in its slot");
            h.succeed();
        });
    }

    private static void linkCancelsPocketReload(GameTestHelper h) {
        var station = station(h);
        var operator = player(h);
        var seat = mount(operator, station, 1);
        operator.getInventory().setItem(2, namedBelt(19, "spare"));
        check(seat.reload(operator) && seat.reloadEnd() > 0, "start timed pocket reload");
        var box = placeBox(h, station.getBlockPos().west(), Firearms.AMMO_BOX.get());
        box.setItem(26, namedBelt(3, "supply"));
        h.runAfterDelay(2, () -> {
            check(seat.reloadEnd() == 0 && seat.availableRounds() == 4, "new linked stock cancels reload while idle");
            check(seat.shoot(operator) && station.rounds() == 0
                    && ItemStack.matches(box.getItem(26), namedBelt(0, "supply")), "fire on-gun and box rounds immediately");
        });
        h.runAfterDelay(HeavyMachineGunStation.RELOAD_TICKS + 1, () -> {
            check(seat.reloadEnd() == 0 && station.rounds() == 0
                    && ItemStack.matches(operator.getInventory().getItem(2), namedBelt(19, "spare")),
                    "original reload deadline leaves the pocket belt untouched");
            h.succeed();
        });
    }

    private static void manualWithoutBox(GameTestHelper h) {
        var operator = player(h);
        var station = station(h);
        var seat = mount(operator, station, 2);
        operator.getInventory().setItem(2, namedBelt(19, "spare"));
        check(seat.shoot(operator) && station.rounds()==0 && seat.reloadEnd()==0, "isolated station uses only its belt");
        check(seat.reload(operator) && seat.reloadEnd()>0, "pocket reload waits");
        h.runAfterDelay(HeavyMachineGunStation.RELOAD_TICKS - 1, () ->
                check(!seat.shoot(operator) && Firearms.rounds(operator.getInventory().getItem(2))==19, "no early pocket swap"));
        h.runAfterDelay(HeavyMachineGunStation.RELOAD_TICKS + 1, () -> {
            check(station.rounds()==19 && seat.reloadEnd()==0 && operator.getInventory().getItem(2).is(Firearms.AMMO_BELT.get()), "replacement is loaded and empty belt returned");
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
