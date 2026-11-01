package dev.logistics;

import java.util.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.*;
import net.neoforged.neoforge.capabilities.*;

@Mod(Logistics.ID)
public final class Logistics {
    public static final String ID="logistics";
    public static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks(ID);
    public static final DeferredRegister.Items ITEMS=DeferredRegister.createItems(ID);
    public static final DeferredRegister<BlockEntityType<?>> ENTITIES=DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,ID);
    public static final DeferredRegister<CreativeModeTab> TABS=DeferredRegister.create(Registries.CREATIVE_MODE_TAB,ID);
    public static final List<DeferredBlock<ConveyorBlock>> BELTS=new ArrayList<>();
    public static final List<DeferredBlock<InserterBlock>> INSERTERS=new ArrayList<>();
    static {
        for (Tier tier:Tier.values()) {
            var belt=BLOCKS.registerBlock(tier.id+"_conveyor",p->new ConveyorBlock(p,tier),()->BlockBehaviour.Properties.of().strength(1.5f).noOcclusion());
            var arm=BLOCKS.registerBlock(tier.id+"_inserter",p->new InserterBlock(p,tier),()->BlockBehaviour.Properties.of().strength(1.5f).noOcclusion());
            BELTS.add(belt); INSERTERS.add(arm);
            ITEMS.registerSimpleBlockItem(belt); ITEMS.registerSimpleBlockItem(arm);
        }
    }
    public static final DeferredItem<ConfiguratorItem> CONFIGURATOR=ITEMS.registerItem("configurator",ConfiguratorItem::new,()->new Item.Properties().stacksTo(1));
    public static final DeferredItem<RouteItem> PLANNER=ITEMS.registerItem("route_planner",RouteItem::new,()->new Item.Properties().stacksTo(1));
    public static final DeferredHolder<BlockEntityType<?>,BlockEntityType<ConveyorEntity>> BELT_ENTITY=ENTITIES.register("conveyor",()->new BlockEntityType<>(ConveyorEntity::new,BELTS.stream().map(DeferredBlock::get).toArray(Block[]::new)));
    public static final DeferredHolder<BlockEntityType<?>,BlockEntityType<InserterEntity>> INSERTER_ENTITY=ENTITIES.register("inserter",()->new BlockEntityType<>(InserterEntity::new,INSERTERS.stream().map(DeferredBlock::get).toArray(Block[]::new)));
    static {
        TABS.register("main",()->CreativeModeTab.builder().title(Component.translatable("itemGroup.logistics")).icon(()->new ItemStack(BELTS.getFirst().get())).displayItems((p,out)->{for(var b:BELTS)out.accept(b.get());for(var b:INSERTERS)out.accept(b.get());out.accept(CONFIGURATOR.get());out.accept(PLANNER.get());}).build());
    }
    public Logistics(IEventBus bus, net.neoforged.fml.ModContainer container) {
        container.registerConfig(net.neoforged.fml.config.ModConfig.Type.LOCAL, LogisticsConfig.SPEC);
        bus.addListener(RouteHeight::register);
        BLOCKS.register(bus); ITEMS.register(bus); ENTITIES.register(bus); TABS.register(bus);
        bus.addListener((RegisterCapabilitiesEvent e)->e.registerBlockEntity(Capabilities.Item.BLOCK,BELT_ENTITY.get(),(b,side)->b.port(side)));
        bus.addListener(LogisticsTests::functions); bus.addListener(LogisticsTests::tests);
        NeoForge.EVENT_BUS.addListener(LogisticsNetwork::tick);
    }
    public static Identifier id(String s) { return Identifier.fromNamespaceAndPath(ID,s); }
}
