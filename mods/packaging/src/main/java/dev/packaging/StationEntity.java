package dev.packaging;

import static dev.packaging.StationStorage.*;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.*;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

public final class StationEntity extends BlockEntity {
    public final boolean unpacking;
    public final StationStorage storage=new StationStorage(this);
    private int lastSignal=-1;
    public StationEntity(BlockPos pos,BlockState state){super(Packaging.STATION_ENTITY.get(),pos,state);unpacking=((StationBlock)state.getBlock()).unpacking;}
    public Tier tier(){return storage.getResource(SHELL).is(Packaging.EMPTY_IRON.get())?Tier.IRON:Tier.WOOD;}
    public int target(){
        var r=storage.getResource(BUFFER);if(r.isEmpty())r=storage.getResource(unpacking?OUTPUT:INPUT);
        return (unpacking||storage.amount(SHELL)==0?16:tier().stacks)*(r.isEmpty()?64:Math.min(64,r.getMaxStackSize()));
    }
    public int buffered(){return storage.amount(BUFFER)+(unpacking?storage.amount(OUTPUT):storage.amount(INPUT));}
    public int signal(){
        int count=buffered();if(count==0)return 0;
        var r=storage.getResource(BUFFER);if(r.isEmpty())r=storage.getResource(unpacking?OUTPUT:INPUT);
        int maximum=unpacking?16*Math.min(64,r.getMaxStackSize()):target();
        return Math.min(15,1+14*count/Math.max(1,maximum));
    }
    public int status(){
        if(unpacking){
            if(storage.amount(OUTPUT)>0&&storage.amount(OUTPUT)>=storage.getCapacityAsLong(OUTPUT,storage.getResource(OUTPUT)))return 3;
            return buffered()>0?4:storage.amount(INPUT)>0?5:0;
        }
        if(storage.amount(OUTPUT)>0)return 3;
        if(storage.amount(SHELL)==0)return 1;
        return buffered()==0?0:2;
    }
    public void tick(){
        if(level==null||level.isClientSide()||isRemoved())return;
        if(unpacking)unpackTick();else{
            collectInput();
            seal(false);
        }
    }
    public void collectInput(){
        if(unpacking)return;
        try(var tx=Transaction.openRoot()){
            var r=storage.getResource(INPUT);int n=storage.insert(BUFFER,r,storage.amount(INPUT),tx);
            if(n>0){storage.extract(INPUT,r,n,tx);tx.commit();}
        }
    }
    /** Full batches are automatic; a player's explicit tail action may seal less. */
    public boolean seal(boolean tail){
        if(unpacking||storage.amount(SHELL)==0||storage.amount(OUTPUT)>0)return false;
        int count=Math.min(storage.amount(BUFFER),target());
        if(count==0||!tail&&count<target())return false;
        var r=storage.getResource(BUFFER);if(!Packing.allowed(r.toStack()))return false;
        var result=new Cargo(ItemStackTemplate.fromNonEmptyStack(r.toStack(),1),count).sealed(tier());
        try(var tx=Transaction.openRoot()){
            if(storage.insert(OUTPUT,ItemResource.of(result),1,tx)!=1)return false;
            if(storage.extract(BUFFER,r,count,tx)!=count||storage.extract(SHELL,storage.getResource(SHELL),1,tx)!=1)return false;
            tx.commit();return true;
        }
    }
    private void unpackTick(){
        // A new shell is consumed only after all loose items of the prior crate left the machine.
        if(storage.amount(BUFFER)==0&&storage.amount(OUTPUT)==0&&storage.amount(INPUT)>0){
            ItemStack input=storage.stack(INPUT);Cargo cargo=input.get(Packaging.CARGO.get());
            if(input.getItem() instanceof SealedCrateItem crate && cargo!=null && cargo.valid(crate.tier)){
                try(var tx=Transaction.openRoot()){
                    if(storage.insert(BUFFER,ItemResource.of(cargo.sample()),cargo.count(),tx)==cargo.count()
                        &&storage.extract(INPUT,ItemResource.of(input),1,tx)==1)tx.commit();
                }
            }
        }
        try(var tx=Transaction.openRoot()){
            var r=storage.getResource(BUFFER);int n=storage.insert(OUTPUT,r,storage.amount(BUFFER),tx);
            if(n>0){storage.extract(BUFFER,r,n,tx);tx.commit();}
        }
    }
    public boolean reclaim(Player player){
        if(unpacking)return false;
        var plan=Packing.snapshot(player.getInventory());
        for(int i:new int[]{INPUT,BUFFER})if(storage.amount(i)>0&&Packing.insert(plan,storage.getResource(i).toStack(),storage.amount(i))!=0)return false;
        try(var tx=Transaction.openRoot()){
            for(int i:new int[]{INPUT,BUFFER})storage.extract(i,storage.getResource(i),storage.amount(i),tx);
            tx.commit();
        }
        Packing.commit(player.getInventory(),plan);return true;
    }
    public void contentsChanged(){
        setChanged();
        if(level!=null&&!level.isClientSide()&&!isRemoved()){
            int signal=signal();if(signal!=lastSignal){lastSignal=signal;level.updateNeighbourForOutputSignal(worldPosition,getBlockState().getBlock());}
        }
    }
    protected void saveAdditional(ValueOutput out){super.saveAdditional(out);storage.save(out);}
    protected void loadAdditional(ValueInput in){super.loadAdditional(in);storage.load(in);lastSignal=-1;}
    public CompoundTag getUpdateTag(HolderLookup.Provider r){return saveWithoutMetadata(r);}
    public ClientboundBlockEntityDataPacket getUpdatePacket(){return ClientboundBlockEntityDataPacket.create(this);}
    public void preRemoveSideEffects(BlockPos pos,BlockState state){
        if(level!=null&&!level.isClientSide())for(int i=0;i<4;i++){
            var r=storage.getResource(i);int remaining=storage.amount(i);
            while(remaining>0){int n=Math.min(remaining,Math.min(64,r.getMaxStackSize()));Block.popResource(level,pos,r.toStack(n));remaining-=n;}
        }
        super.preRemoveSideEffects(pos,state);
    }
}
