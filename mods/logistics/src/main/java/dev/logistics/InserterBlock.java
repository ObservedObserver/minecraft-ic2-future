package dev.logistics;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

public final class InserterBlock extends BaseEntityBlock {
    public final Tier tier;
    public InserterBlock(Properties p,Tier t){super(p);tier=t;registerDefaultState(stateDefinition.any().setValue(ConveyorBlock.FACING,Direction.NORTH));}
    protected MapCodec<? extends BaseEntityBlock> codec(){return MapCodec.unit(this);}
    protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(ConveyorBlock.FACING);}
    protected RenderShape getRenderShape(BlockState s){return RenderShape.MODEL;}
    protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){return Block.box(4,0,0,12,10,12);}
    public BlockState getStateForPlacement(BlockPlaceContext c){return defaultBlockState().setValue(ConveyorBlock.FACING,c.getHorizontalDirection());}
    public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new InserterEntity(p,s);}
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l,BlockState s,BlockEntityType<T> t){return l.isClientSide()?null:createTickerHelper(t,Logistics.INSERTER_ENTITY.get(),(world,pos,state,b)->LogisticsNetwork.enqueue(b));}
    protected InteractionResult useItemOn(ItemStack stack,BlockState s,Level l,BlockPos p,Player player,InteractionHand hand,BlockHitResult hit){
        if((stack.getItem() instanceof BlockItem && !player.isShiftKeyDown()) || stack.is(Logistics.CONFIGURATOR.get())||stack.is(Logistics.PLANNER.get()))return InteractionResult.PASS;
        if(!player.mayBuild()||!l.mayInteract(player,p))return InteractionResult.FAIL;
        if(!l.isClientSide()&&l.getBlockEntity(p) instanceof InserterEntity b){b.filter=stack.copyWithCount(1);b.changed();player.sendOverlayMessage(Component.translatable("message.logistics.filter",stack.getHoverName()));}
        return InteractionResult.SUCCESS;
    }
    protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos p,Player player,BlockHitResult hit){
        if(!player.mayBuild()||!l.mayInteract(player,p))return InteractionResult.FAIL;
        if(!l.isClientSide()&&l.getBlockEntity(p) instanceof InserterEntity b){
            if(player.isShiftKeyDown()){b.reverse();player.sendOverlayMessage(Component.translatable("message.logistics.reversed"));}
            else {b.filter=ItemStack.EMPTY;b.changed();player.sendOverlayMessage(Component.translatable("message.logistics.filter_clear"));}
        }return InteractionResult.SUCCESS;
    }
}
