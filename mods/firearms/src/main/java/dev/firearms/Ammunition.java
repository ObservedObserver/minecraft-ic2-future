package dev.firearms;

import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** Fixed item definitions, not per-stack components: old stacks keep their identity and mergeability. */
public final class Ammunition {
    public static final Identifier CALIBER_556X45=Firearms.id("556x45");
    public static final Identifier CALIBER_792X57=Firearms.id("792x57");
    public static final CartridgeSpec STANDARD_792=new CartridgeSpec(CALIBER_792X57,Firearms.id("standard"));
    public static final String CALIBER_NAME_KEY="caliber.firearms.556x45";
    public static final Identifier STANDARD_PROJECTILE=Firearms.id("standard");
    public static final Identifier CARBINE_FAMILY=Firearms.id("carbine");
    public record CartridgeSpec(Identifier caliber,Identifier projectileKind) {}
    public record MagazineSpec(Identifier caliber,Identifier family,int capacity) {}
    public static final CartridgeSpec STANDARD_556=new CartridgeSpec(CALIBER_556X45,STANDARD_PROJECTILE);
    public static final MagazineSpec CARBINE_MAGAZINE=new MagazineSpec(CALIBER_556X45,CARBINE_FAMILY,30);

    public static final int BELT_CAPACITY = 150;
    private static final MagazineSpec BELT = new MagazineSpec(CALIBER_556X45, Firearms.id("belt"), BELT_CAPACITY);

    private Ammunition() {}

    /** Only complete, supported rounds can be loaded. Parts and unknown items fail closed. */
    public static CartridgeSpec cartridge(ItemStack stack) {
        return stack.is(Firearms.AMMO.get())?STANDARD_556:stack.is(Firearms.RIFLE_AMMO.get())?STANDARD_792:null;
    }

    public static MagazineSpec magazine(ItemStack stack) {
        if (stack.is(Firearms.AMMO_BELT.get())) return BELT;
        return stack.is(Firearms.MAGAZINE.get())?CARBINE_MAGAZINE:stack.is(Firearms.EXTENDED_MAGAZINE.get())?new MagazineSpec(CALIBER_556X45,CARBINE_FAMILY,45):stack.is(Firearms.DRUM_MAGAZINE.get())?new MagazineSpec(CALIBER_556X45,CARBINE_FAMILY,100):null;
    }

    public static int magazineCapacity(ItemStack stack) {
        var specification=magazine(stack);
        return specification==null?0:specification.capacity();
    }

    /** Powder is a shared crafting unit and deliberately has no caliber. */
    public static Identifier caliber(ItemStack stack) {
        if(stack.is(Firearms.RIFLE_AMMO.get())||stack.is(Firearms.RIFLE_CASE.get())||stack.is(Firearms.RIFLE_PROJECTILE.get())||GunDefinitions.isRifle(stack))return CALIBER_792X57;
        return stack.is(Firearms.AMMO.get())||stack.is(Firearms.CASE.get())
                ||stack.is(Firearms.PROJECTILE.get())||magazine(stack)!=null
                ||stack.is(Firearms.CARBINE.get())?CALIBER_556X45:null;
    }

    public static boolean canLoad(ItemStack magazine,ItemStack ammunition) {
        var holder=magazine(magazine);
        var round=cartridge(ammunition);
        return holder!=null&&round!=null&&holder.caliber().equals(round.caliber())
                &&round.projectileKind().equals(STANDARD_PROJECTILE);
    }

    /** Caliber compatibility alone does not make two physical magazine families interchangeable. */
    public static boolean canReload(ItemStack gun,ItemStack magazine) {
        var holder=magazine(magazine);
        return gun.is(Firearms.CARBINE.get())&&holder!=null
                &&holder.caliber().equals(CALIBER_556X45)&&holder.family().equals(CARBINE_FAMILY);
    }

    /** Legacy rounds-only stacks unambiguously contain standard 5.56 rounds; empty stacks contain none. */
    public static CartridgeSpec loadedCartridge(ItemStack stack) {
        if(GunDefinitions.isRifle(stack))return Firearms.rounds(stack)>0?STANDARD_792:null;
        return Firearms.rounds(stack)>0&&(magazine(stack)!=null||stack.is(Firearms.CARBINE.get()))?STANDARD_556:null;
    }
}
