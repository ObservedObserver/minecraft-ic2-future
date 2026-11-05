package dev.packaging.client;

import dev.packaging.Packaging;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.*;

@Mod(value = Packaging.ID, dist = Dist.CLIENT)
public final class PackagingClient {
    public PackagingClient(IEventBus bus) {
        bus.addListener((RegisterMenuScreensEvent e) -> {
            e.register(Packaging.MENU.get(), CrateScreen::new);
            e.register(Packaging.STATION_MENU.get(), StationScreen::new);
        });
        bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerBlockEntityRenderer(Packaging.ENTITY.get(), CrateRenderer::new));
    }
}
