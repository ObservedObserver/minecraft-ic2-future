package dev.firearms;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.*;
/** Five physical slots, one atomic completion; no virtual inventory or free ammunition. */
public final class WorkshopEntity extends BaseContainerBlockEntity implements WorldlyContainer {
    public static final int OUTPUT=4, CYCLE=10;
    public final boolean loader;
    private NonNullList<ItemStack> items=NonNullList.withSize(5,ItemStack.EMPTY);
    public int progress;
    public WorkshopEntity(BlockPos p,BlockState s){super(Firearms.WORKSHOP_ENTITY.get(),p,s);loader=((WorkshopBlock)s.getBlock()).loader;}
    @Override public int getContainerSize(){return 5;}
    @Override protected NonNullList<ItemStack> getItems(){return items;}
    @Override protected void setItems(NonNullList<ItemStack> v){items=v;}
    @Override protected Component getDefaultName(){return Component.translatable(loader?"block.firearms.magazine_loader":"block.firearms.gunsmith_bench");}
    @Override protected AbstractContainerMenu createMenu(int id,Inventory inv){return new WorkshopMenu(id,inv,getBlockPos(),loader,this);}
    @Override public boolean canPlaceItem(int slot,ItemStack s){return accepts(loader,slot,s);}
    public static boolean accepts(boolean loader,int slot,ItemStack s){
        if(loader)return slot==0?Ammunition.cartridge(s)!=null:slot==1&&Ammunition.magazine(s)!=null;
        return switch(slot){case 0->s.is(Firearms.RECEIVER.get())||s.is(Firearms.BOLT_RECEIVER.get())||GunDefinitions.isGun(s);case 1->s.is(Firearms.BARREL.get())||s.is(Firearms.REPAIR_KIT.get())||Attachments.part(s)!=null;case 2->s.is(Firearms.FURNITURE.get())||s.is(Firearms.WOOD_STOCK.get());case 3->s.is(Items.FLINT);default->false;};
    }
    @Override public int[] getSlotsForFace(Direction d){return !loader?new int[0]:d==Direction.DOWN?new int[]{OUTPUT}:d==Direction.UP?new int[]{0}:d==null?new int[]{0,1,OUTPUT}:new int[]{1};}
    @Override public boolean canPlaceItemThroughFace(int i,ItemStack s,Direction d){return loader&&i!=OUTPUT&&accepts(true,i,s);}
    @Override public boolean canTakeItemThroughFace(int i,ItemStack s,Direction d){return loader&&i==OUTPUT;}
    public boolean canLoad(boolean partial){
        var mag=getItem(1);if(!loader||!getItem(OUTPUT).isEmpty()||Ammunition.magazine(mag)==null)return false;
        int missing=Ammunition.magazineCapacity(mag)-Firearms.rounds(mag);
        return missing==0||Ammunition.canLoad(mag,getItem(0))&&getItem(0).getCount()>=(partial?1:missing);
    }
    public boolean load(boolean partial){
        if(!canLoad(partial))return false;
        var mag=getItem(1).copyWithCount(1);int n=Math.min(Ammunition.magazineCapacity(mag)-Firearms.rounds(mag),getItem(0).getCount());
        mag.set(Firearms.ROUNDS.get(),Firearms.rounds(mag)+n);
        getItem(0).shrink(n);getItem(1).shrink(1);items.set(OUTPUT,mag);progress=0;setChanged();return true;
    }
    public void tick(){
        if(level==null||level.isClientSide()||!loader)return;
        if(!(canLoad(false)||Ammunition.magazineCapacity(getItem(1))>64&&canLoad(true))){if(progress!=0){progress=0;setChanged();}return;}
        if(++progress>=CYCLE){
            if(canLoad(false))load(false);
            else {var mag=getItem(1);int n=Math.min(Ammunition.magazineCapacity(mag)-Firearms.rounds(mag),getItem(0).getCount());mag.set(Firearms.ROUNDS.get(),Firearms.rounds(mag)+n);getItem(0).shrink(n);progress=0;setChanged();}
        }else setChanged();
    }
    public boolean work(){
        if(loader)return load(true);
        if(!getItem(OUTPUT).isEmpty())return false;
        ItemStack result;
        if(GunDefinitions.isGun(getItem(0))&&getItem(1).is(Firearms.REPAIR_KIT.get())&&getItem(2).isEmpty()&&getItem(3).isEmpty()&&CarbineItem.wear(getItem(0))>0){
            result=getItem(0).copyWithCount(1);result.set(Firearms.WEAR.get(),Math.max(0,CarbineItem.wear(result)-CarbineItem.REPAIR));
        }else if(getItem(0).is(Firearms.RECEIVER.get())&&getItem(1).is(Firearms.BARREL.get())&&getItem(2).is(Firearms.FURNITURE.get())&&getItem(3).is(Items.FLINT)){
            result=new ItemStack(Firearms.CARBINE.get());getItem(2).shrink(1);getItem(3).shrink(1);
        }else if(getItem(0).is(Firearms.BOLT_RECEIVER.get())&&getItem(1).is(Firearms.BARREL.get())&&getItem(2).is(Firearms.WOOD_STOCK.get())&&getItem(3).is(Items.FLINT)){
            result=new ItemStack(Firearms.KAR98K.get());getItem(2).shrink(1);getItem(3).shrink(1);
        }else if(Attachments.accepts(getItem(0),getItem(1))&&getItem(2).isEmpty()&&getItem(3).isEmpty()){
            result=getItem(0).copyWithCount(1);result.set(Firearms.OPTIC.get(),Attachments.part(getItem(1)).id());
        }else return false;
        getItem(0).shrink(1);getItem(1).shrink(1);items.set(OUTPUT,result);setChanged();return true;
    }
    public boolean removeOptic(){
        if(loader||!getItem(OUTPUT).isEmpty()||!getItem(1).isEmpty()||!getItem(2).isEmpty()||!getItem(3).isEmpty()||Attachments.optic(getItem(0))==null)return false;
        var gun=getItem(0).copyWithCount(1);var part=Attachments.item(Attachments.optic(gun));
        gun.remove(Firearms.OPTIC.get());getItem(0).shrink(1);items.set(OUTPUT,gun);items.set(1,new ItemStack(part));setChanged();return true;
    }
    @Override protected void saveAdditional(ValueOutput o){super.saveAdditional(o);ContainerHelper.saveAllItems(o,items);o.putInt("Progress",progress);}
    @Override protected void loadAdditional(ValueInput i){super.loadAdditional(i);items=NonNullList.withSize(5,ItemStack.EMPTY);ContainerHelper.loadAllItems(i,items);progress=Math.clamp(i.getIntOr("Progress",0),0,CYCLE-1);}
    @Override public void preRemoveSideEffects(BlockPos pos,BlockState state){
        if(level!=null&&!level.isClientSide()){for(var s:items)if(!s.isEmpty())Block.popResource(level,pos,s.copy());items.clear();}
        super.preRemoveSideEffects(pos,state);
    }
}
