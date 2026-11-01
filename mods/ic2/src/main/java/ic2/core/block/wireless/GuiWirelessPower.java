package ic2.core.block.wireless;

import ic2.core.IC2;
import ic2.core.Ic2Gui;
import ic2.core.gui.VanillaButton;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

public class GuiWirelessPower extends Ic2Gui<ContainerWirelessPower> {
  private long confirmUntil;

  public GuiWirelessPower(ContainerWirelessPower menu, Inventory inventory, Component title) {
    super(menu, inventory, title, 256, 260);
    addElement(
        new VanillaButton(this, 8, 134, 76, 18, b -> send(0))
            .withText(() -> tr(menu.base.receiver ? "rx" : "tx"))
            .withDisableHandler(() -> menu.base.stored == 0)
            .withTooltip("ic2.wireless.mode_hint"));
    addElement(
        new VanillaButton(this, 90, 134, 76, 18, b -> send(1))
            .withText(() -> tr(menu.base.enabled ? "disable" : "enable")));
    addElement(new VanillaButton(this, 172, 134, 76, 18, b -> send(2)).withText(tr("unlink")));
    addElement(
        new VanillaButton(
                this,
                8,
                155,
                240,
                18,
                b -> {
                  long now = System.currentTimeMillis();
                  if (now < confirmUntil) {
                    send(4);
                    confirmUntil = 0;
                  } else {
                    send(3);
                    confirmUntil = now + 4000;
                  }
                })
            .withText(
                () ->
                    Component.translatable(
                            "ic2.wireless."
                                + (System.currentTimeMillis() < confirmUntil
                                    ? "confirm_clear"
                                    : "clear"),
                            num(menu.base.stored))
                        .getString())
            .withDisableHandler(() -> !menu.base.enabled && menu.base.stored > 0));
  }

  private void send(int event) {
    IC2.network.get(false).initiateClientTileEntityEvent(menu.base, event);
  }

  private static String tr(String key) {
    return Component.translatable("ic2.wireless." + key).getString();
  }

  private static String num(double value) {
    return String.format(Locale.ROOT, "%.1f", value);
  }

  @Override
  protected Identifier getTextureLocation() {
    return IC2.getIdentifier("textures/gui/guimachine.png");
  }

  @Override
  protected void drawBackgroundAndTitle(
      GuiGraphicsExtractor g, float delta, int mouseX, int mouseY) {
    g.fill(leftPos, topPos, leftPos + 256, topPos + 260, 0xffbcbcbc);
    g.fill(leftPos + 2, topPos + 2, leftPos + 254, topPos + 258, 0xffd1d1d1);
    drawXCenteredString(g, 128, 7, title, 0x303030, false);
    for (var slot : menu.slots) {
      g.fill(
          leftPos + slot.x - 1,
          topPos + slot.y - 1,
          leftPos + slot.x + 17,
          topPos + slot.y + 17,
          0xff555555);
      g.fill(
          leftPos + slot.x,
          topPos + slot.y,
          leftPos + slot.x + 16,
          topPos + slot.y + 16,
          0xff8b8b8b);
    }
  }

  @Override
  protected void drawForegroundLayer(GuiGraphicsExtractor g, int mouseX, int mouseY) {
    var b = menu.base;
    line(
        g,
        42,
        23,
        Component.translatable("ic2.wireless.buffer", num(b.stored), "8192").getString());
    line(g, 42, 35, tr("status." + b.status));
    line(g, 8, 51, Component.translatable("ic2.wireless.partner", b.partnerDisplay).getString());
    line(
        g,
        8,
        64,
        Component.translatable("ic2.wireless.range", num(b.distance), b.range).getString());
    line(
        g,
        8,
        77,
        Component.translatable(
                "ic2.wireless.rating",
                num(b.throughput),
                num(b.tier().packet()),
                num(b.lossRatio * 100))
            .getString());
    line(
        g,
        8,
        90,
        Component.translatable("ic2.wireless.flow", num(b.sent), num(b.received), num(b.lost))
            .getString());
    line(
        g, 8, 103, Component.translatable("ic2.wireless.total_loss", num(b.totalLoss)).getString());
    line(g, 8, 119, tr("pair_hint"));
    super.drawForegroundLayer(g, mouseX, mouseY);
  }

  private void line(GuiGraphicsExtractor g, int x, int y, String text) {
    drawString(g, x, y, text, 0x303030, false);
  }
}
