package dev.firearms;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
public final class WorkshopMenu extends AbstractContainerMenu {
    public final boolean loader;
    private final WorkshopEntity station;
    private final BlockPos pos;
    public final ContainerData data=new SimpleContainerData(1);
    public WorkshopMenu(int id,Inventory inv,RegistryFriendlyByteBuf b){this(id,inv,b.readBlockPos(),b.readBoolean(),null);}
    public WorkshopMenu(int id,Inventory inv,BlockPos pos,boolean loader,WorkshopEntity station){
        super(Firearms.WORKSHOP_MENU.get(),id);this.loader=loader;this.station=station;this.pos=pos.immutable();
        Container c=station==null?new SimpleContainer(5):station;
        for(int j=0;j<5;j++){
            final int i=j;int x=loader?(i==0?28:i==1?78:164):16+i*40;
            addSlot(new Slot(c,i,x,57){@Override public boolean mayPlace(ItemStack s){return WorkshopEntity.accepts(loader,i,s);}@Override public boolean isActive(){return !loader||i<2||i==4;}});
        }
        addStandardInventorySlots(inv,26,140);addDataSlots(data);
    }
    public static void open(Player p,WorkshopEntity e){if(p instanceof ServerPlayer s)s.openMenu(new SimpleMenuProvider((id,inv,player)->new WorkshopMenu(id,inv,e.getBlockPos(),e.loader,e),e.getDisplayName()),b->{b.writeBlockPos(e.getBlockPos());b.writeBoolean(e.loader);});}
    @Override public boolean stillValid(Player p){return p.level().isClientSide()||station!=null&&!station.isRemoved()&&p.isAlive()&&p.mayBuild()&&p.level().getBlockEntity(pos)==station&&p.level().mayInteract(p,pos)&&p.isWithinBlockInteractionRange(pos,0);}
    @Override public void broadcastChanges(){if(station!=null)data.set(0,station.progress);super.broadcastChanges();}
    @Override public boolean clickMenuButton(Player p,int action){if((action!=0&&action!=1)||station==null||!stillValid(p))return false;boolean ok=action==1?station.removeOptic():station.work();broadcastChanges();return ok;}
    @Override public ItemStack quickMoveStack(Player p,int i){
        if(!stillValid(p)||i<0||i>=41)return ItemStack.EMPTY;
        var slot=slots.get(i);if(!slot.isActive()||!slot.hasItem())return ItemStack.EMPTY;
        var s=slot.getItem();var old=s.copy();
        if(i<5){if(!moveItemStackTo(s,5,41,true))return ItemStack.EMPTY;}
        else{boolean moved=false;for(int j=0;j<4;j++)if(slots.get(j).isActive()&&slots.get(j).mayPlace(s)&&moveItemStackTo(s,j,j+1,false)){moved=true;break;}if(!moved)return ItemStack.EMPTY;}
        if(s.isEmpty())slot.setByPlayer(ItemStack.EMPTY);else slot.setChanged();slot.onTake(p,s);return old;
    }
}
