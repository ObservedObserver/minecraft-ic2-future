package dev.firearms.test;
import dev.firearms.*;
import java.util.*;
import java.util.function.Consumer;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import static dev.firearms.test.CarbineTests.*;
final class AmmunitionTests {
    static ItemStack craft(GameTestHelper h,Item... ingredients){
        var grid=new ArrayList<ItemStack>();for(var item:ingredients)grid.add(new ItemStack(item));while(grid.size()<9)grid.add(ItemStack.EMPTY);
        var input=CraftingInput.of(3,3,grid);return h.getLevel().getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING,input,h.getLevel()).map(r->r.value().assemble(input)).orElse(ItemStack.EMPTY);
    }
    static void install(Map<String,Consumer<GameTestHelper>> cases){
        cases.put("ammunition_components_native_recipes",h->{
            var shells=craft(h,Items.COPPER_INGOT,Items.COPPER_INGOT);check(shells.is(Firearms.CASE.get())&&shells.getCount()==64,"two copper to 64 shells");
            var heads=craft(h,Items.COPPER_INGOT,Items.IRON_INGOT);check(heads.is(Firearms.PROJECTILE.get())&&heads.getCount()==32,"copper plus iron to 32 projectiles");
            var powder=craft(h,Items.GUNPOWDER);check(powder.is(Firearms.POWDER.get())&&powder.getCount()==32,"one gunpowder to 32 portions");
            var vanilla=craft(h,Items.COPPER_INGOT);check(vanilla.is(Items.COPPER_NUGGET)&&vanilla.getCount()==9,"vanilla copper nugget recipe remains unambiguous");h.succeed();});
        cases.put("ammunition_assembly_requires_exact_parts",h->{
            var result=craft(h,Firearms.CASE.get(),Firearms.PROJECTILE.get(),Firearms.POWDER.get());check(result.is(Firearms.AMMO.get())&&result.getCount()==1,"one of each makes one legacy-compatible round");
            check(craft(h,Items.COPPER_INGOT,Items.IRON_NUGGET,Items.GUNPOWDER).isEmpty(),"old raw-material shortcut removed");
            check(craft(h,Firearms.CASE.get(),Firearms.PROJECTILE.get()).isEmpty(),"no free powder");
            check(craft(h,Firearms.CASE.get(),Items.DIAMOND,Firearms.POWDER.get()).isEmpty(),"future projectile cannot silently become standard ammunition");h.succeed();});
        cases.put("ammunition_parts_cannot_feed_magazines",h->{
            var p=player(h);var m=Firearms.magazine(0);p.setItemInHand(InteractionHand.MAIN_HAND,m);
            for(var part:List.of(Firearms.CASE.get(),Firearms.PROJECTILE.get(),Firearms.POWDER.get())){p.getInventory().setItem(1,new ItemStack(part,32));check(!MagazineItem.loadOne(p,m)&&Firearms.rounds(m)==0&&p.getInventory().getItem(1).getCount()==32,"raw parts do not load or disappear");check(!WorkshopEntity.accepts(true,0,new ItemStack(part)),"automatic loader only accepts assembled ammunition");}
            p.getInventory().setItem(1,new ItemStack(Firearms.AMMO.get(),2));check(MagazineItem.loadOne(p,m)&&Firearms.rounds(m)==1&&p.getInventory().getItem(1).getCount()==1,"assembled ammunition follows existing loading path");h.succeed();});
    }
}
