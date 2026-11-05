package dev.packaging;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public enum Tier {
    WOOD(8), IRON(16);
    public final int stacks;
    Tier(int stacks) { this.stacks = stacks; }
    public int capacity(ItemStack item) { return stacks * Math.min(64, item.getMaxStackSize()); }
    public Item sealed() { return this == WOOD ? Packaging.SEALED_WOOD.get() : Packaging.SEALED_IRON.get(); }
    public Item empty() { return this == WOOD ? Packaging.EMPTY_WOOD.get() : Packaging.EMPTY_IRON.get(); }
}
