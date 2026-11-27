package dev.firearms.test;

import dev.firearms.*;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import static dev.firearms.test.CarbineTests.*;

final class HeavyMachineGunTests {
    private static final InteractionHand HAND=InteractionHand.MAIN_HAND;

    static void install(Map<String,Consumer<GameTestHelper>> tests) {
        MountedGunTargetTests.install(tests);
        tests.put("heavy_survival_recipes",h->{
            var i=Items.IRON_INGOT; var a=Items.AIR;
            var belt=AmmunitionTests.craft(h,a,i,a,i,a,i,a,i,a);
            check(belt.is(Firearms.AMMO_BELT.get()) && Firearms.rounds(belt)==0,"four iron make an empty belt");
            check(AmmunitionTests.craft(h,a,i,a,i,Items.CHEST,i,a,i,a).is(Firearms.AMMO_BOX_ITEM.get()),"craft ammo box");
            var b=Firearms.BARREL.get(); var base=Items.IRON_BLOCK; var o=Items.OBSIDIAN;
            var kit=AmmunitionTests.craft(h,b,Firearms.RECEIVER.get(),b,base,Items.REDSTONE,base,o,base,o);
            check(kit.is(Firearms.HEAVY_GUN_ITEM.get()) && !GunDefinitions.isGun(kit),"craft placement-only kit");
            h.succeed();
        });
        tests.put("heavy_belt_supply",h->{
            var p=player(h);
            var loader=SurvivalTests.station(h,true);
            loader.setItem(1,belt(0));
            for(int amount:new int[]{64,64,25}) {
                loader.setItem(0,new ItemStack(Firearms.AMMO.get(),amount));
                for(int t=0;t<WorkshopEntity.CYCLE;t++)loader.tick();
            }
            check(Firearms.rounds(loader.getItem(4))==150 && loader.getItem(0).getCount()==3,"loader across stacks");
            var nearly=belt(149);
            check(!Ammunition.canLoad(nearly,new ItemStack(Firearms.RIFLE_AMMO.get())),"reject incorrect ammo");
            p.getInventory().setItem(1,new ItemStack(Firearms.AMMO.get(),2));
            check(MagazineItem.loadOne(p,nearly) && !MagazineItem.loadOne(p,nearly) && p.getInventory().getItem(1).getCount()==1,"manual limit");
            check(!Ammunition.canReload(p.getMainHandItem(),nearly),"carbine excludes belt");
            h.succeed();
        });
        tests.put("heavy_belt_storage",h->{
            var p=player(h);var station=station(h);
            p.setItemInHand(HAND,new ItemStack(Firearms.AMMO.get(),12));
            check(!station.swapBelt(p,HAND) && p.getMainHandItem().getCount()==12,"no loose rounds");
            p.setItemInHand(HAND,belt(139));check(station.swapBelt(p,HAND) && p.getMainHandItem().isEmpty(),"insert");
            p.setItemInHand(HAND,belt(53));check(station.swapBelt(p,HAND) && Firearms.rounds(p.getMainHandItem())==139,"retain replaced belt");
            var saved=station.saveWithFullMetadata(h.getLevel().registryAccess());
            var copy=new HeavyMachineGunStation(station.getBlockPos(),station.getBlockState());
            copy.loadWithComponents(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING,h.getLevel().registryAccess(),saved));
            check(copy.rounds()==53,"saved partial belt");
            var pos=station.getBlockPos();
            h.getLevel().destroyBlock(pos,true);
            var drops=h.getLevel().getEntitiesOfClass(ItemEntity.class,new AABB(pos).inflate(1));
            check(drops.stream().filter(e->e.getItem().is(Firearms.AMMO_BELT.get()) && Firearms.rounds(e.getItem())==53).count()==1,"single partial belt drop");
            check(drops.stream().filter(e->e.getItem().is(Firearms.HEAVY_GUN_ITEM.get())).count()==1,"single kit drop");
            h.succeed();
        });
        tests.put("heavy_station_operator",h->{
            var p=player(h);var second=player(h);var station=station(h);
            p.setItemInHand(HAND,belt(5));station.swapBelt(p,HAND);
            check(station.mount(p) && !station.mount(second),"exclusive operator");
            var seat=(GunnerSeat)p.getVehicle();
            check(!seat.shoot(second) && !station.swapBelt(second,HAND),"operator ownership");
            check(seat.shoot(p) && !seat.shoot(p) && station.rounds()==4,"one round per interval");
            h.runAfterDelay(2,()->{
                check(seat.shoot(p) && station.rounds()==3,"next shot after two ticks");
                h.getLevel().destroyBlock(station.getBlockPos(),false);
                check(!p.isPassenger() && !seat.shoot(p),"removal ends control immediately");
                h.succeed();
            });
        });
        tests.put("heavy_mounted_reload", h -> {
            var p = player(h);
            var station = station(h);
            var old = belt(38);
            old.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("old"));
            p.setItemInHand(HAND, old);
            station.swapBelt(p, HAND);
            for (int slot = 0; slot < 36; slot++) p.getInventory().setItem(slot, new ItemStack(Items.STONE, 64));
            p.getInventory().setItem(3, belt(0));
            p.getInventory().setItem(9, belt(120));
            check(station.mount(p), "mount");
            var seat = (GunnerSeat)p.getVehicle();
            check(!seat.reload(player(h)) && seat.reload(p) && !seat.reload(p), "operator starts once");
            check(!seat.shoot(p), "no shot during reload");
            h.runAfterDelay(HeavyMachineGunStation.RELOAD_TICKS - 1, () -> {
                check(station.rounds() == 38 && Firearms.rounds(p.getInventory().getItem(9)) == 120, "no early exchange");
            });
            h.runAfterDelay(HeavyMachineGunStation.RELOAD_TICKS + 1, () -> {
                check(p.getVehicle() == seat && seat.rounds() == 120 && seat.shoot(p), "same seat ready to fire");
                check(ItemStack.matches(old, p.getInventory().getItem(9)), "named partial belt in full inventory");
                h.succeed();
            });
        });
        tests.put("heavy_reload_dismount", h -> {
            var p = player(h);
            var station = station(h);
            p.setItemInHand(HAND, belt(5));
            station.swapBelt(p, HAND);
            station.mount(p);
            var seat = (GunnerSeat)p.getVehicle();
            check(!seat.reload(p), "no spare");
            p.getInventory().setItem(2, belt(17));
            check(seat.reload(p), "reload");
            p.stopRiding();
            station.mount(p);
            h.runAfterDelay(HeavyMachineGunStation.RELOAD_TICKS + 1, () -> {
                check(station.rounds() == 5 && Firearms.rounds(p.getInventory().getItem(2)) == 17, "dismount canceled reload");
                h.succeed();
            });
        });
        tests.put("heavy_auto_box_chain", h -> {
            var p = player(h);
            var station = station(h);
            var box = box(h, station.getBlockPos().east());
            p.setItemInHand(HAND, belt(1));
            station.swapBelt(p, HAND);
            p.getInventory().setItem(2, belt(77));
            box.setItem(0, belt(0));
            box.setItem(1, belt(1));
            box.setItem(2, belt(83));
            station.mount(p);
            var seat = (GunnerSeat)p.getVehicle();
            check(seat.shoot(p) && seat.reloadEnd() > 0 && !seat.reload(p), "box starts on last shot");
            h.runAfterDelay(HeavyMachineGunStation.RELOAD_TICKS + 1, () -> {
                check(seat.rounds() == 1 && box.getItem(1).is(Firearms.AMMO_BELT.get()) && Firearms.rounds(box.getItem(1)) == 0, "spent belt returned");
                check(seat.shoot(p), "start next cycle");
            });
            h.runAfterDelay(2 * HeavyMachineGunStation.RELOAD_TICKS + 3, () -> {
                check(seat.rounds() == 83 && Firearms.rounds(p.getInventory().getItem(2)) == 77, "next box slot, backpack untouched");
                h.succeed();
            });
        });
        tests.put("heavy_box_removed_during_reload", h -> {
            var p = player(h);
            var station = station(h);
            var pos = station.getBlockPos().west();
            var box = box(h, pos);
            box.setItem(4, belt(91));
            station.mount(p);
            h.runAfterDelay(12, () -> {
                check(((GunnerSeat)p.getVehicle()).reloadEnd() > 0, "empty mounted gun found box");
                h.getLevel().destroyBlock(pos, true);
                var drops = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1));
                check(drops.stream().filter(e -> Firearms.rounds(e.getItem()) == 91).count() == 1, "box drops belt once");
            });
            h.runAfterDelay(HeavyMachineGunStation.RELOAD_TICKS + 15, () -> {
                check(station.rounds() == 0, "removed box cannot supply gun");
                h.succeed();
            });
        });
        tests.put("heavy_box_menu_and_save", h -> {
            var p = player(h);
            var box = box(h, h.absolutePos(new BlockPos(2,2,2)));
            var menu = box.createMenu(1, p.getInventory(), p);
            p.getInventory().setItem(0, new ItemStack(Items.STONE));
            check(box.getContainerSize()==27 && menu.slots.size()==63, "27 box slots plus player inventory");
            check(!menu.getSlot(0).mayPlace(p.getMainHandItem()) && menu.quickMoveStack(p,box.getContainerSize()+27).isEmpty(), "menu filters loose items");
            p.getInventory().setItem(0, belt(42));
            check(!menu.quickMoveStack(p,box.getContainerSize()+27).isEmpty() && Firearms.rounds(box.getItem(0)) == 42, "shift click inserts belt");
            box.setItem(8, belt(150));
            var saved = box.saveWithFullMetadata(h.getLevel().registryAccess());
            var copy = new AmmoBoxEntity(box.getBlockPos(), box.getBlockState());
            copy.loadWithComponents(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING,h.getLevel().registryAccess(),saved));
            check(Firearms.rounds(copy.getItem(0)) == 42 && Firearms.rounds(copy.getItem(8)) == 150, "saved exact slots and counts");
            h.succeed();
        });
        tests.put("large_ammo_box_recipe_menu_and_storage", h -> {
            var a=Items.AIR;
            var ordinary=Firearms.AMMO_BOX_ITEM.get();
            check(AmmunitionTests.craft(h,a,ordinary,a,a,a,a,ordinary,a,a).is(Firearms.LARGE_AMMO_BOX_ITEM.get()),"two loose boxes craft a large box in any arrangement");
            var pos=h.absolutePos(new BlockPos(2,2,2));
            h.getLevel().setBlockAndUpdate(pos,Firearms.LARGE_AMMO_BOX.get().defaultBlockState());
            var box=(AmmoBoxEntity)h.getLevel().getBlockEntity(pos);
            var p=player(h);
            var menu=box.createMenu(1,p.getInventory(),p);
            check(box.getContainerSize()==54 && menu.slots.size()==90,"54 box slots plus player inventory");
            for(int slot=0;slot<53;slot++)box.setItem(slot,belt(150));
            p.getInventory().setItem(0,belt(113));
            check(!menu.quickMoveStack(p,81).isEmpty() && Firearms.rounds(box.getItem(53))==113,"shift-click reaches last slot");
            check(!menu.getSlot(53).mayPlace(new ItemStack(Items.ARROW)),"last row also filters non-belts");
            var registry=h.getLevel().registryAccess();
            var copy=new AmmoBoxEntity(pos,box.getBlockState());
            copy.loadWithComponents(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING,registry,box.saveWithFullMetadata(registry)));
            check(copy.getContainerSize()==54 && Firearms.rounds(copy.getItem(53))==113,"last slot survives a save and reload");
            h.succeed();
        });
        tests.put("heavy_rotation_damage_and_cover",h->{
            var p=player(h);var pos=h.absolutePos(new BlockPos(2,2,2)).atY(285);
            h.getLevel().setBlock(pos,Firearms.HEAVY_GUN.get().defaultBlockState(),3);
            var station=(HeavyMachineGunStation)h.getLevel().getBlockEntity(pos);p.setItemInHand(HAND,belt(3));station.swapBelt(p,HAND);
            check(station.mount(p),"mount");var seat=(GunnerSeat)p.getVehicle();var pivot=seat.position();
            for(int j=0;j<3;j++){
                int index=j;
                h.runAfterDelay(2*j+1,()->{
                    p.setYRot(new float[]{0,90,-90}[index]);p.setXRot(0);
                    seat.positionRider(p);
                    Vec3 eye=p.getEyePosition(),dir=p.getLookAngle();
                    var target=EntityTypes.COW.create(h.getLevel(),EntitySpawnReason.COMMAND);
                    target.setPos(eye.add(dir.scale(3)).add(0,-.65,0));target.setNoAi(true);h.getLevel().addFreshEntity(target);
                    if(index==2)h.getLevel().setBlock(BlockPos.containing(eye.add(dir.scale(1.5))),Blocks.STONE.defaultBlockState(),3);
                    float before=target.getHealth();
                    boolean fired=seat.shoot(p);
                    check(fired && Math.abs(target.getHealth()-(before-(index==2?0:8)))<.001,"direction "+index+", fired="+fired+", health="+target.getHealth()+", eye="+eye+", target="+target.position());
                    check(seat.position().equals(pivot),"station pivot stays fixed through rotation");
                    check(p.position().distanceToSqr(pivot.subtract(dir.scale(.77)))<.001,"operator follows heading behind the pivot");
                    target.discard();
                    if(index==2){check(!seat.shoot(p)&&station.rounds()==0,"empty stops");h.succeed();}
                });
            }
        });
        tests.put("heavy_operator_hit_at_visible_position", h -> {
            var operator = player(h);
            operator.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
            var shooter = player(h);
            shooter.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
            check(shooter.canHarmPlayer(operator), "fixture allows PvP");

            var pos = h.absolutePos(new BlockPos(2, 2, 2)).atY(285);
            h.getLevel().setBlockAndUpdate(pos, Firearms.HEAVY_GUN.get().defaultBlockState());
            var station = (HeavyMachineGunStation) h.getLevel().getBlockEntity(pos);
            operator.setItemInHand(HAND, belt(2));
            check(station.swapBelt(operator, HAND) && station.mount(operator), "load and mount");
            var seat = station.seat();
            operator.setYRot(90);
            check(seat.shoot(operator) && station.rounds() == 1, "fire immediately after turning");

            // Aim from the side at the gunner's visible position, clear of the old central hitbox.
            var visiblePosition = seat.position().add(.77, 0, 0);
            shooter.setPos(visiblePosition.add(0, operator.getEyeHeight() - shooter.getEyeHeight(), -3));
            loaded(shooter, 1);
            float before = operator.getHealth();
            check(GunService.fire(shooter, true), "side shot fired");
            check(operator.getHealth() == before - 7 && operator.getVehicle() == seat,
                    "side shot hits the visible gunner while mounted, health=" + operator.getHealth());
            check(operator.position().distanceToSqr(visiblePosition) < .001, "operator is behind the gun");
            operator.stopRiding();
            h.succeed();
        });
        tests.put("heavy_operator_turns_beside_wall", h -> {
            var operator = player(h);
            var station = station(h);
            var wall = station.getBlockPos().east();
            h.getLevel().setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
            h.getLevel().setBlockAndUpdate(wall.above(), Blocks.STONE.defaultBlockState());
            operator.setYRot(90);
            check(station.mount(operator), "can mount beside a wall");
            var seat = station.seat();
            var pivot = seat.position();
            check(operator.getX() > pivot.x && operator.getBoundingBox().maxX <= wall.getX() + 1e-6,
                    "seat offset is clipped before the operator enters the wall");

            operator.setYRot(-90);
            h.runAfterDelay(2, () -> {
                check(operator.position().distanceToSqr(pivot.add(-.77, 0, 0)) < .001,
                        "normal ride ticks restore the full offset when facing away from the wall");
                check(seat.position().equals(pivot), "turning beside a wall keeps the machine stationary");
                operator.stopRiding();
                check(!operator.isPassenger() && !operator.getBoundingBox().intersects(new AABB(wall)),
                        "dismount does not put the player in the wall");
                h.succeed();
            });
        });
    }
    private static AmmoBoxEntity box(GameTestHelper h, BlockPos pos) {
        h.getLevel().setBlock(pos, Firearms.AMMO_BOX.get().defaultBlockState(), 3);
        return (AmmoBoxEntity) h.getLevel().getBlockEntity(pos);
    }
    private static HeavyMachineGunStation station(GameTestHelper h) {
        var pos=h.absolutePos(new BlockPos(2,2,2));
        h.getLevel().setBlock(pos,Firearms.HEAVY_GUN.get().defaultBlockState(),3);
        return (HeavyMachineGunStation)h.getLevel().getBlockEntity(pos);
    }
    private static ItemStack belt(int rounds) {
        var stack=new ItemStack(Firearms.AMMO_BELT.get());stack.set(Firearms.ROUNDS.get(),rounds);return stack;
    }
}
