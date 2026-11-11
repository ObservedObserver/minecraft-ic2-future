package dev.firearms;
import net.minecraft.world.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
public final class MagazineItem extends Item {
    public MagazineItem(Properties p) { super(p); }
    @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if(Firearms.rounds(player.getItemInHand(hand)) >= 30) return InteractionResult.FAIL;
        player.startUsingItem(hand); return InteractionResult.CONSUME;
    }
    @Override public int getUseDuration(ItemStack s, LivingEntity e) { return 72000; }
    @Override public ItemUseAnimation getUseAnimation(ItemStack s) { return ItemUseAnimation.NONE; }
    @Override public void onUseTick(Level level, LivingEntity e, ItemStack s, int left) {
        if(!level.isClientSide() && e instanceof Player p && (72000-left)%4==0) {
            if(!loadOne(p,s)) p.stopUsingItem();
            else level.playSound(null,p.blockPosition(),Firearms.LOAD.get(),net.minecraft.sounds.SoundSource.PLAYERS,.35f,1);
        }
    }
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
