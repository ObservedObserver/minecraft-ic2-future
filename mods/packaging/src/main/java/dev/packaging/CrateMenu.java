package dev.packaging;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;

/** All displayed slots are read-only. Selection and quantity are server-authoritative. */
public final class CrateMenu extends AbstractContainerMenu {
    public static final int SELECT = 100, SEAL = 200, UNPACK = 201, MAX = 202, PLUS_STACK = 203, MINUS_STACK = 204, PLUS = 205, MINUS = 206, QUANTITY = 1000;
    public final Inventory inventory;
    public final Tier tier;
    public final boolean sealed;
    public final int sourceSlot;
    public final BlockPos pos;
    public final SimpleContainer preview = new SimpleContainer(1);
    public final ContainerData data = new SimpleContainerData(4); // quantity, available, status, selected inventory slot
    private final ItemStack expected;
    private final CrateEntity entity;
    private boolean completed;

    public CrateMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buffer) {
        this(id, inventory, buffer.readVarInt(), buffer.readBlockPos(), Tier.values()[buffer.readVarInt()], buffer.readBoolean(), ItemStack.STREAM_CODEC.decode(buffer), null);
    }
    public CrateMenu(int id, Inventory inventory, int sourceSlot, BlockPos pos, Tier tier, boolean sealed, ItemStack expected, CrateEntity entity) {
        super(Packaging.MENU.get(), id);
        this.inventory = inventory; this.sourceSlot = sourceSlot; this.pos = pos.immutable(); this.tier = tier; this.sealed = sealed; this.expected = expected.copy(); this.entity = entity;
        addSlot(new Slot(preview, 0, 8, 23) { public boolean mayPlace(ItemStack stack) { return false; } public boolean mayPickup(Player player) { return false; } });
        addStandardInventorySlots(inventory, 8, 152);
        addDataSlots(data); data.set(3, -1);
        Cargo cargo = expected.get(Packaging.CARGO.get());
        if (sealed && cargo != null) { preview.setItem(0, cargo.sample()); data.set(0, cargo.count()); }
    }
    public static void openItem(Player player, InteractionHand hand, Tier tier, boolean sealed) {
        int slot = hand == InteractionHand.MAIN_HAND ? player.getInventory().getSelectedSlot() : Inventory.SLOT_OFFHAND;
        open(player, slot, BlockPos.ZERO, tier, sealed, player.getItemInHand(hand), null);
    }
    public static void openBlock(Player player, CrateEntity crate) {
        if (crate.cargo == null) return;
        open(player, -1, crate.getBlockPos(), crate.tier(), true, crate.cargo.sealed(crate.tier()), crate);
    }
    private static void open(Player player, int slot, BlockPos pos, Tier tier, boolean sealed, ItemStack expected, CrateEntity entity) {
        if (!(player instanceof ServerPlayer server) || !player.mayBuild()) return;
        server.openMenu(new SimpleMenuProvider((id, inventory, p) -> new CrateMenu(id, inventory, slot, pos, tier, sealed, expected, entity), Component.translatable("packaging.menu." + (sealed ? "unpack" : "pack"))), b -> {
            b.writeVarInt(slot); b.writeBlockPos(pos); b.writeVarInt(tier.ordinal()); b.writeBoolean(sealed); ItemStack.STREAM_CODEC.encode(b, expected);
        });
    }
    public boolean stillValid(Player player) {
        if (completed || !player.isAlive() || !player.mayBuild()) return false;
        if (player.level().isClientSide()) return true;
        if (sourceSlot >= 0) return sourceSlot < inventory.getContainerSize() && ItemStack.matches(expected, inventory.getItem(sourceSlot));
        return entity != null && player.level().hasChunkAt(pos) && player.level().getBlockEntity(pos) == entity
            && player.isWithinBlockInteractionRange(pos, 0) && player.level().mayInteract(player, pos)
            && expected.get(Packaging.CARGO.get()).equals(entity.cargo);
    }
    public ItemStack quickMoveStack(Player player, int slot) { return ItemStack.EMPTY; }
    public void clicked(int slot, int button, ContainerInput input, Player player) { /* Selection only; never run vanilla inventory mutations. */ }
    public void broadcastChanges() {
        if (!sealed && !inventory.player.level().isClientSide()) data.set(1, Packing.available(inventory, preview.getItem(0)));
        super.broadcastChanges();
    }
    public boolean clickMenuButton(Player player, int action) {
        if (player.level().isClientSide() || !stillValid(player)) return false;
        data.set(2, 0);
        if (!sealed && action >= SELECT && action < SELECT + 36) {
            ItemStack sample = inventory.getItem(action - SELECT);
            if (!Packing.allowed(sample)) { data.set(2, 3); return false; }
            preview.setItem(0, sample.copyWithCount(1));
            data.set(3, action - SELECT);
            data.set(0, Math.min(tier.capacity(sample), Packing.available(inventory, sample)));
        } else if (!sealed && action == SEAL) {
            List<ItemStack> plan = Packing.seal(inventory, sourceSlot, tier, preview.getItem(0), data.get(0));
            if (plan == null) { data.set(2, 1); return false; }
            Packing.commit(inventory, plan); finish(player);
        } else if (sealed && action == UNPACK) {
            Cargo cargo = expected.get(Packaging.CARGO.get());
            if (cargo == null || !cargo.valid(tier)) { data.set(2, 3); return false; }
            List<ItemStack> plan = Packing.snapshot(inventory);
            if (sourceSlot >= 0) plan.set(sourceSlot, ItemStack.EMPTY);
            int remaining = Packing.insert(plan, cargo.sample(), cargo.count());
            if (remaining != 0) { data.set(2, 2); data.set(1, remaining); return false; }
            if (sourceSlot < 0) {
                var event = new BreakBlockEvent(player.level(), pos, entity.getBlockState(), player);
                if (NeoForge.EVENT_BUS.post(event).isCanceled() || !stillValid(player) || !player.level().removeBlock(pos, false)) { data.set(2, 4); return false; }
            }
            Packing.commit(inventory, plan); finish(player);
        } else if (!sealed && !preview.getItem(0).isEmpty()) {
            int quantity = data.get(0), step = Math.min(64, preview.getItem(0).getMaxStackSize());
            int maximum = Math.min(tier.capacity(preview.getItem(0)), Packing.available(inventory, preview.getItem(0)));
            if (action == MAX) quantity = maximum;
            else if (action == PLUS_STACK) quantity += step;
            else if (action == MINUS_STACK) quantity -= step;
            else if (action == PLUS) quantity++;
            else if (action == MINUS) quantity--;
            else if (action > QUANTITY && action <= QUANTITY + 1024) quantity = action - QUANTITY;
            else return false;
            data.set(0, Math.max(1, Math.min(maximum, quantity)));
        } else return false;
        broadcastChanges(); return true;
    }
    private void finish(Player player) { completed = true; player.closeContainer(); }
}
