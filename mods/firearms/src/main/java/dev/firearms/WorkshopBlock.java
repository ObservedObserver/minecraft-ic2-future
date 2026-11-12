package dev.firearms;
import java.util.List;
import net.minecraft.core.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
public final class WorkshopBlock extends BaseEntityBlock {
    public final boolean loader;
    public WorkshopBlock(Properties p,boolean loader){super(p);this.loader=loader;}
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
