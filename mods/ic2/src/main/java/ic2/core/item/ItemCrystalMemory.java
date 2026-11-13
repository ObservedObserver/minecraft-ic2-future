package ic2.core.item;

import ic2.core.IC2;
import ic2.core.profile.NotClassic;
import ic2.core.util.Ic2Tooltip;
import ic2.core.util.StackUtil;
import ic2.core.util.Util;
import ic2.core.uu.UuClientValues;
import ic2.core.uu.UuIndex;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.NotNull;

@NotClassic
public class ItemCrystalMemory extends Item {
  public ItemCrystalMemory(Properties settings) {
    super(settings);
  }

  @Override
  public void appendHoverText(
      net.minecraft.world.item.ItemStack stack,
      net.minecraft.world.item.Item.TooltipContext context,
      net.minecraft.world.item.component.TooltipDisplay display,
      java.util.function.Consumer<net.minecraft.network.chat.Component> output,
      net.minecraft.world.item.TooltipFlag flag) {
    if (display.hideTooltip()) return;
    java.util.List<net.minecraft.network.chat.Component> lines = new java.util.ArrayList<>();
    this.appendHoverText(stack, context, lines, flag);
    lines.forEach(output);
  }

  public void appendHoverText(
      @NotNull ItemStack stack,
      Item.TooltipContext world,
      @NotNull List<Component> tooltip,
      @NotNull TooltipFlag advanced) {
    ItemStack recorded = this.readItemStack(stack);
    if (!StackUtil.isEmpty(recorded)) {
      Ic2Tooltip.add(
          tooltip,
          Component.translatable(
              "item.ic2.crystal_memory.tooltip.item",
              Component.translatable(recorded.getItem().getDescriptionId())));
      double buckets =
          IC2.sideProxy.isRendering()
              ? UuClientValues.getInBuckets(recorded)
              : UuIndex.instance.getInBuckets(recorded);
      Ic2Tooltip.add(
          tooltip,
          Double.isFinite(buckets)
              ? Component.translatable(
                  "item.ic2.crystal_memory.tooltip.uu_matter", Util.toSiString(buckets, 4))
              : Component.translatable("item.ic2.crystal_memory.tooltip.uu_matter_unavailable"));
    } else {
      Ic2Tooltip.add(tooltip, Component.translatable("item.ic2.crystal_memory.tooltip.empty"));
    }
  }

  public ItemStack readItemStack(ItemStack stack) {
    CompoundTag nbt = StackUtil.getOrCreateNbtData(stack);
    CompoundTag contentTag = nbt.getCompoundOrEmpty("Pattern");
    return ic2.compat.NbtCompat.readItem(net.minecraft.core.RegistryAccess.EMPTY, contentTag);
  }

  public void writeContentsTag(ItemStack stack, ItemStack recorded) {
    CompoundTag nbt = StackUtil.getOrCreateNbtData(stack);
    StackUtil.setTagValue(
        stack,
        nbt,
        "Pattern",
        ic2.compat.NbtCompat.saveItem(
            recorded, net.minecraft.core.RegistryAccess.EMPTY, new CompoundTag()));
  }
}
