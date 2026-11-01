package dev.logistics;

import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.*;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.item.ItemResource;

public final class InserterEntity extends BlockEntity {
    public BlockPos source,target;
    public Direction sourceFace,targetFace;
    public ItemStack filter=ItemStack.EMPTY;
    public int cooldown;
    public long lastTransfer=-100;
    public InserterEntity(BlockPos p,BlockState s){super(Logistics.INSERTER_ENTITY.get(),p,s);defaults();}
    public void defaults(){var d=getBlockState().getValue(ConveyorBlock.FACING);source=worldPosition.relative(d.getOpposite());target=worldPosition.relative(d);sourceFace=d;targetFace=d.getOpposite();}
    public void reverse(){var p=source;source=target;target=p;var d=sourceFace;sourceFace=targetFace;targetFace=d;changed();}
    public int period(){return ((InserterBlock)getBlockState().getBlock()).tier.inserterTicks();}
    public static boolean within(BlockPos arm,BlockPos end){return !arm.equals(end)&&Math.abs(arm.getX()-end.getX())+Math.abs(arm.getY()-end.getY())+Math.abs(arm.getZ()-end.getZ())<=2;}
    public void transfer(){
        if(!(level instanceof ServerLevel server)||!within(worldPosition,source)||!within(worldPosition,target)||source.equals(target)||server.hasNeighborSignal(worldPosition))return;
        if(!server.hasChunkAt(source)||!server.hasChunkAt(target)||!server.shouldTickBlocksAt(ChunkPos.pack(source))||!server.shouldTickBlocksAt(ChunkPos.pack(target)))return;
        var from=server.getCapability(Capabilities.Item.BLOCK,source,sourceFace);
        var to=server.getCapability(Capabilities.Item.BLOCK,target,targetFace);
        if(from!=null&&to!=null&&ResourceHandlerUtil.move(from,to,r->filter.isEmpty()||r.equals(ItemResource.of(filter)),1,null)>0){lastTransfer=server.getGameTime();changed();}
    }
    public void changed(){setChanged();if(level!=null&&!level.isClientSide())level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),Block.UPDATE_CLIENTS);}
    protected void saveAdditional(ValueOutput out){super.saveAdditional(out);out.store("source",BlockPos.CODEC,source);out.store("target",BlockPos.CODEC,target);out.putString("sourceFace",sourceFace.getSerializedName());out.putString("targetFace",targetFace.getSerializedName());out.store("filter",ItemStack.OPTIONAL_CODEC,filter);out.putInt("cooldown",cooldown);out.putLong("lastTransfer",lastTransfer);}
    protected void loadAdditional(ValueInput in){super.loadAdditional(in);defaults();source=in.read("source",BlockPos.CODEC).orElse(source);target=in.read("target",BlockPos.CODEC).orElse(target);sourceFace=Direction.byName(in.getStringOr("sourceFace",sourceFace.getSerializedName()));targetFace=Direction.byName(in.getStringOr("targetFace",targetFace.getSerializedName()));if(sourceFace==null)sourceFace=Direction.UP;if(targetFace==null)targetFace=Direction.UP;filter=in.read("filter",ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);cooldown=Math.max(0,in.getIntOr("cooldown",0));lastTransfer=in.getLongOr("lastTransfer",-100);}
    public CompoundTag getUpdateTag(HolderLookup.Provider r){return saveWithoutMetadata(r);}
    public ClientboundBlockEntityDataPacket getUpdatePacket(){return ClientboundBlockEntityDataPacket.create(this);}
}
