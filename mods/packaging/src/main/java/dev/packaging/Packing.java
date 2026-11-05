package dev.packaging;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.capabilities.Capabilities;

/** Plans changes on independent copies. Only a completely successful plan is committed. */
public final class Packing {
    public static final TagKey<Item> DENIED = TagKey.create(Registries.ITEM, Packaging.id("not_packable"));
    public static boolean allowed(ItemStack stack) {
        if (stack.isEmpty() || stack.getMaxStackSize() < 2 || stack.is(DENIED)
            || stack.getItem() instanceof EmptyCrateItem || stack.getItem() instanceof SealedCrateItem
            || !stack.canFitInsideContainerItems()) return false;
        if (stack.has(Packaging.CARGO.get()) || stack.has(DataComponents.CONTAINER)
            || stack.has(DataComponents.BUNDLE_CONTENTS) || stack.has(DataComponents.BLOCK_ENTITY_DATA)
            || stack.has(DataComponents.BUCKET_ENTITY_DATA) || stack.has(DataComponents.ENTITY_DATA)
            || stack.has(DataComponents.BEES)) return false;
        var access = net.neoforged.neoforge.transfer.access.ItemAccess.forStack(stack.copy());
        return access.getCapability(Capabilities.Item.ITEM) == null
            && access.getCapability(Capabilities.Fluid.ITEM) == null
            && access.getCapability(Capabilities.Energy.ITEM) == null;
    }
    public static List<ItemStack> snapshot(Inventory inventory) {
        List<ItemStack> copy = new ArrayList<>();
        for (int i = 0; i < inventory.getContainerSize(); i++) copy.add(inventory.getItem(i).copy());
        return copy;
    }
    public static void commit(Inventory inventory, List<ItemStack> plan) {
        for (int i = 0; i < plan.size(); i++) if (!ItemStack.matches(inventory.getItem(i), plan.get(i))) inventory.setItem(i, plan.get(i));
        inventory.setChanged();
    }
    public static int available(Inventory inventory, ItemStack template) {
        int total = 0;
        for (int i = 0; i < 36; i++) if (ItemStack.isSameItemSameComponents(inventory.getItem(i), template)) total += inventory.getItem(i).getCount();
        return total;
    }
    /** Returns the count that did not fit, leaving only the disposable plan modified. */
    public static int insert(List<ItemStack> plan, ItemStack template, int count) {
        for (int pass = 0; pass < 2; pass++) for (int i = 0; i < 36 && count > 0; i++) {
            ItemStack old = plan.get(i);
            if (pass == 0 ? !old.isEmpty() && ItemStack.isSameItemSameComponents(old, template) : old.isEmpty()) {
                int n = Math.min(count, Math.min(64, template.getMaxStackSize()) - old.getCount());
                if (n > 0) { plan.set(i, template.copyWithCount(old.getCount() + n)); count -= n; }
            }
        }
        return count;
    }
    public static List<ItemStack> seal(Inventory inventory, int shellSlot, Tier tier, ItemStack sample, int count) {
        if (!allowed(sample) || count < 1 || count > tier.capacity(sample) || available(inventory, sample) < count
            || !inventory.getItem(shellSlot).is(tier.empty())) return null;
        List<ItemStack> plan = snapshot(inventory);
        plan.get(shellSlot).shrink(1);
        int left = count;
        for (int i = 0; i < 36 && left > 0; i++) {
            ItemStack old = plan.get(i);
            if (ItemStack.isSameItemSameComponents(old, sample)) { int n = Math.min(left, old.getCount()); old.shrink(n); left -= n; }
        }
        ItemStack crate = new Cargo(ItemStackTemplate.fromNonEmptyStack(sample, 1), count).sealed(tier);
        return insert(plan, crate, 1) == 0 ? plan : null;
    }
}
