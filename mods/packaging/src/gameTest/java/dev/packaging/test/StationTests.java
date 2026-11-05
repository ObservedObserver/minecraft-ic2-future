package dev.packaging.test;

import static dev.packaging.StationStorage.*;
import dev.packaging.*;
import java.util.*;
import java.util.function.Consumer;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

public final class StationTests {
    private static final Map<String,Consumer<GameTestHelper>> CASES=new LinkedHashMap<>();
    static{
        for(Tier tier:Tier.values()){
            CASES.put("station_full_"+tier,h->full(h,tier,Items.COBBLESTONE));
            CASES.put("station_pearls_"+tier,h->full(h,tier,Items.ENDER_PEARL));
            CASES.put("station_tail_"+tier,h->tail(h,tier));
            CASES.put("station_unpack_"+tier,h->unpack(h,tier));
        }
        CASES.put("station_ports",StationTests::ports);
        CASES.put("station_transaction_rollback",StationTests::rollback);
        CASES.put("station_exact_components",StationTests::components);
        CASES.put("station_missing_shell",StationTests::missingShell);
        CASES.put("station_output_blocked",StationTests::blocked);
        CASES.put("station_partial_unpacked_then_queued",StationTests::queued);
        CASES.put("station_buffer_limit",StationTests::limit);
        CASES.put("station_reclaim_full_inventory",StationTests::reclaim);
        CASES.put("station_save_roundtrip",StationTests::saved);
        CASES.put("station_break_conservation",StationTests::broken);
        CASES.put("station_comparator",StationTests::comparator);
        CASES.put("station_native_hopper_pack",StationTests::hopperPack);
        CASES.put("station_native_hopper_unpack",StationTests::hopperUnpack);
        CASES.put("station_menu_shift",StationTests::menuShift);
        CASES.put("station_stale_menu",StationTests::stale);
        CASES.put("station_recipes",StationTests::recipes);
    }
    public StationTests(IEventBus bus){
        bus.addListener((RegisterEvent e)->{if(e.getRegistryKey()==Registries.TEST_FUNCTION)CASES.forEach((name,test)->e.register(Registries.TEST_FUNCTION,Packaging.id(name.toLowerCase(Locale.ROOT)),()->test));});
        bus.addListener((RegisterGameTestsEvent e)->{
            var env=e.registerEnvironment(Packaging.id("stations"),new TestEnvironmentDefinition.AllOf(List.of()));
            CASES.forEach((name,test)->{var id=Packaging.id(name.toLowerCase(Locale.ROOT));e.registerTest(id,new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION,id),new TestData<>(env,Packaging.id("empty"),300,0,true)));});
        });
    }
    static void check(boolean ok,String message){if(!ok)throw new IllegalStateException(message);}
    static StationEntity station(GameTestHelper h,boolean unpacking){var pos=h.absolutePos(new BlockPos(3,3,3));h.getLevel().setBlock(pos,(unpacking?Packaging.UNPACKER:Packaging.PACKER).get().defaultBlockState(),3);return (StationEntity)h.getLevel().getBlockEntity(pos);}
    static void put(StationEntity e,int slot,ItemStack stack,int count){try(var tx=Transaction.openRoot()){check(e.storage.insert(slot,ItemResource.of(stack),count,tx)==count,"Fixture inserts whole amount");tx.commit();}}
    static int take(StationEntity e,int slot,int count){try(var tx=Transaction.openRoot()){int n=e.storage.extract(slot,e.storage.getResource(slot),count,tx);tx.commit();return n;}}
    static ItemStack crate(Tier tier,Item item,int count){return new Cargo(new ItemStackTemplate(item),count).sealed(tier);}
    static Cargo cargo(StationEntity e){return e.storage.stack(OUTPUT).get(Packaging.CARGO.get());}
    static void full(GameTestHelper h,Tier tier,Item item){
        var e=station(h,false);int capacity=tier.capacity(new ItemStack(item));put(e,SHELL,new ItemStack(tier.empty()),2);put(e,BUFFER,new ItemStack(item),capacity-1);e.tick();
        check(e.storage.amount(OUTPUT)==0&&e.storage.amount(SHELL)==2,"No partial automatic batch");put(e,INPUT,new ItemStack(item),1);e.tick();
        check(cargo(e).count()==capacity&&cargo(e).sample().is(item)&&e.buffered()==0&&e.storage.amount(SHELL)==1,"Exact full batch and one shell");e.tick();check(e.storage.amount(OUTPUT)==1&&e.storage.amount(SHELL)==1,"No repeated output");h.succeed();
    }
    static void tail(GameTestHelper h,Tier tier){var e=station(h,false);put(e,SHELL,new ItemStack(tier.empty()),1);put(e,INPUT,new ItemStack(Items.COAL),23);e.tick();check(e.storage.amount(OUTPUT)==0,"Tail waits");check(e.seal(true)&&cargo(e).count()==23,"Manual tail seals exact quantity");check(!e.seal(true),"Repeated tail not duplicated");h.succeed();}
    static void unpack(GameTestHelper h,Tier tier){
        var e=station(h,true);int count=tier.stacks*64;put(e,INPUT,crate(tier,Items.COBBLESTONE,count),1);int total=0;
        for(int i=0;i<20;i++){e.tick();if(i==tier.stacks-1)check(e.target()==1024&&e.status()==3,"Last output stack retains normal capacity and blocked status");total+=take(e,OUTPUT,64);}
        check(total==count&&e.buffered()==0&&e.storage.amount(INPUT)==0&&e.storage.amount(SHELL)==0,"Unpack restores everything, no shell");h.succeed();
    }
    static void ports(GameTestHelper h){
        var e=station(h,false);var top=e.storage.port(Direction.UP);var side=e.storage.port(Direction.EAST);var down=e.storage.port(Direction.DOWN);
        try(var tx=Transaction.openRoot()){
            check(top.insert(ItemResource.of(Items.COAL),64,tx)==64,"Top material");check(top.insert(ItemResource.of(Tier.WOOD.empty()),1,tx)==0,"No shell at top");
            check(side.insert(ItemResource.of(Tier.WOOD.empty()),1,tx)==1,"Side shell");check(side.insert(ItemResource.of(Items.COAL),1,tx)==0,"No raw at side");
            check(top.extract(ItemResource.of(Items.COAL),1,tx)==0&&side.extract(ItemResource.of(Tier.WOOD.empty()),1,tx)==0,"No siphoning inputs");
            check(down.insert(ItemResource.of(crate(Tier.WOOD,Items.COAL,1)),1,tx)==0,"No output insertion");tx.commit();
        }
        check(e.storage.port(null).size()==3,"Internal buffer not externally exposed");h.succeed();
    }
    static void rollback(GameTestHelper h){
        var e=station(h,false);put(e,BUFFER,new ItemStack(Items.COAL),99);int before=e.signal();
        try(var tx=Transaction.openRoot()){
            e.storage.extract(BUFFER,ItemResource.of(Items.COAL),99,tx);
            e.storage.insert(INPUT,ItemResource.of(Items.DIRT),64,tx);
            try(var child=Transaction.open(tx)){e.storage.insert(SHELL,ItemResource.of(Tier.IRON.empty()),2,child);child.commit();}
        }
        check(e.storage.amount(BUFFER)==99&&e.storage.getResource(BUFFER).is(Items.COAL)&&e.storage.amount(INPUT)==0&&e.storage.amount(SHELL)==0&&e.signal()==before,"Whole snapshot and nested rollback");h.succeed();
    }
    static void components(GameTestHelper h){
        var e=station(h,false);var named=new ItemStack(Items.COAL);named.set(DataComponents.CUSTOM_NAME,Component.literal("Coal A"));put(e,BUFFER,named,2);
        try(var tx=Transaction.openRoot()){check(e.storage.port(Direction.UP).insert(ItemResource.of(Items.COAL),1,tx)==0,"Different components rejected");check(e.storage.port(Direction.UP).insert(ItemResource.of(named),1,tx)==1,"Exact components accepted");tx.commit();}
        put(e,SHELL,new ItemStack(Tier.WOOD.empty()),1);e.collectInput();e.seal(true);check(cargo(e).count()==3&&ItemStack.isSameItemSameComponents(cargo(e).sample(),named),"Components remain intact");h.succeed();
    }
    static void missingShell(GameTestHelper h){var e=station(h,false);put(e,BUFFER,new ItemStack(Items.COAL),512);e.tick();check(e.storage.amount(BUFFER)==512&&e.storage.amount(OUTPUT)==0&&!e.seal(true),"Missing shell keeps cargo");h.succeed();}
    static void blocked(GameTestHelper h){var e=station(h,false);put(e,SHELL,new ItemStack(Tier.WOOD.empty()),2);put(e,BUFFER,new ItemStack(Items.COAL),1024);e.tick();e.tick();check(cargo(e).count()==512&&e.storage.amount(SHELL)==1&&e.storage.amount(BUFFER)==512,"Blocked output retains next batch and shell");take(e,OUTPUT,1);e.tick();check(cargo(e).count()==512&&e.storage.amount(SHELL)==0&&e.buffered()==0,"Resumes after output removed");h.succeed();}
    static void queued(GameTestHelper h){
        var e=station(h,true);put(e,INPUT,crate(Tier.IRON,Items.COAL,1024),1);e.tick();put(e,INPUT,crate(Tier.WOOD,Items.DIRT,65),1);e.tick();
        check(e.buffered()==1024&&e.storage.amount(INPUT)==1,"Next sealed crate waits behind output");for(int i=0;i<16;i++){check(take(e,OUTPUT,64)==64,"Drain previous coal stack");e.tick();}
        check(e.storage.getResource(OUTPUT).is(Items.DIRT)&&e.buffered()==65&&e.storage.amount(INPUT)==0,"Next crate starts only when previous gone");h.succeed();
    }
    static void limit(GameTestHelper h){var e=station(h,false);put(e,BUFFER,new ItemStack(Items.ENDER_PEARL),256);put(e,INPUT,new ItemStack(Items.ENDER_PEARL),16);e.tick();check(e.storage.amount(BUFFER)==256&&e.storage.amount(INPUT)==16,"Bulk capacity bounded, physical input waits");try(var tx=Transaction.openRoot()){check(e.storage.port(Direction.UP).insert(ItemResource.of(Items.ENDER_PEARL),1,tx)==0,"Full input rejects excess");}h.succeed();}
    static ServerPlayer player(GameTestHelper h){var p=h.makeMockServerPlayerInLevel();net.neoforged.neoforge.network.registration.ChannelAttributes.getOrCreateAdHocChannels(p.connection.getConnection()).add(net.minecraft.resources.Identifier.fromNamespaceAndPath("neoforge","advanced_open_screen"));p.setGameMode(GameType.SURVIVAL);p.setPos(Vec3.atCenterOf(h.absolutePos(new BlockPos(3,3,5))));return p;}
    static int total(ServerPlayer p,Item item){int n=0;for(int i=0;i<36;i++)if(p.getInventory().getItem(i).is(item))n+=p.getInventory().getItem(i).getCount();return n;}
    static void reclaim(GameTestHelper h){var e=station(h,false);var p=player(h);put(e,BUFFER,new ItemStack(Items.COAL),65);for(int i=0;i<36;i++)p.getInventory().setItem(i,new ItemStack(Items.DIRT,64));check(!e.reclaim(p)&&e.buffered()==65,"Full player inventory leaves buffer");p.getInventory().setItem(0,ItemStack.EMPTY);check(!e.reclaim(p)&&e.buffered()==65,"One stack space still insufficient");p.getInventory().setItem(1,ItemStack.EMPTY);check(e.reclaim(p)&&e.buffered()==0&&total(p,Items.COAL)==65,"Reclaim entire buffer atomically");h.succeed();}
    static void saved(GameTestHelper h){var e=station(h,true);put(e,INPUT,crate(Tier.IRON,Items.COAL,1024),1);e.tick();take(e,OUTPUT,17);var tag=e.saveWithFullMetadata(h.getLevel().registryAccess());var clone=new StationEntity(e.getBlockPos(),e.getBlockState());clone.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING,h.getLevel().registryAccess(),tag));check(clone.buffered()==1007&&clone.storage.amount(INPUT)==0&&clone.storage.amount(OUTPUT)==47,"Partial unpack saves exact loose remainder and consumed shell");h.succeed();}
    static void broken(GameTestHelper h){var e=station(h,true);put(e,INPUT,crate(Tier.WOOD,Items.COAL,65),1);e.tick();put(e,INPUT,crate(Tier.WOOD,Items.DIRT,64),1);take(e,OUTPUT,3);var pos=e.getBlockPos();h.getLevel().destroyBlock(pos,true);var drops=h.getLevel().getEntitiesOfClass(ItemEntity.class,new AABB(pos).inflate(1));int coal=0,machine=0,sealed=0;for(var d:drops){var s=d.getItem();if(s.is(Items.COAL))coal+=s.getCount();if(s.is(Packaging.UNPACKER_ITEM.get()))machine+=s.getCount();if(s.is(Tier.WOOD.sealed())){sealed+=s.getCount();check(s.get(Packaging.CARGO.get()).sample().is(Items.DIRT),"Only queued crate stays sealed");}}check(coal==62&&machine==1&&sealed==1,"Break emits only remaining loose goods, queued crate, empty machine");h.succeed();}
    static void comparator(GameTestHelper h){var e=station(h,false);check(e.signal()==0,"Empty signal zero");put(e,SHELL,new ItemStack(Tier.WOOD.empty()),1);put(e,BUFFER,new ItemStack(Items.COAL),256);check(e.signal()==8,"Half batch signal eight");put(e,BUFFER,new ItemStack(Items.COAL),256);check(e.signal()==15,"Full batch signal fifteen");check(e.getBlockState().getAnalogOutputSignal(h.getLevel(),e.getBlockPos(),Direction.SOUTH)==15,"Native comparator hook");h.succeed();}
    static void hopperPack(GameTestHelper h){
        var e=station(h,false);put(e,BUFFER,new ItemStack(Items.COAL),511);var pos=e.getBlockPos();
        h.getLevel().setBlock(pos.above(),Blocks.HOPPER.defaultBlockState(),3);((HopperBlockEntity)h.getLevel().getBlockEntity(pos.above())).setItem(0,new ItemStack(Items.COAL));
        h.getLevel().setBlock(pos.east(),Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING,Direction.WEST),3);((HopperBlockEntity)h.getLevel().getBlockEntity(pos.east())).setItem(0,new ItemStack(Tier.WOOD.empty()));
        h.getLevel().setBlock(pos.below(),Blocks.HOPPER.defaultBlockState(),3);
        h.runAtTickTime(40,()->{var out=(HopperBlockEntity)h.getLevel().getBlockEntity(pos.below());check(out.getItem(0).is(Tier.WOOD.sealed())&&out.getItem(0).get(Packaging.CARGO.get()).count()==512,"Actual top/side/bottom hoppers pack full crate");check(e.buffered()==0&&e.storage.amount(SHELL)==0&&e.storage.amount(OUTPUT)==0,"Machine emptied exactly once");h.succeed();});
    }
    static void hopperUnpack(GameTestHelper h){
        var e=station(h,true);var pos=e.getBlockPos();h.getLevel().setBlock(pos.above(),Blocks.HOPPER.defaultBlockState(),3);((HopperBlockEntity)h.getLevel().getBlockEntity(pos.above())).setItem(0,crate(Tier.WOOD,Items.COAL,17));h.getLevel().setBlock(pos.below(),Blocks.HOPPER.defaultBlockState(),3);
        h.runAtTickTime(180,()->{var out=(HopperBlockEntity)h.getLevel().getBlockEntity(pos.below());int n=0;for(int i=0;i<5;i++)if(out.getItem(i).is(Items.COAL))n+=out.getItem(i).getCount();check(n==17&&e.buffered()==0&&e.storage.amount(INPUT)==0,"Actual hoppers unpack exact contents");h.succeed();});
    }
    static void menuShift(GameTestHelper h){var e=station(h,false);var p=player(h);p.getInventory().setItem(9,new ItemStack(Items.COAL,64));p.getInventory().setItem(10,new ItemStack(Tier.WOOD.empty(),2));StationMenu.open(p,e);var menu=(StationMenu)p.containerMenu;menu.clicked(3,0,ContainerInput.QUICK_MOVE,p);menu.clicked(4,0,ContainerInput.QUICK_MOVE,p);check(e.storage.amount(INPUT)==64&&e.storage.amount(SHELL)==2&&total(p,Items.COAL)==0,"Normal Shift slots route inputs");menu.broadcastChanges();check(menu.preview.getItem(0).is(Items.COAL)&&menu.preview.getItem(0).getCount()==1&&!menu.slots.get(39).mayPickup(p)&&menu.quickMoveStack(p,39).isEmpty(),"Buffer preview cannot be extracted");check(menu.clickMenuButton(p,StationMenu.FLUSH)&&cargo(e).count()==64,"Tail collects physical input before sealing");menu.clicked(2,0,ContainerInput.QUICK_MOVE,p);check(total(p,Tier.WOOD.sealed())==1&&e.storage.amount(OUTPUT)==0,"Shift output takes single crate");h.succeed();}
    static void stale(GameTestHelper h){var e=station(h,false);var p=player(h);put(e,BUFFER,new ItemStack(Items.COAL),3);put(e,SHELL,new ItemStack(Tier.WOOD.empty()),1);StationMenu.open(p,e);var menu=(StationMenu)p.containerMenu;h.getLevel().removeBlock(e.getBlockPos(),false);check(!menu.clickMenuButton(p,StationMenu.FLUSH)&&!menu.stillValid(p),"Old menu cannot operate removed machine");h.succeed();}
    static void recipes(GameTestHelper h){for(boolean unpacking:new boolean[]{false,true}){List<ItemStack> grid=new ArrayList<>();for(int i=0;i<9;i++)grid.add(new ItemStack(Items.OAK_PLANKS));grid.set(1,new ItemStack(Items.IRON_INGOT));grid.set(4,new ItemStack(unpacking?Items.SHEARS:Items.CHEST));var input=CraftingInput.of(3,3,grid);var recipe=h.getLevel().getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING,input,h.getLevel()).orElseThrow().value();check(recipe.assemble(input).is(unpacking?Packaging.UNPACKER_ITEM.get():Packaging.PACKER_ITEM.get()),"Machine recipe output");}h.succeed();}
}
