package dev.firearms;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class HeavyMachineGunStation extends BlockEntity {
    private ItemStack belt = ItemStack.EMPTY;
    private int visibleRounds;
    private static final int EXPOSED_LINKS = 6;
    private GunnerSeat seat;
    private long nextShot;
    public static final int RELOAD_TICKS = 60;
    private PendingReload pending;
    private long nextBoxCheck;
    private long lastLinkedBoxSync = Long.MIN_VALUE;
    private record PendingReload(Container source, int slot, ItemStack expected, long end) {}

    public HeavyMachineGunStation(BlockPos pos, BlockState state) {
        super(Firearms.HEAVY_STATION.get(), pos, state);
    }

    public int rounds() { return Firearms.rounds(belt); }
    public int visibleRounds() { return visibleRounds; }
    public boolean isVulcan() { return getBlockState().is(Firearms.VULCAN_GUN.get()); }
    public GunnerSeat seat() { return seat != null && seat.isAlive() && seat.isVehicle() ? seat : null; }

    boolean attach(GunnerSeat incoming) {
        if (seat() != null && seat != incoming) return false;
        if (seat != incoming) {
            pending = null;
            nextBoxCheck = 0;
            lastLinkedBoxSync = Long.MIN_VALUE;
        }
        seat = incoming;
        return true;
    }

    void detach(GunnerSeat departing) {
        if (seat == departing) {
            pending = null;
            seat = null;
            departing.setReloadEnd(0);
        }
    }

    public boolean mount(ServerPlayer player) {
        if (player.level()!=level || player.isPassenger() || player.isSpectator() || !player.isAlive()) return false;
        if (seat()!=null) {
            player.sendSystemMessage(Component.translatable("message.firearms.occupied"),true);
            return false;
        }
        // A low ceiling would put the seated player's eyes inside the block above.
        if (!level.noCollision(player,new AABB(worldPosition.above()).deflate(.12))) return false;
        GunnerSeat mounted = new GunnerSeat(Firearms.GUNNER_SEAT.get(),level);
        mounted.setPos(Vec3.atBottomCenterOf(worldPosition).add(0,.12,0));
        if (!level.addFreshEntity(mounted)) return false;
        if (!player.startRiding(mounted,true,true)) { mounted.discard(); return false; }
        attach(mounted);
        mounted.positionRider(player);
        mounted.setRounds(rounds());
        if (isVulcan() && canOperate(player, mounted)) feedFromLinkedBoxes(player, mounted, 0);
        return true;
    }

    public boolean swapBelt(ServerPlayer player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (seat()!=null || (!held.isEmpty() && !held.is(Firearms.AMMO_BELT.get()))) return false;
        if (held.isEmpty() && belt.isEmpty()) return false;
        if (held.getCount()>1) return false;
        ItemStack previous = belt;
        belt = held;
        player.setItemInHand(hand,previous);
        player.getInventory().setChanged();
        beltChanged();
        player.sendSystemMessage(Component.translatable("message.firearms.belt_rounds",rounds(),Ammunition.BELT_CAPACITY),true);
        return true;
    }

    private boolean canOperate(ServerPlayer player, GunnerSeat mounted) {
        return mounted == seat() && player.getVehicle() == mounted && mounted.getFirstPassenger() == player
                && player.isAlive() && !player.isSpectator() && player.containerMenu == player.inventoryMenu
                && player.level() == level && level.mayInteract(player, worldPosition);
    }

    private boolean startReload(Container source, int slots, GunnerSeat mounted) {
        for (int slot = 0; slot < slots; slot++) {
            ItemStack candidate = source.getItem(slot);
            if (!candidate.is(Firearms.AMMO_BELT.get()) || candidate.getCount() != 1 || Firearms.rounds(candidate) == 0) continue;
            long end = level.getGameTime() + RELOAD_TICKS;
            pending = new PendingReload(source, slot, candidate.copy(), end);
            mounted.setReloadEnd(end);
            return true;
        }
        return false;
    }

    boolean manualReload(ServerPlayer player, GunnerSeat mounted) {
        if (!canOperate(player, mounted)) return false;
        if (isVulcan()) {
            feedFromLinkedBoxes(player, mounted, 0);
            if (mounted.boxRounds() > 0) return false;
        }
        if (pending != null) return false;
        if (startReload(player.getInventory(), Inventory.INVENTORY_SIZE, mounted)) return true;
        player.sendSystemMessage(Component.translatable("message.firearms.no_spare_belt"), true);
        return false;
    }

    private AmmoBoxEntity accessibleBox(ServerPlayer player, BlockPos pos) {
        if (level.hasChunkAt(pos) && level.getBlockEntity(pos) instanceof AmmoBoxEntity box
                && level.mayInteract(player, pos) && !box.isRemoved() && box.canOpen(player)) return box;
        return null;
    }

    // A Vulcan draws rounds in place. Empty belts and their item components stay in the same box slots.
    // A request for zero only refreshes the mounted HUD and checks whether a manual reload is still needed.
    private int feedFromLinkedBoxes(ServerPlayer player, GunnerSeat mounted, int requested) {
        int supplied = 0;
        int remaining = -1;
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            AmmoBoxEntity box = accessibleBox(player, worldPosition.relative(direction));
            if (box == null) continue;
            if (supplied < requested) supplied += box.consumeRounds(requested - supplied);
            remaining = Math.max(0, remaining) + box.usableRounds();
        }
        mounted.setBoxRounds(remaining);
        lastLinkedBoxSync = level.getGameTime();
        if (pending != null && (remaining > 0 || supplied > 0)) {
            pending = null;
            mounted.setReloadEnd(0);
        }
        return supplied;
    }

    private void tryBoxReload(ServerPlayer player, GunnerSeat mounted) {
        nextBoxCheck = level.getGameTime() + 10;
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            AmmoBoxEntity box = accessibleBox(player, worldPosition.relative(direction));
            if (box != null && startReload(box, box.getContainerSize(), mounted)) return;
        }
    }

    void tickOperator(ServerPlayer player, GunnerSeat mounted) {
        mounted.setRounds(rounds());
        if (!canOperate(player, mounted)) {
            pending = null;
            mounted.setReloadEnd(0);
            mounted.setBoxRounds(-1);
            return;
        }
        if (isVulcan()) {
            if (lastLinkedBoxSync != level.getGameTime()) feedFromLinkedBoxes(player, mounted, 0);
        } else if (pending == null && rounds() == 0 && level.getGameTime() >= nextBoxCheck) {
            tryBoxReload(player, mounted);
        }
        if (pending == null || level.getGameTime() < pending.end()) return;
        Container source = pending.source();
        int slot = pending.slot();
        // The belt stays in the source slot throughout the delay. Another player may remove it or the box.
        boolean accessible = source == player.getInventory() || source instanceof AmmoBoxEntity box
                && accessibleBox(player, box.getBlockPos()) == box;
        if (accessible && ItemStack.matches(source.getItem(slot), pending.expected())) {
            ItemStack replacement = source.getItem(slot);
            source.setItem(slot, belt);
            source.setChanged();
            belt = replacement;
            mounted.setRounds(rounds());
            beltChanged();
        }
        pending = null;
        mounted.setReloadEnd(0);
    }

    boolean shoot(ServerPlayer player, GunnerSeat mounted) {
        long now = level.getGameTime();
        if (now < nextShot || !canOperate(player, mounted)) return false;
        boolean vulcan = isVulcan();
        int count = rounds();
        if (!vulcan && (count == 0 || pending != null)) return false;
        int batch = vulcan ? GunDefinitions.VULCAN_ROUNDS_PER_TICK : 1;
        int fromBelt = Math.min(count, batch);
        int fired = fromBelt;
        var profile = vulcan ? GunDefinitions.VULCAN : GunDefinitions.HEAVY_MACHINE_GUN;
        nextShot = now + profile.interval();
        if (vulcan) fired += feedFromLinkedBoxes(player, mounted, batch - fromBelt);
        if (fired == 0 || pending != null) return false;
        if (fromBelt > 0) {
            belt.set(Firearms.ROUNDS.get(), count - fromBelt);
            mounted.setRounds(count - fromBelt);
            beltChanged();
        }
        // The shot packet can arrive with a new rotation before the next ride tick.
        mounted.positionRider(player);
        if (!vulcan && count == fromBelt) tryBoxReload(player, mounted);
        if (vulcan) GunService.fireVulcanBatch(player, fired);
        else GunService.resolveShot(player,profile,player.getLookAngle(),-1,false);
        return true;
    }

    private void beltChanged() {
        setChanged();
        int exposed = isVulcan() ? Math.min(rounds(), EXPOSED_LINKS) : 0;
        if (exposed == visibleRounds) return;
        visibleRounds = exposed;
        if (level != null && !level.isClientSide())
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        var tag = new CompoundTag();
        if (isVulcan()) tag.putByte("VisibleRounds", (byte) visibleRounds);
        return tag;
    }

    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return isVulcan() ? ClientboundBlockEntityDataPacket.create(this) : null;
    }

    @Override public void handleUpdateTag(ValueInput input) {
        visibleRounds = Math.clamp(input.getByteOr("VisibleRounds", (byte) 0), 0, EXPOSED_LINKS);
    }

    @Override public void onDataPacket(Connection connection, ValueInput input) {
        handleUpdateTag(input);
    }

    @Override protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (!belt.isEmpty()) output.store("Belt",ItemStack.CODEC,belt);
    }
    @Override protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        belt = input.read("Belt",ItemStack.CODEC).filter(s->s.is(Firearms.AMMO_BELT.get()) && s.getCount()==1).orElse(ItemStack.EMPTY);
        visibleRounds = isVulcan() ? Math.min(rounds(), EXPOSED_LINKS) : 0;
    }
    @Override public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level!=null && !level.isClientSide()) {
            if (seat!=null) seat.discard();
            if (!belt.isEmpty()) Block.popResource(level,pos,belt);
            belt=ItemStack.EMPTY;
        }
        super.preRemoveSideEffects(pos,state);
    }
}
