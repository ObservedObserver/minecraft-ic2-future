package dev.ic2.infrastructure.quarry.client;

import dev.ic2.infrastructure.quarry.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class QuarryScreen extends AbstractContainerScreen<QuarryMenu> {
  private Button start, assemble, lower, higher, output, discard, workTab, outputTab, supplyTab, lining, cobble, deepslate;
  private final Tooltip assemblyHelp = Tooltip.create(Component.translatable("quarry.assembly_help"));
  private final Tooltip resizeHelp = Tooltip.create(Component.translatable("quarry.resize_help"));

  public QuarryScreen(QuarryMenu m, Inventory i, Component t) {
    super(m, i, t, 256, 334);
    inventoryLabelY = 238;
  }

  private Button button(String key, int id, int x, int y, int width, String help) {
    var b = addRenderableWidget(Button.builder(Component.translatable(key), a -> send(id))
        .bounds(leftPos + x, topPos + y, width, 18).build());
    if (help != null) b.setTooltip(Tooltip.create(Component.translatable(help)));
    return b;
  }

  protected void init() {
    super.init();
    workTab = button("quarry.tab.work", 10, 8, 24, 78, null);
    outputTab = button("quarry.tab.output", 11, 89, 24, 78, null);
    supplyTab = button("quarry.tab.supply", 12, 170, 24, 78, null);
    start = button("quarry.start", 0, 47, 218, 78, null);
    assemble = button("quarry.assemble", 1, 131, 218, 78, null);
    lower = button("−16", 2, 180, 101, 30, "quarry.depth_help");
    higher = button("+16", 3, 214, 101, 30, "quarry.depth_help");
    output = button("quarry.output.off", 4, 12, 65, 232, "quarry.output_help");
    discard = button("quarry.discard.off", 5, 12, 91, 232, "quarry.discard_help");
    cobble = button("quarry.preset.keep", 7, 12, 113, 104, "quarry.preset.help");
    deepslate = button("quarry.preset.keep", 8, 119, 113, 125, "quarry.preset.help");
    lining = button("quarry.lining.off", 6, 87, 101, 89, "quarry.lining_help");
    updateButtons();
  }

  private void send(int i) {
    if (minecraft.gameMode != null)
      minecraft.gameMode.handleInventoryButtonClick(menu.containerId, i);
  }

  private void updateButtons() {
    boolean work = menu.workPage(), controller = menu.data.get(8) == 1;
    workTab.active = !work;
    outputTab.active = !menu.outputPage();
    supplyTab.active = !menu.supplyPage();
    start.visible = lower.visible = higher.visible = work;
    lining.visible = work;
    lower.active = higher.active = lining.active = menu.data.get(3) == 0;
    lining.setMessage(Component.translatable(menu.data.get(QuarryMenu.LINING_MODE) == 1
        ? "quarry.lining.on" : "quarry.lining.off"));
    start.setMessage(Component.translatable(menu.data.get(3) == 1 ? "quarry.stop" : "quarry.start"));
    assemble.visible = work && controller;
    boolean assembled = menu.data.get(9) == 1;
    assemble.active = !assembled && menu.data.get(3) == 0;
    assemble.setTooltip(assembled ? resizeHelp : assemblyHelp);
    output.visible = discard.visible = cobble.visible = deepslate.visible = menu.outputPage();
    updateWastePreset(cobble, 1, QuarryMenu.COBBLESTONE_PRESET);
    updateWastePreset(deepslate, 2, QuarryMenu.DEEPSLATE_PRESET);
    int side = menu.data.get(12);
    output.setMessage(side == 0 ? Component.translatable("quarry.output.off")
        : Component.translatable("quarry.output.side", Component.translatable(
            "quarry.direction." + Direction.values()[Math.clamp(side - 1, 0, 5)].getSerializedName())));
    discard.setMessage(Component.translatable(menu.data.get(13) == 1 ? "quarry.discard.on" : "quarry.discard.off"));
  }

  private void updateWastePreset(Button button, int flag, Item item) {
    int presets = menu.data.get(QuarryMenu.WASTE_PRESETS);
    boolean selected = (presets & flag) != 0;
    button.active = selected || (presets & QuarryMenu.NO_EMPTY_SAMPLE) == 0;
    String label = selected
        ? (menu.data.get(13) == 1 ? "quarry.preset.selected" : "quarry.preset.paused")
        : "quarry.preset.keep";
    button.setMessage(Component.translatable(label, new ItemStack(item).getHoverName()));
  }

  protected void containerTick() {
    super.containerTick();
    updateButtons();
  }

  public void extractBackground(GuiGraphicsExtractor g, int x, int y, float p) {
    super.extractBackground(g, x, y, p);
    g.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xffd5d8cf);
    g.fill(leftPos + 4, topPos + 4, leftPos + 252, topPos + 21, 0xffaeb8a8);
    for (var slot : menu.slots) {
      if (!slot.isActive()) continue;
      g.fill(leftPos + slot.x - 1, topPos + slot.y - 1, leftPos + slot.x + 17, topPos + slot.y + 17, 0xff666f69);
      g.fill(leftPos + slot.x, topPos + slot.y, leftPos + slot.x + 16, topPos + slot.y + 16, 0xffb4bdb1);
    }
  }

  private void text(GuiGraphicsExtractor g, String key, int x, int y, Object... args) {
    g.text(font, Component.translatable(key, args), x, y, 0xff374739, false);
  }

  protected void extractLabels(GuiGraphicsExtractor g, int x, int y) {
    g.text(font, title, 8, 8, 0xff29332b, false);
    if (menu.workPage()) {
      String[] names = {"quarry.battery", "quarry.water", "quarry.cooling", "quarry.core"};
      for (int i = 0; i < names.length; i++)
        if (i != names.length - 1 || menu.data.get(8) == 1) text(g, names[i], 12 + i * 40, 48);
      text(g, "quarry.supply.tnt", 169, 48, menu.data.get(QuarryMenu.TNT_COUNT));
      text(g, "quarry.supply.blocks", 169, 62, menu.data.get(QuarryMenu.LINING_COUNT));
      text(g, "quarry.power", 12, 82, (menu.data.get(0) & 65535) | ((menu.data.get(11) & 65535) << 16));
      if (menu.data.get(8) == 1) {
        if (menu.data.get(9) == 1) text(g, "quarry.size", 147, 82, menu.data.get(4), menu.data.get(5));
        else text(g, "quarry.unassembled", 147, 82);
      }
      text(g, "quarry.credits", 12, 94, menu.data.get(1));
      text(g, "quarry.depth", 12, 108, menu.data.get(6), menu.data.get(7));
      var status = QuarryEntity.STATUSES.get(Math.clamp(menu.data.get(2), 0, QuarryEntity.STATUSES.size() - 1));
      text(g, "quarry.status." + status, 12, 122);
      if (minecraft.level != null
          && minecraft.level.getBlockEntity(menu.controllerPosition()) instanceof QuarryEntity quarry
          && status.equals(quarry.status) && quarry.failure() != null) {
        var failure = quarry.failure();
        var pos = failure.position();
        var location = Component.translatable("quarry.failure_position", pos.getX(), pos.getY(), pos.getZ());
        if (failure.block() != null) location.append(" · ").append(failure.block().getName());
        g.text(font, font.plainSubstrByWidth(location.getString(), imageWidth - 24), 12, 134, 0xff374739, false);
      }
      text(g, "quarry.buffer", 47, 146);
    } else if (menu.outputPage()) {
      text(g, "quarry.output.title", 12, 49);
      text(g, "quarry.samples", 12, 128);
      text(g, "quarry.samples.add", 12, 172);
      text(g, "quarry.samples.clear", 12, 185);
      text(g, "quarry.samples.scope", 12, 198);
      text(g, "quarry.manual_output", 12, 211);
    } else {
      text(g, "quarry.supply.tnt", 47, 54, menu.data.get(QuarryMenu.TNT_COUNT));
      text(g, "quarry.supply.blocks", 47, 102, menu.data.get(QuarryMenu.LINING_COUNT));
      text(g, "quarry.supply.hoppers", 12, 182);
      text(g, "quarry.manual_output", 12, 197);
    }
    g.text(font, playerInventoryTitle, 47, inventoryLabelY, 0xff374739, false);
  }
}
