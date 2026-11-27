package dev.firearms;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class AmmoBoxMenu extends ChestMenu {
    AmmoBoxMenu(int id, Inventory inventory, Container box) {
        super(box.getContainerSize() == AmmoBoxEntity.LARGE_SLOTS
                ? Firearms.LARGE_AMMO_BOX_MENU.get() : Firearms.AMMO_BOX_MENU.get(),
                id, inventory, box, box.getContainerSize() / 9);
    }

    @Override protected Slot addSlot(Slot slot) {
        if (slot.container == getContainer()) {
            slot = new Slot(slot.container, slot.getContainerSlot(), slot.x, slot.y) {
                @Override public boolean mayPlace(ItemStack stack) { return stack.is(Firearms.AMMO_BELT.get()); }
            };
        }
        return super.addSlot(slot);
    }
}
