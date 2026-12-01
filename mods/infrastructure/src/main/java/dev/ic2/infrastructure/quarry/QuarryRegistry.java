package dev.ic2.infrastructure.quarry;

import dev.ic2.infrastructure.Infrastructure;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.registries.*;

public final class QuarryRegistry {
  public static final DeferredRegister.Blocks BLOCKS =
      DeferredRegister.createBlocks(Infrastructure.ID);
  public static final DeferredRegister<BlockEntityType<?>> TILES =
      DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Infrastructure.ID);
  public static final DeferredBlock<QuarryBlock> MINER =
      BLOCKS.registerBlock(
          "blast_miner",
          p -> new QuarryBlock(p, false),
          () -> BlockBehaviour.Properties.of().strength(4).noOcclusion());
  public static final DeferredBlock<QuarryBlock> CONTROLLER =
      BLOCKS.registerBlock(
          "quarry_controller",
          p -> new QuarryBlock(p, true),
          () -> BlockBehaviour.Properties.of().strength(4).noOcclusion());
  public static final DeferredBlock<QuarryTrack> RAIL =
      BLOCKS.registerBlock(
          "quarry_rail",
          p -> new QuarryTrack(p),
          () -> BlockBehaviour.Properties.of().strength(3).noOcclusion());
  public static final DeferredBlock<QuarryTrack> BEAM =
      BLOCKS.registerBlock(
          "quarry_beam",
          p -> new QuarryTrack(p),
          () -> BlockBehaviour.Properties.of().strength(3).noOcclusion());
  public static final DeferredItem<BlockItem> MINER_ITEM =
      Infrastructure.ITEMS.registerSimpleBlockItem(MINER);
  public static final DeferredItem<BlockItem> CONTROLLER_ITEM =
      Infrastructure.ITEMS.registerSimpleBlockItem(CONTROLLER);
  public static final DeferredItem<BlockItem> RAIL_ITEM =
      Infrastructure.ITEMS.registerSimpleBlockItem(RAIL);
  public static final DeferredItem<BlockItem> BEAM_ITEM =
      Infrastructure.ITEMS.registerSimpleBlockItem(BEAM);
  public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<QuarryEntity>> TILE =
      TILES.register(
          "quarry", () -> new BlockEntityType<>(QuarryEntity::new, MINER.get(), CONTROLLER.get()));
  public static final DeferredHolder<MenuType<?>, MenuType<QuarryMenu>> MENU =
      Infrastructure.MENUS.register("quarry", () -> IMenuTypeExtension.create(QuarryMenu::new));

  public static void register(IEventBus bus) {
    NeoForge.EVENT_BUS.addListener((LevelEvent.Unload event) -> {
      if (event.getLevel() instanceof ServerLevel server) QuarryFluidControl.unload(server);
    });
    BLOCKS.register(bus);
    TILES.register(bus);
    bus.addListener(
        (RegisterCapabilitiesEvent e) ->
            e.registerBlockEntity(
                Capabilities.Item.BLOCK, TILE.get(), (q, side) -> q.storage.port(side)));
  }
}
