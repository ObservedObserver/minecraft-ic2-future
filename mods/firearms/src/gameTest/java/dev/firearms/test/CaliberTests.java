package dev.firearms.test;

import dev.firearms.*;
import java.util.*;
import java.util.function.Consumer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import static dev.firearms.test.CarbineTests.*;

final class CaliberTests {
    /** Literal pre-caliber item data: no new item constructor or new caliber component involved. */
    private static ItemStack legacy(GameTestHelper h,String id,int count,CompoundTag components) {
        var tag=new CompoundTag();tag.putString("id","firearms:"+id);tag.putInt("count",count);
        if(!components.isEmpty())tag.put("components",components);
        return ItemStack.CODEC.parse(h.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE),tag).getOrThrow();
    }
    private static CompoundTag loaded(int rounds,boolean gun) {
        var tag=new CompoundTag();tag.putInt("firearms:rounds",rounds);
        if(gun){tag.putBoolean("firearms:inserted",true);tag.putInt("firearms:wear",333);}
        return tag;
    }
    private static ItemStack roundTrip(GameTestHelper h,ItemStack stack) {
        var ops=h.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
        return ItemStack.CODEC.parse(ops,ItemStack.CODEC.encodeStart(ops,stack).getOrThrow()).getOrThrow();
    }
    static void install(Map<String,Consumer<GameTestHelper>> cases) {
        cases.put("caliber_legacy_components_keep_ids_and_stacking",h->{
            String[] ids={"rifle_round","cartridge_case","standard_projectile","powder_charge"};
            Item[] items={Firearms.AMMO.get(),Firearms.CASE.get(),Firearms.PROJECTILE.get(),Firearms.POWDER.get()};
            for(int i=0;i<ids.length;i++){
                var old=legacy(h,ids[i],32,new CompoundTag());var fresh=new ItemStack(items[i],32);
                check(old.getCount()==32&&old.is(items[i])&&BuiltInRegistries.ITEM.getKey(old.getItem()).toString().equals("firearms:"+ids[i]),"legacy id and count "+ids[i]);
                check(ItemStack.isSameItemSameComponents(old,fresh)&&old.getMaxStackSize()==64,"old and new stacks still merge "+ids[i]);
                check(i==3?Ammunition.caliber(old)==null:Ammunition.CALIBER_556X45.equals(Ammunition.caliber(old)),"only powder remains caliber-free "+ids[i]);
                check(ItemStack.matches(old,roundTrip(h,old)),"round-trip does not add migration data "+ids[i]);
            }
            h.succeed();
        });
        cases.put("caliber_old_rounds_merge_with_native_craft",h->{
            var p=player(h);p.getInventory().setItem(1,legacy(h,"rifle_round",63,new CompoundTag()));
            var fresh=AmmunitionTests.craft(h,Firearms.CASE.get(),Firearms.PROJECTILE.get(),Firearms.POWDER.get());
            check(fresh.is(Firearms.AMMO.get())&&fresh.getCount()==1,"current native recipe produces existing round");
            check(p.getInventory().add(fresh)&&fresh.isEmpty(),"native inventory accepted new crafted round");
            check(p.getInventory().getItem(1).getCount()==64&&p.getInventory().getItem(2).isEmpty(),"crafted round merges into legacy stack without extra item");h.succeed();
        });
        cases.put("caliber_legacy_loaded_state_and_names",h->{
            var gunData=loaded(17,true);gunData.putString("minecraft:custom_name","Legacy carbine");
            var magazineData=loaded(7,false);magazineData.putString("minecraft:custom_name","Legacy spare");
            var gun=legacy(h,"service_carbine",1,gunData);var mag=legacy(h,"carbine_magazine",1,magazineData);
            check(Firearms.rounds(gun)==17&&gun.getOrDefault(Firearms.INSERTED.get(),false)&&CarbineItem.wear(gun)==333,"legacy loaded gun state preserved");
            check(Firearms.rounds(mag)==7&&gun.getHoverName().getString().equals("Legacy carbine")&&mag.getHoverName().getString().equals("Legacy spare"),"legacy custom names preserved");
            for(var stack:List.of(gun,mag)){
                var before=stack.copy();check(Ammunition.loadedCartridge(stack)==Ammunition.STANDARD_556&&Ammunition.CALIBER_556X45.equals(Ammunition.caliber(stack)),"old counts imply standard 5.56");
                check(ItemStack.matches(before,stack)&&ItemStack.matches(before,roundTrip(h,stack)),"reading caliber never rewrites stack components");
            }
            var empty=legacy(h,"carbine_magazine",1,new CompoundTag());check(Firearms.rounds(empty)==0&&Ammunition.loadedCartridge(empty)==null,"old empty magazine stays empty");h.succeed();
        });
        cases.put("caliber_parts_and_foreign_items_fail_closed",h->{
            var gun=legacy(h,"service_carbine",1,loaded(2,true));var mag=legacy(h,"carbine_magazine",1,loaded(5,false));var round=legacy(h,"rifle_round",2,new CompoundTag());
            check(Ammunition.canLoad(mag,round)&&Ammunition.canReload(gun,mag),"current 5.56 round and carbine magazine compatible");
            for(var item:List.of(Firearms.CASE.get(),Firearms.PROJECTILE.get(),Firearms.POWDER.get(),Items.ARROW,Items.IRON_INGOT)){
                var wrong=new ItemStack(item,2);wrong.set(Firearms.ROUNDS.get(),30);
                check(!Ammunition.canLoad(mag,wrong)&&!Ammunition.canReload(gun,wrong)&&Ammunition.loadedCartridge(wrong)==null,"rounds component cannot turn a part or foreign item into ammunition");
                check(!WorkshopEntity.accepts(true,0,wrong)&&!WorkshopEntity.accepts(true,1,wrong),"both loader input filters reject wrong item");
            }
            check(!Ammunition.canLoad(gun,round)&&!Ammunition.canReload(new ItemStack(Items.CROSSBOW),mag),"same view of ammunition does not make gun a magazine or crossbow a carbine");h.succeed();
        });
        cases.put("caliber_manual_loading_legacy_rounds_conserves_parts",h->{
            var p=player(h);var mag=legacy(h,"carbine_magazine",1,loaded(28,false));p.setItemInHand(InteractionHand.MAIN_HAND,mag);
            p.getInventory().setItem(1,legacy(h,"cartridge_case",32,new CompoundTag()));p.getInventory().setItem(2,legacy(h,"standard_projectile",32,new CompoundTag()));p.getInventory().setItem(3,legacy(h,"powder_charge",32,new CompoundTag()));
            check(!MagazineItem.loadOne(p,mag)&&Firearms.rounds(mag)==28,"parts alone cannot load");
            p.getInventory().setItem(4,legacy(h,"rifle_round",3,new CompoundTag()));
            check(MagazineItem.loadOne(p,mag)&&MagazineItem.loadOne(p,mag)&&!MagazineItem.loadOne(p,mag),"legacy rounds fill only available two places");
            check(Firearms.rounds(mag)==30&&p.getInventory().getItem(4).getCount()==1,"manual ammo conserved");
            for(int i=1;i<=3;i++)check(p.getInventory().getItem(i).getCount()==32,"parts not spent");h.succeed();
        });
        cases.put("caliber_legacy_reload_remains_atomic",h->{
            var p=player(h);var gunData=loaded(17,true);gunData.putString("minecraft:custom_name","Legacy carbine");
            var gun=legacy(h,"service_carbine",1,gunData);p.setItemInHand(InteractionHand.MAIN_HAND,gun);p.getInventory().setItem(1,legacy(h,"carbine_magazine",1,loaded(30,false)));
            check(GunService.reload(p),"old loaded gun accepts old compatible spare");advance(p,25);
            check(Firearms.rounds(gun)==17&&Firearms.rounds(p.getInventory().getItem(1))==30,"no exchange before final tick");advance(p,1);
            check(Firearms.rounds(gun)==30&&Firearms.rounds(p.getInventory().getItem(1))==17,"atomic old magazine exchange conserves 47 rounds");
            check(CarbineItem.wear(gun)==333&&gun.getHoverName().getString().equals("Legacy carbine")&&gun.getOrDefault(Firearms.INSERTED.get(),false),"reload retains gun wear and custom name");
            check(Ammunition.loadedCartridge(p.getInventory().getItem(1))==Ammunition.STANDARD_556,"returned old magazine retains standard caliber meaning");h.succeed();
        });
        cases.put("caliber_loader_legacy_inventory_restart",h->{
            var station=SurvivalTests.station(h,true);var magData=loaded(7,false);magData.putString("minecraft:custom_name","Old loader spare");
            station.setItem(0,legacy(h,"rifle_round",32,new CompoundTag()));station.setItem(1,legacy(h,"carbine_magazine",1,magData));
            for(int i=0;i<5;i++)station.tick();var saved=station.saveWithFullMetadata(h.getLevel().registryAccess());
            var restored=new WorkshopEntity(station.getBlockPos(),station.getBlockState());restored.setLevel(h.getLevel());
            restored.loadWithComponents(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING,h.getLevel().registryAccess(),saved));
            check(restored.progress==5&&restored.getItem(0).getCount()==32&&Firearms.rounds(restored.getItem(1))==7,"physical old inputs and half progress retained");
            for(int i=0;i<4;i++)restored.tick();check(restored.getItem(4).isEmpty(),"reloaded station does not complete early");restored.tick();
            var result=restored.getItem(4);check(Firearms.rounds(result)==30&&restored.getItem(0).getCount()==9&&restored.getItem(1).isEmpty(),"resumed batch spends exactly missing 23 rounds");
            check(result.getHoverName().getString().equals("Old loader spare")&&Ammunition.loadedCartridge(result)==Ammunition.STANDARD_556,"completed old magazine keeps name and caliber");h.succeed();
        });
    }
}
