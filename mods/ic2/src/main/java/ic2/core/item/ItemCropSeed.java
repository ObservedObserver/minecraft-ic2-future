package ic2.core.item;

import ic2.api.crops.CropCard;
import ic2.api.crops.Crops;
import ic2.api.crops.ICropSeed;
import ic2.core.crop.Ic2Crops;
import ic2.core.crop.TileEntityCrop;
import ic2.core.ref.Ic2Items;
import ic2.core.util.Ic2Tooltip;
import ic2.core.util.StackUtil;
import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

public class ItemCropSeed extends Item implements ICropSeed {
  private static final int FULLY_ANALYZED_SCAN_LEVEL = 4;

  public ItemCropSeed(Properties settings) {
    super(settings);
  }

  @Override
  public int getMaxStackSize(ItemStack stack) {
    return this.getScannedFromStack(stack) >= FULLY_ANALYZED_SCAN_LEVEL
        ? 64
        : super.getMaxStackSize(stack);
  }

  public static ItemStack generateItemStackFromValues(
      CropCard crop, int statGrowth, int statGain, int statResistance, int scan) {
    return generateItemStackFromValues(crop, statGrowth, statGain, statResistance, scan, false);
  }

  public static ItemStack generateItemStackFromValues(
      CropCard crop, int statGrowth, int statGain, int statResistance, int scan, boolean bredByRecipe) {
    if (!crop.hasSeedBag()) return ItemStack.EMPTY;
    ItemStack stack = new ItemStack(Ic2Items.CROP_SEED_BACK);
    CompoundTag tag = new CompoundTag();
    tag.putString("owner", crop.getOwner());
    tag.putString("id", crop.getId());
    tag.putByte("growth", (byte) statGrowth);
    tag.putByte("gain", (byte) statGain);
    tag.putByte("resistance", (byte) statResistance);
    tag.putByte("scan", (byte) scan);
    // The teaching result also exists in the wild. Only its bred lineage needs a seed marker.
    if (bredByRecipe && crop == Ic2Crops.cropFloweringAzalea) tag.putBoolean("bredByRecipe", true);
    stack.set(
        net.minecraft.core.component.DataComponents.CUSTOM_DATA,
        net.minecraft.world.item.component.CustomData.of(tag));
    return stack;
  }

  public String getDescriptionId(ItemStack itemstack) {
    if (itemstack == null) {
      return "ic2.crop.unknown";
    } else {
      CropCard cropCard = Crops.instance.getCropCard(itemstack);
      int level = this.getScannedFromStack(itemstack);
      if (level == 0) {
        return "ic2.crop.unknown";
      } else {
        return level >= 0 && cropCard != null ? cropCard.getUnlocalizedName() : "ic2.crop.invalid";
      }
    }
  }

  public Component getName(ItemStack stack) {
    CropCard crop = Crops.instance.getCropCard(stack);
    return Component.translatable(
        crop == null ? "ic2.crop.seeds" : crop.getSeedType(), new Object[] {super.getName(stack)});
  }

  @OnlyIn(Dist.CLIENT)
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
      ItemStack stack, Item.TooltipContext world, List<Component> info, TooltipFlag debugTooltips) {
    int scanLevel = this.getScannedFromStack(stack);
    CropCard crop = Crops.instance.getCropCard(stack);
    if (scanLevel >= 1 && crop != null) {
      Ic2Tooltip.add(
          info,
          Component.translatable(
              "ic2.crop.seed_bag.plant", Component.translatable(crop.getUnlocalizedName())));
    }
    if (scanLevel >= FULLY_ANALYZED_SCAN_LEVEL) {
      Ic2Tooltip.add(info, Component.literal("§2Gr§7 " + this.getGrowthFromStack(stack)));
      Ic2Tooltip.add(info, Component.literal("§6Ga§7 " + this.getGainFromStack(stack)));
      Ic2Tooltip.add(info, Component.literal("§3Re§7 " + this.getResistanceFromStack(stack)));
    }
  }

  public InteractionResult useOn(UseOnContext context) {
    if (context.getLevel().getBlockEntity(context.getClickedPos()) instanceof TileEntityCrop crop) {
      ItemStack stack = context.getItemInHand();
      CompoundTag seedTag = StackUtil.getTag(stack);
      if (crop.tryPlantIn(
          Crops.instance.getCropCard(stack),
          0,
          this.getGrowthFromStack(stack),
          this.getGainFromStack(stack),
          this.getResistanceFromStack(stack),
          this.getScannedFromStack(stack),
          seedTag != null && seedTag.getBooleanOr("bredByRecipe", false))) {
        Player player = context.getPlayer();
        if (!player.getAbilities().instabuild) {
          stack.shrink(1);
        }

        return InteractionResult.SUCCESS;
      }
    }

    return InteractionResult.PASS;
  }

  public void fillItemCategory(CreativeModeTab tabs, NonNullList<ItemStack> items) {
    if (true) {
      for (CropCard crop : Crops.instance.getCrops()) {
        if (crop.hasSeedBag()) items.add(generateItemStackFromValues(crop, 1, 1, 1, 4));
      }
    }
  }

  @Override
  public CropCard getCropFromStack(ItemStack is) {
    CompoundTag nbt = StackUtil.getTag(is);
    if (nbt != null
        && ic2.compat.NbtCompat.contains(nbt, "owner", 8)
        && ic2.compat.NbtCompat.contains(nbt, "id", 8)) {
      String owner = nbt.getStringOr("owner", "");
      String id = nbt.getStringOr("id", "");
      return Crops.instance.getCropCard(owner, id);
    } else {
      return null;
    }
  }

  @Override
  public void setCropFromStack(ItemStack is, CropCard crop) {
    CompoundTag nbt = StackUtil.getTag(is);
    if (nbt != null) {
      if (!crop.getOwner().equals(nbt.getStringOr("owner", "")) || !crop.getId().equals(nbt.getStringOr("id", ""))) {
        nbt.remove("bredByRecipe");
      }
      nbt.putString("owner", crop.getOwner());
      nbt.putString("id", crop.getId());
      StackUtil.setTag(is, nbt);
    }
  }

  @Override
  public int getGrowthFromStack(ItemStack is) {
    CompoundTag nbt = StackUtil.getTag(is);
    return nbt == null ? -1 : nbt.getByteOr("growth", (byte) 0);
  }

  @Override
  public void setGrowthFromStack(ItemStack is, int value) {
    CompoundTag nbt = StackUtil.getTag(is);
    if (nbt != null) {
      nbt.putByte("growth", (byte) value);
      StackUtil.setTag(is, nbt);
    }
  }

  @Override
  public int getGainFromStack(ItemStack is) {
    CompoundTag nbt = StackUtil.getTag(is);
    return nbt == null ? -1 : nbt.getByteOr("gain", (byte) 0);
  }

  @Override
  public void setGainFromStack(ItemStack is, int value) {
    CompoundTag nbt = StackUtil.getTag(is);
    if (nbt != null) {
      nbt.putByte("gain", (byte) value);
      StackUtil.setTag(is, nbt);
    }
  }

  @Override
  public int getResistanceFromStack(ItemStack is) {
    CompoundTag nbt = StackUtil.getTag(is);
    return nbt == null ? -1 : nbt.getByteOr("resistance", (byte) 0);
  }

  @Override
  public void setResistanceFromStack(ItemStack is, int value) {
    CompoundTag nbt = StackUtil.getTag(is);
    if (nbt != null) {
      nbt.putByte("resistance", (byte) value);
      StackUtil.setTag(is, nbt);
    }
  }

  @Override
  public int getScannedFromStack(ItemStack is) {
    CompoundTag nbt = StackUtil.getTag(is);
    return nbt == null ? -1 : nbt.getByteOr("scan", (byte) 0);
  }

  @Override
  public void setScannedFromStack(ItemStack is, int value) {
    CompoundTag nbt = StackUtil.getTag(is);
    if (nbt != null) {
      nbt.putByte("scan", (byte) value);
      StackUtil.setTag(is, nbt);
    }
  }

  @Override
  public void incrementScannedFromStack(ItemStack is) {
    CompoundTag nbt = StackUtil.getTag(is);
    if (nbt != null) {
      nbt.putByte("scan", (byte) (this.getScannedFromStack(is) + 1));
      StackUtil.setTag(is, nbt);
    }
  }
}
