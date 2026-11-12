package dev.firearms;
import net.minecraft.world.item.*;
/** Wear is persistent but never destroys the gun or its loaded magazine. */
public final class CarbineItem extends Item {
    public static final int LIFE=2000,REPAIR=500;
    public CarbineItem(Properties p){super(p.stacksTo(1));}
    public static int wear(ItemStack s){return Math.clamp(s.getOrDefault(Firearms.WEAR.get(),0),0,LIFE);}
    public static boolean worn(ItemStack s){return wear(s)>=LIFE;}
    @Override public boolean isBarVisible(ItemStack s){return wear(s)>0;}
    @Override public int getBarWidth(ItemStack s){return Math.round(13f*(LIFE-wear(s))/LIFE);}
    @Override public int getBarColor(ItemStack s){return worn(s)?0xd65d4a:0x78b88c;}
}
