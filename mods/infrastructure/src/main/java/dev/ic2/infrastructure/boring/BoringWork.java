package dev.ic2.infrastructure.boring;

import static dev.ic2.infrastructure.boring.BoringParts.*;

import dev.ic2.infrastructure.InfrastructureConfig;
import ic2.core.item.tool.ItemDrill;
import ic2.core.ref.Ic2Items;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;

/** Preflight a complete step, then seal before excavating. No async work or chunk loads. */
public final class BoringWork {
  private static final int FLOW_SEARCH_LIMIT = 4096;

  public record Loot(BlockState state, ItemStack tool, List<ItemStack> drops) {
    void save(ValueOutput out, BlockPos pos) {
      out.store("Pos", BlockPos.CODEC, pos);
      out.store("State", BlockState.CODEC, state);
      out.store("Tool", ItemStack.CODEC, tool);
      out.store("Drops", ItemStack.CODEC.listOf(), drops);
    }

    static void load(ValueInput in, Map<BlockPos, Loot> cache) {
      var pos = in.read("Pos", BlockPos.CODEC);
      var state = in.read("State", BlockState.CODEC);
      var tool = in.read("Tool", ItemStack.CODEC);
      if (pos.isPresent() && state.isPresent() && tool.isPresent())
        cache.put(
            pos.get(),
            new Loot(
                state.get(),
                tool.get(),
                in.read("Drops", ItemStack.CODEC.listOf()).orElse(List.of())));
    }
  }

  private record Change(
      BlockPos pos, BlockState before, BlockState after, BlockState mined, boolean material) {}

  private final BoringMachineEntity m;
  private final Player player;
  private final ServerLevel level;
  private final LinkedHashMap<BlockPos, Change> changes = new LinkedHashMap<>();
  private final ItemStack tool, materialSelection;
  private final TagKey<Block> blocksRequiringBetterDrill;
  private final ItemStack[] installed = new ItemStack[SIZE];
  private final Map<BlockPos, BlockState> observed = new HashMap<>();
  private final BlockPos start;
  private final Direction facing;
  private final int mode, lightSpacing;
  private int usedLightSlot = -1;
  private final int gear;
  private final List<AABB> destinationBoxes;
  private int wallMaterials, cost, cutBlocks;
  private String failure;

  private BoringWork(BoringMachineEntity m, Player player, ItemDrill drill) {
    this.m = m;
    this.player = player;
    level = (ServerLevel) m.level();
    tool = m.inventory.getItem(DRILL).copy();
    blocksRequiringBetterDrill = drill.getTier().getIncorrectBlocksForDrops();
    materialSelection = m.liningMaterial();
    for (int i = 0; i < SIZE; i++) installed[i] = m.inventory.getItem(i).copy();
    start = m.anchor();
    facing = m.getDirection();
    mode = m.liningMode;
    lightSpacing = m.lightSpacing();
    gear = m.speedGear;
    destinationBoxes = m.shapes(start.relative(facing), m.headSize(), facing);
    // Loot uses the installed mode. An unenchanted newly crafted iridium drill starts in Fortune
    // III.
    if (tool.is(Ic2Items.IRIDIUM_DRILL) && tool.getEnchantments().isEmpty())
      tool.enchant(
          level
              .registryAccess()
              .lookupOrThrow(Registries.ENCHANTMENT)
              .getOrThrow(Enchantments.FORTUNE),
          3);
  }

  public static boolean advance(BoringMachineEntity machine, Player player) {
    if (machine.contactBusy || machine.level().isClientSide()
        || machine.inTransit()
        || !machine.owns(player)
        || machine.getControllingPassenger() != player
        || player.isSpectator()
        || !player.mayBuild()) return false;
    if (!machine.has(HEAD)
        || !(machine.inventory.getItem(DRILL).getItem() instanceof ItemDrill drill)
        || !machine.has(BATTERY)) {
      machine.status("equipment");
      return false;
    }
    var work = new BoringWork(machine, player, drill);
    if (!work.plan() || !work.commit()) {
      machine.status(work.failure == null ? "blocked" : work.failure);
      return false;
    }
    return true;
  }

  private boolean fail(String reason) {
    failure = reason;
    return false;
  }

  private BlockState state(BlockPos p) {
    var value = level.getBlockState(p);
    observed.putIfAbsent(p.immutable(), value);
    return value;
  }

  private boolean sealed(BlockState s, BlockPos p) {
    return s.getFluidState().isEmpty()
        && !s.hasBlockEntity()
        && !(s.getBlock() instanceof FallingBlock)
        && s.isCollisionShapeFullBlock(level, p);
  }

  private boolean plan() {
    int n = m.headSize(), lo = -(n - 1) / 2, hi = lo + n - 1;
    // AABB normalizes its endpoints, but rotated negative axes need every actual position checked.
    for (int d = 2; d <= 4; d++)
      for (int x = lo - 1; x <= hi + 1; x++)
        for (int y = -1; y <= n; y++) {
          var p = m.cell(x, y, d);
          if (!level.isInWorldBounds(p)
              || !level.getWorldBorder().isWithinBounds(p)
              || !level.hasChunkAt(p)
              || !level.shouldTickBlocksAt(
                  net.minecraft.world.level.ChunkPos.pack(p.getX() >> 4, p.getZ() >> 4)))
            return fail("unloaded");
        }
    boolean lining = m.has(LINING) && mode != 0;
    if (!lining && hasNearbyFluid(lo, hi, n)) {
      // Natural rock can already form the complete enclosure around a local fluid pocket.
      for (int x = lo - 1; x <= hi + 1; x++)
        for (int y = -1; y <= n; y++)
          if ((x == lo - 1 || x == hi + 1 || y == -1 || y == n)
              && !sealed(state(m.cell(x, y, 3)), m.cell(x, y, 3))) return fail("seal");
      for (int x = lo; x <= hi; x++)
        for (int y = 0; y < n; y++)
          if (!sealed(state(m.cell(x, y, 4)), m.cell(x, y, 4))) return fail("seal");
    }
    BlockState material = null;
    if (lining) {
      var stack = materialSelection;
      if (stack.getItem() instanceof BlockItem item) {
        material = item.getBlock().defaultBlockState();
      }
      int lightSlot = -1;
      boolean lightStation = m.atLightStation();
      if (lightStation)
        for (int i = LIGHTS; i < SIZE; i++)
          if (isLamp(installed[i])) { lightSlot = i; break; }
      // Lateral zero is the center, or the left of the two central cells on the 4-wide head.
      for (int x = lo - 1; x <= hi + 1; x++)
        for (int y = -1; y <= n; y++)
          if (x == lo - 1 || x == hi + 1 || y == -1 || y == n) {
            var p = m.cell(x, y, 3);
            var current = state(p);
            if (x == 0 && y == n && lightSlot >= 0) {
              var lamp = ((BlockItem) installed[lightSlot].getItem()).getBlock().defaultBlockState();
              if (!current.is(lamp.getBlock())) {
                if (!change(p, lamp, true)) return false;
                usedLightSlot = lightSlot;
              }
            } else if (x == 0 && y == n && lightStation
                && isLamp(current.getBlock().asItem().getDefaultInstance())) {
              continue; // Revisiting the last installed lamp with an empty rack.
            } else if (!sealed(current, p) || mode == 2) {
              if (!line(p, material)) return false;
            }
          }
    } else {
      // Dry caves are passable; liquids adjoining the newly opened slice are not.
      for (int x = lo - 1; x <= hi + 1; x++)
        for (int y = -1; y <= n; y++)
          if ((x == lo - 1 || x == hi + 1 || y == -1 || y == n)
              && !state(m.cell(x, y, 3)).getFluidState().isEmpty()) return fail("seal");
    }
    for (int x = lo; x <= hi; x++)
      for (int y = 0; y < n; y++)
        if (!change(m.cell(x, y, 3), Blocks.AIR.defaultBlockState(), false)) return false;
    if (lining && frontNeedsSeal(lo, hi, n)) {
      // The bulkhead is paid for and placed before any excavation, even though we planned it last.
      for (int x = lo; x <= hi; x++)
        for (int y = 0; y < n; y++) {
          var p = m.cell(x, y, 4);
          if (!sealed(future(p), p) && !line(p, material)) return false;
        }
    }
    int available = m.materialCount();
    if (wallMaterials > available) return fail("material");
    cost = m.workEnergy(cost + InfrastructureConfig.boring.moveEnergy.get());
    if (m.energy < cost) return fail(m.energyShortage(cost));
    var destination = m.anchor().relative(m.getDirection());
    // Validate the future body, head and ground against the planned world, including non-cubic
    // blocks.
    for (var box : m.shapes(destination, n, m.getDirection())) {
      if (!m.loaded(box)) return fail("unloaded");
      for (var p :
          BlockPos.betweenClosed(
              BlockPos.containing(box.minX, box.minY, box.minZ),
              BlockPos.containing(box.maxX - 1e-5, box.maxY - 1e-5, box.maxZ - 1e-5))) {
        var s = future(p);
        if (m.blocksTravel(s.getFluidState(), true))
          return fail(s.getFluidState().is(FluidTags.WATER) ? "water" : "seal");
        for (var collision : s.getCollisionShape(level, p).toAabbs())
          if (collision.move(p).intersects(box.deflate(.001))) return fail("space");
      }
    }
    var floor = m.shapes(destination, n, m.getDirection()).getFirst();
    for (var p :
        BlockPos.betweenClosed(
            BlockPos.containing(floor.minX, destination.getY() - 1, floor.minZ),
            BlockPos.containing(floor.maxX - 1e-5, destination.getY() - 1, floor.maxZ - 1e-5)))
      if (!future(p).isFaceSturdy(level, p, Direction.UP)) return fail("floor");
    return true;
  }

  private boolean frontNeedsSeal(int lo, int hi, int size) {
    var openings = new ArrayDeque<BlockPos>();
    var reached = new HashSet<BlockPos>();
    for (int x = lo; x <= hi; x++)
      for (int y = 0; y < size; y++) {
        var cut = m.cell(x, y, 3);
        openings.addLast(cut);
        reached.add(cut);
      }

    // Walk upstream from the future cut through the planned ring. Fluids can arrive from above
    // or the sides. Old ground behind the cut may already be wet and is outside this check.
    var axis = facing.getAxis();
    int cutPlane = m.cell(0, 0, 3).get(axis);
    int forwardSign = facing.getAxisDirection().getStep();
    var directions = Direction.values();
    while (!openings.isEmpty()) {
      var pos = openings.removeFirst();
      var shape = flowShape(future(pos), pos);
      for (var direction : directions) {
        if (direction == Direction.DOWN || Shapes.mergedFaceOccludes(shape, Shapes.empty(), direction))
          continue;
        var next = pos.relative(direction);
        if ((next.get(axis) - cutPlane) * forwardSign < 0
            || reached.contains(next)
            || !level.isInWorldBounds(next)) continue;
        // A route into an unloaded chunk or beyond the work budget is not proven dry.
        if (!level.hasChunkAt(next)) return true;

        var state = future(next);
        var fluid = state.getFluidState();
        boolean falling = state.getBlock() instanceof FallingBlock;
        if (fluid.isEmpty() && !falling && !state.is(BlockTags.WASHED_AWAY_BY_FLUIDS)
            && !(state.getBlock() instanceof LiquidBlockContainer)) continue;
        if (Shapes.mergedFaceOccludes(shape, flowShape(state, next), direction)) continue;

        if (!fluid.isEmpty()) return true;
        reached.add(next);
        if (reached.size() >= FLOW_SEARCH_LIMIT) return true;
        openings.addLast(next);
      }
    }
    return false;
  }

  private VoxelShape flowShape(BlockState state, BlockPos pos) {
    // Excavation can remove the support of a falling block. It cannot be counted as a seal.
    return state.getBlock() instanceof FallingBlock ? Shapes.empty() : state.getCollisionShape(level, pos);
  }

  private boolean hasNearbyFluid(int lo, int hi, int size) {
    for (int d = 2; d <= 4; d++)
      for (int x = lo - 1; x <= hi + 1; x++)
        for (int y = -1; y <= size; y++)
          if (!state(m.cell(x, y, d)).getFluidState().isEmpty()) return true;
    return false;
  }

  private BlockState future(BlockPos p) {
    return changes.containsKey(p) ? changes.get(p).after : state(p);
  }

  private boolean line(BlockPos pos, BlockState material) {
    if (material == null)
      return fail(materialSelection.isEmpty() ? "material" : "material_invalid");
    // Evaluate real placement positions, not the machine anchor or the surrounding rock type.
    // Full collision includes glass; fluids, falling blocks and block entities remain forbidden.
    if (!sealed(material, pos) || !material.canSurvive(level, pos))
      return fail("material_invalid");
    if (!state(pos).equals(material)) wallMaterials++;
    return change(pos, material, true);
  }

  private boolean change(BlockPos pos, BlockState after, boolean placing) {
    var before = state(pos);
    if (before.equals(after)) return true;
    if (before.hasBlockEntity()
        || before.getDestroySpeed(level, pos) < 0
        || !level.mayInteract(player, pos)
        || !player.mayUseItemAt(pos, Direction.UP, tool)) return fail("protected");
    var mined = before;
    var fluid = before.getFluidState();
    if (!fluid.isEmpty()) {
      if (fluid.is(FluidTags.WATER)) {
        if (!m.has(WATER)) return fail("water");
        if (before.getBlock() instanceof LiquidBlock) mined = Blocks.AIR.defaultBlockState();
      } else if (fluid.is(FluidTags.LAVA)) {
        if (!m.has(COOLING)) return fail("cooling");
        mined = (fluid.isSource() ? Blocks.OBSIDIAN : Blocks.COBBLESTONE).defaultBlockState();
      } else return fail("fluid");
      cost += InfrastructureConfig.boring.fluidEnergy.get();
    }
    if (!mined.isAir()) {
      // Drill tier limits excavation. Blocks such as cobwebs can be cleared with no drops.
      if (mined.requiresCorrectToolForDrops() && mined.is(blocksRequiringBetterDrill))
        return fail("drill");
      cost += InfrastructureConfig.boring.blockEnergy.get();
      if (!placing) cutBlocks++;
    }
    if (placing) {
      cost += InfrastructureConfig.boring.placeEnergy.get();
    }
    changes.put(pos.immutable(), new Change(pos.immutable(), before, after, mined, placing));
    return true;
  }

  private boolean commit() {
    // Protection callbacks run before either inventory or terrain is modified.
    for (var c : changes.values()) {
      if (NeoForge.EVENT_BUS.post(new BreakBlockEvent(level, c.pos, c.before, player)).isCanceled())
        return fail("protected");
      if (c.material) {
        var snapshot = BlockSnapshot.create(level.dimension(), level, c.pos);
        var event =
            new BlockEvent.EntityPlaceEvent(snapshot, state(c.pos.below()), player) {
              @Override
              public BlockState getPlacedBlock() {
                return c.after;
              }

              @Override
              public BlockState getState() {
                return c.after;
              }
            };
        if (NeoForge.EVENT_BUS.post(event).isCanceled()) return fail("protected");
      }
    }
    if (!unchanged()) return false;
    var contents = new ItemStack[SIZE];
    for (int i = 0; i < SIZE; i++) contents[i] = m.inventory.getItem(i).copy();
    if (usedLightSlot >= 0) contents[usedLightSlot].shrink(1);
    int needed = wallMaterials;
    for (int index = 0; index < m.supplyCapacity() && needed > 0; index++) {
      int i = supplySlot(index);
      if (ItemStack.isSameItemSameComponents(contents[i], materialSelection)) {
        int take = Math.min(needed, contents[i].getCount());
        contents[i].shrink(take);
        needed -= take;
      }
    }
    if (needed != 0) return fail("material");
    for (var c : changes.values())
      if (!c.mined.isAir()
          && (!c.mined.requiresCorrectToolForDrops() || tool.isCorrectToolForDrops(c.mined))) {
        var loot = m.lootCache.get(c.pos);
        if (loot == null
            || !loot.state.equals(c.mined)
            || !ItemStack.isSameItemSameComponents(loot.tool, tool)) {
          if (loot == null && m.lootCache.size() >= 4096) return fail("cache");
          loot =
              new Loot(
                  c.mined, tool.copy(), Block.getDrops(c.mined, level, c.pos, null, player, tool));
          m.lootCache.put(c.pos, loot);
        }
        for (var drop : loot.drops) {
          var remainder = drop.copy();
          // Recovered matching building materials replenish their dedicated store first.
          if (ItemStack.isSameItemSameComponents(remainder, materialSelection))
            insertSupply(contents, remainder);
          if (!insert(contents, remainder, m.cargoEnd())) return fail("cargo");
        }
      }
    if (!unchanged()) return false;
    String contact = BoringContact.check(m, player, contactBoxes(), true);
    if (contact != null) return fail(contact);
    // Seals are written first without neighbor callbacks; failures restore the complete old
    // terrain.
    var applied = new ArrayList<Change>();
    for (boolean sealing : new boolean[] {true, false})
      for (var c : changes.values())
        if (c.material == sealing) {
          if (!level.setBlock(c.pos, c.after, 2 | 16)) {
            for (int i = applied.size() - 1; i >= 0; i--) {
              var old = applied.get(i);
              level.setBlock(old.pos, old.before, 2 | 16);
            }
            return fail("changed");
          }
          applied.add(c);
        }
    for (var c : changes.values()) m.lootCache.remove(c.pos);
    // Only the actual excavated opening wears the shield, not air/fluid clearance or wall work.
    // Work and its copied inventory commit together; a rejected step never consumes durability.
    int wear = m.headWear(cutBlocks);
    var head = contents[HEAD];
    if (wear > 0) {
      long damage = (long) head.getDamageValue() + wear;
      if (damage >= head.getMaxDamage()) head.shrink(1);
      else head.setDamageValue((int) damage);
    }
    // Do not call the container's structural change listener while driving.
    m.energy -= cost;
    m.replaceAfterWork(contents);
    m.refreshWorkParts();
    if (m.has(HEAD)) m.advanceAnchor(m.anchor().relative(m.getDirection()));
    else {
      m.status("head_broken");
      level.playSound(null, m.blockPosition(), net.minecraft.sounds.SoundEvents.ITEM_BREAK.value(),
          net.minecraft.sounds.SoundSource.BLOCKS, 1, 1);
    }
    for (var c : changes.values()) {
      level.updateNeighborsAt(c.pos, c.after.getBlock());
      c.before.updateIndirectNeighbourShapes(level, c.pos, 3, 511);
      c.after.updateNeighbourShapes(level, c.pos, 3, 511);
      c.after.updateIndirectNeighbourShapes(level, c.pos, 3, 511);
    }
    return true;
  }

  private boolean unchanged() {
    if (!start.equals(m.anchor())
        || facing != m.getDirection()
        || mode != m.liningMode
        || lightSpacing != m.lightSpacing()
        || gear != m.speedGear
        || !ItemStack.matches(materialSelection, m.liningMaterial())
        || m.getControllingPassenger() != player
        || !m.owns(player)
        || m.isRemoved()) return fail("changed");
    for (int i = 0; i < SIZE; i++)
      if (!ItemStack.matches(installed[i], m.inventory.getItem(i))) return fail("changed");
    if (m.energy < cost) return fail(m.energyShortage(cost));
    for (var entry : observed.entrySet())
      if (!level.hasChunkAt(entry.getKey())
          || !level.getBlockState(entry.getKey()).equals(entry.getValue())) return fail("changed");
    for (var box : destinationBoxes) if (!m.loaded(box)) return fail("unloaded");
    if (BoringContact.protectedOccupant(m, contactBoxes())) return fail("occupied");
    return true;
  }

  private List<AABB> contactBoxes() {
    var boxes = new ArrayList<>(destinationBoxes);
    for (var c : changes.values()) boxes.add(new AABB(c.pos));
    return boxes;
  }

  private void insertSupply(ItemStack[] contents, ItemStack stack) {
    for (int pass = 0; pass < 2; pass++)
      for (int index = 0; index < m.supplyCapacity() && !stack.isEmpty(); index++) {
        int slot = supplySlot(index); var dst = contents[slot];
        if (pass == 0 ? !dst.isEmpty() && ItemStack.isSameItemSameComponents(dst, stack) : dst.isEmpty()) {
          int amount = Math.min(stack.getCount(), Math.min(64, stack.getMaxStackSize()) - dst.getCount());
          if (amount > 0) {
            if (dst.isEmpty()) contents[slot] = stack.copyWithCount(amount);
            else dst.grow(amount);
            stack.shrink(amount);
          }
        }
      }
  }

  private static boolean insert(ItemStack[] contents, ItemStack original, int end) {
    ItemStack stack = original.copy();
    for (int i = CARGO; i < end && !stack.isEmpty(); i++) {
      var dst = contents[i];
      if (!dst.isEmpty() && ItemStack.isSameItemSameComponents(dst, stack)) {
        int amount =
            Math.min(stack.getCount(), Math.min(64, dst.getMaxStackSize()) - dst.getCount());
        if (amount > 0) {
          dst.grow(amount);
          stack.shrink(amount);
        }
      }
    }
    for (int i = CARGO; i < end && !stack.isEmpty(); i++)
      if (contents[i].isEmpty()) {
        int amount = Math.min(stack.getCount(), Math.min(64, stack.getMaxStackSize()));
        contents[i] = stack.copyWithCount(amount);
        stack.shrink(amount);
      }
    return stack.isEmpty();
  }
}
