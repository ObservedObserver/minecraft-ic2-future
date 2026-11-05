package dev.packaging.client;

import dev.packaging.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.*;

public final class CrateScreen extends AbstractContainerScreen<CrateMenu> {
    private EditBox quantity;
    private Button confirm;
    private boolean syncing;
    public CrateScreen(CrateMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 240);
        inventoryLabelY = 140; titleLabelX = 8; titleLabelY = 7;
    }
    protected void init() {
        super.init();
        if (!menu.sealed) {
            button(Component.translatable("packaging.minus_stack"), 8, 62, 40, CrateMenu.MINUS_STACK);
            quantity = addRenderableWidget(new EditBox(font, leftPos + 52, topPos + 62, 72, 18, Component.translatable("packaging.quantity")));
            quantity.setMaxLength(4);
            quantity.setResponder(v -> { if (!syncing && v.matches("[0-9]{1,4}")) { int n = Integer.parseInt(v); if (n > 0 && n <= 1024) send(CrateMenu.QUANTITY + n); } });
            button(Component.translatable("packaging.plus_stack"), 128, 62, 40, CrateMenu.PLUS_STACK);
            button("−1", 8, 83, 40, CrateMenu.MINUS);
            button(Component.translatable("packaging.max"), 52, 83, 72, CrateMenu.MAX);
            button("+1", 128, 83, 40, CrateMenu.PLUS);
        }
        confirm = button(Component.translatable(menu.sealed ? "packaging.unpack_all" : "packaging.seal"), 8, 122, 160, menu.sealed ? CrateMenu.UNPACK : CrateMenu.SEAL);
        update();
    }
    private Button button(String text, int x, int y, int width, int id) { return button(Component.literal(text), x, y, width, id); }
    private Button button(Component text, int x, int y, int width, int id) {
        return addRenderableWidget(Button.builder(text, b -> send(id)).bounds(leftPos + x, topPos + y, width, 18).build());
    }
    private void send(int id) { if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id); }
    protected void slotClicked(Slot slot, int id, int button, ContainerInput input) {
        if (!menu.sealed && slot != null && slot.container == menu.inventory) send(CrateMenu.SELECT + slot.getContainerSlot());
    }
    protected void containerTick() { super.containerTick(); update(); }
    private void update() {
        if (quantity != null && !quantity.isFocused() && !quantity.getValue().equals(Integer.toString(menu.data.get(0)))) {
            syncing = true; quantity.setValue(Integer.toString(menu.data.get(0))); syncing = false;
        }
        if (confirm != null) confirm.active = !menu.preview.getItem(0).isEmpty() && menu.data.get(0) > 0
            && (quantity == null || quantity.getValue().equals(Integer.toString(menu.data.get(0))));
    }
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
        super.extractBackground(g, mouseX, mouseY, partial);
        g.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xffd8c9ae);
        g.fill(leftPos + 2, topPos + 2, leftPos + imageWidth - 2, topPos + 18, 0xff655341);
        for (Slot slot : menu.slots) {
            int x = leftPos + slot.x - 1, y = topPos + slot.y - 1;
            g.fill(x, y, x + 18, y + 18, 0xff625c50); g.fill(x + 1, y + 1, x + 17, y + 17, 0xffa99d88);
        }
    }
    private void wrapped(GuiGraphicsExtractor g, Component text, int y, int color) {
        int line = 0;
        for (var part : font.split(text, 160)) {
            if (line == 2) break;
            g.text(font, part, 8, y + line++ * 10, color);
        }
    }
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        g.text(font, title, 8, 6, 0xffffffff);
        var sample = menu.preview.getItem(0);
        g.text(font, font.split(sample.isEmpty() ? Component.translatable("packaging.choose") : sample.getHoverName(), 138).getFirst(), 30, 25, 0xff302b25);
        g.text(font, Component.translatable("packaging.amount", menu.data.get(0), menu.tier.stacks), 8, 45, 0xff302b25);
        if (menu.sealed) wrapped(g, Component.translatable("packaging.single_use"), 65, 0xff7d322a);
        int status = menu.data.get(2);
        if (status != 0) wrapped(g, Component.translatable("packaging.status." + status, menu.data.get(1)), 101, 0xffaa2525);
        g.text(font, playerInventoryTitle, 8, inventoryLabelY, 0xff302b25);
    }
}
