package dev.ic2.infrastructure.hopper;

import dev.ic2.infrastructure.Infrastructure;
import dev.ic2.infrastructure.quarry.QuarryRegistry;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.*;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.*;

public final class HopperRegistry {
  public static final DeferredBlock<AdvancedHopperBlock> ADVANCED = block("advanced_hopper", false);
  public static final DeferredBlock<AdvancedHopperBlock> SMART = block("smart_advanced_hopper", true);
  public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AdvancedHopper>> TILE =
      QuarryRegistry.TILES.register("advanced_hopper",
          () -> new BlockEntityType<>(AdvancedHopper::new, ADVANCED.get(), SMART.get()));
  public static final DeferredHolder<MenuType<?>, MenuType<AdvancedHopperMenu>> MENU =
      Infrastructure.MENUS.register("advanced_hopper", () -> IMenuTypeExtension.create(AdvancedHopperMenu::new));

  private static DeferredBlock<AdvancedHopperBlock> block(String id, boolean smart) {
    var block = QuarryRegistry.BLOCKS.registerBlock(id, p -> new AdvancedHopperBlock(p, smart),
        () -> BlockBehaviour.Properties.of().strength(3).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion());
    Infrastructure.ITEMS.registerSimpleBlockItem(block);
    return block;
  }

  public static void register(IEventBus bus) {
    bus.addListener((RegisterCapabilitiesEvent e) ->
        e.registerBlockEntity(Capabilities.Item.BLOCK, TILE.get(), (hopper, face) -> hopper.cargo));
  }
}
