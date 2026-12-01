package dev.ic2.fusion;

import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class ConsoleScreen extends AbstractContainerScreen<ConsoleMenu> {
  private static final int WHITE = 0xffe4f1f0,
      DIM = 0xffa1b7ba,
      GREEN = 0xff75dbcc,
      AMBER = 0xffffc776;
  private Button trial, run, rate, pulse;

  public ConsoleScreen(ConsoleMenu menu, Inventory inv, Component title) {
    super(menu, inv, title, 292, 220);
  }

  private static Component label(String key, Object... args) {
    return Component.translatable("fusion.panel." + key, args);
  }

  private Button button(String key, int x, int width, java.util.function.IntSupplier action) {
    return addRenderableWidget(
        Button.builder(
                label(key),
                b -> {
                  if (minecraft.gameMode != null)
                    minecraft.gameMode.handleInventoryButtonClick(
                        menu.containerId, action.getAsInt());
                })
            .bounds(leftPos + x, topPos + 193, width, 19)
            .build());
  }

  protected void init() {
    super.init();
    trial = button("test", 8, 59, () -> 0);
    run = button("ignite", 70, 63, () -> menu.reading != null && menu.reading.phase() == 3 ? 2 : 1);
    rate = button("rate", 136, 81, () -> 3);
    pulse = button("pulse", 220, 64, () -> 4);
    updateButtons();
  }

  protected void containerTick() {
    super.containerTick();
    updateButtons();
  }

  private void updateButtons() {
    var r = menu.reading;
    trial.active = r != null && r.phase() != 1 && r.phase() != 3 && r.phase() != 4;
    run.active = r != null && r.phase() != 1 && r.phase() != 4;
    run.setMessage(label(r != null && r.phase() == 3 ? "stop" : "ignite"));
    rate.active = r != null;
    pulse.active = r != null && r.segments() > 0;
  }

  public void extractBackground(GuiGraphicsExtractor g, int x, int y, float partial) {
    super.extractBackground(g, x, y, partial);
    rect(g, 0, 0, 292, 220, 0xff677a80);
    rect(g, 1, 1, 291, 219, 0xff18282f);
    rect(g, 8, 26, 144, 86, 0xff263b43);
    rect(g, 148, 26, 284, 86, 0xff263b43);
    rect(g, 8, 90, 284, 128, 0xff20353d);
    rect(g, 8, 132, 284, 189, 0xff26353c);
    rect(g, 8, 132, 10, 189, 0xffb88c56);
    rect(g, 16, 118, 276, 122, 0xff40535b);
    var r = menu.reading;
    if (r != null)
      rect(
          g,
          16,
          118,
          16 + Math.min(260, 260 * r.heat() / Reactor.REDLINE),
          122,
          r.heat() >= Reactor.REDLINE / 2 ? AMBER : GREEN);
    rect(g, 145, 116, 146, 124, 0xffc3b396);
  }

  private void rect(GuiGraphicsExtractor g, int x, int y, int x2, int y2, int color) {
    g.fill(leftPos + x, topPos + y, leftPos + x2, topPos + y2, color);
  }

  private void text(GuiGraphicsExtractor g, Component t, int x, int y, int c) {
    g.text(font, t, x, y, c, false);
  }

  private void message(GuiGraphicsExtractor g, Component value, int y) {
    for (var line : font.split(value, 262)) {
      g.text(font, line, 16, y, WHITE, false);
      y += 9;
    }
  }

  protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
    text(g, title, 11, 10, WHITE);
    var r = menu.reading;
    if (r == null) return;
    var state = label("phase" + r.phase());
    text(g, state, 281 - font.width(state), 10, r.phase() == 4 ? AMBER : GREEN);
    text(g, label("supply"), 16, 33, DIM);
    text(g, Component.literal(r.eu() + " EU"), 16, 49, WHITE);
    text(g, label("input", String.format(Locale.ROOT, "%.1f", r.received() / 20.0)), 16, 69, GREEN);
    text(g, label("return"), 156, 33, DIM);
    text(g, Component.literal(r.returned() + " mB/s"), 156, 49, WHITE);
    text(
        g,
        label(
            "fuel",
            r.boxes(),
            r.fuel() / (20 * (r.heat() >= Reactor.REDLINE / 2 ? 1 : r.percent() / 25))),
        156,
        69,
        GREEN);
    text(g, label("heat", r.heat()), 16, 96, WHITE);
    text(g, label("set", r.percent()), 16, 107, DIM);
    var pulseEU = label("stored", r.pulse());
    text(g, pulseEU, 276 - font.width(pulseEU), 107, DIM);
    text(g, label("status"), 16, 138, DIM);
    message(g, r.status(), 148);
    text(g, label("last"), 16, 164, AMBER);
    message(g, r.lastStop(), 175);
  }
}
