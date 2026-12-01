package dev.ic2.fusion;

import ic2.api.recipe.IElectrolyzerRecipeManager.ElectrolyzerOutput;
import ic2.api.recipe.Recipes;
import ic2.core.ref.Ic2Fluids;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.DefaultDataComponentsBoundEvent;
import net.neoforged.neoforge.fluids.*;
import net.neoforged.neoforge.registries.*;

@Mod(Fusion.ID)
public final class Fusion {
  public static final String ID = "ic2_fusion";
  static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
  static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
  static final DeferredRegister<BlockEntityType<?>> TILES =
      DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ID);
  static final DeferredRegister<CreativeModeTab> TABS =
      DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);
  static final DeferredRegister<net.minecraft.world.inventory.MenuType<?>> MENUS =
      DeferredRegister.create(Registries.MENU, ID);
  static final DeferredHolder<
          net.minecraft.world.inventory.MenuType<?>,
          net.minecraft.world.inventory.MenuType<ConsoleMenu>>
      PANEL =
          MENUS.register(
              "console",
              () ->
                  new net.minecraft.world.inventory.MenuType<>(
                      (id, inv) -> new ConsoleMenu(id, null, null),
                      net.minecraft.world.flag.FeatureFlags.DEFAULT_FLAGS));
  public static final DeferredBlock<Block> CASING = part("vessel");
  public static final DeferredBlock<Block> COIL = part("coil");
  public static final DeferredBlock<Block> BLANKET = part("blanket");
  public static final DeferredBlock<Block> RECOVERY = part("recovery");
  public static final DeferredBlock<MachineBlock> DESK = machine("controller");
  public static final DeferredBlock<MachineBlock> TOWER = machine("concentrator");
  public static final DeferredBlock<MachineBlock> BENCH = machine("fuel_bench");
  public static final DeferredItem<Item> EMPTY = ITEMS.registerSimpleItem("empty_box");
  public static final DeferredItem<Item> FUEL = ITEMS.registerSimpleItem("fuel_box");
  static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PlantMachine>> TILE =
      TILES.register(
          "machine",
          () -> new BlockEntityType<>(PlantMachine::create, DESK.get(), TOWER.get(), BENCH.get()));

  private static DeferredBlock<Block> part(String name) {
    var block =
        BLOCKS.registerBlock(
            name, Block::new, () -> BlockBehaviour.Properties.of().strength(3).noOcclusion());
    ITEMS.registerSimpleBlockItem(block);
    return block;
  }

  private static DeferredBlock<MachineBlock> machine(String name) {
    var block =
        BLOCKS.registerBlock(
            name,
            MachineBlock::new,
            () -> BlockBehaviour.Properties.of().strength(4).noOcclusion());
    ITEMS.registerSimpleBlockItem(block);
    return block;
  }

  static final DeferredRegister<FluidType> TYPES =
      DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, ID);
  static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, ID);
  static final DeferredHolder<FluidType, FluidType> GAS_TYPE =
      TYPES.register(
          "deuterium",
          () ->
              new FluidType(
                  FluidType.Properties.create().density(-100).viscosity(500).canDrown(false)));
  static final DeferredHolder<Fluid, BaseFlowingFluid.Source> GAS =
      FLUIDS.register("deuterium", () -> new BaseFlowingFluid.Source(gasProperties()));
  static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOW =
      FLUIDS.register("flowing_deuterium", () -> new BaseFlowingFluid.Flowing(gasProperties()));
  public static final DeferredBlock<LiquidBlock> GAS_BLOCK =
      BLOCKS.registerBlock(
          "fluid_block_deuterium",
          props -> new LiquidBlock(GAS.get(), props),
          () -> BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).noLootTable());
  static final DeferredItem<BucketItem> BUCKET =
      ITEMS.registerItem(
          "deuterium_bucket",
          p -> new BucketItem(GAS.get(), p.stacksTo(1).craftRemainder(Items.BUCKET)));

  private static BaseFlowingFluid.Properties gasProperties() {
    return new BaseFlowingFluid.Properties(GAS_TYPE, GAS, FLOW).bucket(BUCKET).block(GAS_BLOCK);
  }

  public static Fluid deuterium() {
    return GAS.get();
  }

  public Fusion(IEventBus bus) {
    TABS.register(
        "plant",
        () ->
            CreativeModeTab.builder()
                .title(Component.translatable("tab.ic2_fusion"))
                .icon(() -> new ItemStack(DESK.get()))
                .displayItems(
                    (p, out) -> ITEMS.getEntries().forEach(entry -> out.accept(entry.get())))
                .build());
    TYPES.register(bus);
    FLUIDS.register(bus);
    BLOCKS.register(bus);
    ITEMS.register(bus);
    TILES.register(bus);
    TABS.register(bus);
    MENUS.register(bus);
    bus.addListener(
        (net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent event) ->
            event
                .registrar("2")
                .playToClient(
                    ConsoleReading.TYPE,
                    ConsoleReading.CODEC,
                    (reading, ctx) -> {
                      if (ctx.player().containerMenu instanceof ConsoleMenu menu
                          && menu.containerId == reading.menuId()) menu.reading = reading;
                    }));
    NeoForge.EVENT_BUS.addListener(
        EventPriority.LOW,
        (DefaultDataComponentsBoundEvent event) -> {
          if (event.shouldUpdateStaticData()
              && !Recipes.electrolyzer.acceptsFluid(Ic2Fluids.HEAVY_WATER.still()))
            Recipes.electrolyzer.addRecipe(
                Ic2Fluids.HEAVY_WATER.still(),
                100,
                32,
                200,
                new ElectrolyzerOutput(deuterium(), 100, Direction.DOWN),
                new ElectrolyzerOutput(Ic2Fluids.OXYGEN.still(), 50, Direction.UP));
        });
  }
}
