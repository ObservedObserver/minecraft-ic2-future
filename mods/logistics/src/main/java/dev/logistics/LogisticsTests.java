package dev.logistics;

import java.util.*;
import java.util.function.Consumer;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.util.ProblemReporter;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/** Tests use real registered blocks, sided vanilla capabilities, and the production tick path. */
public final class LogisticsTests {
    private static final Map<String,Consumer<GameTestHelper>> CASES=new LinkedHashMap<>();
    static {
        for(Tier tier:Tier.values()) {
            CASES.put(tier.id+"_main_priority",h->merge(h,tier,false));
            CASES.put(tier.id+"_blocked_merge",h->merge(h,tier,true));
            CASES.put(tier.id+"_native_transport",h->nativeFlow(h,tier));
        }
        CASES.put("transaction_rollback",LogisticsTests::rollback);
        CASES.put("slope_connections",LogisticsTests::slopes);
        CASES.put("furnace_sided_inventory",LogisticsTests::furnace);
        CASES.put("persistence_components",LogisticsTests::persistence);
        CASES.put("route_geometry",LogisticsTests::routes);
        CASES.put("redstone_stop",LogisticsTests::redstone);
        CASES.put("filter_components",LogisticsTests::filter);
        CASES.put("break_contents",LogisticsTests::breakContents);
        CASES.put("native_wrench",LogisticsTests::wrench);
        CASES.put("route_survival",h->routePlacement(h,0));
        CASES.put("route_obstructed",h->routePlacement(h,1));
        CASES.put("route_insufficient",h->routePlacement(h,2));
        CASES.put("route_protection_rollback",h->routePlacement(h,3));
    }
    static void check(boolean value,String message){if(!value)throw new IllegalStateException(message);}
    public static void functions(RegisterEvent e){if(e.getRegistryKey()==Registries.TEST_FUNCTION)CASES.forEach((name,test)->e.register(Registries.TEST_FUNCTION,Logistics.id(name),()->test));}
    public static void tests(RegisterGameTestsEvent e){
        var environment=e.registerEnvironment(Logistics.id("transport"),new TestEnvironmentDefinition.AllOf(List.of()));
        CASES.forEach((name,test)->e.registerTest(Logistics.id(name),new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION,Logistics.id(name)),new TestData<>(environment,Logistics.id("empty"),240,0,true))));
    }
    static ConveyorEntity belt(GameTestHelper h,int x,int y,int z,Direction d,Tier tier,ConveyorBlock.Shape shape){
        BlockPos p=h.absolutePos(new BlockPos(x,y,z));h.getLevel().setBlock(p,Logistics.BELTS.get(tier.ordinal()).get().defaultBlockState().setValue(ConveyorBlock.FACING,d).setValue(ConveyorBlock.SHAPE,shape),3);
        return (ConveyorEntity)h.getLevel().getBlockEntity(p);
    }
    static ConveyorEntity belt(GameTestHelper h,int x,int z,Direction d,Tier tier){return belt(h,x,2,z,d,tier,ConveyorBlock.Shape.STRAIGHT);}
    static void put(ConveyorEntity b,int slot,Item item){b.inventory.set(slot,ItemResource.of(item),1);}
    static int count(ConveyorEntity b){return b.inventory.copyToList().stream().mapToInt(ItemStack::getCount).sum();}
    static void merge(GameTestHelper h,Tier tier,boolean blocked){
        var main=belt(h,2,3,Direction.EAST,tier);var side=belt(h,3,4,Direction.NORTH,tier);var target=belt(h,3,3,Direction.EAST,tier);
        put(main,3,Items.IRON_INGOT);put(side,3,Items.COAL);if(blocked)put(target,0,Items.GOLD_INGOT);
        main.clock=side.clock=tier.beltTicks()-1;
        LogisticsNetwork.step(h.getLevel(),List.of(side,target,main));
        check(count(side)==1,"Side must yield");
        check(count(main)==(blocked?1:0),"Mainline transfer");
        check(target.inventory.getResource(0).is(blocked?Items.GOLD_INGOT:Items.IRON_INGOT),"Target content");
        check(count(main)+count(side)+count(target)==(blocked?3:2),"Conservation");
        if(!blocked){target.inventory.set(0,ItemResource.EMPTY,0);side.clock=tier.beltTicks()-1;LogisticsNetwork.step(h.getLevel(),List.of(main,side,target));check(count(side)==0&&target.inventory.getResource(0).is(Items.COAL),"Side enters free gap");}
        h.succeed();
    }
    static void nativeFlow(GameTestHelper h,Tier tier){
        var a=belt(h,2,3,Direction.EAST,tier);var b=belt(h,3,3,Direction.EAST,tier);put(a,0,Items.DIAMOND);
        h.runAfterDelay(4L*tier.beltTicks()+2,()->{check(count(a)==0&&count(b)==1,"Native ticker moved exactly one item");h.succeed();});
    }
    static void rollback(GameTestHelper h){
        var b=belt(h,2,3,Direction.EAST,Tier.LOW);
        try(var tx=Transaction.openRoot()){check(b.inventory.insert(0,ItemResource.of(Items.COAL),64,tx)==1,"Capacity one");}
        check(count(b)==0,"Uncommitted insert rolled back");
        try(var tx=Transaction.openRoot()){b.inventory.insert(0,ItemResource.of(Items.COAL),1,tx);tx.commit();}
        try(var tx=Transaction.openRoot()){b.inventory.extract(0,ItemResource.of(Items.COAL),1,tx);}
        check(count(b)==1,"Uncommitted extraction rolled back");h.succeed();
    }
    static void slopes(GameTestHelper h){
        for(Direction d:Direction.Plane.HORIZONTAL){
            var start=new BlockPos(3,2,3);var a=belt(h,3,2,3,d,Tier.LOW,ConveyorBlock.Shape.ASCENDING);var p=start.relative(d).above();var b=belt(h,p.getX(),p.getY(),p.getZ(),d,Tier.LOW,ConveyorBlock.Shape.STRAIGHT);
            check(LogisticsNetwork.destination(a,Map.of(a.getBlockPos(),a,b.getBlockPos(),b))==b,"Ascending "+d);
            h.getLevel().setBlock(a.getBlockPos(),a.getBlockState().setValue(ConveyorBlock.SHAPE,ConveyorBlock.Shape.STRAIGHT),3);
            h.getLevel().removeBlock(b.getBlockPos(),false);p=start.relative(d).below();b=belt(h,p.getX(),p.getY(),p.getZ(),d,Tier.LOW,ConveyorBlock.Shape.DESCENDING);
            check(LogisticsNetwork.destination(a,Map.of(a.getBlockPos(),a,b.getBlockPos(),b))==b,"Descending entry "+d);
            h.getLevel().removeBlock(b.getBlockPos(),false);
        }h.succeed();
    }
    static InserterEntity arm(GameTestHelper h){var p=h.absolutePos(new BlockPos(3,2,3));h.getLevel().setBlock(p,Logistics.INSERTERS.getFirst().get().defaultBlockState(),3);return (InserterEntity)h.getLevel().getBlockEntity(p);}
    static void furnace(GameTestHelper h){
        var a=arm(h);var p=a.getBlockPos();var l=h.getLevel();l.setBlock(p.west(),Blocks.CHEST.defaultBlockState(),3);l.setBlock(p.east(),Blocks.FURNACE.defaultBlockState(),3);
        var chest=(ChestBlockEntity)l.getBlockEntity(p.west());var furnace=(FurnaceBlockEntity)l.getBlockEntity(p.east());
        a.source=p.west();a.target=p.east();a.sourceFace=Direction.EAST;a.targetFace=Direction.WEST;
        chest.setItem(0,new ItemStack(Items.COAL,3));a.transfer();check(chest.getItem(0).getCount()==2&&furnace.getItem(1).is(Items.COAL),"Side feeds fuel");
        chest.setItem(0,new ItemStack(Items.RAW_IRON,3));a.transfer();check(chest.getItem(0).getCount()==3&&furnace.getItem(0).isEmpty(),"Side refuses raw ore");
        a.targetFace=Direction.UP;a.transfer();check(furnace.getItem(0).is(Items.RAW_IRON)&&chest.getItem(0).getCount()==2,"Top feeds ore");
        furnace.setItem(2,new ItemStack(Items.IRON_INGOT,2));a.reverse();a.sourceFace=Direction.DOWN;a.transfer();check(furnace.getItem(2).getCount()==1,"Bottom extracts result");
        int iron=0;for(int i=0;i<chest.getContainerSize();i++)if(chest.getItem(i).is(Items.IRON_INGOT))iron+=chest.getItem(i).getCount();check(iron==1,"Output arrived");h.succeed();
    }
    static void persistence(GameTestHelper h){
        var b=belt(h,2,3,Direction.EAST,Tier.MEDIUM);var stack=new ItemStack(Items.IRON_PICKAXE);stack.setDamageValue(17);b.inventory.set(2,ItemResource.of(stack),1);b.clock=3;
        var saved=b.saveWithFullMetadata(h.getLevel().registryAccess());var clone=new ConveyorEntity(b.getBlockPos(),b.getBlockState());clone.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING,h.getLevel().registryAccess(),saved));
        check(clone.clock==3&&clone.inventory.getResource(2).toStack(1).getDamageValue()==17,"Save components and progress");
        var a=arm(h);a.filter=stack;a.reverse();a.cooldown=7;var data=a.saveWithFullMetadata(h.getLevel().registryAccess());var copy=new InserterEntity(a.getBlockPos(),a.getBlockState());copy.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING,h.getLevel().registryAccess(),data));
        check(copy.source.equals(a.source)&&copy.target.equals(a.target)&&copy.sourceFace==a.sourceFace&&copy.cooldown==7&&ItemStack.matches(copy.filter,stack),"Save inserter endpoints/filter");h.succeed();
    }
    static void routes(GameTestHelper h){
        var start=new BlockPos(0,0,0);
        for(int dx=-4;dx<=4;dx++)for(int dz=-4;dz<=4;dz++)for(int dy=-3;dy<=3;dy++){
            var end=new BlockPos(dx,dy,dz);var cells=RoutePlan.plan(start,end,Direction.NORTH);if(cells.isEmpty())continue;
            check(new HashSet<>(cells.stream().map(RoutePlan.Cell::pos).toList()).size()==cells.size(),"Route unique cells");
            for(int i=0;i<cells.size()-1;i++){var a=cells.get(i);var b=cells.get(i+1);check(a.pos().relative(a.facing()).above(a.shape().outputHeight()).equals(b.pos().above(b.shape().inputHeight())),"Contiguous route");check(!b.shape().slope()||a.facing()==b.facing(),"No side input into ramp");}
            check(cells.getLast().pos().equals(end),"End surface");
        }
        check(RoutePlan.plan(start,new BlockPos(64,0,0),Direction.EAST).isEmpty(),"Length limit");h.succeed();
    }
    static void redstone(GameTestHelper h){var b=belt(h,3,3,Direction.EAST,Tier.HIGH);put(b,0,Items.COAL);h.getLevel().setBlock(b.getBlockPos().below(),Blocks.REDSTONE_BLOCK.defaultBlockState(),3);b.clock=100;LogisticsNetwork.step(h.getLevel(),List.of(b));check(b.inventory.getAmountAsLong(0)==1&&!b.getBlockState().getValue(ConveyorBlock.RUNNING),"Redstone pauses");h.succeed();}
    static void filter(GameTestHelper h){
        var a=arm(h);var l=h.getLevel();l.setBlock(a.source,Blocks.CHEST.defaultBlockState(),3);l.setBlock(a.target,Blocks.CHEST.defaultBlockState(),3);var source=(ChestBlockEntity)l.getBlockEntity(a.source);var target=(ChestBlockEntity)l.getBlockEntity(a.target);
        var pick=new ItemStack(Items.IRON_PICKAXE);pick.setDamageValue(5);source.setItem(0,pick.copy());a.filter=new ItemStack(Items.IRON_PICKAXE);a.transfer();check(source.getItem(0).getCount()==1&&target.isEmpty(),"Different damage rejected");
        a.filter=pick.copy();for(int i=0;i<target.getContainerSize();i++)target.setItem(i,new ItemStack(Items.COBBLESTONE,64));a.transfer();check(source.getItem(0).getCount()==1,"Full destination leaves source untouched");target.setItem(0,ItemStack.EMPTY);a.transfer();check(source.isEmpty()&&ItemStack.matches(target.getItem(0),pick),"Exact component transfer");h.succeed();
    }
    static void breakContents(GameTestHelper h){var b=belt(h,3,3,Direction.EAST,Tier.LOW);put(b,0,Items.DIAMOND);put(b,2,Items.EMERALD);var p=b.getBlockPos();h.getLevel().destroyBlock(p,false);var items=h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new net.minecraft.world.phys.AABB(p).inflate(1));check(items.stream().mapToInt(i->i.getItem().getCount()).sum()==2,"Break drops each carried item once");h.succeed();}

    static net.minecraft.server.level.ServerPlayer player(GameTestHelper h){
        var p=h.makeMockServerPlayerInLevel();p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);p.setPos(net.minecraft.world.phys.Vec3.atCenterOf(h.absolutePos(new BlockPos(3,2,3))));return p;
    }
    static void click(GameTestHelper h,net.minecraft.server.level.ServerPlayer p,BlockPos pos,Direction face){
        var hit=new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos),face,pos,false);
        p.gameMode.useItemOn(p,h.getLevel(),p.getMainHandItem(),net.minecraft.world.InteractionHand.MAIN_HAND,hit);
    }
    static void wrench(GameTestHelper h){
        var a=arm(h);var p=player(h);var l=h.getLevel();var source=a.getBlockPos().west();var target=a.getBlockPos().east();
        l.setBlock(source,Blocks.CHEST.defaultBlockState(),3);l.setBlock(target,Blocks.FURNACE.defaultBlockState(),3);
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(Logistics.CONFIGURATOR.get()));
        click(h,p,a.getBlockPos(),Direction.UP);click(h,p,source,Direction.EAST);click(h,p,target,Direction.UP);
        check(a.source.equals(source)&&a.target.equals(target)&&a.targetFace==Direction.UP,"Native tool interaction configures through chest use");
        check(!p.getMainHandItem().has(net.minecraft.core.component.DataComponents.CUSTOM_DATA),"Selection clears");h.succeed();
    }
    static void routePlacement(GameTestHelper h,int mode){
        var p=player(h);var l=h.getLevel();var start=h.absolutePos(new BlockPos(1,1,2));var end=h.absolutePos(new BlockPos(4,1,2));
        l.setBlock(start,Blocks.STONE.defaultBlockState(),3);l.setBlock(end,Blocks.STONE.defaultBlockState(),3);
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(Logistics.PLANNER.get()));
        var beltItem=Logistics.BELTS.getFirst().get().asItem();p.getInventory().setItem(1,new ItemStack(beltItem,mode==2?2:8));
        if(mode==1)l.setBlock(start.above().east(),Blocks.STONE.defaultBlockState(),3);
        java.util.function.Consumer<net.neoforged.neoforge.event.level.BlockEvent.EntityMultiPlaceEvent> deny=e->{if(e.getEntity()==p)e.setCanceled(true);};
        if(mode==3)net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(deny);
        try{click(h,p,start,Direction.UP);click(h,p,end,Direction.UP);}finally{if(mode==3)net.neoforged.neoforge.common.NeoForge.EVENT_BUS.unregister(deny);}
        if(mode==0){check(l.getBlockState(start.above()).is(Logistics.BELTS.getFirst().get())&&l.getBlockState(end.above()).is(Logistics.BELTS.getFirst().get()),"Native route placed");check(p.getInventory().getItem(1).getCount()==4,"Exactly four belts paid");}
        else{check(l.getBlockState(start.above()).isAir()&&l.getBlockState(end.above()).isAir(),"Rejected route leaves no fragments");check(p.getInventory().getItem(1).getCount()==(mode==2?2:8),"Rejected route takes no items");}
        h.succeed();
    }
}
