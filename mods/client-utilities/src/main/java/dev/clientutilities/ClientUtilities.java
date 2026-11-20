package dev.clientutilities;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.event.*;

@Mod(value = ClientUtilities.ID, dist = Dist.CLIENT)
public final class ClientUtilities {
    public static final String ID = "client_utilities";
    public static final KeyMapping MENU = new KeyMapping("key.client_utilities.menu", InputConstants.KEY_RSHIFT, KeyMapping.Category.MISC);
    public static final KeyMapping FISH = new KeyMapping("key.client_utilities.fish", InputConstants.UNKNOWN.getValue(), KeyMapping.Category.MISC);
    public static final KeyMapping ATTACK = new KeyMapping("key.client_utilities.attack", InputConstants.UNKNOWN.getValue(), KeyMapping.Category.MISC);
    public static final KeyMapping EAT = new KeyMapping("key.client_utilities.eat", InputConstants.UNKNOWN.getValue(), KeyMapping.Category.MISC);
    public static final KeyMapping HIGHLIGHT = new KeyMapping("key.client_utilities.highlight", InputConstants.UNKNOWN.getValue(), KeyMapping.Category.MISC);
    public static final KeyMapping STOP = new KeyMapping("key.client_utilities.stop", InputConstants.UNKNOWN.getValue(), KeyMapping.Category.MISC);
    public static final java.nio.file.Path CONFIG = FMLPaths.CONFIGDIR.get().resolve("client-utilities.json");
    public static final Controller CONTROL = new Controller();
    public static ClientConfig config = new ClientConfig();
    public static String configError = "";

    public ClientUtilities(IEventBus bus) {
        try { config = ClientConfig.load(CONFIG); }
        catch (Exception e) { configError = "配置读取失败，原文件已保留"; com.mojang.logging.LogUtils.getLogger().error(configError, e); }
        MobHighlight.register(bus);
        bus.addListener((RegisterKeyMappingsEvent e) -> { e.register(MENU); e.register(FISH); e.register(ATTACK); e.register(EAT); e.register(HIGHLIGHT); e.register(STOP); });
        bus.addListener((RegisterGuiLayersEvent e) -> e.registerAboveAll(Identifier.fromNamespaceAndPath(ID, "status"), (g, delta) -> {
            var mc = Minecraft.getInstance();
            if (!config.hud || mc.player == null || mc.gui.screen() != null || mc.gui.hud.isHidden() || !CONTROL.anyEnabled()) return;
            g.fill(5, 5, 245, 35, 0xb0182028);
            String flags = "钓鱼 " + (CONTROL.enabled(Controller.Feature.FISH) ? "开" : "关")
                + "  攻击 " + (CONTROL.enabled(Controller.Feature.ATTACK) ? "开" : "关")
                + "  吃饭 " + (CONTROL.enabled(Controller.Feature.EAT) ? "开" : "关")
                + "  高亮 " + (CONTROL.enabled(Controller.Feature.HIGHLIGHT) ? "开" : "关");
            g.text(mc.font, flags, 10, 10, 0xffb9c9d1);
            g.text(mc.font, CONTROL.status(), 10, 23, 0xffa9efd4);
        }));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Pre e) -> {
            var mc = Minecraft.getInstance();
            if (mc.gui.screen() == null && mc.player != null) {
                if (STOP.consumeClick()) CONTROL.disableAll();
                if (FISH.consumeClick()) CONTROL.toggle(Controller.Feature.FISH);
                if (ATTACK.consumeClick()) CONTROL.toggle(Controller.Feature.ATTACK);
                if (EAT.consumeClick()) CONTROL.toggle(Controller.Feature.EAT);
                if (HIGHLIGHT.consumeClick()) CONTROL.toggle(Controller.Feature.HIGHLIGHT);
                if (MENU.consumeClick()) mc.gui.setScreen(new UtilitiesScreen());
            } else { FISH.consumeClick(); ATTACK.consumeClick(); EAT.consumeClick(); HIGHLIGHT.consumeClick(); STOP.consumeClick(); MENU.consumeClick(); }
            CONTROL.tick();
        });
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> CONTROL.disableAll());
        NeoForge.EVENT_BUS.addListener((InputEvent.MouseScrollingEvent e) -> CONTROL.manualInput());
        NeoForge.EVENT_BUS.addListener((InputEvent.MouseButton.Pre e) -> { if (e.getAction() == 1) CONTROL.manualInput(); });
        NeoForge.EVENT_BUS.addListener((InputEvent.Key e) -> {
            if (e.getAction() != 1) return;
            var mc = Minecraft.getInstance();
            boolean slot = java.util.Arrays.stream(mc.options.keyHotbarSlots).anyMatch(k -> k.matches(e.getKeyEvent()));
            if (slot || mc.options.keySwapOffhand.matches(e.getKeyEvent()) || mc.options.keyDrop.matches(e.getKeyEvent())
                || mc.options.keyUse.matches(e.getKeyEvent()) || mc.options.keyAttack.matches(e.getKeyEvent())) {
                // NeoForge posts keyboard input after vanilla sets its key state. Preserve a new
                // physical use press when releasing our previous synthetic hold.
                boolean usePressed = mc.options.keyUse.matches(e.getKeyEvent()) && mc.options.keyUse.isDown();
                CONTROL.manualInput();
                if (usePressed) mc.options.keyUse.setDown(true);
            }
        });
    }
    public static boolean save() {
        try { config.save(CONFIG); configError = ""; return true; }
        catch (Exception e) { configError = "设置保存失败"; com.mojang.logging.LogUtils.getLogger().error(configError, e); return false; }
    }
    public static Component label(String text) { return Component.literal(text); }
}
