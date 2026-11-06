package ic2.core.entity.boring;

import ic2.core.ref.Ic2Items;
import net.minecraft.world.item.ItemStack;

/** Slot IDs are persisted. Do not reorder them. */
public final class BoringParts {
  public static final int HEAD = 0,
      BATTERY = 1,
      DRILL = 2,
      WATER = 3,
      COOLING = 4,
      LINING = 5,
      REAR = 6,
      MATERIAL = 7,
      FUEL = 8,
      CARGO = 9,
      CARGO_LIMIT = CARGO + 108,
      SUPPLY = CARGO_LIMIT,
      SIZE = SUPPLY + 53;

  /** Slot 7 stays a real supply slot for existing worlds. The other 53 follow cargo. */
  public static int supplySlot(int index) { return index == 0 ? MATERIAL : SUPPLY + index - 1; }

  public static int supplyIndex(int slot) { return slot == MATERIAL ? 0 : slot - SUPPLY + 1; }

  public static int headSize(ItemStack stack) {
    if (stack.is(Ic2Items.BORING_HEAD_7)) return 7;
    if (stack.is(Ic2Items.BORING_HEAD_4)) return 4;
    if (stack.is(Ic2Items.BORING_HEAD_5)) return 5;
    return 3;
  }

  public static boolean accepts(int slot, ItemStack s) {
    return switch (slot) {
      case HEAD ->
          s.is(Ic2Items.BORING_HEAD_3)
              || s.is(Ic2Items.BORING_HEAD_4)
              || s.is(Ic2Items.BORING_HEAD_5)
              || s.is(Ic2Items.BORING_HEAD_7);
      case BATTERY ->
          s.is(Ic2Items.RE_BATTERY)
              || s.is(Ic2Items.ADVANCED_RE_BATTERY)
              || s.is(Ic2Items.ENERGY_CRYSTAL)
              || s.is(Ic2Items.LAPOTRON_CRYSTAL);
      case DRILL ->
          s.is(Ic2Items.DRILL) || s.is(Ic2Items.DIAMOND_DRILL) || s.is(Ic2Items.IRIDIUM_DRILL);
      case WATER -> s.is(Ic2Items.BORING_WATER);
      case COOLING -> s.is(Ic2Items.BORING_COOLING);
      case LINING -> s.is(Ic2Items.BORING_LINING) || s.is(Ic2Items.BORING_LINING_ADVANCED);
      case REAR -> s.is(Ic2Items.BORING_CARGO) || s.is(Ic2Items.BORING_GENERATOR);
      case MATERIAL -> s.getItem() instanceof net.minecraft.world.item.BlockItem;
      case FUEL -> ic2.compat.FuelCompat.burnTime(s) > 0 && s.getCraftingRemainder() == null;
      default -> slot < SUPPLY || s.getItem() instanceof net.minecraft.world.item.BlockItem;
    };
  }
}
