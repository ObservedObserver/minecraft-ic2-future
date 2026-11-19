package dev.ic2.infrastructure.boring.client;

import dev.ic2.infrastructure.Infrastructure;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = Infrastructure.ID, dist = Dist.CLIENT)
public final class InfrastructureClient {
  public InfrastructureClient(IEventBus bus) {
    bus.addListener((RegisterMenuScreensEvent e) -> e.register(dev.ic2.infrastructure.hopper.HopperRegistry.MENU.get(), dev.ic2.infrastructure.hopper.AdvancedHopperScreen::new));
    bus.addListener((RegisterMenuScreensEvent e) -> e.register(dev.ic2.infrastructure.quarry.QuarryRegistry.MENU.get(), dev.ic2.infrastructure.quarry.client.QuarryScreen::new));
    bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerBlockEntityRenderer(dev.ic2.infrastructure.quarry.QuarryRegistry.TILE.get(), dev.ic2.infrastructure.quarry.client.QuarryRenderer::new));
    bus.addListener((RegisterMenuScreensEvent e) -> e.register(Infrastructure.BORING_MENU.get(), BoringScreen::new));
    bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerEntityRenderer(Infrastructure.BORING_ENTITY.get(), BoringRenderer::new));
    bus.addListener((RegisterKeyMappingsEvent e) -> {
      e.register(BoringClient.MENU);
      e.register(BoringClient.AUTOMATIC);
    });
    NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> BoringClient.tick());
  }
}
