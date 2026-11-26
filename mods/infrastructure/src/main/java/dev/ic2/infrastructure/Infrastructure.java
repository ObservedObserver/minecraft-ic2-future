package dev.ic2.infrastructure;

import dev.ic2.infrastructure.boring.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.*;

/** Owns construction vehicles; IC2 remains a required, separately installed mod. */
@Mod(Infrastructure.ID)
public final class Infrastructure {
  public static final String ID = "ic2_infrastructure";
  public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
  public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ID);
  public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, ID);
  public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);

  public static final DeferredItem<BoringMachineItem> BORING_MACHINE = ITEMS.registerItem("boring_machine", p -> new BoringMachineItem(p.stacksTo(1)));
  public static final DeferredItem<Item> BORING_HEAD_3 = ITEMS.registerItem("boring_head_3", p -> new Item(p.durability(8192)));
  public static final DeferredItem<Item> BORING_HEAD_4 = ITEMS.registerItem("boring_head_4", p -> new Item(p.durability(32768)));
  public static final DeferredItem<Item> BORING_HEAD_5 = ITEMS.registerItem("boring_head_5", p -> new Item(p.durability(131072)));
  public static final DeferredItem<Item> BORING_HEAD_7 = ITEMS.registerItem("boring_head_7", p -> new Item(p.durability(524288)));
  public static final DeferredItem<Item> BORING_WATER = cartridge("boring_water");
  public static final DeferredItem<Item> BORING_COOLING = cartridge("boring_cooling");
  public static final DeferredItem<Item> BORING_LINING = cartridge("boring_lining");
  public static final DeferredItem<Item> BORING_LINING_ADVANCED = cartridge("boring_lining_advanced");
  public static final DeferredItem<Item> BORING_CARGO = cartridge("boring_cargo");
  public static final DeferredItem<Item> BORING_GENERATOR = cartridge("boring_generator");
  public static final DeferredHolder<EntityType<?>, EntityType<BoringMachineEntity>> BORING_ENTITY = ENTITIES.register("boring_machine", () ->
      EntityType.Builder.<BoringMachineEntity>of(BoringMachineEntity::new, MobCategory.MISC)
          .fireImmune().sized(3F, 2.3125F).clientTrackingRange(10).updateInterval(1)
          .build(ResourceKey.create(Registries.ENTITY_TYPE, id("boring_machine"))));
  public static final DeferredHolder<MenuType<?>, MenuType<BoringMenu>> BORING_MENU = MENUS.register("boring_machine", () -> new MenuType<>(BoringMenu::new, net.minecraft.world.flag.FeatureFlags.DEFAULT_FLAGS));

  static {
    TABS.register("main", () -> CreativeModeTab.builder()
        .title(Component.translatable("itemGroup.ic2_infrastructure"))
        .icon(() -> new ItemStack(BORING_MACHINE.get()))
        .displayItems((parameters, output) -> ITEMS.getEntries().forEach(item -> output.accept(item.get())))
        .build());
  }

  public Infrastructure(IEventBus bus, ModContainer container) {
    dev.ic2.infrastructure.quarry.QuarryRegistry.register(bus);
    dev.ic2.infrastructure.hopper.HopperRegistry.register(bus);
    ITEMS.register(bus);
    ENTITIES.register(bus);
    MENUS.register(bus);
    TABS.register(bus);
    container.registerConfig(ModConfig.Type.LOCAL, InfrastructureConfig.SPEC);
    bus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("5")
        .playToServer(BoringInput.TYPE, BoringInput.CODEC, BoringInput::handle));
  }

  private static DeferredItem<Item> cartridge(String name) {
    return ITEMS.registerItem(name, p -> new Item(p.stacksTo(1)));
  }

  public static Identifier id(String path) {
    return Identifier.fromNamespaceAndPath(ID, path);
  }
}
