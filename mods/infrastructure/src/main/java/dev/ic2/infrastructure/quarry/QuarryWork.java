package dev.ic2.infrastructure.quarry;

import static dev.ic2.infrastructure.quarry.QuarryStorage.*;

import dev.ic2.infrastructure.InfrastructureConfig;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;

/**
 * Preflight, loot plan, callback revalidation, terrain commit, then payment. No real TNT entity.
 */
public final class QuarryWork {
  public record Loot(BlockState state, List<ItemStack> drops) {}

  private final QuarryEntity q;

  public QuarryWork(QuarryEntity q) {
    this.q = q;
  }

  public boolean run() {
    if (q.busy || !(q.getLevel() instanceof ServerLevel level)) return false;
    var initial = q.storage.snapshot();
    double eu = q.energy;
    int credits = q.credits, cx = q.cellX, cz = q.cellZ, y = q.workY;
    UUID owner = q.owner;
    boolean liningEnabled = q.liningEnabled;
    var states = new LinkedHashMap<BlockPos, BlockState>();
    var mined = new LinkedHashMap<BlockPos, BlockState>();
    var pickaxe = new ItemStack(Items.DIAMOND_PICKAXE);
    var shovel = new ItemStack(Items.DIAMOND_SHOVEL);
    var player = q.operator();
    int solids = 0;
    double cost = 0;
    for (int x = cx; x < Math.min(cx + 3, q.width); x++)
      for (int z = cz; z < Math.min(cz + 3, q.depth); z++) {
        var p = q.workPos(x, z);
        if (!level.hasChunkAt(p)) return q.fail("unloaded", p, null);
        var s = level.getBlockState(p);
        states.put(p, s);
        if (s.isAir() || s.is(Blocks.BEDROCK)) continue;
        var tool = isSnow(s) ? shovel : pickaxe;
        if (s.hasBlockEntity()) return q.fail("block_entity", p, s);
        if (s.getDestroySpeed(level, p) < 0) return q.fail("unbreakable", p, s);
        if (!level.mayInteract(player, p) || !player.mayUseItemAt(p, Direction.UP, tool))
          return q.fail("protected", p, s);
        if (!level
            .getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, new AABB(p))
            .isEmpty()) return q.fail("occupied", p, null);
        var lootState = s;
        var f = s.getFluidState();
        if (!f.isEmpty()) {
          if (f.is(FluidTags.WATER)) {
            if (initial[WATER].isEmpty()) return q.fail("water", p, s);
            if (s.getBlock() instanceof LiquidBlock) lootState = Blocks.AIR.defaultBlockState();
          } else if (f.is(FluidTags.LAVA)) {
            if (initial[COOLING].isEmpty()) return q.fail("cooling", p, s);
            lootState = (f.isSource() ? Blocks.OBSIDIAN : Blocks.COBBLESTONE).defaultBlockState();
          } else return q.fail("fluid", p, s);
          cost += InfrastructureConfig.quarry.fluidEnergy.get();
        }
        if (!lootState.isAir()) {
          if (lootState.requiresCorrectToolForDrops() && !tool.isCorrectToolForDrops(lootState))
            return q.fail("wrong_tool", p, s);
          cost += InfrastructureConfig.quarry.blockEnergy.get();
        }
        if (!(s.getBlock() instanceof LiquidBlock)) solids++;
        mined.put(p, lootState);
      }
    var lining = new QuarryLining(q, level, states, initial[LINING]);
    if (!lining.plan(cx, cz)) return false;
    cost += lining.walls.size() * InfrastructureConfig.quarry.blockEnergy.get();
    int needed = Math.max(0, solids - credits),
        per = InfrastructureConfig.quarry.tntBlocks.get(),
        tnt = (needed + per - 1) / per;
    if (initial[TNT].getCount() < tnt) return q.fail("tnt");
    if (eu < cost) return q.fail("energy");
    var plan = q.storage.snapshot();
    plan[TNT].shrink(tnt);
    plan[LINING].shrink(lining.walls.size());
    q.busy = true;
    try {
      for (var wall : lining.walls.entrySet()) {
        var p = wall.getKey();
        var before = states.get(p);
        if (!level.mayInteract(player, p) || !player.mayUseItemAt(p, Direction.UP, initial[LINING]))
          return q.fail("lining_denied", p, before);
        if (!level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, new AABB(p)).isEmpty())
          return q.fail("occupied", p, null);
        if (!before.isAir() && NeoForge.EVENT_BUS.post(new BreakBlockEvent(level, p, before, player)).isCanceled())
          return q.fail("lining_denied", p, before);
        var snapshot = BlockSnapshot.create(level.dimension(), level, p);
        var placed = wall.getValue();
        var event = new BlockEvent.EntityPlaceEvent(snapshot, states.get(p.below()), player) {
          @Override public BlockState getPlacedBlock() { return placed; }
          @Override public BlockState getState() { return placed; }
        };
        if (NeoForge.EVENT_BUS.post(event).isCanceled()) return q.fail("lining_denied", p, before);
      }
      for (var p : mined.keySet())
        if (NeoForge.EVENT_BUS
            .post(new BreakBlockEvent(level, p, states.get(p), player))
            .isCanceled()) return q.fail("protected", p, states.get(p));
      if (!unchanged(level, states, initial, eu, credits, cx, cz, y, owner, liningEnabled,
          lining.walls.keySet()))
        return q.fail("changed");
      for (var e : mined.entrySet())
        if (!e.getValue().isAir()) {
          Loot loot = q.lootCache.get(e.getKey());
          if (loot == null || !loot.state.equals(e.getValue())) {
            var tool = isSnow(e.getValue()) ? shovel : pickaxe;
            loot =
                new Loot(
                    e.getValue(),
                    Block.getDrops(e.getValue(), level, e.getKey(), null, player, tool).stream()
                        .map(ItemStack::copy)
                        .toList());
            q.lootCache.put(e.getKey(), loot);
            q.setChanged();
          }
          if (!q.storage.insertDrops(plan, loot.drops)) return q.fail("cargo");
        }
      if (!unchanged(level, states, initial, eu, credits, cx, cz, y, owner, liningEnabled,
          lining.walls.keySet()))
        return q.fail("changed");
      // Write the perimeter seals first. No neighbor propagation until the cut and costs commit.
      var changes = new LinkedHashMap<>(lining.walls);
      for (var p : mined.keySet()) {
        changes.put(p, Blocks.AIR.defaultBlockState());
      }
      List<BlockPos> applied = new ArrayList<>();
      for (var change : changes.entrySet()) {
        var p = change.getKey();
        if (!level.setBlock(p, change.getValue(), 2 | 16)) {
          for (int i = applied.size() - 1; i >= 0; i--) {
            var restored = applied.get(i);
            level.setBlock(restored, states.get(restored), 2 | 16);
          }
          return q.fail("changed", p, states.get(p));
        }
        applied.add(p);
      }
      q.energy -= cost;
      q.credits = credits + tnt * per - solids;
      q.storage.replace(plan);
      q.lootCache.clear();
      for (var p : applied) {
        var after = changes.get(p);
        level.updateNeighborsAt(p, after.getBlock());
        states.get(p).updateIndirectNeighbourShapes(level, p, 3, 511);
        after.updateNeighbourShapes(level, p, 3, 511);
      }
      if (!mined.isEmpty()) {
        var p = mined.firstEntry().getKey();
        level.sendParticles(
            net.minecraft.core.particles.ParticleTypes.EXPLOSION,
            p.getX() + .5,
            p.getY() + .5,
            p.getZ() + .5,
            1,
            .1,
            .1,
            .1,
            0);
        level.playSound(
            null,
            p,
            net.minecraft.sounds.SoundEvents.GENERIC_EXPLODE.value(),
            net.minecraft.sounds.SoundSource.BLOCKS,
            .5f,
            1.25f);
      }
      return true;
    } finally {
      q.busy = false;
    }
  }

  private static boolean isSnow(BlockState state) {
    return state.is(Blocks.SNOW) || state.is(Blocks.SNOW_BLOCK);
  }

  private boolean unchanged(
      ServerLevel level,
      Map<BlockPos, BlockState> states,
      ItemStack[] inventory,
      double eu,
      int credits,
      int x,
      int z,
      int y,
      UUID owner,
      boolean liningEnabled,
      Set<BlockPos> walls) {
    if (q.isRemoved()
        || level.getBlockEntity(q.getBlockPos()) != q
        || !Objects.equals(q.owner, owner)
        || q.energy != eu
        || q.credits != credits
        || q.cellX != x
        || q.cellZ != z
        || q.workY != y
        || q.liningEnabled != liningEnabled
        || !q.storage.matches(inventory)
        || !q.structure()) return false;
    for (var e : states.entrySet())
      if (!level.hasChunkAt(e.getKey()) || !level.getBlockState(e.getKey()).equals(e.getValue()))
        return false;
    for (var pos : walls)
      if (!level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, new AABB(pos)).isEmpty())
        return false;
    for (int ix = x; ix < Math.min(x + 3, q.width); ix++)
      for (int iz = z; iz < Math.min(z + 3, q.depth); iz++)
        if (!level
            .getEntitiesOfClass(
                net.minecraft.world.entity.LivingEntity.class, new AABB(q.workPos(ix, iz)))
            .isEmpty()) return false;
    return true;
  }

  public static void saveCache(Map<BlockPos, Loot> cache, ValueOutput out) {
    var list = out.childrenList("LootCache");
    for (var e : cache.entrySet()) {
      var child = list.addChild();
      child.putLong("Pos", e.getKey().asLong());
      child.store("State", BlockState.CODEC, e.getValue().state);
      var drops = child.childrenList("Drops");
      for (var s : e.getValue().drops)
        if (!s.isEmpty()) drops.addChild().store("Stack", ItemStack.CODEC, s);
    }
  }

  public static void loadCache(Map<BlockPos, Loot> cache, ValueInput in) {
    cache.clear();
    for (var child : in.childrenListOrEmpty("LootCache")) {
      var state = child.read("State", BlockState.CODEC);
      if (state.isEmpty() || cache.size() >= 9) continue;
      List<ItemStack> drops = new ArrayList<>();
      for (var d : child.childrenListOrEmpty("Drops"))
        d.read("Stack", ItemStack.CODEC).ifPresent(drops::add);
      cache.put(BlockPos.of(child.getLongOr("Pos", 0)), new Loot(state.get(), drops));
    }
  }
}
