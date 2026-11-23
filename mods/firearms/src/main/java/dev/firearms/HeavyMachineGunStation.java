package dev.firearms;

import net.minecraft.core.BlockPos;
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
    private GunnerSeat seat;
    private long nextShot;

    public HeavyMachineGunStation(BlockPos pos, BlockState state) {
        super(Firearms.HEAVY_STATION.get(), pos, state);
    }

    public int rounds() { return Firearms.rounds(belt); }
    public GunnerSeat seat() { return seat != null && seat.isAlive() && seat.isVehicle() ? seat : null; }

    boolean attach(GunnerSeat incoming) {
        if (seat() != null && seat != incoming) return false;
        seat = incoming;
        return true;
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
        seat = mounted;
        mounted.positionRider(player);
        mounted.setRounds(rounds());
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
        setChanged();
        player.sendSystemMessage(Component.translatable("message.firearms.belt_rounds",rounds(),Ammunition.BELT_CAPACITY),true);
        return true;
    }

    boolean shoot(ServerPlayer player, GunnerSeat mounted) {
        if (mounted!=seat() || player.getVehicle()!=mounted || mounted.getFirstPassenger()!=player
                || !player.isAlive() || player.isSpectator() || player.containerMenu!=player.inventoryMenu
                || player.level()!=level || !level.mayInteract(player,worldPosition)) return false;
        int count = rounds();
        if (count==0 || level.getGameTime()<nextShot) return false;
        nextShot = level.getGameTime()+GunDefinitions.HEAVY_MACHINE_GUN.interval();
        belt.set(Firearms.ROUNDS.get(),count-1);
        mounted.setRounds(count-1);
        setChanged();
        // The shot packet can arrive with a new rotation before the next ride tick.
        mounted.positionRider(player);
        GunService.resolveShot(player,GunDefinitions.HEAVY_MACHINE_GUN,player.getLookAngle(),-1,false);
        return true;
    }

    @Override protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (!belt.isEmpty()) output.store("Belt",ItemStack.CODEC,belt);
    }
    @Override protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        belt = input.read("Belt",ItemStack.CODEC).filter(s->s.is(Firearms.AMMO_BELT.get()) && s.getCount()==1).orElse(ItemStack.EMPTY);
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
