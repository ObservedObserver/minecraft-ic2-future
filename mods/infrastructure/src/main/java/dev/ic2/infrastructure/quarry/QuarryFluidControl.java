package dev.ic2.infrastructure.quarry;

import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

/** Prevents source regeneration and backfill in active excavations. */
public final class QuarryFluidControl {
  private static final Map<ServerLevel, Set<QuarryEntity>> ACTIVE = new IdentityHashMap<>();

  private QuarryFluidControl() {}

  static void setActive(QuarryEntity quarry, boolean active) {
    if (!(quarry.getLevel() instanceof ServerLevel level)) return;
    if (active) {
      ACTIVE.computeIfAbsent(level, ignored -> new HashSet<>()).add(quarry);
      return;
    }
    var quarries = ACTIVE.get(level);
    if (quarries != null && quarries.remove(quarry) && quarries.isEmpty()) ACTIVE.remove(level);
  }

  static void unload(ServerLevel level) {
    ACTIVE.remove(level);
  }

  static boolean supported(FluidState fluid) {
    return fluid.is(FluidTags.WATER) || fluid.is(FluidTags.LAVA);
  }

  static boolean freeLiquid(BlockState state) {
    return state.is(Blocks.WATER) || state.is(Blocks.LAVA) || state.is(Blocks.BUBBLE_COLUMN);
  }

  public static boolean preventsSourceAt(ServerLevel level, BlockPos target, FluidState fluid) {
    var quarries = ACTIVE.get(level);
    if (quarries == null || !supported(fluid)) return false;
    for (var quarry : quarries)
      if (quarry.worksAt(target)) return true;
    return false;
  }
  public static boolean preventsSpreadTo(
      ServerLevel level, BlockPos target, BlockState state, FluidState incoming) {
    var quarries = ACTIVE.get(level);
    if (quarries == null || !supported(incoming) || !state.isAir() && !freeLiquid(state))
      return false;
    for (var quarry : quarries)
      if (quarry.worksAt(target) && quarry.alreadyCut(target)) return true;
    return false;
  }
}
