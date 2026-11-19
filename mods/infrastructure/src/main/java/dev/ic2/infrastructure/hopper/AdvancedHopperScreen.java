package dev.ic2.infrastructure.hopper;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class AdvancedHopperScreen extends AbstractContainerScreen<AdvancedHopperMenu> {
  public AdvancedHopperScreen(AdvancedHopperMenu menu, Inventory inv, Component title) {
    super(menu, inv, title, 176, 156);
    inventoryLabelY = 62;
  }
  @Override public void extractBackground(GuiGraphicsExtractor g, int x, int y, float partial) {
    super.extractBackground(g, x, y, partial);
    g.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xffc6c6c6);
    for (var slot : menu.slots) {
      int sx = leftPos + slot.x, sy = topPos + slot.y;
      g.fill(sx - 1, sy - 1, sx + 17, sy + 17, 0xffeeeeee);
      g.fill(sx - 1, sy - 1, sx + 16, sy + 16, 0xff777777);
    }
  }
  @Override protected void extractLabels(GuiGraphicsExtractor g, int x, int y) {
    super.extractLabels(g, x, y);
    if (menu.smart) {
      var label = Component.translatable("hopper.ic2_infrastructure.sample");
      g.text(font, label, 167 - font.width(label), 19, 0xff404040, false);
    }
  }
}
