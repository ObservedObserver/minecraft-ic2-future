package dev.firearms;
import net.minecraft.world.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
public final class MagazineItem extends Item {
    public static final int LOAD_TICKS=12;
    public MagazineItem(Properties p) { super(p); }
    @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if(hand!=InteractionHand.MAIN_HAND || Firearms.rounds(player.getItemInHand(hand)) >= 30 || !hasAmmo(player)) return InteractionResult.FAIL;
        player.startUsingItem(hand); return InteractionResult.CONSUME;
    }
    @Override public int getUseDuration(ItemStack s, LivingEntity e) { return 72000; }
    @Override public ItemUseAnimation getUseAnimation(ItemStack s) { return ItemUseAnimation.NONE; }
    @Override public void onUseTick(Level level, LivingEntity e, ItemStack s, int left) {
        if(!level.isClientSide() && e instanceof Player p && (p.containerMenu!=p.inventoryMenu||p.getMainHandItem()!=s)){p.stopUsingItem();return;}
        if(!level.isClientSide() && e instanceof Player p && 72000-left>0 && (72000-left)%LOAD_TICKS==0 && p.getMainHandItem()==s && p.containerMenu==p.inventoryMenu) {
            if(!loadOne(p,s)) p.stopUsingItem();
            else {level.playSound(null,p.blockPosition(),Firearms.LOAD.get(),net.minecraft.sounds.SoundSource.PLAYERS,.35f,1);if(Firearms.rounds(s)>=30||!hasAmmo(p))p.stopUsingItem();}
        }
    }
    private static boolean hasAmmo(Player p){for(int i=0;i<36;i++)if(p.getInventory().getItem(i).is(Firearms.AMMO.get()))return true;return false;}
    public static boolean loadOne(Player p, ItemStack mag) {
        if(!mag.is(Firearms.MAGAZINE.get()) || Firearms.rounds(mag)>=30) return false;
        for(int i=0;i<36;i++) {
            ItemStack ammo=p.getInventory().getItem(i);
            if(ammo.is(Firearms.AMMO.get())) { ammo.shrink(1); mag.set(Firearms.ROUNDS.get(),Firearms.rounds(mag)+1); p.getInventory().setChanged(); return true; }
        }
        return false;
    }
    @Override public boolean isBarVisible(ItemStack s) {return true;}
    @Override public int getBarWidth(ItemStack s) {return Math.round(13f*Firearms.rounds(s)/30);}
    @Override public int getBarColor(ItemStack s) {return 0xe3bc76;}
}
