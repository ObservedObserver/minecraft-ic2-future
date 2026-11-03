package ic2.core.block.wireless;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;

public final class WirelessPairing {
  private WirelessPairing() {}

  public static boolean clearSelection(net.minecraft.world.item.ItemStack stack) {
    boolean selected =
        stack
            .getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
            .copyTag()
            .contains("wirelessTarget");
    if (selected)
      CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.remove("wirelessTarget"));
    return selected;
  }

  public static InteractionResult use(UseOnContext context, TileEntityWirelessPower node) {
    var player = context.getPlayer();
    if (player == null) return InteractionResult.PASS;
    if (!(context.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
    var stack = context.getItemInHand();
    if (!node.canConfigure(player)) {
      clearSelection(stack);
      message(player, "denied");
      return InteractionResult.FAIL;
    }
    if (player.isShiftKeyDown()) {
      clearSelection(stack);
      message(player, "selection_cleared");
      return InteractionResult.SUCCESS;
    }
    var selection =
        stack
            .getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
            .copyTag()
            .getCompoundOrEmpty("wirelessTarget");
    if (!selection.contains("identity")) {
      if (!node.sendsWireless()) {
        message(player, "select_source");
        return InteractionResult.FAIL;
      }
      var tag = new CompoundTag();
      tag.putString("dimension", level.dimension().identifier().toString());
      tag.putLong("pos", node.getBlockPos().asLong());
      tag.putString("identity", node.identity());
      CustomData.update(DataComponents.CUSTOM_DATA, stack, data -> data.put("wirelessTarget", tag));
      message(player, "selected");
      return InteractionResult.SUCCESS;
    }
    var pos = BlockPos.of(selection.getLongOr("pos", 0));
    if (!selection.getStringOr("dimension", "").equals(level.dimension().identifier().toString())) {
      clearSelection(stack);
      message(player, "dimension");
      return InteractionResult.FAIL;
    }
    if (!level.hasChunkAt(pos)) {
      clearSelection(stack);
      message(player, "selection_offline");
      return InteractionResult.FAIL;
    }
    if (!(level.getBlockEntity(pos) instanceof TileEntityWirelessPower first)) {
      clearSelection(stack);
      message(player, "selection_missing");
      return InteractionResult.FAIL;
    }
    if (!first.identity().equals(selection.getStringOr("identity", ""))) {
      clearSelection(stack);
      message(player, "selection_replaced");
      return InteractionResult.FAIL;
    }
    if (!TileEntityWirelessPower.pair(first, node, player)) {
      clearSelection(stack);
      message(player, "pair_failed");
      return InteractionResult.FAIL;
    }
    clearSelection(stack);
    message(player, "paired");
    return InteractionResult.SUCCESS;
  }

  private static void message(net.minecraft.world.entity.player.Player player, String key) {
    ic2.core.IC2.sideProxy.messagePlayer(player, Component.translatable("ic2.wireless." + key));
  }
}
