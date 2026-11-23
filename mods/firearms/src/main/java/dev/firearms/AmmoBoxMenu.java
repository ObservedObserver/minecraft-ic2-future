package dev.firearms;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.DispenserMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class AmmoBoxMenu extends DispenserMenu {
    public AmmoBoxMenu(int id, Inventory inventory) { this(id, inventory, new SimpleContainer(AmmoBoxEntity.SLOTS)); }
    AmmoBoxMenu(int id, Inventory inventory, Container box) { super(id, inventory, box); }
    @Override public MenuType<?> getType() { return Firearms.AMMO_BOX_MENU.get(); }

    @Override protected void add3x3GridSlots(Container box, int left, int top) {
        for (int slot = 0; slot < AmmoBoxEntity.SLOTS; slot++) {
            addSlot(new Slot(box, slot, left + (slot % 3) * 18, top + (slot / 3) * 18) {
                @Override public boolean mayPlace(ItemStack stack) { return stack.is(Firearms.AMMO_BELT.get()); }
            });
        }
    }
}
