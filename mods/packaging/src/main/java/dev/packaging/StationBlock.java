package dev.packaging;

import java.util.List;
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
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;

public final class StationBlock extends BaseEntityBlock {
    public static final EnumProperty<Direction> FACING=BlockStateProperties.HORIZONTAL_FACING;
    public final boolean unpacking;
    public StationBlock(Properties properties,boolean unpacking){super(properties);this.unpacking=unpacking;registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH));}
    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(FACING);}
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context){return defaultBlockState().setValue(FACING,context.getHorizontalDirection().getOpposite());}
    @Override
    protected RenderShape getRenderShape(BlockState state){return RenderShape.MODEL;}
    @Override
    public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new StationEntity(pos,state);}
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type){return level.isClientSide()?null:createTickerHelper(type,Packaging.STATION_ENTITY.get(),(l,p,s,b)->b.tick());}
    @Override
    protected InteractionResult useItemOn(ItemStack stack,BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){return player.isSecondaryUseActive()?InteractionResult.PASS:open(level,pos,player);}
    @Override
    protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit){return open(level,pos,player);}
    private InteractionResult open(Level level,BlockPos pos,Player player){
        if(!player.mayBuild()||!level.mayInteract(player,pos))return InteractionResult.FAIL;
        if(!level.isClientSide()&&level.getBlockEntity(pos) instanceof StationEntity station)StationMenu.open(player,station);
        return InteractionResult.SUCCESS;
    }
    @Override
    protected boolean hasAnalogOutputSignal(BlockState state){return true;}
    @Override
    protected int getAnalogOutputSignal(BlockState state,Level level,BlockPos pos,Direction direction){return level.getBlockEntity(pos) instanceof StationEntity station?station.signal():0;}
    @Override
    protected List<ItemStack> getDrops(BlockState state,LootParams.Builder params){return List.of(new ItemStack(unpacking?Packaging.UNPACKER_ITEM.get():Packaging.PACKER_ITEM.get()));}
}
