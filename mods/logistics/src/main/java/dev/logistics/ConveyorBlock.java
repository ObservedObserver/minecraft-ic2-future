package dev.logistics;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import net.minecraft.util.StringRepresentable;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

public final class ConveyorBlock extends BaseEntityBlock {
    public enum Shape implements StringRepresentable {
        STRAIGHT,LEFT,RIGHT,MERGE_LEFT,MERGE_RIGHT,MERGE_BOTH,ASCENDING,DESCENDING;
        public String getSerializedName(){return name().toLowerCase(java.util.Locale.ROOT);}
        public int inputHeight(){return this==DESCENDING?1:0;}
        public int outputHeight(){return this==ASCENDING?1:0;}
        public boolean slope(){return this==ASCENDING||this==DESCENDING;}
    }
    public static final EnumProperty<Direction> FACING=BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<Shape> SHAPE=EnumProperty.create("shape",Shape.class);
    public static final BooleanProperty RUNNING=BooleanProperty.create("running");
    public final Tier tier;
    public ConveyorBlock(Properties properties,Tier tier){super(properties);this.tier=tier;registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH).setValue(SHAPE,Shape.STRAIGHT).setValue(RUNNING,true));}
    protected MapCodec<? extends BaseEntityBlock> codec(){return MapCodec.unit(this);}
    protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(FACING,SHAPE,RUNNING);}
    public BlockState getStateForPlacement(BlockPlaceContext c){var below=c.getLevel().getBlockState(c.getClickedPos().below());if(below.getBlock() instanceof ConveyorBlock&&below.getValue(SHAPE).slope())return null;return defaultBlockState().setValue(FACING,c.getHorizontalDirection());}
    protected RenderShape getRenderShape(BlockState s){return RenderShape.MODEL;}
    protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){
        if(!s.getValue(SHAPE).slope())return Block.box(0,0,0,16,2.5,16);
        VoxelShape shape=Shapes.empty();
        for(int i=0;i<8;i++) {
            double height=s.getValue(SHAPE)==Shape.ASCENDING?18-i*2:4+i*2;
            VoxelShape piece=switch(s.getValue(FACING)) {
                case NORTH -> Block.box(0,Math.max(0,height-4),i*2,16,height,i*2+2);
                case SOUTH -> Block.box(0,Math.max(0,height-4),14-i*2,16,height,16-i*2);
                case EAST -> Block.box(14-i*2,Math.max(0,height-4),0,16-i*2,height,16);
                default -> Block.box(i*2,Math.max(0,height-4),0,i*2+2,height,16);
            };
            shape=Shapes.or(shape,piece);
        }
        return shape;
    }
    public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new ConveyorEntity(p,s);}
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l,BlockState s,BlockEntityType<T> t){return l.isClientSide()?null:createTickerHelper(t,Logistics.BELT_ENTITY.get(),(world,pos,state,b)->LogisticsNetwork.enqueue(b));}
    protected InteractionResult useItemOn(ItemStack stack,BlockState s,Level l,BlockPos p,Player player,InteractionHand hand,BlockHitResult hit){
        if(stack.getItem() instanceof BlockItem || stack.is(Logistics.CONFIGURATOR.get())||stack.is(Logistics.PLANNER.get()))return InteractionResult.PASS;
        if(!player.mayBuild()||!l.mayInteract(player,p))return InteractionResult.FAIL;
        if(!l.isClientSide()&&l.getBlockEntity(p) instanceof ConveyorEntity b){try(var tx=Transaction.openRoot()){if(b.inventory.insert(0,ItemResource.of(stack),1,tx)==1){tx.commit();if(!player.isCreative())stack.shrink(1);}}}
        return InteractionResult.SUCCESS;
    }
    protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos p,Player player,BlockHitResult hit){
        if(!player.mayBuild()||!l.mayInteract(player,p))return InteractionResult.FAIL;
        if(!l.isClientSide()&&l.getBlockEntity(p) instanceof ConveyorEntity b)for(int i=3;i>=0;i--){var r=b.inventory.getResource(i);if(!r.isEmpty()){try(var tx=Transaction.openRoot()){int n=b.inventory.extract(i,r,1,tx);if(n>0){tx.commit();if(!player.addItem(r.toStack(n)))net.minecraft.world.level.block.Block.popResource(l,p,r.toStack(n));}}break;}}
        return InteractionResult.SUCCESS;
    }
}
