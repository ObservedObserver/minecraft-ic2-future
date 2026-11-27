package dev.firearms;

import net.minecraft.server.level.ServerPlayer;

import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.*;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.*;

@Mod(Firearms.ID)
public final class Firearms {
    public static final String ID = "firearms";
    public static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks(ID);
    public static final DeferredRegister<net.minecraft.world.level.block.entity.BlockEntityType<?>> ENTITIES=DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,ID);
    public static final DeferredRegister<net.minecraft.world.inventory.MenuType<?>> MENUS=DeferredRegister.create(Registries.MENU,ID);
    public static final DeferredRegister<net.minecraft.world.entity.EntityType<?>> VEHICLES = DeferredRegister.create(Registries.ENTITY_TYPE, ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    public static final DeferredRegister<DataComponentType<?>> COMPONENTS = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, ID);
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, ID);
    public static final DeferredRegister<net.minecraft.core.particles.ParticleType<?>> PARTICLES=DeferredRegister.create(Registries.PARTICLE_TYPE,ID);
    public static final DeferredHolder<net.minecraft.core.particles.ParticleType<?>,net.minecraft.core.particles.SimpleParticleType> SMOKE=PARTICLES.register("shot_smoke",()->new net.minecraft.core.particles.SimpleParticleType(false));
    public static final DeferredHolder<net.minecraft.core.particles.ParticleType<?>,net.minecraft.core.particles.SimpleParticleType> IMPACT=PARTICLES.register("impact_mark",()->new net.minecraft.core.particles.SimpleParticleType(false)), CASING=PARTICLES.register("ejected_casing",()->new net.minecraft.core.particles.SimpleParticleType(false)), TRACER=PARTICLES.register("shot_trace",()->new net.minecraft.core.particles.SimpleParticleType(false));
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> ROUNDS = COMPONENTS.register("rounds", () -> DataComponentType.<Integer>builder().persistent(Codec.intRange(0,Ammunition.BELT_CAPACITY)).networkSynchronized(ByteBufCodecs.VAR_INT).build());
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> INSERTED = COMPONENTS.register("inserted", () -> DataComponentType.<Boolean>builder().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());
    public static final DeferredItem<Item> FLAMETHROWER = ITEMS.registerItem("flamethrower", Flamethrower::new);
    public static final DeferredItem<FuelCanister> FUEL_CANISTER = ITEMS.registerItem("fuel_canister", FuelCanister::new);
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> FUEL = COMPONENTS.register("fuel_ticks",
            () -> DataComponentType.<Integer>builder().persistent(Codec.intRange(0, FuelCanister.CAPACITY)).networkSynchronized(ByteBufCodecs.VAR_INT).build());
    public static final DeferredHolder<net.minecraft.core.particles.ParticleType<?>,net.minecraft.core.particles.SimpleParticleType> FLAME_STREAM =
            PARTICLES.register("flame_stream", () -> new net.minecraft.core.particles.SimpleParticleType(false));
    public static final DeferredItem<Item> CARBINE = ITEMS.registerItem("service_carbine", p -> new CarbineItem(p));
    public static final DeferredItem<Item> KAR98K=ITEMS.registerItem("kar98k",p->new CarbineItem(p));
    public static final DeferredItem<Item> RIFLE_AMMO=ITEMS.registerSimpleItem("round_792x57"), RIFLE_CASE=ITEMS.registerSimpleItem("case_792x57"), RIFLE_PROJECTILE=ITEMS.registerSimpleItem("projectile_792"), BOLT_RECEIVER=ITEMS.registerSimpleItem("bolt_receiver"), WOOD_STOCK=ITEMS.registerSimpleItem("wood_stock"), SCOPE=ITEMS.registerSimpleItem("scope_4x"), RED_DOT=ITEMS.registerSimpleItem("red_dot_sight");
    public static final DeferredHolder<DataComponentType<?>,DataComponentType<String>> OPTIC=COMPONENTS.register("optic",()->DataComponentType.<String>builder().persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8).build());
    public static final DeferredHolder<SoundEvent,SoundEvent> RIFLE_SHOT=sound("rifle_shot"),RIFLE_DISTANT=sound("rifle_distant");
    public static final DeferredHolder<SoundEvent,SoundEvent> RIFLE_UNLOCK=sound("rifle_unlock"),RIFLE_EXTRACT=sound("rifle_extract"),RIFLE_FEED=sound("rifle_feed"),RIFLE_LOCK=sound("rifle_lock");
    public static final DeferredItem<Item> AMMO = ITEMS.registerSimpleItem("rifle_round");
    public static final DeferredItem<Item> CASE=ITEMS.registerSimpleItem("cartridge_case"), PROJECTILE=ITEMS.registerSimpleItem("standard_projectile"), POWDER=ITEMS.registerSimpleItem("powder_charge");
    public static final DeferredItem<MagazineItem> MAGAZINE = ITEMS.registerItem("carbine_magazine", p -> new MagazineItem(p.stacksTo(1)));
    public static final DeferredItem<MagazineItem> EXTENDED_MAGAZINE=ITEMS.registerItem("extended_magazine",p->new MagazineItem(p.stacksTo(1))), DRUM_MAGAZINE=ITEMS.registerItem("drum_magazine",p->new MagazineItem(p.stacksTo(1)));
    public static final DeferredItem<Item> MAGAZINE_SHELL=ITEMS.registerSimpleItem("magazine_shell");
    public static final DeferredHolder<DataComponentType<?>,DataComponentType<Integer>> MAGAZINE_CAPACITY=COMPONENTS.register("magazine_capacity",()->DataComponentType.<Integer>builder().persistent(Codec.intRange(30,100)).networkSynchronized(ByteBufCodecs.VAR_INT).build());
    public static final DeferredHolder<DataComponentType<?>,DataComponentType<Integer>> WEAR=COMPONENTS.register("wear",()->DataComponentType.<Integer>builder().persistent(Codec.intRange(0,CarbineItem.LIFE)).networkSynchronized(ByteBufCodecs.VAR_INT).build());
    public static final DeferredItem<Item> RECEIVER=ITEMS.registerSimpleItem("receiver"), BARREL=ITEMS.registerSimpleItem("barrel_assembly"), FURNITURE=ITEMS.registerSimpleItem("furniture"), REPAIR_KIT=ITEMS.registerSimpleItem("repair_kit");
    public static final DeferredBlock<WorkshopBlock> BENCH=BLOCKS.registerBlock("gunsmith_bench",p->new WorkshopBlock(p,false),()->net.minecraft.world.level.block.state.BlockBehaviour.Properties.of().strength(3f).sound(net.minecraft.world.level.block.SoundType.METAL));
    public static final DeferredBlock<WorkshopBlock> LOADER=BLOCKS.registerBlock("magazine_loader",p->new WorkshopBlock(p,true),()->net.minecraft.world.level.block.state.BlockBehaviour.Properties.of().strength(3f).sound(net.minecraft.world.level.block.SoundType.METAL));
    public static final DeferredItem<MagazineItem> AMMO_BELT = ITEMS.registerItem("ammo_belt", p -> new MagazineItem(p.stacksTo(1)));
    public static final DeferredBlock<AmmoBoxBlock> AMMO_BOX = ammoBox("ammo_box", AmmoBoxEntity.SLOTS);
    public static final DeferredBlock<AmmoBoxBlock> LARGE_AMMO_BOX = ammoBox("large_ammo_box", AmmoBoxEntity.LARGE_SLOTS);
    public static final DeferredItem<BlockItem> AMMO_BOX_ITEM = ITEMS.registerSimpleBlockItem(AMMO_BOX);
    public static final DeferredItem<BlockItem> LARGE_AMMO_BOX_ITEM = ITEMS.registerSimpleBlockItem(LARGE_AMMO_BOX);
    public static final DeferredHolder<net.minecraft.world.level.block.entity.BlockEntityType<?>, net.minecraft.world.level.block.entity.BlockEntityType<AmmoBoxEntity>> AMMO_BOX_ENTITY =
            ENTITIES.register("ammo_box", () -> new net.minecraft.world.level.block.entity.BlockEntityType<>(AmmoBoxEntity::new, AMMO_BOX.get(), LARGE_AMMO_BOX.get()));
    public static final DeferredHolder<MenuType<?>, MenuType<ChestMenu>> AMMO_BOX_MENU = ammoBoxMenu("ammo_box", AmmoBoxEntity.SLOTS);
    public static final DeferredHolder<MenuType<?>, MenuType<ChestMenu>> LARGE_AMMO_BOX_MENU = ammoBoxMenu("large_ammo_box", AmmoBoxEntity.LARGE_SLOTS);

    private static DeferredBlock<AmmoBoxBlock> ammoBox(String name, int slots) {
        return BLOCKS.registerBlock(name, p -> new AmmoBoxBlock(p, slots),
                () -> net.minecraft.world.level.block.state.BlockBehaviour.Properties.of().strength(3f)
                        .sound(net.minecraft.world.level.block.SoundType.METAL).noOcclusion());
    }

    private static DeferredHolder<MenuType<?>, MenuType<ChestMenu>> ammoBoxMenu(String name, int slots) {
        return MENUS.register(name, () -> new MenuType<>((id, inventory) ->
                new AmmoBoxMenu(id, inventory, new SimpleContainer(slots)), net.minecraft.world.flag.FeatureFlags.DEFAULT_FLAGS));
    }
    private static DeferredBlock<HeavyMachineGunBlock> emplacement(String name) {
        return BLOCKS.registerBlock(name, HeavyMachineGunBlock::new,
                () -> net.minecraft.world.level.block.state.BlockBehaviour.Properties.of().strength(5f, 8f)
                        .sound(net.minecraft.world.level.block.SoundType.METAL).noOcclusion()
                        .pushReaction(net.minecraft.world.level.material.PushReaction.IMMOVEABLE));
    }
    public static final DeferredBlock<HeavyMachineGunBlock> HEAVY_GUN = emplacement("heavy_machine_gun");
    public static final DeferredBlock<HeavyMachineGunBlock> VULCAN_GUN = emplacement("vulcan_machine_gun");
    public static final DeferredItem<BlockItem> HEAVY_GUN_ITEM = ITEMS.registerSimpleBlockItem(HEAVY_GUN);
    public static final DeferredItem<BlockItem> VULCAN_GUN_ITEM = ITEMS.registerSimpleBlockItem(VULCAN_GUN);
    public static final DeferredHolder<net.minecraft.world.level.block.entity.BlockEntityType<?>,net.minecraft.world.level.block.entity.BlockEntityType<HeavyMachineGunStation>> HEAVY_STATION =
            ENTITIES.register("heavy_machine_gun", () -> new net.minecraft.world.level.block.entity.BlockEntityType<>(HeavyMachineGunStation::new, HEAVY_GUN.get(), VULCAN_GUN.get()));
    public static final DeferredHolder<net.minecraft.world.entity.EntityType<?>,net.minecraft.world.entity.EntityType<GunnerSeat>> GUNNER_SEAT =
            VEHICLES.register("gunner_seat", id -> net.minecraft.world.entity.EntityType.Builder.of(GunnerSeat::new, net.minecraft.world.entity.MobCategory.MISC)
                    .sized(.1f, .1f).noSummon().build(net.minecraft.resources.ResourceKey.create(Registries.ENTITY_TYPE, id)));
    public static final DeferredItem<BlockItem> BENCH_ITEM=ITEMS.registerSimpleBlockItem(BENCH),LOADER_ITEM=ITEMS.registerSimpleBlockItem(LOADER);
    public static final DeferredHolder<net.minecraft.world.level.block.entity.BlockEntityType<?>,net.minecraft.world.level.block.entity.BlockEntityType<WorkshopEntity>> WORKSHOP_ENTITY=ENTITIES.register("workshop",()->new net.minecraft.world.level.block.entity.BlockEntityType<>(WorkshopEntity::new,BENCH.get(),LOADER.get()));
    public static final DeferredHolder<net.minecraft.world.inventory.MenuType<?>,net.minecraft.world.inventory.MenuType<WorkshopMenu>> WORKSHOP_MENU=MENUS.register("workshop",()->net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create(WorkshopMenu::new));
    public static final DeferredHolder<SoundEvent,SoundEvent> SHOT = sound("carbine_shot"), RELOAD = sound("carbine_reload"), EMPTY = sound("carbine_empty"), LOAD = sound("magazine_load"), HIT = sound("hit"), HEAD = sound("headshot"), DISTANT = sound("carbine_distant"), MAG_OUT = sound("mag_out"), MAG_IN = sound("mag_in"), BOLT = sound("bolt");
    public static final DeferredHolder<SoundEvent,SoundEvent> VULCAN_FIRE_LOOP = sound("vulcan_fire_loop");
    public static final DeferredHolder<SoundEvent,SoundEvent> VULCAN_MOTOR_LOOP = sound("vulcan_motor_loop");
    private static DeferredHolder<SoundEvent,SoundEvent> sound(String s) { return SOUNDS.register(s, () -> SoundEvent.createVariableRangeEvent(id(s))); }
    public static Identifier id(String s) { return Identifier.fromNamespaceAndPath(ID,s); }
    public static int rounds(ItemStack s) { return Math.clamp(s.getOrDefault(ROUNDS.get(),0),0,capacity(s)); }
    public static ItemStack magazine(int n) { ItemStack s = new ItemStack(MAGAZINE.get()); s.set(ROUNDS.get(),Math.clamp(n,0,30)); return s; }
    public static int capacity(ItemStack s) {return s.is(KAR98K.get())?5:s.is(CARBINE.get())?magazineType(s):Math.max(30,Ammunition.magazineCapacity(s));}
    public static int magazineType(ItemStack s){int n=s.getOrDefault(MAGAZINE_CAPACITY.get(),30);return n==45||n==100?n:30;}
    public static ItemStack magazine(int n,int capacity){var s=new ItemStack(capacity==100?DRUM_MAGAZINE.get():capacity==45?EXTENDED_MAGAZINE.get():MAGAZINE.get());s.set(ROUNDS.get(),Math.clamp(n,0,capacity));return s;}
    public Firearms(IEventBus bus) {
        VEHICLES.register(bus); PARTICLES.register(bus); COMPONENTS.register(bus); BLOCKS.register(bus); ITEMS.register(bus); SOUNDS.register(bus); ENTITIES.register(bus); MENUS.register(bus);
        bus.addListener((net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent e)->e.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.Item.BLOCK,WORKSHOP_ENTITY.get(),(station,side)->new net.neoforged.neoforge.transfer.item.WorldlyContainerWrapper(station,side)));
        TABS.register("main", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.firearms")).icon(() -> new ItemStack(CARBINE.get())).displayItems((p,out) -> { out.accept(CARBINE.get());out.accept(KAR98K.get());out.accept(RIFLE_AMMO.get());out.accept(RIFLE_CASE.get());out.accept(RIFLE_PROJECTILE.get());out.accept(BOLT_RECEIVER.get());out.accept(WOOD_STOCK.get());out.accept(SCOPE.get());out.accept(RED_DOT.get()); out.accept(EXTENDED_MAGAZINE.get());out.accept(DRUM_MAGAZINE.get());out.accept(MAGAZINE_SHELL.get());out.accept(MAGAZINE.get()); out.accept(magazine(30)); out.accept(AMMO.get());out.accept(CASE.get());out.accept(PROJECTILE.get());out.accept(POWDER.get());out.accept(RECEIVER.get());out.accept(BARREL.get());out.accept(FURNITURE.get());out.accept(REPAIR_KIT.get());out.accept(BENCH_ITEM.get());out.accept(LOADER_ITEM.get());out.accept(HEAVY_GUN_ITEM.get());out.accept(VULCAN_GUN_ITEM.get());out.accept(AMMO_BELT.get());out.accept(AMMO_BOX_ITEM.get());out.accept(LARGE_AMMO_BOX_ITEM.get());out.accept(FLAMETHROWER.get());out.accept(FUEL_CANISTER.get()); }).build()); TABS.register(bus);
        bus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar("19").playToServer(UseMountedGun.TYPE,UseMountedGun.CODEC,UseMountedGun::handle).playToServer(MountedShot.TYPE,MountedShot.CODEC,MountedShot::handle).playToServer(GunInput.TYPE,GunInput.CODEC,GunInput::handle).playToServer(ShoulderInput.TYPE,ShoulderInput.CODEC,ShoulderInput::handle).playToClient(GunFeedback.TYPE,GunFeedback.CODEC,GunFeedback::handle).playToClient(ShotVisual.TYPE,ShotVisual.CODEC,ShotVisual::handle).playToClient(AimPose.TYPE,AimPose.CODEC,AimPose::handle));
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> { if(e.getEntity() instanceof net.minecraft.server.level.ServerPlayer p) { GunService.tick(p); Flamethrower.tick(p); } });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerRespawnEvent e) -> {if(e.getEntity() instanceof ServerPlayer p){GunService.clear(p);Flamethrower.stop(p);}});
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent e) -> {if(e.getEntity() instanceof ServerPlayer p){GunService.clear(p);Flamethrower.stop(p);}});
    }
}
