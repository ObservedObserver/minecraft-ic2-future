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
    super(menu, inventory, title, 320, 240);
    addElement(
        new VanillaButton(this, 8, 120, 70, 16, b -> send(0))
            .withText(() -> tr(menu.base.mode.getSerializedName()))
            .withDisableHandler(() -> menu.base.stored == 0)
            .withTooltip("ic2.wireless.mode_hint"));
    addElement(
        new VanillaButton(this, 84, 120, 70, 16, b -> send(1))
            .withText(() -> tr(menu.base.enabled ? "disable" : "enable")));
    addElement(new VanillaButton(this, 160, 120, 72, 16, b -> send(2)).withText(tr("unlink_up")));
    addElement(new VanillaButton(this, 238, 120, 74, 16, b -> send(5)).withText(tr("unlink_down")));
    addElement(
        new VanillaButton(this, 160, 138, 152, 16, b -> send(6))
            .withText(() -> tr(menu.base.chunkLoading ? "loading_on" : "loading_off"))
            .withTooltip("ic2.wireless.loading_hint"));
    addElement(
        new VanillaButton(
                this,
                8,
                138,
                146,
                16,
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
    g.fill(leftPos, topPos, leftPos + 320, topPos + 240, 0xffbcbcbc);
    g.fill(leftPos + 2, topPos + 2, leftPos + 318, topPos + 238, 0xffd1d1d1);
    drawXCenteredString(g, 160, 7, title, 0x303030, false);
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
        22,
        Component.translatable("ic2.wireless.buffer", num(b.stored), "8192").getString());
    line(g, 42, 33, tr("status." + b.displayStatus));
    line(g, 8, 45, Component.translatable("ic2.wireless.upstream", b.upstreamDisplay).getString());
    line(
        g,
        8,
        56,
        tr("status." + b.upstreamVisualStatus)
            + "  "
            + Component.translatable("ic2.wireless.range", num(b.upstreamDistance), b.range)
                .getString());
    line(
        g,
        8,
        67,
        Component.translatable("ic2.wireless.downstream", b.downstreamDisplay).getString());
    line(
        g,
        8,
        78,
        tr("status." + b.downstreamVisualStatus)
            + "  "
            + Component.translatable("ic2.wireless.range", num(b.downstreamDistance), b.range)
                .getString());
    line(
        g,
        8,
        89,
        Component.translatable(
                "ic2.wireless.rating",
                num(b.throughput),
                num(b.tier().packet()),
                num(b.lossRatio * 100))
            .getString());
    line(
        g,
        8,
        100,
        Component.translatable("ic2.wireless.flow", num(b.sent), num(b.received), num(b.lost))
            .getString());
    line(
        g, 8, 111, Component.translatable("ic2.wireless.total_loss", num(b.totalLoss)).getString());
    super.drawForegroundLayer(g, mouseX, mouseY);
  }

  private void line(GuiGraphicsExtractor g, int x, int y, String text) {
    drawString(g, x, y, text, 0x303030, false);
  }
}
