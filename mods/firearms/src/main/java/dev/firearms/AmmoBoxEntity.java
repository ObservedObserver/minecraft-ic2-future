package dev.firearms;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class AmmoBoxEntity extends BaseContainerBlockEntity {
    public static final int SLOTS = 27;
    public static final int LARGE_SLOTS = 54;
    private NonNullList<ItemStack> items;

    public AmmoBoxEntity(BlockPos pos, BlockState state) {
        super(Firearms.AMMO_BOX_ENTITY.get(), pos, state);
        items = NonNullList.withSize(((AmmoBoxBlock) state.getBlock()).slots(), ItemStack.EMPTY);
    }

    @Override public int getContainerSize() { return items.size(); }
    @Override protected NonNullList<ItemStack> getItems() { return items; }
    @Override protected void setItems(NonNullList<ItemStack> items) { this.items = items; }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return stack.is(Firearms.AMMO_BELT.get()); }
    @Override protected Component getDefaultName() { return getBlockState().getBlock().getName(); }
    @Override protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new AmmoBoxMenu(id, inventory, this);
    }
    public int usableRounds() {
        int total = 0;
        for (ItemStack belt : items) total += beltRounds(belt);
        return total;
    }

    public int consumeRounds(int limit) {
        int used = 0;
        for (ItemStack belt : items) {
            if (used >= limit) break;
            int rounds = beltRounds(belt);
            if (rounds > 0) {
                int take = Math.min(limit - used, rounds);
                belt.set(Firearms.ROUNDS.get(), rounds - take);
                used += take;
            }
        }
        if (used > 0) setChanged();
        return used;
    }

    private static int beltRounds(ItemStack stack) {
        return stack.getCount() == 1 && stack.is(Firearms.AMMO_BELT.get()) ? Firearms.rounds(stack) : 0;
    }

    @Override protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
    }
    @Override protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items.clear();
        ContainerHelper.loadAllItems(input, items);
    }
}
