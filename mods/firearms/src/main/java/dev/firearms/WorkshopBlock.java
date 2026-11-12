package dev.firearms;
import java.util.List;
import net.minecraft.core.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
public final class WorkshopBlock extends BaseEntityBlock {
    public static final EnumProperty<Direction> FACING=BlockStateProperties.HORIZONTAL_FACING;
    private static final VoxelShape[] BENCH_SHAPES=rotations(Shapes.or(box(0,0,0,16,10.5,16),box(1,10.5,12.3,9.2,13.2,15),box(11,10.5,10.15,14.6,13.4,14.7),box(2.5,10.5,5.1,13.6,11.95,8.2)));
    private static final VoxelShape[] LOADER_SHAPES=rotations(Shapes.or(box(0,0,0,16,8.3,16),box(2.5,8.3,11.5,4.5,14,14.2),box(11.5,8.3,11.5,13.5,14,14.2),box(2.5,14,11,13.5,15.6,14.7),box(4,14,3.5,12,16,11),box(5.5,12.5,8,10.5,14,10.8),box(6.5,8.3,7.4,9.5,13.6,12),box(13.1,8.3,6.4,14.5,13.6,8.3)));
    private static VoxelShape[] rotations(VoxelShape north){
        var result=new VoxelShape[]{north,Shapes.empty(),Shapes.empty(),Shapes.empty()};
        for(int i=1;i<4;i++){final var pieces=new java.util.ArrayList<VoxelShape>();result[i-1].forAllBoxes((x,y,z,X,Y,Z)->pieces.add(Shapes.box(1-Z,y,x,1-z,Y,X)));result[i]=Shapes.or(Shapes.empty(),pieces.toArray(VoxelShape[]::new));}
        return result;
    }
    public final boolean loader;
    public WorkshopBlock(Properties p,boolean loader){super(p.noOcclusion());this.loader=loader;registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH));}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(FACING);}
    @Override public BlockState getStateForPlacement(BlockPlaceContext c){return defaultBlockState().setValue(FACING,c.getHorizontalDirection().getOpposite());}
    @Override protected BlockState rotate(BlockState s,Rotation r){return s.setValue(FACING,r.rotate(s.getValue(FACING)));}
    @Override protected BlockState mirror(BlockState s,Mirror m){return rotate(s,m.getRotation(s.getValue(FACING)));}
    @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){int facing=switch(s.getValue(FACING)){case EAST->1;case SOUTH->2;case WEST->3;default->0;};return (loader?LOADER_SHAPES:BENCH_SHAPES)[facing];}
    @Override protected RenderShape getRenderShape(BlockState s){return RenderShape.MODEL;}
    @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new WorkshopEntity(p,s);}
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l,BlockState s,BlockEntityType<T> t){return l.isClientSide()?null:createTickerHelper(t,Firearms.WORKSHOP_ENTITY.get(),(w,p,b,e)->e.tick());}
    @Override protected InteractionResult useItemOn(ItemStack i,BlockState s,Level l,BlockPos p,Player player,InteractionHand h,BlockHitResult hit){return player.isSecondaryUseActive()?InteractionResult.PASS:open(l,p,player);}
    @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos p,Player player,BlockHitResult hit){return open(l,p,player);}
    private InteractionResult open(Level l,BlockPos p,Player player){
        if(!player.mayBuild()||!l.mayInteract(player,p))return InteractionResult.FAIL;
        if(!l.isClientSide()&&l.getBlockEntity(p) instanceof WorkshopEntity e)WorkshopMenu.open(player,e);
        return InteractionResult.SUCCESS;
    }
    @Override protected List<ItemStack> getDrops(BlockState s,LootParams.Builder p){return List.of(new ItemStack(loader?Firearms.LOADER_ITEM.get():Firearms.BENCH_ITEM.get()));}
}
