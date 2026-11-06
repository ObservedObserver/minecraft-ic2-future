package dev.ic2.infrastructure.boring.client;

import dev.ic2.infrastructure.boring.*;
import net.minecraft.client.*;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

public final class BoringClient {
  public static final KeyMapping MENU =
      new KeyMapping(
          "key.ic2_infrastructure.boring_menu",
          com.mojang.blaze3d.platform.InputConstants.KEY_F8,
          KeyMapping.Category.MISC);
  public static final KeyMapping AUTOMATIC = new KeyMapping("key.ic2_infrastructure.boring_automatic",
      com.mojang.blaze3d.platform.InputConstants.KEY_F7, KeyMapping.Category.MISC);
  private static int counter;

  public static void tick() {
    var mc = Minecraft.getInstance();
    if (mc.player == null || !(mc.player.getVehicle() instanceof BoringMachineEntity)) return;
    if (MENU.consumeClick() && mc.gui.screen() == null) {
      ClientPacketDistributor.sendToServer(new BoringInput(2));
      return;
    }
    if (AUTOMATIC.consumeClick() && mc.gui.screen() == null && mc.isWindowActive() && !mc.isPaused()) {
      ClientPacketDistributor.sendToServer(new BoringInput(4));
      return;
    }
    // Heartbeat expires server-side; GUI, focus loss, release, disconnect all stop movement.
    if (++counter % 2 == 0) {
      int move = 3; // Explicit stop, distinct from an attentive rider with no keys held.
      if (mc.gui.screen() == null && mc.isWindowActive() && !mc.isPaused())
        move = (mc.options.keyUp.isDown() ? 1 : 0) - (mc.options.keyDown.isDown() ? 1 : 0);
      ClientPacketDistributor.sendToServer(new BoringInput(move));
    }
  }
}
