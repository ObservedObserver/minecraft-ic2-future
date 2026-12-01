package dev.ic2.fusion;

import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RegisterFluidModelsEvent;
import net.neoforged.neoforge.client.fluid.FluidTintSources;

@Mod(value = Fusion.ID, dist = Dist.CLIENT)
public final class FusionClient {
  public FusionClient(IEventBus bus) {
    bus.addListener(
        (net.neoforged.neoforge.client.event.RegisterMenuScreensEvent event) ->
            event.register(Fusion.PANEL.get(), ConsoleScreen::new));
    bus.addListener(
        (RegisterFluidModelsEvent event) -> {
          var gas =
              new Material(
                  Identifier.fromNamespaceAndPath("ic2", "block/fluid/fluid_2_still"), true);
          event.register(
              new FluidModel.Unbaked(gas, gas, null, FluidTintSources.constant(0x9950cbd4)),
              Fusion.GAS.get(),
              Fusion.FLOW.get());
        });
  }
}
