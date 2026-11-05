package dev.packaging;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.item.*;

/** Ordinary physical slots; the bulk buffer is information, never a fake oversized stack. */
public final class StationMenu extends AbstractContainerMenu {
    public static final int FLUSH=0, RECLAIM=1;
    public final boolean unpacking;
    public final ContainerData data=new SimpleContainerData(4);
    public final Inventory inventory;
    public final SimpleContainer preview=new SimpleContainer(1);
    private final BlockPos pos;
    private final StationEntity station;
    private long feedbackUntil;
    public StationMenu(int id,Inventory inventory,RegistryFriendlyByteBuf buffer){this(id,inventory,buffer.readBlockPos(),buffer.readBoolean(),null);}
    public StationMenu(int id,Inventory inventory,BlockPos pos,boolean unpacking,StationEntity station){
        super(Packaging.STATION_MENU.get(),id);this.inventory=inventory;this.pos=pos.immutable();this.unpacking=unpacking;this.station=station;
        int[][] positions={{26,46},{26,80},{134,62}};
        var clientInventory=new SimpleContainer(3);
        for(int index=0;index<3;index++){
            final int i=index;
            if(station==null)addSlot(new Slot(clientInventory,i,positions[i][0],positions[i][1]){
                public boolean mayPlace(ItemStack stack){return i!=2 && (!unpacking||i!=1);}
                public boolean isActive(){return !unpacking||i!=1;}
            });
            else addSlot(new ResourceHandlerSlot(station.storage,station.storage::setStack,i,positions[i][0],positions[i][1]){
                public boolean mayPlace(ItemStack stack){return i!=2 && super.mayPlace(stack);}
                public boolean isActive(){return !unpacking||i!=1;}
            });
        }
        addStandardInventorySlots(inventory,8,152);
        addSlot(new Slot(preview,0,82,18){
            public boolean mayPlace(ItemStack stack){return false;}
            public boolean mayPickup(Player player){return false;}
        });
        addDataSlots(data);broadcastChanges();
    }
    public static void open(Player player,StationEntity station){
        if(player instanceof ServerPlayer server)server.openMenu(new SimpleMenuProvider((id,inv,p)->new StationMenu(id,inv,station.getBlockPos(),station.unpacking,station),Component.translatable(station.unpacking?"block.packaging.unpacking_station":"block.packaging.packing_station")),b->{b.writeBlockPos(station.getBlockPos());b.writeBoolean(station.unpacking);});
    }
    public boolean stillValid(Player player){
        if(inventory.player.level().isClientSide())return true;
        return player.isAlive()&&player.mayBuild()&&station!=null&&!station.isRemoved()&&player.level().hasChunkAt(pos)
            &&player.level().getBlockEntity(pos)==station&&player.level().mayInteract(player,pos)&&player.isWithinBlockInteractionRange(pos,0);
    }
    public void broadcastChanges(){
        if(station!=null){
            var sample=station.storage.getResource(StationStorage.BUFFER);
            if(sample.isEmpty())sample=station.storage.getResource(unpacking?StationStorage.OUTPUT:StationStorage.INPUT);
            preview.setItem(0,sample.toStack());
            data.set(0,station.buffered());data.set(1,station.target());
            data.set(2,inventory.player.level().getGameTime()<feedbackUntil?6:station.status());
            data.set(3,station.unpacking?station.buffered():station.storage.amount(StationStorage.OUTPUT));
        }
        super.broadcastChanges();
    }
    public boolean clickMenuButton(Player player,int action){
        if(station==null||unpacking||!stillValid(player))return false;
        feedbackUntil=0;boolean result;
        if(action==FLUSH){station.collectInput();result=station.seal(true);}
        else if(action==RECLAIM){result=station.reclaim(player);if(!result)feedbackUntil=player.level().getGameTime()+60;}
        else return false;
        broadcastChanges();return result;
    }
    public ItemStack quickMoveStack(Player player,int index){
        if(!stillValid(player)||index<0||index>=39)return ItemStack.EMPTY;
        Slot slot=slots.get(index);if(!slot.hasItem()||!slot.isActive())return ItemStack.EMPTY;
        ItemStack stack=slot.getItem(),original=stack.copy();
        if(index<3){if(!moveItemStackTo(stack,3,39,true))return ItemStack.EMPTY;}
        else{
            int target=!unpacking&&(stack.is(Packaging.EMPTY_WOOD.get())||stack.is(Packaging.EMPTY_IRON.get()))?1:0;
            if(!slots.get(target).mayPlace(stack)||!moveItemStackTo(stack,target,target+1,false))return ItemStack.EMPTY;
        }
        if(stack.isEmpty())slot.setByPlayer(ItemStack.EMPTY);else slot.setChanged();
        slot.onTake(player,stack);return original;
    }
}
