package dev.ic2.infrastructure.boring.client;

import dev.ic2.infrastructure.boring.BoringMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class BoringScreen extends AbstractContainerScreen<BoringMenu> {
  private Button mode, spacing, gear, turn, ride, automatic, previous, next, status, selection;
  private final Button[] tabs = new Button[3];

  public BoringScreen(BoringMenu menu, Inventory inventory, Component title) {
    super(menu, inventory, title, 300, 240);
    inventoryLabelY = 150;
  }
  private Button button(String key, int action, int x, int y, int width, int height) {
    return addRenderableWidget(Button.builder(Component.translatable("boring.ic2_infrastructure." + key), b -> send(action))
        .bounds(leftPos + x, topPos + y, width, height).build());
  }
  @Override protected void init() {
    super.init();
    for (int i = 0; i < 3; i++) tabs[i] = button("tab." + i, 10 + i, 8 + i * 95, 21, 94, 18);
    status = button("idle", 5, 8, 42, 284, 16);
    status.setTooltip(Tooltip.create(Component.translatable("boring.ic2_infrastructure.status.help")));
    mode = button("mode.1", 0, 8, 61, 160, 16);
    selection = button("selection", 6, 172, 61, 98, 16);
    selection.setTooltip(Tooltip.create(Component.translatable("boring.ic2_infrastructure.selection.help")));
    spacing = button("lights.off", 7, 232, 134, 50, 16);
    spacing.setTooltip(Tooltip.create(Component.translatable("boring.ic2_infrastructure.lights.help")));
    gear = button("gear.0", 3, 8, 132, 78, 16);
    turn = button("turn", 1, 90, 132, 48, 16);
    automatic = button("auto.off", 4, 142, 132, 98, 16);
    automatic.setTooltip(Tooltip.create(Component.translatable("boring.ic2_infrastructure.auto.help")));
    ride = button("ride", 2, 244, 132, 48, 16);
    previous = button("previous", 20, 8, 81, 52, 16);
    next = button("next", 21, 8, 114, 52, 16);
    updateControls();
  }
  private void send(int action) {
    if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, action);
  }
  private void updateControls() {
    if (mode == null) return;
    int tab = menu.tab();
    for (int i = 0; i < 3; i++) tabs[i].active = i != tab;
    spacing.visible = tab == 2 && menu.data.get(5) > 0;
    int distance = menu.data.get(12);
    spacing.setMessage(distance == 0 ? Component.translatable("boring.ic2_infrastructure.lights.off")
        : Component.translatable("boring.ic2_infrastructure.lights.spacing", distance));
    selection.visible = tab == 2;
    mode.visible = tab == 2; mode.active = menu.data.get(5) > 0;
    mode.setMessage(Component.translatable("boring.ic2_infrastructure.mode." + menu.data.get(1)));
    gear.visible = turn.visible = automatic.visible = ride.visible = tab == 0;
    gear.setMessage(Component.translatable("boring.ic2_infrastructure.gear." + menu.data.get(4)));
    automatic.setMessage(Component.translatable(menu.data.get(11) == 1 ? "boring.ic2_infrastructure.auto.on" : "boring.ic2_infrastructure.auto.off"));
    previous.visible = next.visible = tab != 0 && menu.pages() > 1;
    previous.active = menu.page() > 0; next.active = menu.page() + 1 < menu.pages();
    var message = Component.translatable("boring.ic2_infrastructure.panel.status", menu.data.get(0) * 16,
        Component.translatable("boring.ic2_infrastructure." + menu.status()));
    status.setMessage(Component.literal(font.plainSubstrByWidth(message.getString(), 274)));
  }
  @Override protected void containerTick() { super.containerTick(); updateControls(); }
  @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float partial) {
    super.extractBackground(g, mx, my, partial);
    g.fill(leftPos, topPos, leftPos + 300, topPos + 240, 0xffc5c8bc);
    g.fill(leftPos + 2, topPos + 2, leftPos + 298, topPos + 19, 0xff333b37);
    for (var slot : menu.slots) if (slot.isActive()) {
      int x = leftPos + slot.x, y = topPos + slot.y;
      g.fill(x - 1, y - 1, x + 17, y + 17, slot.index == BoringMenu.SAMPLE ? 0xffbc8d38 : 0xff555d55);
      g.fill(x, y, x + 16, y + 16, 0xff90978b);
    }
  }
  @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
    g.text(font, title, 8, 6, 0xfff2f0df, false);
    if (menu.tab() == 0) {
      String[] keys = {"head", "battery", "drill", "water_slot", "cooling_slot", "lining_slot", "rear", "fuel"};
      for (int i = 0; i < keys.length; i++) g.text(font, Component.translatable("boring.ic2_infrastructure.slot." + keys[i]),
          58 + i % 4 * 50, 61 + i / 4 * 36, 0xff333b37, false);
    } else {
      if (menu.tab() == 1) g.text(font, Component.translatable("boring.ic2_infrastructure.cargo.capacity", menu.data.get(10), menu.data.get(2)), 69, 64, 0xff333b37, false);
      else {

        if (menu.data.get(5) > 0) g.text(font, Component.translatable("boring.ic2_infrastructure.lights.row"), 8, 138, 0xff333b37, false);
        if (menu.data.get(5) == 0) g.text(font, Component.translatable("boring.ic2_infrastructure.lining.missing"), 69, 101, 0xff333b37, false);
        g.text(font, Component.translatable("boring.ic2_infrastructure.material.remaining", menu.data.get(9)), 8, 152, 0xff333b37, false);
      }
      if (menu.pages() > 1) g.text(font, Component.literal((menu.page() + 1) + " / " + menu.pages()), 17, 101, 0xff333b37, false);
    }
    g.text(font, playerInventoryTitle, 69, 151, 0xff333b37, false);
  }
}
