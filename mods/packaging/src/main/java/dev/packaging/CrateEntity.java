package dev.packaging;

import net.minecraft.core.*;
import net.minecraft.core.component.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.*;

public final class CrateEntity extends BlockEntity {
    public Cargo cargo;
    public CrateEntity(BlockPos pos, BlockState state) { super(Packaging.ENTITY.get(), pos, state); }
    public Tier tier() { return ((CrateBlock)getBlockState().getBlock()).tier; }
    protected void saveAdditional(ValueOutput out) { super.saveAdditional(out); out.storeNullable("cargo", Cargo.CODEC, cargo); }
    protected void loadAdditional(ValueInput in) { super.loadAdditional(in); cargo = in.read("cargo", Cargo.CODEC).orElse(null); }
    protected void applyImplicitComponents(DataComponentGetter components) { super.applyImplicitComponents(components); cargo = components.get(Packaging.CARGO.get()); setChanged(); }
    protected void collectImplicitComponents(DataComponentMap.Builder components) { super.collectImplicitComponents(components); if (cargo != null) components.set(Packaging.CARGO.get(), cargo); }
    public void removeComponentsFromTag(ValueOutput out) { super.removeComponentsFromTag(out); out.discard("cargo"); }
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) { return saveWithoutMetadata(registries); }
    public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
