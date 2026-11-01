package dev.logistics;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;

public final class RouteItem extends Item {
    public RouteItem(Properties p){super(p);}
    public static BlockPos endpoint(Level level, BlockPos hit, net.minecraft.core.Direction face, int height) {
        return (level.getBlockState(hit).isAir()?hit:hit.relative(face)).offset(0,height,0);
    }
    public InteractionResult use(Level level,Player player,InteractionHand hand){
        if(player.isShiftKeyDown()){
            if(!level.isClientSide()){player.getItemInHand(hand).remove(DataComponents.CUSTOM_DATA);player.sendOverlayMessage(Component.translatable("message.logistics.cancelled"));}
            return InteractionResult.SUCCESS;
        }return InteractionResult.PASS;
    }
    @Override public InteractionResult onItemUseFirst(ItemStack stack,UseOnContext context){return useOn(context);}
    public InteractionResult useOn(UseOnContext c){
        var player=c.getPlayer();var level=c.getLevel();var stack=c.getItemInHand();
        if(player==null||!player.mayBuild())return InteractionResult.FAIL;
        if(level.isClientSide())return InteractionResult.SUCCESS;
        var data=stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();
        BlockPos end=endpoint(level,c.getClickedPos(),c.getClickedFace(),Math.clamp(data.getIntOr("height",0),-16,16));
        if(!data.contains("start")){
            if(!level.mayInteract(player,end)||!level.isInWorldBounds(end)||!level.hasChunkAt(end))return InteractionResult.FAIL;
            data.putLong("start",end.asLong());data.putString("dimension",level.dimension().identifier().toString());
            stack.set(DataComponents.CUSTOM_DATA,CustomData.of(data));player.sendOverlayMessage(Component.translatable("message.logistics.route_end"));return InteractionResult.SUCCESS;
        }
        if(!data.getStringOr("dimension","").equals(level.dimension().identifier().toString())){stack.remove(DataComponents.CUSTOM_DATA);return InteractionResult.FAIL;}
        var start=BlockPos.of(data.getLongOr("start",0));
        if(start.distSqr(player.blockPosition())>128*128)return failure(player,"route_invalid");
        var cells=RoutePlan.plan(start,end,player.getDirection());
        if(cells.isEmpty())return failure(player,"route_invalid");
        for(var cell:cells)if(!RoutePlan.clear(level,cell)||!level.mayInteract(player,cell.pos())||!player.mayUseItemAt(cell.pos(),c.getClickedFace(),stack))return failure(player,"route_blocked");
        Tier tier=player.getOffhandItem().getItem() instanceof BlockItem item&&item.getBlock() instanceof ConveyorBlock belt?belt.tier:Tier.LOW;
        var item=Logistics.BELTS.get(tier.ordinal()).get().asItem();int available=0;
        for(int i=0;i<player.getInventory().getContainerSize();i++){var held=player.getInventory().getItem(i);if(held.is(item))available+=held.getCount();}
        if(!player.hasInfiniteMaterials()&&available<cells.size())return failure(player,"route_materials");
        // Capture all originals; protection mods receive one batch placement event before payment.
        var snapshots=new ArrayList<BlockSnapshot>();
        for(var cell:cells)snapshots.add(BlockSnapshot.create(level.dimension(),level,cell.pos()));
        for(var cell:cells)level.setBlock(cell.pos(),cell.state(tier),2);
        if(EventHooks.onMultiBlockPlace(player,snapshots,c.getClickedFace())){
            level.restoringBlockSnapshots=true;
            try{for(var snapshot:snapshots)snapshot.restore(2);}finally{level.restoringBlockSnapshots=false;}
            return failure(player,"route_blocked");
        }
        if(!player.hasInfiniteMaterials()){
            int left=cells.size();
            for(int i=0;i<player.getInventory().getContainerSize()&&left>0;i++){var held=player.getInventory().getItem(i);if(held.is(item)){int count=Math.min(left,held.getCount());held.shrink(count);left-=count;}}
            player.getInventory().setChanged();
        }
        for(var cell:cells)level.updateNeighborsAt(cell.pos(),cell.state(tier).getBlock());
        stack.remove(DataComponents.CUSTOM_DATA);player.sendOverlayMessage(Component.translatable("message.logistics.route_built",cells.size()));return InteractionResult.SUCCESS;
    }
    static InteractionResult failure(Player p,String key){p.sendOverlayMessage(Component.translatable("message.logistics."+key));return InteractionResult.FAIL;}
}
