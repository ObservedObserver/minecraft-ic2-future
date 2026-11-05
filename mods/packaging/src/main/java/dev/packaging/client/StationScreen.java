package dev.packaging.client;

import dev.packaging.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;

/**
 * Packing / unpacking station screen, art v3. Purely an inspection and manual-supply view:
 * hoppers run the station without opening it. Layout is input (left) → arrow → output (right),
 * a buffer bar above the arrow, one status line and, for the packer only, two plain buttons.
 *
 * Texture sprites (outside the 176x240 panel): ghost empty crate (176,0), ghost sealed crate (192,0),
 * lit arrow 22x15 (176,16), progress fill 48x8 (176,32).
 */
public final class StationScreen extends AbstractContainerScreen<StationMenu> {
    private static final Identifier PACK_TEXTURE = Packaging.id("textures/gui/packing_station.png");
    private static final Identifier UNPACK_TEXTURE = Packaging.id("textures/gui/unpacking_station.png");
    private static final int TEXT = 0xff404040, MUTED = 0xff6b6b6b, GOOD = 0xff3f6f2a, BUSY = 0xff2f5d86, WARN = 0xffa8321e;
    private static final int BAR_X = 66, BAR_Y = 48, BAR_W = 48, BAR_H = 8, ARROW_X = 79, ARROW_Y = 63;
    private Button flush, reclaim;

    public StationScreen(StationMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 240);
        inventoryLabelY = 140; titleLabelX = 8; titleLabelY = 6;
    }

    private Identifier texture() { return menu.unpacking ? UNPACK_TEXTURE : PACK_TEXTURE; }

    protected void init() {
        super.init();
        if (!menu.unpacking) {
            flush = addRenderableWidget(Button.builder(Component.translatable("packaging.station.flush"), b -> send(StationMenu.FLUSH))
                .bounds(leftPos + 8, topPos + 122, 78, 18)
                .tooltip(Tooltip.create(Component.translatable("packaging.station.flush.tip"))).build());
            reclaim = addRenderableWidget(Button.builder(Component.translatable("packaging.station.reclaim"), b -> send(StationMenu.RECLAIM))
                .bounds(leftPos + 90, topPos + 122, 78, 18)
                .tooltip(Tooltip.create(Component.translatable("packaging.station.reclaim.tip"))).build());
        }
        update();
    }

    private void send(int id) { if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id); }

    protected void containerTick() { super.containerTick(); update(); }

    private void update() {
        if (flush == null) return;
        int buffered = menu.data.get(0);
        flush.active = buffered > 0 && !menu.slots.get(1).getItem().isEmpty() && menu.slots.get(2).getItem().isEmpty();
        reclaim.active = buffered > 0 || !menu.slots.get(0).getItem().isEmpty();
    }

    /** Pack: buffered items toward one crate. Unpack: items still to come out of the current crate. */
    private int progressValue() { return menu.unpacking ? menu.data.get(3) : menu.data.get(0); }

    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
        super.extractBackground(g, mouseX, mouseY, partial);
        Identifier tex = texture();
        g.blit(RenderPipelines.GUI_TEXTURED, tex, leftPos, topPos, 0, 0, imageWidth, imageHeight, 256, 256);
        if (menu.unpacking) {
            if (menu.slots.get(0).getItem().isEmpty()) g.blit(RenderPipelines.GUI_TEXTURED, tex, leftPos + 26, topPos + 46, 192, 0, 16, 16, 256, 256);
        } else if (menu.slots.get(1).getItem().isEmpty()) {
            g.blit(RenderPipelines.GUI_TEXTURED, tex, leftPos + 26, topPos + 80, 176, 0, 16, 16, 256, 256);
        }
        int target = menu.data.get(1), value = progressValue();
        if (target > 0 && value > 0) {
            int w = Math.max(1, (int) Math.min(BAR_W, (long) value * BAR_W / target));
            g.blit(RenderPipelines.GUI_TEXTURED, tex, leftPos + BAR_X, topPos + BAR_Y, 176, 32, w, BAR_H, 256, 256);
        }
        if (menu.data.get(2) == 4) g.blit(RenderPipelines.GUI_TEXTURED, tex, leftPos + ARROW_X, topPos + ARROW_Y, 176, 16, 22, 15, 256, 256);
    }

    private FormattedCharSequence first(Component text, int width) {
        var lines = font.split(text, width);
        return lines.isEmpty() ? FormattedCharSequence.EMPTY : lines.getFirst();
    }

    private void centered(GuiGraphicsExtractor g, Component text, int cx, int y, int width, int color) {
        FormattedCharSequence line = first(text, width);
        g.text(font, line, cx - font.width(line) / 2, y, color, false);
    }

    private static int statusColor(int status) {
        return switch (status) {
            case 2 -> GOOD;
            case 4 -> BUSY;
            case 1, 3, 5, 6 -> WARN;
            default -> MUTED;
        };
    }

    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        String mode = menu.unpacking ? "unpack" : "pack";
        g.text(font, title, 8, 6, TEXT, false);
        g.text(font, first(Component.translatable("packaging.station." + mode + ".input"), 38), 26, 36, TEXT, false);
        if (!menu.unpacking) g.text(font, first(Component.translatable("packaging.station.pack.crates"), 34), 26, 70, TEXT, false);
        g.text(font, first(Component.translatable("packaging.station.output"), 40), 129, 47, TEXT, false);

        int target = menu.data.get(1), value = progressValue();
        if (menu.unpacking) {
            if (value > 0) centered(g, Component.translatable("packaging.station.remaining", value), 90, 37, 66, TEXT);
        } else if (target > 0) {
            centered(g, Component.translatable("packaging.station.count", value, target), 90, 37, 66, TEXT);
        }

        int status = Math.max(0, Math.min(6, menu.data.get(2)));
        int line = 0;
        for (var part : font.split(Component.translatable("packaging.station." + mode + ".status." + status), 160)) {
            if (line == 2) break;
            g.text(font, part, 8, 100 + line++ * 10, statusColor(status), false);
        }
        if (menu.unpacking) centered(g, Component.translatable("packaging.station.unpack.hint"), 88, 127, 160, MUTED);
        g.text(font, playerInventoryTitle, 8, inventoryLabelY, TEXT, false);
    }
}
