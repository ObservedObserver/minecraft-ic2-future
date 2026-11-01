package dev.logistics;

import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.*;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.*;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

public final class ConveyorEntity extends BlockEntity {
    public final ItemStacksResourceHandler inventory=new ItemStacksResourceHandler(4){
        protected int getCapacity(int index,ItemResource resource){return 1;}
        public int insert(int index,ItemResource resource,int amount,TransactionContext tx){return index==0?super.insert(index,resource,amount,tx):0;}
        protected void onContentsChanged(int index,ItemStack previous){changed();}
    };
    public int clock;
    public ConveyorEntity(BlockPos p,BlockState s){super(Logistics.BELT_ENTITY.get(),p,s);}
    public Tier tier(){return ((ConveyorBlock)getBlockState().getBlock()).tier;}
    public Direction direction(){return getBlockState().getValue(ConveyorBlock.FACING);}
    public ConveyorBlock.Shape shape(){return getBlockState().getValue(ConveyorBlock.SHAPE);}
    public ResourceHandler<ItemResource> port(Direction side){return inventory;}
    public void changed(){setChanged();if(level!=null&&!level.isClientSide())level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),Block.UPDATE_CLIENTS);}
    protected void saveAdditional(ValueOutput out){super.saveAdditional(out);inventory.serialize(out);out.putInt("clock",clock);}
    protected void loadAdditional(ValueInput in){super.loadAdditional(in);inventory.deserialize(in);clock=Math.max(0,in.getIntOr("clock",0));}
    public CompoundTag getUpdateTag(HolderLookup.Provider r){return saveWithoutMetadata(r);}
    public ClientboundBlockEntityDataPacket getUpdatePacket(){return ClientboundBlockEntityDataPacket.create(this);}
    public void preRemoveSideEffects(BlockPos p,BlockState s){
        if(level!=null&&!level.isClientSide())for(var stack:inventory.copyToList())if(!stack.isEmpty())Block.popResource(level,p,stack);
        super.preRemoveSideEffects(p,s);
    }
}
