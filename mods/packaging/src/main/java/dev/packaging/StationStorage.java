package dev.packaging;

import java.util.Arrays;
import java.util.Objects;
import net.minecraft.core.Direction;
import net.minecraft.world.item.*;
import net.minecraft.world.level.storage.*;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.*;

/** Three ordinary stack slots and one bounded, single-item bulk buffer. One journal owns all four. */
public final class StationStorage extends SnapshotJournal<StationStorage.State> implements ResourceHandler<ItemResource> {
    public static final int INPUT=0, SHELL=1, OUTPUT=2, BUFFER=3;
    public record State(ItemResource[] resources, int[] amounts) {}
    private ItemResource[] resources={ItemResource.EMPTY,ItemResource.EMPTY,ItemResource.EMPTY,ItemResource.EMPTY};
    private int[] amounts=new int[4];
    private final StationEntity owner;
    public StationStorage(StationEntity owner){this.owner=owner;}
    public int size(){return 4;}
    public ItemResource getResource(int index){Objects.checkIndex(index,4);return resources[index];}
    public long getAmountAsLong(int index){Objects.checkIndex(index,4);return amounts[index];}
    public int amount(int index){return (int)getAmountAsLong(index);}
    public ItemStack stack(int index){return getResource(index).toStack(amount(index));}
    public long getCapacityAsLong(int index, ItemResource resource){
        Objects.checkIndex(index,4);
        int stack=resource.isEmpty()?64:Math.min(64,resource.getMaxStackSize());
        return index==BUFFER?16*stack:stack;
    }
    public boolean isValid(int index,ItemResource resource){
        Objects.checkIndex(index,4);if(resource.isEmpty())return false;
        var stack=resource.toStack();
        if(index==SHELL)return !owner.unpacking && (stack.is(Packaging.EMPTY_WOOD.get())||stack.is(Packaging.EMPTY_IRON.get()));
        if(index==INPUT && owner.unpacking)return stack.getItem() instanceof SealedCrateItem crate && stack.has(Packaging.CARGO.get()) && stack.get(Packaging.CARGO.get()).valid(crate.tier);
        if(index==OUTPUT && !owner.unpacking)return stack.getItem() instanceof SealedCrateItem;
        if(!Packing.allowed(stack))return false;
        // All unsealed input belongs to one batch, including the normal input slot.
        if(!owner.unpacking && (index==INPUT || index==BUFFER)){
            int other=index==INPUT?BUFFER:INPUT;
            return amounts[other]==0 || resources[other].equals(resource);
        }
        return true;
    }
    public int insert(int index,ItemResource resource,int amount,TransactionContext tx){
        if(amount<0)throw new IllegalArgumentException("Negative amount");
        if(amount==0||!isValid(index,resource)||amounts[index]>0&&!resources[index].equals(resource))return 0;
        int accepted=Math.min(amount,(int)getCapacityAsLong(index,resource)-amounts[index]);
        if(accepted<=0)return 0;
        updateSnapshots(tx);resources[index]=resource;amounts[index]+=accepted;return accepted;
    }
    public int extract(int index,ItemResource resource,int amount,TransactionContext tx){
        Objects.checkIndex(index,4);if(amount<0)throw new IllegalArgumentException("Negative amount");
        if(amount==0||resource.isEmpty()||!resources[index].equals(resource))return 0;
        int taken=Math.min(amount,amounts[index]);if(taken==0)return 0;
        updateSnapshots(tx);amounts[index]-=taken;if(amounts[index]==0)resources[index]=ItemResource.EMPTY;return taken;
    }
    /** Only the physical stack slots are directly editable by a normal menu slot. */
    public void setStack(int index,ItemResource resource,int amount){
        Objects.checkIndex(index,3);
        if(amount<0||amount>getCapacityAsLong(index,resource))throw new IllegalArgumentException("Invalid slot amount");
        if(amount>0 && index!=OUTPUT && !isValid(index,resource))return;
        try(var tx=Transaction.openRoot()){
            updateSnapshots(tx);resources[index]=amount==0?ItemResource.EMPTY:resource;amounts[index]=amount;tx.commit();
        }
    }
    protected State createSnapshot(){return new State(resources.clone(),amounts.clone());}
    protected void revertToSnapshot(State state){resources=state.resources.clone();amounts=state.amounts.clone();}
    protected void onRootCommit(State before){if(!Arrays.equals(before.resources,resources)||!Arrays.equals(before.amounts,amounts))owner.contentsChanged();}
    public ResourceHandler<ItemResource> port(Direction side){
        int[] slots=side==null?(owner.unpacking?new int[]{INPUT,OUTPUT}:new int[]{INPUT,SHELL,OUTPUT}):side==Direction.DOWN?new int[]{OUTPUT}:side==Direction.UP||owner.unpacking?new int[]{INPUT}:new int[]{SHELL};
        return new ResourceHandler<>(){
            private int slot(int index){return slots[Objects.checkIndex(index,slots.length)];}
            public int size(){return slots.length;}
            public ItemResource getResource(int index){return StationStorage.this.getResource(slot(index));}
            public long getAmountAsLong(int index){return StationStorage.this.getAmountAsLong(slot(index));}
            public long getCapacityAsLong(int index,ItemResource r){return StationStorage.this.getCapacityAsLong(slot(index),r);}
            public boolean isValid(int index,ItemResource r){return slot(index)!=OUTPUT && StationStorage.this.isValid(slot(index),r);}
            public int insert(int index,ItemResource r,int n,TransactionContext tx){return slot(index)==OUTPUT?0:StationStorage.this.insert(slot(index),r,n,tx);}
            public int extract(int index,ItemResource r,int n,TransactionContext tx){return slot(index)==OUTPUT?StationStorage.this.extract(slot(index),r,n,tx):0;}
        };
    }
    public void save(ValueOutput out){
        for(int i=0;i<4;i++)if(amounts[i]>0)out.store("slot"+i,Cargo.CODEC,new Cargo(ItemStackTemplate.fromNonEmptyStack(resources[i].toStack(),1),amounts[i]));
    }
    public void load(ValueInput in){
        for(int i=0;i<4;i++){
            var value=in.read("slot"+i,Cargo.CODEC);
            resources[i]=value.map(c->ItemResource.of(c.sample())).orElse(ItemResource.EMPTY);
            amounts[i]=value.map(Cargo::count).orElse(0);
        }
    }
}
