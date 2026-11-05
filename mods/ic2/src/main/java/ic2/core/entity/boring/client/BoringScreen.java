package ic2.core.entity.boring.client;

import ic2.core.entity.boring.BoringMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class BoringScreen extends AbstractContainerScreen<BoringMenu> {
  private Button mode, gear;

  public BoringScreen(BoringMenu menu, Inventory inventory, Component title) {
    super(menu, inventory, title, 256, 240);
    inventoryLabelY = 148;
  }

  @Override
  protected void init() {
    super.init();
    mode =
        addRenderableWidget(
            Button.builder(Component.empty(), b -> send(0))
                .bounds(leftPos + 8, topPos + 56, 86, 20)
                .build());
    gear = addRenderableWidget(Button.builder(Component.empty(), b -> send(3))
        .bounds(leftPos + 96, topPos + 56, 60, 20).build());
    addRenderableWidget(
        Button.builder(Component.translatable("boring.ic2.turn"), b -> send(1))
                .bounds(leftPos + 158, topPos + 56, 42, 20)
            .build());
    addRenderableWidget(
        Button.builder(Component.translatable("boring.ic2.ride"), b -> send(2))
                .bounds(leftPos + 202, topPos + 56, 46, 20)
            .build());
    updateMode();
  }

  private void send(int action) {
    if (minecraft.gameMode != null)
      minecraft.gameMode.handleInventoryButtonClick(menu.containerId, action);
  }

  private void updateMode() {
    if (mode != null)
      mode.setMessage(Component.translatable("boring.ic2.mode." + menu.data.get(1)));
    if (gear != null)
      gear.setMessage(Component.translatable("boring.ic2.gear." + menu.data.get(4)));
  }

  @Override
  protected void containerTick() {
    super.containerTick();
    updateMode();
  }

  @Override
  public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float partial) {
    super.extractBackground(g, mx, my, partial);
    g.fill(leftPos, topPos, leftPos + 256, topPos + 240, 0xffc5c8bc);
    g.fill(leftPos + 2, topPos + 2, leftPos + 254, topPos + 20, 0xff333b37);
    for (var slot : menu.slots) {
      int x = leftPos + slot.x, y = topPos + slot.y;
      g.fill(x - 1, y - 1, x + 17, y + 17, slot.isActive() ? 0xff555d55 : 0xff969b91);
      g.fill(x, y, x + 16, y + 16, slot.isActive() ? 0xff90978b : 0xff969b91);
    }
  }

  @Override
  protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
    g.text(font, title, 8, 6, 0xfff2f0df, false);
    String[] keys = {
      "head",
      "battery",
      "drill",
      "water_slot",
      "cooling_slot",
      "lining_slot",
      "rear",
      "material_slot",
      "fuel"
    };
    for (int i = 0; i < 9; i++)
      g.text(
          font,
          Component.translatable("boring.ic2.slot." + keys[i]),
          15 + i * 25,
          24,
          0xff333b37,
          false);
    g.text(
        font,
        Component.translatable("boring.ic2.storage", menu.data.get(2), menu.data.get(0) * 16),
        8,
        80,
        0xff333b37,
        false);
    g.text(font, playerInventoryTitle, 47, 148, 0xff333b37, false);
  }
}
