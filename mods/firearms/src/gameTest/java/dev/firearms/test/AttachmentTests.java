package dev.firearms.test;

import dev.firearms.*;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import static dev.firearms.test.CarbineTests.*;

final class AttachmentTests {
    static WorkshopEntity bench(){return new WorkshopEntity(BlockPos.ZERO,Firearms.BENCH.get().defaultBlockState());}
    static ItemStack legacyGun(){
        var gun=new ItemStack(Firearms.CARBINE.get());gun.set(Firearms.ROUNDS.get(),17);gun.set(Firearms.WEAR.get(),700);gun.set(Firearms.INSERTED.get(),true);
        gun.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("旧卡宾枪"));return gun;
    }
    static void retained(ItemStack gun,int rounds,int wear){
        check(Firearms.rounds(gun)==rounds&&CarbineItem.wear(gun)==wear&&gun.getOrDefault(Firearms.INSERTED.get(),false)&&gun.getHoverName().getString().equals("旧卡宾枪"),"gun state retained");
    }
    static void install(Map<String,Consumer<GameTestHelper>> tests){
        tests.put("red_dot_native_recipe",h->{
            var result=AmmunitionTests.craft(h,Items.IRON_INGOT,Items.IRON_INGOT,Items.GLASS_PANE,Items.REDSTONE);
            check(result.is(Firearms.RED_DOT.get())&&result.getCount()==1,"one sight from exact ingredients");
            check(AmmunitionTests.craft(h,Items.IRON_INGOT,Items.GLASS_PANE,Items.REDSTONE).isEmpty(),"missing iron cannot craft");
            check(WorkshopEntity.accepts(false,1,result)&&!WorkshopEntity.accepts(true,1,result),"bench accepts accessory; magazine loader rejects");h.succeed();
        });
        tests.put("red_dot_install_detach_preserves_legacy_gun",h->{
            var w=bench();var gun=legacyGun();check(!gun.has(Firearms.OPTIC.get())&&Attachments.optic(gun)==null,"legacy gun starts without default optic");
            w.setItem(0,gun);w.setItem(1,new ItemStack(Firearms.RED_DOT.get(),2));check(w.work(),"install");
            check(w.getItem(0).isEmpty()&&w.getItem(1).getCount()==1,"one gun and one sight spent");
            var fitted=w.removeItemNoUpdate(4);retained(fitted,17,700);check(Attachments.redDot(fitted)&&!Attachments.magnified(fitted),"reflex is not telescopic");
            w.setItem(0,fitted);check(!w.removeOptic(),"occupied return slot blocks detach");w.removeItemNoUpdate(1);
            check(w.removeOptic(),"detach");retained(w.getItem(4),17,700);check(!w.getItem(4).has(Firearms.OPTIC.get())&&w.getItem(1).is(Firearms.RED_DOT.get()),"correct part returned and component removed");
            check(!w.removeOptic(),"repeat cannot duplicate");h.succeed();
        });
        tests.put("optics_incompatible_and_unknown_fail_closed",h->{
            var w=bench();var carbine=legacyGun();var rifle=new ItemStack(Firearms.KAR98K.get());
            check(!Attachments.accepts(carbine,new ItemStack(Firearms.SCOPE.get()))&&!Attachments.accepts(rifle,new ItemStack(Firearms.RED_DOT.get())),"wrong gun type rejected");
            carbine.set(Firearms.OPTIC.get(),"other:future_optic");w.setItem(0,carbine);w.setItem(1,new ItemStack(Firearms.RED_DOT.get()));
            check(!w.work()&&w.getItem(0)==carbine&&w.getItem(1).getCount()==1,"unknown existing socket never overwritten");w.removeItemNoUpdate(1);
            check(!w.removeOptic()&&Attachments.optic(carbine)==null,"unknown ID cannot create a known optic");
            carbine.set(Firearms.OPTIC.get(),Attachments.FOUR_X.id());check(Attachments.optic(carbine)==null,"incompatible saved ID not rendered as valid");
            rifle.set(Firearms.OPTIC.get(),Attachments.FOUR_X.id());check(Attachments.optic(rifle)==Attachments.FOUR_X&&Attachments.magnified(rifle),"old 4x still recognized");h.succeed();
        });
        tests.put("red_dot_assembly_blockers_atomic",h->{
            var w=bench();w.setItem(0,legacyGun());w.setItem(1,new ItemStack(Firearms.RED_DOT.get()));w.setItem(4,new ItemStack(Items.DIAMOND));
            check(!w.work()&&w.getItem(1).getCount()==1&&!w.getItem(0).has(Firearms.OPTIC.get()),"blocked output consumes nothing");w.removeItemNoUpdate(4);w.setItem(2,new ItemStack(Items.FLINT));
            check(!w.work()&&w.getItem(1).getCount()==1,"extra ingredients rejected");w.removeItemNoUpdate(2);check(w.work(),"clean inputs install");
            w.setItem(0,w.removeItemNoUpdate(4));w.setItem(1,new ItemStack(Firearms.RED_DOT.get()));check(!w.work()&&w.getItem(1).getCount()==1,"already fitted cannot consume another sight");h.succeed();
        });
        tests.put("red_dot_repair_save_fire_reload",h->{
            var w=bench();var gun=legacyGun();gun.set(Firearms.OPTIC.get(),Attachments.RED_DOT.id());w.setItem(0,gun);w.setItem(1,new ItemStack(Firearms.REPAIR_KIT.get()));check(w.work(),"repair fitted gun");
            var fixed=w.removeItemNoUpdate(4);retained(fixed,17,200);
            var ops=h.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
            fixed=ItemStack.CODEC.parse(ops,ItemStack.CODEC.encodeStart(ops,fixed).getOrThrow()).getOrThrow();
            check(Attachments.redDot(fixed),"optic saved");var p=player(h);p.setItemInHand(InteractionHand.MAIN_HAND,fixed);
            check(GunService.fire(p,true),"shoot fitted gun");retained(p.getMainHandItem(),16,201);
            p.getInventory().setItem(1,Firearms.magazine(30));check(!GunService.reload(p),"shot cooldown still prevents instant reload");advance(p,GunService.INTERVAL);
            check(GunService.reload(p),"reload fitted gun");advance(p,GunService.RELOAD_TICKS);
            retained(p.getMainHandItem(),30,201);check(Attachments.redDot(p.getMainHandItem())&&Firearms.rounds(p.getInventory().getItem(1))==16,"scope and old partial magazine survive atomic exchange");h.succeed();
        });
    }
}
