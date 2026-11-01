package dev.logistics;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.transfer.item.ItemResource;

/** Only block entities actually ticked this round participate. Never loads chunks. */
public final class LogisticsNetwork {
    private static final Map<ServerLevel,Set<BlockEntity>> ACTIVE=new WeakHashMap<>();
    public static void enqueue(BlockEntity b){if(b.getLevel() instanceof ServerLevel l)ACTIVE.computeIfAbsent(l,k->new HashSet<>()).add(b);}
    public static void tick(LevelTickEvent.Post e){if(e.getLevel() instanceof ServerLevel l){var all=ACTIVE.remove(l);if(all!=null)step(l,all);}}
    public static ConveyorEntity destination(ConveyorEntity source,Map<BlockPos,ConveyorEntity> belts){
        BlockPos end=source.getBlockPos().relative(source.direction()).above(source.shape().outputHeight());
        for(BlockPos p:List.of(end,end.below())) {
            var target=belts.get(p);
            if(target!=null&&p.getY()+target.shape().inputHeight()==end.getY()&&source.direction()!=target.direction().getOpposite()) {
                if(target.shape().slope()&&source.direction()!=target.direction())continue;
                return target;
            }
        }return null;
    }
    private record Proposal(ConveyorEntity from,ConveyorEntity to,int priority){}
    public static void step(ServerLevel level,Collection<? extends BlockEntity> active){
        var belts=new HashMap<BlockPos,ConveyorEntity>();var arms=new ArrayList<InserterEntity>();
        for(var b:active)if(!b.isRemoved()&&b.getLevel()==level){if(b instanceof ConveyorEntity c)belts.put(c.getBlockPos(),c);if(b instanceof InserterEntity a)arms.add(a);}
        var old=new HashMap<ConveyorEntity,List<ItemStack>>();var next=new HashMap<ConveyorEntity,List<ItemStack>>();var due=new HashSet<ConveyorEntity>();
        for(var b:belts.values()) {
            var items=b.inventory.copyToList();old.put(b,items);next.put(b,new ArrayList<>(items));
            boolean running=!level.hasNeighborSignal(b.getBlockPos());
            if(b.getBlockState().getValue(ConveyorBlock.RUNNING)!=running)level.setBlock(b.getBlockPos(),b.getBlockState().setValue(ConveyorBlock.RUNNING,running),2);
            if(running&&++b.clock>=b.tier().beltTicks()){b.clock=0;due.add(b);}b.setChanged();
        }
        var proposals=new ArrayList<Proposal>();
        for(var b:due){
            var items=old.get(b);var changed=next.get(b);
            for(int i=2;i>=0;i--)if(!items.get(i).isEmpty()&&items.get(i+1).isEmpty()){changed.set(i+1,items.get(i));changed.set(i,ItemStack.EMPTY);}
            var target=destination(b,belts);
            if(target!=null&&!items.get(3).isEmpty()&&old.get(target).getFirst().isEmpty()&&target.getBlockState().getValue(ConveyorBlock.RUNNING))proposals.add(new Proposal(b,target,b.direction()==target.direction()?0:1));
        }
        proposals.sort(Comparator.comparingInt(Proposal::priority).thenComparingLong(p->p.from.getBlockPos().asLong()));
        var claimed=new HashSet<ConveyorEntity>();
        for(var p:proposals)if(claimed.add(p.to)){next.get(p.to).set(0,old.get(p.from).get(3));next.get(p.from).set(3,ItemStack.EMPTY);}
        for(var b:belts.values())for(int i=0;i<4;i++)if(!ItemStack.matches(old.get(b).get(i),next.get(b).get(i))){var item=next.get(b).get(i);b.inventory.set(i,ItemResource.of(item),item.getCount());}
        // Shape is cosmetic: it never changes the outgoing direction or traffic policy.
        if(level.getGameTime()%10==0)for(var b:belts.values())if(!b.shape().slope()){
            boolean rear=false,left=false,right=false;
            for(var dir:List.of(b.direction().getOpposite(),b.direction().getCounterClockWise(),b.direction().getClockWise()))for(int dy=-1;dy<=1;dy++){
                var other=belts.get(b.getBlockPos().relative(dir).offset(0,dy,0));
                if(other!=null&&destination(other,belts)==b){if(dir==b.direction().getOpposite())rear=true;else if(dir==b.direction().getCounterClockWise())left=true;else right=true;}
            }
            var shape=left&&right?ConveyorBlock.Shape.MERGE_BOTH:left?(rear||right?ConveyorBlock.Shape.MERGE_LEFT:ConveyorBlock.Shape.LEFT):right?(rear?ConveyorBlock.Shape.MERGE_RIGHT:ConveyorBlock.Shape.RIGHT):ConveyorBlock.Shape.STRAIGHT;
            if(b.shape()!=shape)level.setBlock(b.getBlockPos(),b.getBlockState().setValue(ConveyorBlock.SHAPE,shape),2);
        }
        arms.sort(Comparator.comparingLong(b->b.getBlockPos().asLong()));
        for(var arm:arms){if(++arm.cooldown>=arm.period()){arm.cooldown=0;arm.transfer();}arm.setChanged();}
    }
}
