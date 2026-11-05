package dev.packaging;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;

/** Immutable one-item template; the total is never stored as an oversized ItemStack. */
public record Cargo(ItemStackTemplate item, int count) {
    public static final Codec<Cargo> CODEC = RecordCodecBuilder.create(i -> i.group(
        ItemStackTemplate.CODEC.fieldOf("item").forGetter(Cargo::item),
        Codec.intRange(1, 1024).fieldOf("count").forGetter(Cargo::count)
    ).apply(i, Cargo::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, Cargo> STREAM_CODEC = StreamCodec.composite(
        ItemStackTemplate.STREAM_CODEC, Cargo::item, ByteBufCodecs.VAR_INT, Cargo::count, Cargo::new);
    public ItemStack sample() { return item.create(); }
    public boolean valid(Tier tier) {
        ItemStack sample = sample();
        return item.count() == 1 && count > 0 && count <= tier.capacity(sample) && Packing.allowed(sample);
    }
    public ItemStack sealed(Tier tier) {
        ItemStack result = new ItemStack(tier.sealed());
        result.set(Packaging.CARGO.get(), this);
        return result;
    }
}
