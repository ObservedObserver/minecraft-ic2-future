package dev.packaging.test;

import dev.packaging.*;
import java.util.*;
import java.util.function.Consumer;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.item.ItemResource;

@Mod("packaging_tests")
public final class PackagingTests {
    private static final Map<String,Consumer<GameTestHelper>> CASES = new LinkedHashMap<>();
    static {
        for (Tier tier : Tier.values()) {
            for (int count : new int[]{1,63,64,65,tier.stacks*64-1,tier.stacks*64}) CASES.put(tier.name().toLowerCase()+"_roundtrip_"+count, h -> roundtrip(h,tier,count));
            CASES.put(tier.name().toLowerCase()+"_pearls", h -> pearls(h,tier));
            CASES.put(tier.name().toLowerCase()+"_over_capacity", h -> overCapacity(h,tier));
            CASES.put(tier.name().toLowerCase()+"_placement_save_break", h -> placement(h,tier));
            CASES.put(tier.name().toLowerCase()+"_recipe", h -> recipe(h,tier));
        }
        CASES.put("components_exact", PackagingTests::components);
        CASES.put("no_output_room", PackagingTests::fullSeal);
        CASES.put("unpack_full_and_merge", PackagingTests::fullUnpack);
        CASES.put("offhand_roundtrip", PackagingTests::offhand);
        CASES.put("stale_source_and_repeat", PackagingTests::stale);
        CASES.put("no_staging_storage", PackagingTests::cancel);
        CASES.put("forbidden_inputs", PackagingTests::forbidden);
        CASES.put("container_insertion", PackagingTests::containers);
        CASES.put("block_unpack_once", PackagingTests::blockUnpack);
        CASES.put("protected_unpack", PackagingTests::protectedUnpack);
        CASES.put("invalid_cargo", PackagingTests::invalid);
        CASES.put("codec_components", PackagingTests::codec);
    }
    public PackagingTests(IEventBus bus) { new StationTests(bus); bus.addListener(this::functions); bus.addListener(this::tests); }
    private void functions(RegisterEvent event) {
        if (event.getRegistryKey() == Registries.TEST_FUNCTION) CASES.forEach((name,test) -> event.register(Registries.TEST_FUNCTION, Packaging.id(name), () -> test));
    }
    private void tests(RegisterGameTestsEvent event) {
        var environment=event.registerEnvironment(Packaging.id("packaging"),new TestEnvironmentDefinition.AllOf(List.of()));
        CASES.forEach((name,test)->event.registerTest(Packaging.id(name),new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION,Packaging.id(name)),new TestData<>(environment,Packaging.id("empty"),200,0,true))));
    }
    private static void check(boolean ok,String message) { if(!ok) throw new IllegalStateException(message); }
    private static ServerPlayer player(GameTestHelper h) {
        var p=h.makeMockServerPlayerInLevel();
        // The headless fake connection has no handshake; declare only the menu channel for this fixture.
        net.neoforged.neoforge.network.registration.ChannelAttributes.getOrCreateAdHocChannels(p.connection.getConnection()).add(net.minecraft.resources.Identifier.fromNamespaceAndPath("neoforge","advanced_open_screen"));
        p.setGameMode(GameType.SURVIVAL);p.setPos(Vec3.atCenterOf(h.absolutePos(new BlockPos(3,2,3))));return p;
    }
    private static CrateMenu open(ServerPlayer player, InteractionHand hand) {
        var result=player.gameMode.useItem(player,player.level(),player.getItemInHand(hand),hand);
        check(result.consumesAction()&&player.containerMenu instanceof CrateMenu,"Native item use opens production menu");return (CrateMenu)player.containerMenu;
    }
    private static void fill(ServerPlayer p, ItemStack sample,int count) {
        for(int i=1;count>0;i++){int n=Math.min(count,sample.getMaxStackSize());p.getInventory().setItem(i,sample.copyWithCount(n));count-=n;}
    }
    private static int total(ServerPlayer p,Item item) {
        int n=0;for(int i=0;i<p.getInventory().getContainerSize();i++)if(p.getInventory().getItem(i).is(item))n+=p.getInventory().getItem(i).getCount();return n;
    }
    private static ItemStack cargo(Tier tier,Item item,int count) { return new Cargo(new ItemStackTemplate(item),count).sealed(tier); }
    private static ItemStack find(ServerPlayer p,Item item) {
        for(int i=0;i<36;i++)if(p.getInventory().getItem(i).is(item))return p.getInventory().getItem(i);throw new IllegalStateException("Missing output");
    }
    private static void moveToHand(ServerPlayer p, Item item) {
        for(int i=0;i<36;i++)if(p.getInventory().getItem(i).is(item)){p.getInventory().setSelectedSlot(i<9?i:0);if(i>=9){ItemStack old=p.getInventory().getItem(0);p.getInventory().setItem(0,p.getInventory().getItem(i));p.getInventory().setItem(i,old);}return;}
        throw new IllegalStateException("Missing crate");
    }
    private static void roundtrip(GameTestHelper h,Tier tier,int count) {
        var p=player(h);p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(tier.empty(),2));fill(p,new ItemStack(Items.COBBLESTONE),count);
        var menu=open(p,InteractionHand.MAIN_HAND);menu.clickMenuButton(p,CrateMenu.SELECT+1);
        check(menu.clickMenuButton(p,CrateMenu.SEAL),"Seal succeeds");
        check(total(p,tier.empty())==1&&total(p,Items.COBBLESTONE)==0&&total(p,tier.sealed())==1,"Seal conservation");
        check(find(p,tier.sealed()).get(Packaging.CARGO.get()).count()==count,"Exact packed count");
        moveToHand(p,tier.sealed());menu=open(p,InteractionHand.MAIN_HAND);check(menu.clickMenuButton(p,CrateMenu.UNPACK),"Unpack succeeds");
        check(total(p,tier.sealed())==0&&total(p,Items.COBBLESTONE)==count&&total(p,tier.empty())==1,"No shell returned, exact cargo restored");h.succeed();
    }
    private static void pearls(GameTestHelper h,Tier tier){
        var p=player(h);p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(tier.empty()));fill(p,new ItemStack(Items.ENDER_PEARL),tier.stacks*16+1);
        var m=open(p,InteractionHand.MAIN_HAND);m.clickMenuButton(p,CrateMenu.SELECT+1);check(m.data.get(0)==tier.stacks*16,"Native stack size capacity");m.clickMenuButton(p,CrateMenu.SEAL);check(total(p,Items.ENDER_PEARL)==1,"Overflow stays in inventory");h.succeed();
    }
    private static void overCapacity(GameTestHelper h,Tier tier){
        var p=player(h);p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(tier.empty()));fill(p,new ItemStack(Items.STONE),tier.stacks*64+1);
        check(Packing.seal(p.getInventory(),0,tier,new ItemStack(Items.STONE),tier.stacks*64+1)==null,"Oversized request rejected");check(total(p,Items.STONE)==tier.stacks*64+1&&total(p,tier.empty())==1,"Rejected plan unchanged");h.succeed();
    }
    private static void components(GameTestHelper h){
        var p=player(h);p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Tier.WOOD.empty()));
        var named=new ItemStack(Items.STONE,50);named.set(DataComponents.CUSTOM_NAME,Component.literal("sample"));
        p.getInventory().setItem(1,named.copy());p.getInventory().setItem(2,new ItemStack(Items.STONE,64));p.getInventory().setItem(3,named.copyWithCount(20));
        var m=open(p,InteractionHand.MAIN_HAND);m.clickMenuButton(p,CrateMenu.SELECT+1);check(m.data.get(0)==70,"Only exact components counted");m.clickMenuButton(p,CrateMenu.SEAL);
        var c=find(p,Tier.WOOD.sealed()).get(Packaging.CARGO.get());check(c.count()==70&&ItemStack.matches(c.sample(),named.copyWithCount(1))&&total(p,Items.STONE)==64,"Components preserved, plain stacks untouched");h.succeed();
    }
    private static void fullSeal(GameTestHelper h){
        var p=player(h);for(int i=0;i<36;i++)p.getInventory().setItem(i,new ItemStack(Items.DIRT,64));p.getInventory().setItem(0,new ItemStack(Tier.WOOD.empty(),2));p.getInventory().setItem(1,new ItemStack(Items.STONE,64));
        var m=open(p,InteractionHand.MAIN_HAND);m.clickMenuButton(p,CrateMenu.SELECT+1);m.clickMenuButton(p,CrateMenu.QUANTITY+1);
        check(!m.clickMenuButton(p,CrateMenu.SEAL),"No output slot fails");check(total(p,Tier.WOOD.empty())==2&&total(p,Items.STONE)==64,"Failure keeps all input");h.succeed();
    }
    private static void fullUnpack(GameTestHelper h){
        var p=player(h);for(int i=0;i<36;i++)p.getInventory().setItem(i,new ItemStack(Items.DIRT,64));p.setItemInHand(InteractionHand.MAIN_HAND,cargo(Tier.WOOD,Items.STONE,65));
        var m=open(p,InteractionHand.MAIN_HAND);check(!m.clickMenuButton(p,CrateMenu.UNPACK),"Freed crate slot only fits 64");check(total(p,Items.STONE)==0&&total(p,Tier.WOOD.sealed())==1,"Failed unpack unchanged");
        p.getInventory().setItem(1,new ItemStack(Items.STONE,63));check(m.clickMenuButton(p,CrateMenu.UNPACK),"Merge one plus freed crate slot");check(total(p,Items.STONE)==128&&total(p,Tier.WOOD.sealed())==0,"Merged exact count");h.succeed();
    }
    private static void offhand(GameTestHelper h){
        var p=player(h);p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(Tier.WOOD.empty()));fill(p,new ItemStack(Items.COAL),99);
        var m=open(p,InteractionHand.OFF_HAND);m.clickMenuButton(p,CrateMenu.SELECT+1);m.clickMenuButton(p,CrateMenu.SEAL);check(p.getOffhandItem().isEmpty()&&total(p,Items.COAL)==0,"Offhand shell consumed");
        var stack=find(p,Tier.WOOD.sealed()).copy();for(int i=0;i<36;i++)if(p.getInventory().getItem(i).is(Tier.WOOD.sealed()))p.getInventory().setItem(i,ItemStack.EMPTY);p.setItemInHand(InteractionHand.OFF_HAND,stack);
        check(open(p,InteractionHand.OFF_HAND).clickMenuButton(p,CrateMenu.UNPACK)&&p.getOffhandItem().isEmpty()&&total(p,Items.COAL)==99,"Offhand unpack exact");h.succeed();
    }
    private static void stale(GameTestHelper h){
        var p=player(h);p.setItemInHand(InteractionHand.MAIN_HAND,cargo(Tier.WOOD,Items.STONE,12));var m=open(p,InteractionHand.MAIN_HAND);
        p.setItemInHand(InteractionHand.MAIN_HAND,cargo(Tier.WOOD,Items.STONE,13));check(!m.clickMenuButton(p,CrateMenu.UNPACK)&&total(p,Items.STONE)==0,"Changed source cannot redeem old cargo");
        m=open(p,InteractionHand.MAIN_HAND);m.clickMenuButton(p,CrateMenu.UNPACK);check(!m.clickMenuButton(p,CrateMenu.UNPACK)&&total(p,Items.STONE)==13,"Repeat does not duplicate");h.succeed();
    }
    private static void cancel(GameTestHelper h){
        var p=player(h);p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Tier.WOOD.empty()));fill(p,new ItemStack(Items.STONE),100);
        var m=open(p,InteractionHand.MAIN_HAND);m.clickMenuButton(p,CrateMenu.SELECT+1);p.closeContainer();check(total(p,Items.STONE)==100&&total(p,Tier.WOOD.empty())==1&&total(p,Tier.WOOD.sealed())==0,"Preview stores nothing");h.succeed();
    }
    private static void forbidden(GameTestHelper h){
        for(Item i:List.of(Items.BUNDLE,Items.SHULKER_BOX,Items.IRON_PICKAXE,Items.WATER_BUCKET,Tier.WOOD.empty(),Tier.IRON.empty()))check(!Packing.allowed(new ItemStack(i)),"Reject "+i);
        check(!Packing.allowed(cargo(Tier.WOOD,Items.STONE,1)),"No nested cargo");
        var stack=new ItemStack(Items.STONE);stack.set(DataComponents.CONTAINER,net.minecraft.world.item.component.ItemContainerContents.fromItems(List.of(new ItemStack(Items.DIAMOND))));check(!Packing.allowed(stack),"Content component rejected even on stone");h.succeed();
    }
    private static void containers(GameTestHelper h){
        var sealed=cargo(Tier.WOOD,Items.STONE,100);check(!new ShulkerBoxSlot(new SimpleContainer(27),0,0,0).mayPlace(sealed),"Shulker rejects");check(!net.minecraft.world.item.component.BundleContents.canItemBeInBundle(sealed),"Bundle rejects");
        var pos=h.absolutePos(new BlockPos(2,2,2));h.getLevel().setBlock(pos,Blocks.CHEST.defaultBlockState(),3);var chest=(ChestBlockEntity)h.getLevel().getBlockEntity(pos);
        var handler=h.getLevel().getCapability(Capabilities.Item.BLOCK,pos,Direction.UP);try(var tx=Transaction.openRoot()){check(handler.insert(ItemResource.of(sealed),1,tx)==1,"Normal chest accepts whole crate");tx.commit();}check(chest.getItem(0).get(Packaging.CARGO.get()).count()==100,"Chest preserves cargo");h.succeed();
    }
    private static CrateEntity place(GameTestHelper h,ServerPlayer p,Tier tier){
        var floor=h.absolutePos(new BlockPos(3,1,3));h.getLevel().setBlock(floor,Blocks.STONE.defaultBlockState(),3);p.setPos(Vec3.atCenterOf(floor.north(2).above()));
        p.setItemInHand(InteractionHand.MAIN_HAND,cargo(tier,Items.COAL,77));var hit=new BlockHitResult(Vec3.atCenterOf(floor).add(0,.5,0),Direction.UP,floor,false);
        check(p.gameMode.useItemOn(p,h.getLevel(),p.getMainHandItem(),InteractionHand.MAIN_HAND,hit).consumesAction(),"Native placement");
        var entity=(CrateEntity)h.getLevel().getBlockEntity(floor.above());check(entity!=null&&entity.cargo.count()==77&&p.getMainHandItem().isEmpty(),"Placement transfers once");return entity;
    }
    private static void placement(GameTestHelper h,Tier tier){
        var p=player(h);var entity=place(h,p,tier);var tag=entity.saveWithFullMetadata(h.getLevel().registryAccess());var clone=new CrateEntity(entity.getBlockPos(),entity.getBlockState());clone.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING,h.getLevel().registryAccess(),tag));check(clone.cargo.equals(entity.cargo),"Block save/load retains cargo");
        var pos=entity.getBlockPos();h.getLevel().destroyBlock(pos,true);var drops=h.getLevel().getEntitiesOfClass(ItemEntity.class,new AABB(pos).inflate(1));
        check(drops.size()==1&&drops.getFirst().getItem().is(tier.sealed())&&drops.getFirst().getItem().get(Packaging.CARGO.get()).count()==77,"Break drops sealed crate only");h.succeed();
    }
    private static void blockUnpack(GameTestHelper h){
        var p=player(h);var entity=place(h,p,Tier.WOOD);CrateMenu.openBlock(p,entity);var m=(CrateMenu)p.containerMenu;check(m.clickMenuButton(p,CrateMenu.UNPACK),"Block unpack succeeds");check(!m.clickMenuButton(p,CrateMenu.UNPACK)&&total(p,Items.COAL)==77&&h.getLevel().isEmptyBlock(entity.getBlockPos()),"Block removed, cargo once");h.succeed();
    }
    private static void protectedUnpack(GameTestHelper h){
        var p=player(h);var entity=place(h,p,Tier.WOOD);Consumer<BreakBlockEvent> listener=e->{if(e.getPos().equals(entity.getBlockPos()))e.setCanceled(true);};NeoForge.EVENT_BUS.addListener(listener);
        try{CrateMenu.openBlock(p,entity);check(!((CrateMenu)p.containerMenu).clickMenuButton(p,CrateMenu.UNPACK),"Protection veto");check(total(p,Items.COAL)==0&&entity.cargo.count()==77&&!entity.isRemoved(),"Protected crate unchanged");}finally{NeoForge.EVENT_BUS.unregister(listener);}h.succeed();
    }
    private static void invalid(GameTestHelper h){
        var p=player(h);p.setItemInHand(InteractionHand.MAIN_HAND,cargo(Tier.WOOD,Items.STONE,513));check(!open(p,InteractionHand.MAIN_HAND).clickMenuButton(p,CrateMenu.UNPACK)&&total(p,Items.STONE)==0&&total(p,Tier.WOOD.sealed())==1,"Oversize cargo never redeemed");h.succeed();
    }
    private static void codec(GameTestHelper h){
        var sample=new ItemStack(Items.STONE);sample.set(DataComponents.CUSTOM_NAME,Component.literal("保存测试"));var input=new Cargo(ItemStackTemplate.fromNonEmptyStack(sample,1),1024).sealed(Tier.IRON);
        var ops=h.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);var saved=ItemStack.CODEC.encodeStart(ops,input).getOrThrow();var restored=ItemStack.CODEC.parse(ops,saved).getOrThrow();check(ItemStack.matches(input,restored),"Item codec count and exact components");h.succeed();
    }
    private static void recipe(GameTestHelper h,Tier tier){
        List<ItemStack> grid=new ArrayList<>();for(int i=0;i<9;i++)grid.add(tier==Tier.IRON?new ItemStack(Items.IRON_INGOT):ItemStack.EMPTY);
        grid.set(4,new ItemStack(tier==Tier.IRON?Tier.WOOD.empty():Items.CHEST));if(tier==Tier.WOOD)for(int i:new int[]{1,3,5,7})grid.set(i,new ItemStack(Items.IRON_NUGGET));
        var input=CraftingInput.of(3,3,grid);var recipe=h.getLevel().getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING,input,h.getLevel()).orElseThrow().value();
        var result=recipe.assemble(input);check(result.is(tier.empty())&&result.getCount()==1,"Correct recipe output");
        grid.set(4,cargo(Tier.WOOD,Items.DIAMOND,64));check(!recipe.matches(CraftingInput.of(3,3,grid),h.getLevel()),"Sealed crate not consumed in upgrade");h.succeed();
    }
}
