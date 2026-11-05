package dev.packaging;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.*;

@Mod(Packaging.ID)
public final class Packaging {
    public static final String ID = "packaging";
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    public static final DeferredRegister<DataComponentType<?>> COMPONENTS = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, ID);
    public static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Cargo>> CARGO = COMPONENTS.register("cargo", () -> DataComponentType.<Cargo>builder().persistent(Cargo.CODEC).networkSynchronized(Cargo.STREAM_CODEC).build());
    public static final DeferredBlock<CrateBlock> WOOD = BLOCKS.registerBlock("wood_crate", p -> new CrateBlock(p, Tier.WOOD), () -> BlockBehaviour.Properties.of().strength(1.5f).sound(net.minecraft.world.level.block.SoundType.WOOD));
    public static final DeferredBlock<CrateBlock> IRON = BLOCKS.registerBlock("iron_crate", p -> new CrateBlock(p, Tier.IRON), () -> BlockBehaviour.Properties.of().strength(2.5f).sound(net.minecraft.world.level.block.SoundType.METAL));
    public static final DeferredItem<EmptyCrateItem> EMPTY_WOOD = ITEMS.registerItem("empty_wood_crate", p -> new EmptyCrateItem(p, Tier.WOOD));
    public static final DeferredItem<EmptyCrateItem> EMPTY_IRON = ITEMS.registerItem("empty_iron_crate", p -> new EmptyCrateItem(p, Tier.IRON));
    public static final DeferredItem<SealedCrateItem> SEALED_WOOD = ITEMS.registerItem("wood_crate", p -> new SealedCrateItem(WOOD.get(), p.stacksTo(1)));
    public static final DeferredItem<SealedCrateItem> SEALED_IRON = ITEMS.registerItem("iron_crate", p -> new SealedCrateItem(IRON.get(), p.stacksTo(1)));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CrateEntity>> ENTITY = ENTITIES.register("crate", () -> new BlockEntityType<>(CrateEntity::new, WOOD.get(), IRON.get()));
    public static final DeferredHolder<MenuType<?>, MenuType<CrateMenu>> MENU = MENUS.register("crate", () -> IMenuTypeExtension.create(CrateMenu::new));
    public static final DeferredBlock<StationBlock> PACKER=BLOCKS.registerBlock("packing_station",p->new StationBlock(p,false),()->BlockBehaviour.Properties.of().strength(2.5f).sound(net.minecraft.world.level.block.SoundType.WOOD));
    public static final DeferredBlock<StationBlock> UNPACKER=BLOCKS.registerBlock("unpacking_station",p->new StationBlock(p,true),()->BlockBehaviour.Properties.of().strength(2.5f).sound(net.minecraft.world.level.block.SoundType.WOOD));
    public static final DeferredItem<BlockItem> PACKER_ITEM=ITEMS.registerSimpleBlockItem(PACKER);
    public static final DeferredItem<BlockItem> UNPACKER_ITEM=ITEMS.registerSimpleBlockItem(UNPACKER);
    public static final DeferredHolder<BlockEntityType<?>,BlockEntityType<StationEntity>> STATION_ENTITY=ENTITIES.register("station",()->new BlockEntityType<>(StationEntity::new,PACKER.get(),UNPACKER.get()));
    public static final DeferredHolder<MenuType<?>,MenuType<StationMenu>> STATION_MENU=MENUS.register("station",()->IMenuTypeExtension.create(StationMenu::new));
    static {
        TABS.register("main", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.packaging")).icon(() -> new ItemStack(EMPTY_WOOD.get())).displayItems((p, out) -> { out.accept(EMPTY_WOOD.get()); out.accept(EMPTY_IRON.get()); out.accept(PACKER_ITEM.get()); out.accept(UNPACKER_ITEM.get()); }).build());
    }
    public Packaging(IEventBus bus) {
        bus.addListener((net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent e)->e.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.Item.BLOCK,STATION_ENTITY.get(),(station,side)->station.storage.port(side)));
        COMPONENTS.register(bus); BLOCKS.register(bus); ITEMS.register(bus);
        ENTITIES.register(bus); MENUS.register(bus); TABS.register(bus);
    }
    public static Identifier id(String path) { return Identifier.fromNamespaceAndPath(ID, path); }
}
