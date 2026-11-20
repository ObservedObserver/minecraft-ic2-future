package dev.firearms.test;

import dev.firearms.*;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import static dev.firearms.test.CarbineTests.*;

final class FlamethrowerTests {
    static void install(Map<String, Consumer<GameTestHelper>> cases) {
        cases.put("flame_crafting", h -> {
            var i = Items.IRON_INGOT; var a = Items.AIR;
            var can = AmmunitionTests.craft(h,a,i,a,i,i,i,a,i,a);
            var gun = AmmunitionTests.craft(h,Items.BLAZE_ROD,Firearms.BARREL.get(),Firearms.RECEIVER.get(),a,a,Firearms.FURNITURE.get(),a,a,a);
            check(can.is(Firearms.FUEL_CANISTER.get()) && FuelCanister.fuel(can)==0, "empty canister recipe");
            check(gun.is(Firearms.FLAMETHROWER.get()) && FuelCanister.installed(gun).isEmpty(), "gun recipe");
            h.succeed();
        });
        cases.put("flame_manual_fill", h -> {
            var p = player(h);
            var can = canister(0);
            p.setItemInHand(InteractionHand.MAIN_HAND, can);
            p.getInventory().setItem(1,new ItemStack(Items.FIRE_CHARGE,4));
            var item = Firearms.FUEL_CANISTER.get();
            item.use(p.level(),p,InteractionHand.MAIN_HAND);
            for (int i=0; i<12; i++) item.onUseTick(p.level(),p,can,72000-i);
            check(FuelCanister.fuel(can)==0 && p.getInventory().getItem(1).getCount()==4,"no free instant load");
            for (int i=12; i<=36; i++) item.onUseTick(p.level(),p,can,72000-i);
            check(FuelCanister.fuel(can)==180 && p.getInventory().getItem(1).getCount()==1 && !p.isUsingItem(),"three charges exactly");
            can.set(Firearms.FUEL.get(),121);
            item.onUseTick(p.level(),p,can,71988);
            check(FuelCanister.fuel(can)==121 && p.getInventory().getItem(1).getCount()==1,"never waste a partial charge");
            h.succeed();
        });
        cases.put("flame_swap_save_unload", h -> {
            var p = armed(h,91); var inv = p.getInventory();
            var spare = canister(135); spare.set(DataComponents.CUSTOM_NAME, Component.literal("Spare"));
            for(int i=1;i<36;i++) inv.setItem(i,new ItemStack(Items.STONE,64));
            inv.setItem(12,spare);
            check(Flamethrower.swap(p,false),"full inventory swap");
            check(FuelCanister.fuel(inv.getItem(12))==91 && inv.getItem(12).is(Firearms.FUEL_CANISTER.get()),"return exact old tank");
            var ops = h.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
            var gun = p.getMainHandItem();
            var decoded = ItemStack.CODEC.parse(ops,ItemStack.CODEC.encodeStart(ops,gun).getOrThrow()).getOrThrow();
            check(ItemStack.matches(FuelCanister.installed(decoded),spare),"preserve named tank and fuel in save");
            unlock(p);
            check(!Flamethrower.swap(p,true) && fuel(p)==135,"full inventory blocks unload");
            inv.setItem(4,ItemStack.EMPTY);
            check(Flamethrower.swap(p,true) && ItemStack.matches(inv.getItem(4),spare) && FuelCanister.installed(gun).isEmpty(),"eject whole tank");
            h.succeed();
        });
        cases.put("flame_duration_and_release", h -> {
            var p = armed(h,180);
            for(int i=0;i<38;i++){Flamethrower.trigger(p,true);Flamethrower.tick(p);p.tickCount++;}
            Flamethrower.trigger(p,false);Flamethrower.tick(p);
            check(fuel(p)==142,"short spray exact, release stops consumption");
            Flamethrower.trigger(p,true);
            for(int i=0;i<16;i++){Flamethrower.tick(p);p.tickCount++;}
            check(fuel(p)==130,"lost trigger expires");
            for(int i=0;i<140;i++){Flamethrower.trigger(p,true);Flamethrower.tick(p);p.tickCount++;}
            check(fuel(p)==0 && FuelCanister.installed(p.getMainHandItem()).is(Firearms.FUEL_CANISTER.get()),"empty canister retained");
            h.succeed();
        });
        cases.put("flame_group_edges_immunity", h -> {
            var p = armed(h,60);
            var left = cow(p,-1.2,5);
            var mid = cow(p,0,5); var right = cow(p,1,5);
            var wide = cow(p,3.2,5); var far = cow(p,0,10);
            var resist = cow(p,.1,4);
            resist.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE,200));
            spray(p);
            for(var c : java.util.List.of(left,mid,right))
                check(c.getHealth()<c.getMaxHealth() && c.getRemainingFireTicks()==40,"visible group takes fire damage and two seconds burn");
            for(var c : java.util.List.of(wide,far,resist))
                check(c.getHealth()==c.getMaxHealth() && !c.isOnFire(),"outer edge, range or fire resistance");
            h.succeed();
        });
        cases.put("flame_doorway_and_water", h -> {
            var p = armed(h,60); var level = p.level();
            var hidden=cow(p,-.95,5); var exposed=cow(p,-.35,5);
            var wall=BlockPos.containing(p.getX()-.7,p.getY(),p.getZ()+3);
            for(int y=0;y<4;y++)level.setBlock(wall.above(y),Blocks.OAK_PLANKS.defaultBlockState(),3);
            spray(p);
            check(!hidden.isOnFire() && hidden.getHealth()==hidden.getMaxHealth(),"entire hitbox sheltered");
            check(exposed.isOnFire(),"visible side of doorway hit");
            check(level.getBlockState(wall.above()).is(Blocks.OAK_PLANKS) && level.isEmptyBlock(wall.above(4)),"wood preserved");
            for(int x=-2;x<=3;x++)for(int y=0;y<4;y++)
                level.setBlock(wall.offset(x,y,-1),Blocks.WATER.defaultBlockState(),3);
            var wetSide=cow(p,.5,4);
            spray(p);
            check(!wetSide.isOnFire() && wetSide.getHealth()==wetSide.getMaxHealth(),"water stops plume");
            h.succeed();
        });
    }

    private static ItemStack canister(int ticks) {
        var can=new ItemStack(Firearms.FUEL_CANISTER.get());
        can.set(Firearms.FUEL.get(),ticks);
        return can;
    }
    private static ServerPlayer armed(GameTestHelper h,int ticks) {
        var p=player(h);
        p.setPos(Math.floor(p.getX())+.25,265,Math.floor(p.getZ())+.25);
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Firearms.FLAMETHROWER.get()));
        p.getInventory().setItem(1,canister(ticks));
        check(Flamethrower.swap(p,false),"install first canister");
        unlock(p);
        return p;
    }
    private static void unlock(ServerPlayer p) {
        p.getCooldowns().removeCooldown(p.getCooldowns().getCooldownGroup(p.getMainHandItem()));
    }
    private static int fuel(ServerPlayer p) {return FuelCanister.fuel(FuelCanister.installed(p.getMainHandItem()));}
    private static void spray(ServerPlayer p) {Flamethrower.trigger(p,true);Flamethrower.tick(p);Flamethrower.stop(p);}
    private static LivingEntity cow(ServerPlayer p,double x,double z) {
        var cow=EntityTypes.COW.create(p.level(),EntitySpawnReason.COMMAND);
        cow.setNoAi(true);cow.setPos(p.getX()+x,p.getY()+.2,p.getZ()+z);p.level().addFreshEntity(cow);
        return cow;
    }
}
