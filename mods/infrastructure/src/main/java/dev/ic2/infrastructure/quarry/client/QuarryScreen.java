package dev.ic2.infrastructure.quarry.client;

import dev.ic2.infrastructure.quarry.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class QuarryScreen extends AbstractContainerScreen<QuarryMenu> {
  private Button start, assemble;

  public QuarryScreen(QuarryMenu m, Inventory i, Component t) {
    super(m, i, t, 176, 281);
    inventoryLabelY = 181;
  }

  protected void init() {
    super.init();
    start =
        addRenderableWidget(
            Button.builder(Component.translatable("quarry.start"), b -> send(0))
                .bounds(leftPos + 8, topPos + 161, 78, 16)
                .build());
    assemble =
        addRenderableWidget(
            Button.builder(Component.translatable("quarry.assemble"), b -> send(1))
                .bounds(leftPos + 90, topPos + 161, 78, 16)
                .build());
    assemble.setTooltip(
        net.minecraft.client.gui.components.Tooltip.create(
            Component.translatable("quarry.assembly_help")));
    addRenderableWidget(
        Button.builder(Component.literal("−16"), b -> send(2))
            .bounds(leftPos + 110, topPos + 77, 28, 16)
            .build());
    addRenderableWidget(
        Button.builder(Component.literal("+16"), b -> send(3))
            .bounds(leftPos + 140, topPos + 77, 28, 16)
            .build());
  }

  private void send(int i) {
    if (minecraft.gameMode != null)
      minecraft.gameMode.handleInventoryButtonClick(menu.containerId, i);
  }

  protected void containerTick() {
    super.containerTick();
    start.setMessage(
        Component.translatable(menu.data.get(3) == 1 ? "quarry.stop" : "quarry.start"));
    assemble.active = menu.data.get(8) == 1 && menu.data.get(9) == 0 && menu.data.get(3) == 0;
  }

  public void extractBackground(GuiGraphicsExtractor g, int x, int y, float p) {
    super.extractBackground(g, x, y, p);
    g.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xffd5d8cf);
    g.fill(leftPos + 4, topPos + 4, leftPos + 172, topPos + 25, 0xffaeb8a8);
    for (var slot : menu.slots) {
      g.fill(
          leftPos + slot.x - 1,
          topPos + slot.y - 1,
          leftPos + slot.x + 17,
          topPos + slot.y + 17,
          0xff666f69);
      g.fill(
          leftPos + slot.x,
          topPos + slot.y,
          leftPos + slot.x + 16,
          topPos + slot.y + 16,
          0xffb4bdb1);
    }
  }

  protected void extractLabels(GuiGraphicsExtractor g, int x, int y) {
    g.text(font, title, 8, 8, 0xff29332b, false);
    String[] names = {"TNT", "quarry.battery", "quarry.water", "quarry.cooling", "quarry.core"};
    for (int i = 0; i < 5; i++)
      g.text(font, Component.translatable(names[i]), 8 + i * 34, 33, 0xff374739, false);
    g.text(
        font,
        Component.translatable(
            "quarry.energy",
            (menu.data.get(0) & 65535) | ((menu.data.get(11) & 65535) << 16),
            menu.data.get(1)),
        8,
        66,
        0xff374739,
        false);
    g.text(
        font,
        Component.translatable("quarry.depth", menu.data.get(6), menu.data.get(7)),
        8,
        80,
        0xff374739,
        false);
    g.text(
        font,
        Component.translatable(
            "quarry.status."
                + QuarryEntity.STATUSES.get(
                    Math.clamp(menu.data.get(2), 0, QuarryEntity.STATUSES.size() - 1))),
        8,
        94,
        0xff5c3d25,
        false);
    g.text(font, playerInventoryTitle, 8, 181, 0xff374739, false);
  }
}
