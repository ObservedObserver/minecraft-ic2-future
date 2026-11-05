package dev.packaging.client;

import dev.packaging.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;

/**
 * Hand crate screen, art v3. Packing is two steps: click an inventory item, press Seal.
 * The amount is always the maximum the crate and inventory allow; there are no numeric controls.
 * Sealed crates show contents and a single "unpack all" action.
 */
public final class CrateScreen extends AbstractContainerScreen<CrateMenu> {
    private static final Identifier TEXTURE = Packaging.id("textures/gui/crate.png");
    private static final int TEXT = 0xff404040, MUTED = 0xff6b6b6b, WARN = 0xff8c3b1c, ERROR = 0xffa8261e;
    private static final int SELECT_RING = 0xffe8b04a, GAUGE_SEP = 0xff2e2e2e;
    private static final int GAUGE_X = 8, GAUGE_Y = 48, GAUGE_W = 160, GAUGE_H = 8;
    private final ItemStack crateIcon;
    private Button action;
    private int seenAvailable = -1, seenSelected = -2;

    public CrateScreen(CrateMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 240);
        inventoryLabelY = 140; titleLabelX = 8; titleLabelY = 6;
        crateIcon = new ItemStack(menu.tier.sealed());
    }

    protected void init() {
        super.init();
        action = addRenderableWidget(Button.builder(Component.translatable(menu.sealed ? "packaging.unpack_all" : "packaging.seal"),
            b -> send(menu.sealed ? CrateMenu.UNPACK : CrateMenu.SEAL)).bounds(leftPos + 8, topPos + 122, 160, 18).build());
        update();
    }

    private void send(int id) { if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id); }

    protected void slotClicked(Slot slot, int id, int button, ContainerInput input) {
        if (!menu.sealed && slot != null && slot.container == menu.inventory) send(CrateMenu.SELECT + slot.getContainerSlot());
    }

    protected void containerTick() { super.containerTick(); update(); }

    /** Keeps the batch at "everything that fits" when the inventory changes while the screen is open. */
    private void update() {
        ItemStack sample = menu.preview.getItem(0);
        int quantity = menu.data.get(0);
        if (!menu.sealed && !sample.isEmpty()) {
            int available = menu.data.get(1), selected = menu.data.get(3);
            int best = Math.min(menu.tier.capacity(sample), available);
            if ((available != seenAvailable || selected != seenSelected) && best > 0 && best != quantity) send(CrateMenu.MAX);
            seenAvailable = available; seenSelected = selected;
        }
        if (action != null) action.active = !sample.isEmpty() && quantity > 0 && (menu.sealed || menu.data.get(1) >= quantity);
    }

    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
        super.extractBackground(g, mouseX, mouseY, partial);
        g.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight, 256, 256);
        ItemStack sample = menu.preview.getItem(0);
        int x = leftPos + GAUGE_X, y = topPos + GAUGE_Y;
        int capacity = sample.isEmpty() ? 0 : menu.tier.capacity(sample), quantity = menu.data.get(0);
        if (capacity > 0 && quantity > 0) {
            int w = Math.max(1, (int) Math.min(GAUGE_W, (long) quantity * GAUGE_W / capacity));
            boolean iron = menu.tier == Tier.IRON;
            g.fill(x, y, x + w, y + GAUGE_H, iron ? 0xff7f9ab3 : 0xffc4893f);
            g.fill(x, y, x + w, y + 1, iron ? 0xffb3c8da : 0xffe6b56c);
            g.fill(x, y + GAUGE_H - 1, x + w, y + GAUGE_H, iron ? 0xff56697c : 0xff8a5a25);
        }
        // One cell per stack so the gauge reads as "how many stacks", not a raw number.
        int cell = GAUGE_W / menu.tier.stacks;
        for (int i = 1; i < menu.tier.stacks; i++) g.fill(x + i * cell, y, x + i * cell + 1, y + GAUGE_H, GAUGE_SEP);
        int selected = menu.data.get(3);
        if (!menu.sealed && selected >= 0 && !sample.isEmpty()) for (Slot slot : menu.slots) {
            if (slot.container != menu.inventory || slot.getContainerSlot() != selected) continue;
            int sx = leftPos + slot.x - 1, sy = topPos + slot.y - 1;
            g.fill(sx, sy, sx + 18, sy + 1, SELECT_RING); g.fill(sx, sy + 17, sx + 18, sy + 18, SELECT_RING);
            g.fill(sx, sy, sx + 1, sy + 18, SELECT_RING); g.fill(sx + 17, sy, sx + 18, sy + 18, SELECT_RING);
        }
    }

    private FormattedCharSequence first(Component text, int width) {
        var lines = font.split(text, width);
        return lines.isEmpty() ? FormattedCharSequence.EMPTY : lines.getFirst();
    }

    private void wrapped(GuiGraphicsExtractor g, Component text, int y, int maxLines, int color) {
        int line = 0;
        for (var part : font.split(text, 160)) {
            if (line == maxLines) break;
            g.text(font, part, 8, y + line++ * 10, color, false);
        }
    }

    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        g.text(font, title, 8, 6, TEXT, false);
        ItemStack sample = menu.preview.getItem(0);
        int quantity = menu.data.get(0);
        if (sample.isEmpty()) {
            g.text(font, first(Component.translatable("packaging.choose"), 116), 30, 24, TEXT, false);
            g.text(font, first(Component.translatable("packaging.capacity", menu.tier.stacks), 116), 30, 34, MUTED, false);
        } else {
            g.text(font, first(sample.getHoverName(), 116), 30, 24, TEXT, false);
            Component amount = menu.sealed ? Component.translatable("packaging.amount.sealed", quantity)
                : Component.translatable("packaging.amount.fill", quantity, menu.tier.capacity(sample));
            g.text(font, first(amount, 116), 30, 34, MUTED, false);
        }
        g.item(crateIcon, 152, 23);
        if (menu.sealed) {
            wrapped(g, Component.translatable("packaging.single_use"), 66, 1, WARN);
            wrapped(g, Component.translatable("packaging.hint.unpack"), 78, 2, MUTED);
        } else {
            wrapped(g, Component.translatable(sample.isEmpty() ? "packaging.hint.pick" : "packaging.hint.seal"), 66, 3, MUTED);
        }
        int status = menu.data.get(2);
        if (status != 0) wrapped(g, Component.translatable("packaging.status." + status, menu.data.get(1)), 100, 2, ERROR);
        g.text(font, playerInventoryTitle, 8, inventoryLabelY, TEXT, false);
    }
}
