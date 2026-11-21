package dev.ic2.infrastructure.boring;

import dev.ic2.infrastructure.Infrastructure;

import ic2.core.ref.Ic2Items;
import net.minecraft.world.item.Items;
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
      LIGHTS = SUPPLY + 53,
      SIZE = LIGHTS + 9;

  /** Slot 7 stays a real supply slot for existing worlds. The other 53 follow cargo. */
  public static int supplySlot(int index) { return index == 0 ? MATERIAL : SUPPLY + index - 1; }

  public static int supplyIndex(int slot) { return slot == MATERIAL ? 0 : slot - SUPPLY + 1; }

  public static int headSize(ItemStack stack) {
    if (stack.is(Infrastructure.BORING_HEAD_7.get())) return 7;
    if (stack.is(Infrastructure.BORING_HEAD_4.get())) return 4;
    if (stack.is(Infrastructure.BORING_HEAD_5.get())) return 5;
    return 3;
  }

  public static boolean isLamp(ItemStack stack) {
    return stack.is(Items.SEA_LANTERN) || stack.is(Items.GLOWSTONE)
        || stack.is(Items.OCHRE_FROGLIGHT) || stack.is(Items.VERDANT_FROGLIGHT)
        || stack.is(Items.PEARLESCENT_FROGLIGHT);
  }

  public static boolean accepts(int slot, ItemStack s) {
    if (slot >= LIGHTS) return slot < SIZE && isLamp(s);
    return switch (slot) {
      case HEAD ->
          s.is(Infrastructure.BORING_HEAD_3.get())
              || s.is(Infrastructure.BORING_HEAD_4.get())
              || s.is(Infrastructure.BORING_HEAD_5.get())
              || s.is(Infrastructure.BORING_HEAD_7.get());
      case BATTERY ->
          s.is(Ic2Items.RE_BATTERY)
              || s.is(Ic2Items.ADVANCED_RE_BATTERY)
              || s.is(Ic2Items.ENERGY_CRYSTAL)
              || s.is(Ic2Items.LAPOTRON_CRYSTAL);
      case DRILL ->
          s.is(Ic2Items.DRILL) || s.is(Ic2Items.DIAMOND_DRILL) || s.is(Ic2Items.IRIDIUM_DRILL);
      case WATER -> s.is(Infrastructure.BORING_WATER.get());
      case COOLING -> s.is(Infrastructure.BORING_COOLING.get());
      case LINING -> s.is(Infrastructure.BORING_LINING.get()) || s.is(Infrastructure.BORING_LINING_ADVANCED.get());
      case REAR -> s.is(Infrastructure.BORING_CARGO.get()) || s.is(Infrastructure.BORING_GENERATOR.get());
      case MATERIAL -> s.getItem() instanceof net.minecraft.world.item.BlockItem;
      case FUEL -> ic2.compat.FuelCompat.burnTime(s) > 0 && s.getCraftingRemainder() == null;
      default -> slot < SUPPLY || s.getItem() instanceof net.minecraft.world.item.BlockItem;
    };
  }
}
