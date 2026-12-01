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

  record Cell(BlockPos pos, int x, int z) {}
  private static final int MAX_EXTRA_WATER = 27;
  private final QuarryEntity q;
  private boolean repairOnly;

  boolean repairOnly() {
    return repairOnly;
  }

  public QuarryWork(QuarryEntity q) {
    this.q = q;
  }

  public boolean run() {
    if (q.busy || !(q.getLevel() instanceof ServerLevel level)) return false;
    var initial = q.storage.snapshot();
    double eu = q.energy;
    int credits = q.credits, cx = q.cellX, cz = q.cellZ, y = q.workY, bottom = q.workBottomY();
    if (bottom > y) return q.fail("complete");
    UUID owner = q.owner;
    boolean liningEnabled = q.liningEnabled;
    var states = new LinkedHashMap<BlockPos, BlockState>();
    var mined = new LinkedHashMap<BlockPos, BlockState>();
    var cells = cells(level, cx, cz, y, bottom, !initial[WATER].isEmpty());
    if (cells == null) return false;
    var plan = initial.clone();
    var pickaxe = new ItemStack(Items.DIAMOND_PICKAXE);
    var shovel = new ItemStack(Items.DIAMOND_SHOVEL);
    var player = q.operator();
    int solids = 0;
    double cost = 0;
    for (var cell : cells) {
      var p = cell.pos;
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
    var lining = new QuarryLining(q, level, states, plan);
    if (!lining.plan(cells, mined.keySet())) return false;
    cost += lining.walls.size() * InfrastructureConfig.quarry.blockEnergy.get();
    int needed = Math.max(0, solids - credits),
        per = InfrastructureConfig.quarry.tntBlocks.get(),
        tnt = (needed + per - 1) / per;
    if (remaining(initial, true) < tnt) return q.fail("tnt");
    if (eu < cost) return q.fail("energy");
    spendTnt(plan, tnt);
    q.busy = true;
    try {
      for (var wall : lining.walls.entrySet()) {
        var p = wall.getKey();
        var before = states.get(p);
        if (!level.mayInteract(player, p) || !player.mayUseItemAt(p, Direction.UP, wall.getValue().material()))
          return q.fail("lining_denied", p, before);
        if (!level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, new AABB(p)).isEmpty())
          return q.fail("occupied", p, null);
        if (!before.isAir() && NeoForge.EVENT_BUS.post(new BreakBlockEvent(level, p, before, player)).isCanceled())
          return q.fail("lining_denied", p, before);
        var snapshot = BlockSnapshot.create(level.dimension(), level, p);
        var placed = wall.getValue().state();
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
      if (!unchanged(level, states, initial, eu, credits, cx, cz, y, bottom, owner, liningEnabled,
          lining.walls.keySet(), cells)) return false;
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
      if (!unchanged(level, states, initial, eu, credits, cx, cz, y, bottom, owner, liningEnabled,
          lining.walls.keySet(), cells)) return false;
      // Write the perimeter seals first. No neighbor propagation until the cut and costs commit.
      var changes = new LinkedHashMap<BlockPos, BlockState>();
      lining.walls.forEach((pos, wall) -> changes.put(pos, wall.state()));
      for (var p : mined.keySet()) {
        changes.put(p, Blocks.AIR.defaultBlockState());
      }
      List<BlockPos> applied = new ArrayList<>();
      for (var change : changes.entrySet()) {
        var p = change.getKey();
        if (level.getBlockState(p).equals(change.getValue())) continue;
        int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        level.setBlock(p, change.getValue(), flags);
        applied.add(p);
        if (!level.getBlockState(p).equals(change.getValue())) {
          var failed = level.getBlockState(p);
          for (int i = applied.size() - 1; i >= 0; i--) {
            var restored = applied.get(i);
            level.setBlock(restored, states.get(restored), flags);
          }
          return q.fail("changed", p, failed);
        }
      }
      q.energy -= cost;
      q.credits = credits + tnt * per - solids;
      q.storage.replace(plan);
      if (!repairOnly) q.lootCache.clear();
      for (var p : applied) {
        var after = changes.get(p);
        level.updateNeighborsAt(p, after.getBlock());
        states.get(p).updateIndirectNeighbourShapes(level, p, 3, 511);
        after.updateNeighbourShapes(level, p, 3, 511);
      }
      if (!repairOnly && !mined.isEmpty()) {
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

  private List<Cell> cells(ServerLevel level, int cx, int cz, int top, int bottom, boolean pump) {
    var extraWater = new ArrayList<Cell>();
    int endX = Math.min(cx + 3, q.width), endZ = Math.min(cz + 3, q.depth);
    int ceiling = q.getBlockPos().getY() - 1;
    if (pump) {
      for (int x = cx; x < endX; x++)
        for (int z = cz; z < endZ; z++) {
          var above = q.workPos(x, z, top + 1);
          if (!level.hasChunkAt(above)) {
            q.fail("unloaded", above, null);
            return null;
          }
          for (var state = level.getBlockState(above);
              QuarryLining.canDrainFromAbove(state, level, above);
              state = level.getBlockState(above)) {
            if (above.getY() > ceiling || !state.is(Blocks.WATER)) {
              q.fail("water_above", above, state);
              return null;
            }
            extraWater.add(new Cell(above, x, z));
            above = above.above();
          }
        }
    }
    extraWater.sort(Comparator.comparingInt((Cell cell) -> cell.pos.getY()).reversed());
    repairOnly = extraWater.size() > MAX_EXTRA_WATER;
    if (repairOnly) return extraWater.subList(0, MAX_EXTRA_WATER);

    for (int layer = top; layer >= bottom; layer--)
      for (int x = cx; x < endX; x++)
        for (int z = cz; z < endZ; z++) extraWater.add(new Cell(q.workPos(x, z, layer), x, z));
    return extraWater;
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
      int bottom,
      UUID owner,
      boolean liningEnabled,
      Set<BlockPos> walls,
      List<Cell> cells) {
    if (q.isRemoved()
        || level.getBlockEntity(q.getBlockPos()) != q
        || !Objects.equals(q.owner, owner)
        || q.energy != eu
        || q.credits != credits
        || q.cellX != x
        || q.cellZ != z
        || q.workY != y
        || q.workBottomY() != bottom
        || q.liningEnabled != liningEnabled
        || !q.storage.matches(inventory)) return q.fail("changed");
    if (!q.structure()) return false;
    for (var entry : states.entrySet()) {
      var pos = entry.getKey();
      if (!level.hasChunkAt(pos)) return q.fail("unloaded", pos, null);
      var current = level.getBlockState(pos);
      if (current.equals(entry.getValue())) continue;
      // Pure water is pumped at the same cost at every vanilla flow level. A level change
      // leaves the permissions, the wall and the planned drops intact.
      if (!current.is(Blocks.WATER) || !entry.getValue().is(Blocks.WATER))
        return q.fail("changed", pos, current);
      entry.setValue(current);
    }
    for (var pos : walls)
      if (!level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, new AABB(pos)).isEmpty())
        return q.fail("occupied", pos, null);
    for (var cell : cells)
      if (!level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, new AABB(cell.pos)).isEmpty())
        return q.fail("occupied", cell.pos, null);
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
      if (state.isEmpty() || cache.size() >= 9 * QuarryEntity.BATCH_HEIGHT) continue;
      List<ItemStack> drops = new ArrayList<>();
      for (var d : child.childrenListOrEmpty("Drops"))
        d.read("Stack", ItemStack.CODEC).ifPresent(drops::add);
      cache.put(BlockPos.of(child.getLongOr("Pos", 0)), new Loot(state.get(), drops));
    }
  }
}
