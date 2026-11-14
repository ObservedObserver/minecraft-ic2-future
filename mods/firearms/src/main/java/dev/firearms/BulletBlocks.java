package dev.firearms;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
public final class BulletBlocks {
 public static final TagKey<Block> FRAGILE=TagKey.create(Registries.BLOCK,Firearms.id("bullet_fragile"));
 private BulletBlocks(){}
}
