package dev.ic2.infrastructure.test;

import static dev.ic2.infrastructure.quarry.QuarryStorage.*;

import dev.ic2.infrastructure.*;
import dev.ic2.infrastructure.quarry.*;
import ic2.compat.GameTest;
import java.util.function.Consumer;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

public final class QuarryGameTests {
  static final String ROOM = "gametest/boring16x10x16";

  record Rig(QuarryEntity q, ServerPlayer p) {}

  static Rig rig(GameTestHelper h, boolean controller) {
    return rig(h, controller, new BlockPos(7, 7, 11));
  }

  static Rig rig(GameTestHelper h, boolean controller, BlockPos center) {
    for (int x = 0; x < 16; x++)
      for (int z = 0; z < 16; z++)
        for (int y = 2; y < 10; y++) h.setBlock(new BlockPos(x, y, z), Blocks.AIR);
    var pos = h.absolutePos(center);
    h.getLevel()
        .setBlockAndUpdate(
            pos,
            (controller ? QuarryRegistry.CONTROLLER : QuarryRegistry.MINER)
                .get()
                .defaultBlockState());
    var q = (QuarryEntity) h.getLevel().getBlockEntity(pos);
    var p = h.makeMockServerPlayerInLevel();
    p.setGameMode(GameType.SURVIVAL);
    p.setPos(Vec3.atBottomCenterOf(pos.south(2)));
    q.owner = p.getUUID();
    q.energy = 65536;
    q.stopY = pos.getY() - 3;
    put(q, TNT, new ItemStack(Items.TNT, 16));
    if (controller) put(q, CORE, new ItemStack(QuarryRegistry.MINER_ITEM.get()));
    return new Rig(q, p);
  }

  static void put(QuarryEntity q, int i, ItemStack s) {
    q.storage.setStack(i, ItemResource.of(s), s.getCount());
  }

  static void layer(QuarryEntity q, Block block) {
    for (int x = 0; x < q.width; x++)
      for (int z = 0; z < q.depth; z++)
        q.getLevel().setBlock(q.workPos(x, z), block.defaultBlockState(), 2 | 16);
  }

  static int count(QuarryEntity q, Item i) {
    int n = 0;
    for (int s = OUTPUT; s < LINING; s++) {
      var stack = q.storage.stack(s);
      if (stack.is(i)) n += stack.getCount();
    }
    return n;
  }

  static Rig layRails(GameTestHelper h, int w, int d) {
    var r = rig(h, true);
    for (int x = 1; x <= w; x++)
      h.getLevel()
          .setBlockAndUpdate(
              r.q.relative(x, 0, r.q.getBlockPos().getY()),
              QuarryRegistry.RAIL
                  .get()
                  .defaultBlockState()
                  .setValue(QuarryTrack.AXIS, r.q.railDirection().getAxis()));
    for (int z = 1; z <= d; z++)
      h.getLevel()
          .setBlockAndUpdate(
              r.q.relative(1, z, r.q.getBlockPos().getY()),
              QuarryRegistry.BEAM
                  .get()
                  .defaultBlockState()
                  .setValue(QuarryTrack.AXIS, r.q.forward().getAxis()));
    return r;
  }

  static Rig rail(GameTestHelper h, int w, int d) {
    var r = layRails(h, w, d);
    h.assertTrue(r.q.assemble(r.p), "assemble " + r.q.status);
    return r;
  }

  static boolean work(QuarryEntity q) {
    return new QuarryWork(q).run();
  }

  @GameTest(template = ROOM)
  public static void soloClearsExactlyNineAndChargesOnce(GameTestHelper h) {
    var q = rig(h, false).q;
    layer(q, Blocks.STONE);
    var outside = q.workPos(3, 0);
    h.getLevel().setBlockAndUpdate(outside, Blocks.DIAMOND_ORE.defaultBlockState());
    h.assertTrue(work(q), q.status);
    h.assertValueEqual(count(q, Items.COBBLESTONE), 9, "normal stone drops");
    h.assertValueEqual(q.credits, 55, "unused TNT saved");
    h.assertValueEqual(q.storage.stack(TNT).getCount(), 15, "one TNT");
    h.assertTrue(q.energy == 65536 - 9 * 128, "block energy");
    h.assertTrue(h.getLevel().getBlockState(outside).is(Blocks.DIAMOND_ORE), "outside untouched");
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void emptyAirConsumesNoTntOrMiningEnergy(GameTestHelper h) {
    var q = rig(h, false).q;
    h.assertTrue(work(q), "air success");
    h.assertTrue(
        q.energy == 65536 && q.credits == 0 && q.storage.stack(TNT).getCount() == 16, "air free");
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void noEnergyLeavesTerrainAndAmmo(GameTestHelper h) {
    var q = rig(h, false).q;
    layer(q, Blocks.STONE);
    q.energy = 0;
    h.assertTrue(!work(q) && q.status.equals("energy"), "wait");
    h.assertTrue(
        h.getLevel().getBlockState(q.workPos(0, 0)).is(Blocks.STONE)
            && q.storage.stack(TNT).getCount() == 16,
        "unchanged");
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void noTntDoesNotPartiallyMine(GameTestHelper h) {
    var q = rig(h, false).q;
    layer(q, Blocks.STONE);
    put(q, TNT, ItemStack.EMPTY);
    h.assertTrue(!work(q) && q.status.equals("tnt"), "wait for TNT");
    h.assertTrue(q.energy == 65536 && count(q, Items.COBBLESTONE) == 0, "no payment or drops");
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void creditsPermitWorkWithoutMoreTnt(GameTestHelper h) {
    var q = rig(h, false).q;
    layer(q, Blocks.STONE);
    put(q, TNT, ItemStack.EMPTY);
    q.credits = 9;
    h.assertTrue(work(q) && q.credits == 0, "last credit spent");
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void fullCargoCachesDropsWithoutPayment(GameTestHelper h) {
    var q = rig(h, false).q;
    layer(q, Blocks.DIAMOND_ORE);
    for (int i = OUTPUT; i < LINING; i++) put(q, i, new ItemStack(Items.DIRT, 64));
    h.assertTrue(!work(q) && q.status.equals("cargo"), "wait cargo");
    h.assertTrue(q.energy == 65536 && q.credits == 0 && q.lootCache.size() > 0, "cache no debit");
    put(q, OUTPUT, ItemStack.EMPTY);
    h.assertTrue(work(q), "retry after unloading");
    h.assertValueEqual(count(q, Items.DIAMOND), 9, "normal diamonds, no fortune");
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void waterDrainsWithoutModulesOrTnt(GameTestHelper h) {
    var q = rig(h, false).q;
    layer(q, Blocks.WATER);
    h.assertTrue(work(q), q.status);
    h.assertTrue(
        q.energy == 65536 - 9 * 256 && q.credits == 0 && q.storage.stack(TNT).getCount() == 16,
        "water costs electricity only");
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void lavaSourceProducesObsidianWithExistingModule(GameTestHelper h) {
    var q = rig(h, false).q;
    layer(q, Blocks.LAVA);
    put(q, COOLING, new ItemStack(Infrastructure.BORING_COOLING.get()));
    h.assertTrue(work(q), q.status);
    h.assertValueEqual(count(q, Items.OBSIDIAN), 9, "obsidian recovered");
    h.assertTrue(q.energy == 65536 - 9 * (256 + 128) && q.credits == 0, "cooling electricity");
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void flowingLavaProducesCobblestone(GameTestHelper h) {
    var q = rig(h, false).q;
    put(q, COOLING, new ItemStack(Infrastructure.BORING_COOLING.get()));
    h.getLevel()
        .setBlock(
            q.workPos(0, 0),
            Blocks.LAVA.defaultBlockState().setValue(LiquidBlock.LEVEL, 3),
            2 | 16);
    h.assertTrue(work(q), q.status);
    h.assertValueEqual(count(q, Items.COBBLESTONE), 1, "flow cooling");
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void pooledWaterRunoffIsNotAnExteriorSource(GameTestHelper h) {
    var q = rig(h, false).q;
    var level = h.getLevel();
    q.stopY = q.workY;
    put(q, WATER, new ItemStack(Infrastructure.BORING_WATER.get()));
    var rim = q.workPos(0, 1);
    var runoff = rim.west();
    for (var pos : new BlockPos[] {rim, rim.east(), rim.east().south()})
      level.setBlock(pos, Blocks.WATER.defaultBlockState(), 2 | 16);
    level.setBlock(runoff, Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 3), 2 | 16);
    h.assertTrue(work(q), q.status);
    h.assertTrue(level.getBlockState(rim).isAir() && level.getBlockState(rim.east()).isAir()
        && level.getBlockState(rim.east().south()).isAir(), "all three pond sources drain");
    h.assertTrue(level.getBlockState(runoff).is(Blocks.WATER) && q.credits == 0
        && q.energy == 65536 - 3 * 256, "the machine does not excavate runoff outside the selection");
    h.succeed();
  }

  @GameTest(template = ROOM, timeoutTicks = 140)
  public static void sourceRegenerationIsScopedToTheActiveExcavation(GameTestHelper h) {
    var r = rig(h, false);
    var q = r.q;
    var level = h.getLevel();
    var inside = q.workPos(1, 1);
    var outside = inside.west(5);
    for (var pos : new BlockPos[] {inside, outside}) {
      for (var solid : new BlockPos[] {pos.below(), pos.north(), pos.south(), pos.west(2), pos.east(2)})
        level.setBlock(solid, Blocks.STONE.defaultBlockState(), 2 | 16);
      for (var source : new BlockPos[] {pos.east(), pos.west()}) {
        level.setBlock(source.below(), Blocks.STONE.defaultBlockState(), 2 | 16);
        level.setBlock(source, Blocks.WATER.defaultBlockState(), 2 | 16);
      }
      level.setBlock(pos, Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 1), 2 | 16);
    }
    h.assertTrue(q.start(r.p), "start");
    level.scheduleTick(inside, Fluids.FLOWING_WATER, 1);
    level.scheduleTick(outside, Fluids.FLOWING_WATER, 1);
    var checked = new boolean[1];
    h.succeedWhen(() -> {
      h.assertTrue(level.getFluidState(outside).isSource(), "vanilla source conversion outside");
      if (!checked[0]) {
        h.assertTrue(!level.getFluidState(inside).isSource(), "no new sources within the working area");
        h.assertTrue(q.start(r.p) && !q.running, "pause before the blast");
        level.scheduleTick(inside, Fluids.FLOWING_WATER, 1);
        checked[0] = true;
      }
      h.assertTrue(level.getFluidState(inside).isSource(), "paused machinery restores vanilla conversion");
    });
  }

  @GameTest(template = ROOM, timeoutTicks = 700)
  public static void wideWaterAndLavaPoolsClearAcrossRailBatchesWithoutCartridges(GameTestHelper h) {
    var r = rail(h, 6, 6);
    var q = r.q;
    var level = h.getLevel();
    int top = q.workY;
    q.stopY = top - 3;
    for (int x = -1; x <= 6; x++)
      for (int z = -1; z <= 6; z++) {
        boolean rim = x < 0 || x >= 6 || z < 0 || z >= 6;
        var pos = q.workPos(x, z);
        level.setBlock(pos, (rim ? Blocks.STONE : Blocks.WATER).defaultBlockState(), 2 | 16);
        level.setBlock(pos.below(), Blocks.STONE.defaultBlockState(), 2 | 16);
        level.setBlock(pos.below(2), Blocks.STONE.defaultBlockState(), 2 | 16);
        level.setBlock(pos.below(3), (rim ? Blocks.STONE : Blocks.LAVA).defaultBlockState(), 2 | 16);
        level.setBlock(pos.below(4), Blocks.STONE.defaultBlockState(), 2 | 16);
      }
    var cap = q.workPos(2, 2).above();
    level.setBlock(cap, Blocks.WATER.defaultBlockState(), 2 | 16);
    h.assertTrue(q.start(r.p), "start and leave the machine alone");
    h.succeedWhen(() -> {
      h.assertTrue(q.status.equals("complete") && q.workY == top - 4, "complete, got " + q.status + " " + q.failure());
      for (int x = 0; x < 6; x++)
        for (int z = 0; z < 6; z++) {
          var pos = q.workPos(x, z).atY(top);
          for (int depth = 0; depth <= 3; depth++)
            h.assertTrue(level.getBlockState(pos.below(depth)).isAir(), "entire selected layer is empty");
          h.assertTrue(level.getBlockState(pos.below(4)).is(Blocks.STONE), "stop floor intact");
        }
      h.assertTrue(level.getBlockState(cap).isAir()
          && q.storage.stack(TNT).getCount() == 14 && q.credits == 56, "liquids use no TNT: " + q.credits + " credits, " + q.storage.stack(TNT));
      h.assertTrue(count(q, Items.OBSIDIAN) == 0, "uncooled lava is drained directly");
    });
  }

  @GameTest(template = ROOM)
  public static void liningCanIsolateExternalLavaWithStoneButLeavesItsSource(GameTestHelper h) {
    var q = rig(h, false).q;
    var level = h.getLevel();
    q.stopY = q.workY;
    q.liningEnabled = true;
    put(q, LINING, new ItemStack(Items.OAK_PLANKS, 3));
    put(q, LINING + 1, new ItemStack(Items.GLASS, 3));
    var gap = q.workPos(-1, 1);
    var source = gap.west();
    for (var side : new Direction[] {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.DOWN, Direction.UP})
      level.setBlock(source.relative(side), Blocks.STONE.defaultBlockState(), 2 | 16);
    level.setBlock(gap.north(), Blocks.STONE.defaultBlockState(), 2 | 16);
    level.setBlock(gap.south(), Blocks.STONE.defaultBlockState(), 2 | 16);
    level.setBlock(source, Blocks.LAVA.defaultBlockState(), 2 | 16);
    level.setBlock(q.workPos(0, 1), Blocks.LAVA.defaultBlockState(), 2 | 16);
    h.assertTrue(work(q), q.status);
    h.assertTrue(level.getBlockState(q.workPos(0, 1)).isAir() && level.getBlockState(gap).is(Blocks.GLASS)
        && level.getBlockState(source).is(Blocks.LAVA), "only the inlet and in-bounds lava were changed");
    h.assertTrue(q.storage.stack(LINING).getCount() == 3 && q.storage.stack(LINING + 1).getCount() == 2,
        "one nonflammable seal");
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void externalWaterStopsWithoutErasingOutside(GameTestHelper h) {
    var q = rig(h, false).q;
    put(q, WATER, new ItemStack(Infrastructure.BORING_WATER.get()));
    layer(q, Blocks.WATER);
    var p = q.workPos(-1, 0);
    h.getLevel().setBlockAndUpdate(p, Blocks.WATER.defaultBlockState());
    h.assertTrue(!work(q) && q.status.equals("inflow"), "external inflow");
    h.assertTrue(
        q.energy == 65536 && !h.getLevel().getBlockState(p).getFluidState().isEmpty(),
        "outside untouched");
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void soloSealsBeforeOpeningDryCutAndKeepsOutsideWater(GameTestHelper h) {
    var r = rig(h, false);
    var q = r.q;
    var level = h.getLevel();
    layer(q, Blocks.STONE);
    var gap = q.workPos(-1, 1);
    var source = gap.west();
    for (var side : new Direction[] {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.DOWN, Direction.UP})
      level.setBlockAndUpdate(source.relative(side), Blocks.STONE.defaultBlockState());
    level.setBlockAndUpdate(gap.below(), Blocks.STONE.defaultBlockState());
    level.setBlockAndUpdate(source, Blocks.WATER.defaultBlockState());
    level.setBlockAndUpdate(gap.north(), Blocks.STONE.defaultBlockState());
    level.setBlockAndUpdate(gap.south(), Blocks.STONE.defaultBlockState());
    h.assertTrue(!work(q) && q.status.equals("inflow"), "warn before removing dry boundary");
    var menu = new QuarryMenu(1, r.p.getInventory(), q.getBlockPos(), q);
    h.assertTrue(menu.clickMenuButton(r.p, 6) && q.liningEnabled, "owner enables lining in menu");
    h.assertTrue(!work(q) && q.status.equals("lining_material") && q.failure().position().equals(gap),
        "identify first missing wall block");
    put(q, LINING, new ItemStack(Items.SAND, 3));
    h.assertTrue(!work(q) && q.status.equals("lining_invalid"), "falling block rejected");
    put(q, LINING, new ItemStack(Items.GLASS, 3));
    h.assertTrue(work(q), q.status);
    h.assertTrue(level.getBlockState(gap).is(Blocks.GLASS), "glass seals the outside gap");
    h.assertTrue(level.getBlockState(gap.west()).is(Blocks.WATER), "external source stays");
    h.assertValueEqual(q.storage.stack(LINING).getCount(), 2, "one installed block paid");
    h.assertValueEqual(q.credits, 55, "wall consumes no blast credit");
    h.assertValueEqual(count(q, Items.COBBLESTONE), 9, "full 3x3 remains usable");
    h.assertTrue(q.energy == 65536 - 10 * 128, "power counted once for cut and placement");
    var saved = q.saveWithoutMetadata(level.registryAccess());
    var restored = new QuarryEntity(q.getBlockPos(), q.getBlockState());
    restored.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
    h.assertTrue(restored.liningEnabled && restored.storage.stack(LINING).getCount() == 2,
        "choice and stock survive save/load");
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void interiorRailBatchPumpsWithoutLookingAtDistantOutsideWater(GameTestHelper h) {
    var q = rail(h, 7, 7).q;
    var level = h.getLevel();
    q.cellX = q.cellZ = 3;
    q.liningEnabled = true;
    put(q, LINING, new ItemStack(Items.STONE_BRICKS, 8));
    put(q, WATER, new ItemStack(Infrastructure.BORING_WATER.get()));
    var inner = q.workPos(4, 4);
    var distant = q.workPos(-1, 0);
    level.setBlockAndUpdate(inner, Blocks.WATER.defaultBlockState());
    level.setBlockAndUpdate(distant, Blocks.WATER.defaultBlockState());
    h.assertTrue(work(q), q.status);
    h.assertTrue(level.getBlockState(inner).isAir() && level.getBlockState(distant).is(Blocks.WATER),
        "pump only the wet interior cell");
    h.assertValueEqual(q.storage.stack(LINING).getCount(), 8, "no wall inside the rail rectangle");
    h.assertTrue(q.energy == 65536 - 256 && q.credits == 0, "pump electricity only");
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void placementsRespectProtectionAndNeverOverwriteBoundaryBlocks(GameTestHelper h) {
    var q = rail(h, 5, 4).q;
    q.liningEnabled = true;
    put(q, LINING, new ItemStack(Items.STONE_BRICKS, 8));
    var level = h.getLevel();
    layer(q, Blocks.STONE);
    var gap = q.workPos(0, -1);
    var source = gap.relative(q.forward().getOpposite());
    level.setBlockAndUpdate(source, Blocks.WATER.defaultBlockState());
    level.setBlockAndUpdate(gap, Blocks.OAK_FENCE.defaultBlockState());
    h.assertTrue(!work(q) && q.status.equals("lining_blocked"), "existing block remains");
    level.setBlockAndUpdate(gap, Blocks.AIR.defaultBlockState());
    Consumer<net.neoforged.neoforge.event.level.BlockEvent.EntityPlaceEvent> listener = event -> {
      if (event.getPos().equals(gap) && event.getPlacedBlock().is(Blocks.STONE_BRICKS))
        event.setCanceled(true);
    };
    NeoForge.EVENT_BUS.addListener(listener);
    try {
      h.assertTrue(!work(q) && q.status.equals("lining_denied"), "honor placement protection");
      h.assertTrue(level.getBlockState(gap).isAir() && level.getBlockState(q.workPos(0, 0)).is(Blocks.STONE)
          && q.energy == 65536 && q.credits == 0 && q.storage.stack(LINING).getCount() == 8,
          "denied cut changes neither terrain nor supplies");
    } finally {
      NeoForge.EVENT_BUS.unregister(listener);
    }
    h.assertTrue(work(q), q.status);
    h.assertTrue(level.getBlockState(gap).is(Blocks.STONE_BRICKS), "retry can seal at the selected edge");
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void waterFromAboveReportsLeakWithoutOpeningCut(GameTestHelper h) {
    var q = rig(h, false).q;
    layer(q, Blocks.STONE);
    q.liningEnabled = true;
    put(q, WATER, new ItemStack(Infrastructure.BORING_WATER.get()));
    put(q, LINING, new ItemStack(Items.STONE_BRICKS, 8));
    var inside = q.workPos(0, 0);
    h.getLevel().setBlockAndUpdate(inside.above(), Blocks.WATER.defaultBlockState());
    h.assertTrue(!work(q) && q.status.equals("water_above") && q.failure().position().equals(inside.above()),
        "top leak is located");
    h.assertTrue(h.getLevel().getBlockState(inside).is(Blocks.STONE) && q.energy == 65536,
        "no cut or charge with an open top leak");
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void chestAndBarrierPreventEntireBatch(GameTestHelper h) {
    var q = rig(h, false).q;
    layer(q, Blocks.STONE);
    var p = q.workPos(1, 1);
    h.getLevel().setBlockAndUpdate(p, Blocks.CHEST.defaultBlockState());
    h.assertTrue(!work(q), "container protected");
    h.assertTrue(q.status.equals("block_entity") && q.failure().position().equals(p)
        && q.failure().block() == Blocks.CHEST, "container reason and location");
    h.getLevel().setBlockAndUpdate(p, Blocks.BARRIER.defaultBlockState());
    h.assertTrue(!work(q), "other unbreakable blocks protected");
    h.assertTrue(q.status.equals("unbreakable") && q.failure().position().equals(p)
        && q.failure().block() == Blocks.BARRIER, "updated reason and block at the same location");
    var tag = q.saveWithFullMetadata(h.getLevel().registryAccess());
    var copy = new QuarryEntity(q.getBlockPos(), q.getBlockState());
    copy.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, h.getLevel().registryAccess(), tag));
    h.assertTrue(copy.status.equals(q.status) && q.failure().equals(copy.failure()), "saved diagnostic");
    h.assertTrue(q.energy == 65536 && count(q, Items.COBBLESTONE) == 0, "batch atomic");
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void cancellationPreventsTerrainPaymentAndDrops(GameTestHelper h) {
    var q = rig(h, false).q;
    layer(q, Blocks.STONE);
    var p = q.workPos(1, 1);
    Consumer<BreakBlockEvent> listener =
        e -> {
          if (e.getPos().equals(p)) e.setCanceled(true);
        };
    NeoForge.EVENT_BUS.addListener(listener);
    try {
      h.assertTrue(!work(q) && q.status.equals("protected"), "cancelled");
      h.assertTrue(q.failure().position().equals(p) && q.failure().block() == Blocks.STONE,
          "cancelled event identifies its actual block");
      h.assertTrue(
          q.energy == 65536
              && q.storage.stack(TNT).getCount() == 16
              && count(q, Items.COBBLESTONE) == 0,
          "no side effects");
    } finally {
      NeoForge.EVENT_BUS.unregister(listener);
    }
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void callbackWorldChangesAreNotOverwritten(GameTestHelper h) {
    var q = rig(h, false).q;
    layer(q, Blocks.STONE);
    var p = q.workPos(1, 1);
    Consumer<BreakBlockEvent> listener =
        e -> {
          if (e.getPos().equals(p))
            h.getLevel().setBlockAndUpdate(p, Blocks.GOLD_BLOCK.defaultBlockState());
        };
    NeoForge.EVENT_BUS.addListener(listener);
    try {
      h.assertTrue(!work(q) && q.status.equals("changed"), "revalidated");
      h.assertTrue(
          h.getLevel().getBlockState(p).is(Blocks.GOLD_BLOCK) && q.energy == 65536,
          "callback world kept");
    } finally {
      NeoForge.EVENT_BUS.unregister(listener);
    }
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void callbacksCannotInsertOrRemoveInventoryDuringWork(GameTestHelper h) {
    var q = rig(h, false).q;
    layer(q, Blocks.STONE);
    var p = q.workPos(0, 0);
    Consumer<BreakBlockEvent> listener =
        e -> {
          if (e.getPos().equals(p)) {
            try (var tx = Transaction.openRoot()) {
              h.assertValueEqual(
                  q.storage.port(Direction.UP).insert(0, ItemResource.of(Items.TNT), 1, tx),
                  0,
                  "reentrant insert blocked");
              tx.commit();
            }
          }
        };
    NeoForge.EVENT_BUS.addListener(listener);
    try {
      h.assertTrue(work(q), q.status);
    } finally {
      NeoForge.EVENT_BUS.unregister(listener);
    }
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void automationSimulationRollsBackAndFacesAreRestricted(GameTestHelper h) {
    var q = rig(h, false).q;
    put(q, TNT, ItemStack.EMPTY);
    var top = q.storage.port(Direction.UP);
    try (var tx = Transaction.openRoot()) {
      h.assertValueEqual(top.insert(0, ItemResource.of(Items.TNT), 8, tx), 8, "simulate");
    }
    h.assertTrue(q.storage.stack(TNT).isEmpty(), "rollback");
    try (var tx = Transaction.openRoot()) {
      h.assertValueEqual(top.insert(0, ItemResource.of(Items.DIRT), 8, tx), 0, "only TNT");
      tx.commit();
    }
    put(q, OUTPUT, new ItemStack(Items.DIAMOND, 3));
    try (var tx = Transaction.openRoot()) {
      h.assertValueEqual(
          q.storage.port(Direction.DOWN).extract(0, ItemResource.of(Items.DIAMOND), 2, tx),
          2,
          "extract output");
      tx.commit();
    }
    h.assertValueEqual(count(q, Items.DIAMOND), 1, "committed output");
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void railAssemblyUsesPlayerRectangleAndStoresBeamMaterials(GameTestHelper h) {
    var r = rail(h, 5, 4);
    h.assertTrue(r.q.width == 5 && r.q.depth == 4 && r.q.assembled, "5 by 4");
    for (int z = 1; z <= 4; z++)
      h.assertTrue(
          h.getLevel().getBlockState(r.q.relative(1, z, r.q.getBlockPos().getY())).isAir(),
          "beam now articulated");
    h.assertTrue(
        h.getLevel()
            .getBlockState(r.q.relative(5, 0, r.q.getBlockPos().getY()))
            .is(QuarryRegistry.RAIL.get()),
        "fixed rail kept");
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void tracksAutoAlignAndAssembleAllEightLayoutsWithAnyControllerFacing(GameTestHelper h) {
    var level = h.getLevel();
    var center = new BlockPos(7, 7, 7);
    for (var forward : Direction.Plane.HORIZONTAL)
      for (var main : new Direction[] {forward.getClockWise(), forward.getCounterClockWise()}) {
        var r = rig(h, true, center);
        var pos = r.q.getBlockPos();
        r.p.setPos(Vec3.atBottomCenterOf(pos.above(2)));
        // Look across the track being placed. Placing from the rail end should win.
        for (int i = 1; i <= 4; i++)
          placeTrack(h, r.p, QuarryRegistry.RAIL_ITEM.get(), pos.relative(main, i), forward, main);
        for (int i = 1; i <= 3; i++)
          placeTrack(h, r.p, QuarryRegistry.BEAM_ITEM.get(), pos.relative(main).relative(forward, i),
              main, forward);
        var menu = new QuarryMenu(1, r.p.getInventory(), pos, r.q);
        h.assertTrue(menu.clickMenuButton(r.p, 1), "assembly " + main + " / " + forward + ": " + r.q.status);
        h.assertTrue(r.q.width == 4 && r.q.depth == 3 && r.q.forward() == forward
            && r.q.railDirection() == main && r.q.structure(), "layout matches placed rails");
        var saved = r.q.saveWithoutMetadata(level.registryAccess());
        var copy = new QuarryEntity(pos, r.q.getBlockState());
        copy.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
        h.assertTrue(copy.workPos(3, 2).equals(r.q.workPos(3, 2)), "saved layout matches excavation");
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        r.p.discard();
      }
    h.succeed();
  }

  private static void placeTrack(GameTestHelper h, ServerPlayer player, BlockItem item,
      BlockPos pos, Direction look, Direction track) {
    player.setYRot(look.toYRot());
    var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
    var context = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, new ItemStack(item), hit);
    h.assertTrue(item.place(context).consumesAction(), "track item placed at " + pos);
    h.assertValueEqual(h.getLevel().getBlockState(pos).getValue(QuarryTrack.AXIS),
        track.getAxis(), "track snaps to connected axis");
  }

  @GameTest(template = ROOM)
  public static void misorientedFourthRailOrBeamCannotSilentlyShortenAssembly(GameTestHelper h) {
    var r = layRails(h, 5, 4);
    int y = r.q.getBlockPos().getY();
    var main = r.q.relative(4, 0, y);
    var beam = r.q.relative(1, 4, y);
    var mainState = h.getLevel().getBlockState(main);
    var beamState = h.getLevel().getBlockState(beam);
    h.getLevel().setBlockAndUpdate(main, mainState.setValue(QuarryTrack.AXIS, r.q.forward().getAxis()));
    h.getLevel().setBlockAndUpdate(beam, beamState.setValue(QuarryTrack.AXIS, r.q.railDirection().getAxis()));
    h.assertTrue(!r.q.assemble(r.p) && !r.q.assembled, "wrong fourth main rail must fail");
    h.assertTrue(r.q.status.equals("main_axis") && r.q.failure().position().equals(main), "main rail diagnostic");
    h.getLevel().setBlockAndUpdate(main, mainState);
    h.assertTrue(!r.q.assemble(r.p) && !r.q.assembled, "wrong fourth beam must fail");
    h.assertTrue(r.q.status.equals("beam_axis") && r.q.failure().position().equals(beam), "beam diagnostic");
    for (int z = 1; z <= 3; z++)
      h.assertTrue(h.getLevel().getBlockState(r.q.relative(1, z, y)).is(QuarryRegistry.BEAM.get()),
          "failed assembly keeps each beam");
    h.getLevel().setBlockAndUpdate(beam, beamState);
    h.assertTrue(r.q.assemble(r.p) && r.q.width == 5 && r.q.depth == 4, "corrected rectangle");
    h.assertTrue(r.q.failure() == null, "successful assembly clears the diagnostic");
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void aMissingRailBeforeTheNextRailCannotSilentlyShortenAssembly(GameTestHelper h) {
    var r = layRails(h, 5, 4);
    int y = r.q.getBlockPos().getY();
    var gap = r.q.relative(4, 0, y);
    var restored = h.getLevel().getBlockState(gap);
    h.getLevel().setBlockAndUpdate(gap, Blocks.AIR.defaultBlockState());
    h.assertTrue(!r.q.assemble(r.p) && !r.q.assembled, "gap before the fifth rail must fail");
    h.assertTrue(r.q.status.equals("main_gap") && r.q.failure().position().equals(gap), "gap diagnostic");
    h.getLevel().setBlockAndUpdate(gap, restored);
    h.assertTrue(r.q.assemble(r.p) && r.q.width == 5 && r.q.depth == 4, "filled gap");
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void railPartialEdgeChargesOnlyActualBlocks(GameTestHelper h) {
    var q = rail(h, 5, 4).q;
    layer(q, Blocks.STONE);
    q.cellX = 3;
    q.cellZ = 3;
    h.assertTrue(work(q), q.status);
    h.assertValueEqual(count(q, Items.COBBLESTONE), 2, "2x1 edge");
    h.assertValueEqual(q.credits, 62, "two solids");
    h.assertTrue(
        h.getLevel().getBlockState(q.workPos(2, 3)).is(Blocks.STONE), "other patch preserved");
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void railBreakPreventsWorkUntilRepaired(GameTestHelper h) {
    var q = rail(h, 5, 4).q;
    layer(q, Blocks.STONE);
    var p = q.relative(3, 0, q.getBlockPos().getY());
    h.getLevel().setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
    h.assertTrue(!work(q), "broken rail");
    h.assertTrue(q.energy == 65536 && count(q, Items.COBBLESTONE) == 0, "no mining");
    h.getLevel()
        .setBlockAndUpdate(
            p,
            QuarryRegistry.RAIL
                .get()
                .defaultBlockState()
                .setValue(QuarryTrack.AXIS, q.railDirection().getAxis()));
    h.assertTrue(work(q), "repaired");
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void controllerCannotRunWithoutAssembledCore(GameTestHelper h) {
    var r = rig(h, true);
    h.assertTrue(!r.q.start(r.p), "needs assembly");
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void ownerAndMenuDistanceEnforced(GameTestHelper h) {
    var r = rig(h, false);
    var stranger = h.makeMockServerPlayerInLevel();
    stranger.setPos(r.p.position());
    h.assertTrue(!r.q.start(stranger), "owner only");
    r.p.setPos(r.p.position().add(40, 0, 0));
    h.assertTrue(!r.q.start(r.p), "distance");
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void saveRetainsResourcesCursorAndPendingLoot(GameTestHelper h) {
    var q = rail(h, 5, 4).q;
    q.cellX = 3;
    q.cellZ = 3;
    q.headX = 2.125;
    q.headZ = 3.5;
    q.credits = 27;
    q.energy = 12345;
    q.running = true;
    layer(q, Blocks.DIAMOND_ORE);
    for (int i = OUTPUT; i < LINING; i++) put(q, i, new ItemStack(Items.DIRT, 64));
    h.assertTrue(!work(q), "cache pending loot");
    var tag = q.saveWithFullMetadata(h.getLevel().registryAccess());
    var copy = new QuarryEntity(q.getBlockPos(), q.getBlockState());
    copy.loadWithComponents(
        TagValueInput.create(ProblemReporter.DISCARDING, h.getLevel().registryAccess(), tag));
    h.assertTrue(
        copy.assembled && copy.width == 5 && copy.depth == 4 && copy.running,
        "assembly and enabled flag");
    h.assertTrue(
        copy.cellX == 3 && copy.cellZ == 3 && copy.headX == 2.125 && copy.headZ == 3.5,
        "exact cursor");
    h.assertTrue(
        copy.credits == 27 && copy.energy == 12345 && !copy.lootCache.isEmpty(),
        "resources and cached outcomes");
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void serverTicksFinishWholeLayerBeforeDescending(GameTestHelper h) {
    var r = rail(h, 5, 4);
    var q = r.q;
    layer(q, Blocks.STONE);
    int y = q.workY;
    q.stopY = y;
    h.assertTrue(q.start(r.p), "start");
    for (int i = 0; i < 500 && q.running; i++) q.tick();
    h.assertValueEqual(count(q, Items.COBBLESTONE), 20, "whole rectangle");
    h.assertTrue(q.workY == y - 1 && !q.running, "stopped below target layer");
    h.assertValueEqual(q.credits, 44, "20 solid costs");
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void legacyCursorFinishesItsOriginalLayerBeforeStartingThreeLayerBatches(GameTestHelper h) {
    var r = rail(h, 6, 3);
    var q = r.q;
    var level = h.getLevel();
    int top = q.workY;
    q.stopY = top - 3;
    q.cellX = 3;
    q.headX = 5;
    q.headZ = 2;
    for (int x = 0; x < 6; x++)
      for (int z = 0; z < 3; z++) {
        if (x >= 3) level.setBlock(q.workPos(x, z), Blocks.STONE.defaultBlockState(), 2 | 16);
        for (int layer = 1; layer <= 3; layer++)
          level.setBlock(q.workPos(x, z).below(layer), Blocks.STONE.defaultBlockState(), 2 | 16);
      }
    var old = q.saveWithoutMetadata(level.registryAccess());
    old.remove("RailForward");
    old.remove("RailLeft");
    old.remove("BandBottomY");
    q.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), old));
    h.assertTrue(q.start(r.p), "resume previous cursor");
    for (int i = 0; i < 100 && q.workY == top; i++) q.tick();
    h.assertTrue(q.workY == top - 1 && count(q, Items.COBBLESTONE) == 9,
        "finish the half-cut legacy layer");
    h.assertTrue(level.getBlockState(q.workPos(5, 2)).is(Blocks.STONE), "next layer intact");
    for (int i = 0; i < 300 && q.running; i++) q.tick();
    h.assertTrue(q.workY == top - 4 && count(q, Items.COBBLESTONE) == 63 && q.status.equals("complete"),
        "new three-layer sweep covers the entire remaining rectangle");
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void highRailSkipsFullAirFloorsAndCutsThreeLayersOnFirstBlast(GameTestHelper h) {
    var r = rail(h, 3, 3);
    var q = r.q;
    var level = h.getLevel();
    int ground = q.workY - 2;
    q.stopY = ground - 2;
    for (int x = 0; x < 3; x++)
      for (int z = 0; z < 3; z++)
        for (int y = ground; y >= ground - 3; y--)
          level.setBlock(q.workPos(x, z).atY(y), Blocks.STONE.defaultBlockState(), 2 | 16);
    h.assertTrue(q.start(r.p), "start above ground");
    q.tick();
    h.assertTrue(q.workY == ground && q.headX > 1 && q.energy == 65533,
        "both dry floors skipped on the first tick, normal movement fee only");
    for (int i = 0; i < 100 && count(q, Items.COBBLESTONE) == 0; i++) q.tick();
    h.assertValueEqual(count(q, Items.COBBLESTONE), 27, "one blast clears all three floors");
    h.assertTrue(q.credits == 37 && q.storage.stack(TNT).getCount() == 15
        && q.energy == 65536 - 2 * 16 - 27 * 128, "charge for 27 blocks and two blocks of travel");
    q.tick();
    h.assertTrue(!q.running && q.workY == ground - 3 && q.status.equals("complete"),
        "stop below the inclusive depth");
    h.assertTrue(level.getBlockState(q.workPos(0, 0)).is(Blocks.STONE), "next floor untouched");
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void deepProtectionRollsBackWholeCutAndWorksWithWaterInsideTheBatch(GameTestHelper h) {
    var q = rig(h, false).q;
    var level = h.getLevel();
    var top = q.workPos(1, 1);
    var middle = top.below();
    var deep = top.below(2);
    level.setBlock(top, Blocks.WATER.defaultBlockState(), 2 | 16);
    level.setBlock(middle, Blocks.STONE.defaultBlockState(), 2 | 16);
    level.setBlock(deep, Blocks.GOLD_ORE.defaultBlockState(), 2 | 16);
    put(q, WATER, new ItemStack(Infrastructure.BORING_WATER.get()));
    Consumer<BreakBlockEvent> protect = event -> {
      if (event.getPos().equals(deep)) event.setCanceled(true);
    };
    NeoForge.EVENT_BUS.addListener(protect);
    try {
      h.assertTrue(!work(q) && q.status.equals("protected") && q.failure().position().equals(deep),
          "third-floor protection wins");
      h.assertTrue(level.getBlockState(top).is(Blocks.WATER) && level.getBlockState(middle).is(Blocks.STONE)
          && level.getBlockState(deep).is(Blocks.GOLD_ORE) && q.energy == 65536 && q.credits == 0
          && count(q, Items.COBBLESTONE) == 0 && q.storage.stack(TNT).getCount() == 16,
          "denial leaves all three floors, resources and cargo intact");
    } finally {
      NeoForge.EVENT_BUS.unregister(protect);
    }
    h.assertTrue(work(q), q.status);
    h.assertTrue(level.getBlockState(top).isAir() && level.getBlockState(middle).isAir()
        && level.getBlockState(deep).isAir() && count(q, Items.COBBLESTONE) == 1
        && count(q, Items.RAW_GOLD) == 1 && q.energy == 65536 - 256 - 2 * 128 && q.credits == 62,
        "drain upper water and cut the two lower blocks together");
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void railPassesThinSnowAndMinesTheSnowfield(GameTestHelper h) {
    var r = rail(h, 5, 4);
    var q = r.q;
    layer(q, Blocks.SNOW_BLOCK);
    int workY = q.workY;
    q.stopY = workY;
    var thin = Blocks.SNOW.defaultBlockState();
    for (int x = 0; x < q.width; x++)
      for (int z = 0; z < q.depth; z++)
        h.getLevel().setBlockAndUpdate(q.workPos(x, z).above(), thin);
    var underHead = q.workPos(0, 0).above();
    h.getLevel().setBlockAndUpdate(underHead, thin.setValue(SnowLayerBlock.LAYERS, 2));
    h.assertTrue(q.start(r.p), "start");
    q.tick();
    h.assertTrue(q.headX == 1 && q.status.equals("blocked"), "two layers still obstruct the head");
    h.getLevel().setBlockAndUpdate(underHead, thin);
    for (int i = 0; i < 500 && q.running; i++) q.tick();
    h.assertTrue(q.status.equals("complete") && q.workY == workY - 1, "snowfield finished: " + q.status);
    h.assertValueEqual(count(q, Items.SNOWBALL), 80, "only the twenty mined snow blocks drop");
    h.assertValueEqual(q.credits, 44, "only the mined blocks spend TNT allowance");
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void railBlastsSnowLayersAndBlocksAfterMoving(GameTestHelper h) {
    var r = rail(h, 3, 3);
    var q = r.q;
    layer(q, Blocks.STONE);
    var layerPos = q.workPos(0, 0);
    h.getLevel().setBlockAndUpdate(layerPos.below(), Blocks.STONE.defaultBlockState());
    h.getLevel().setBlockAndUpdate(layerPos, Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 3));
    h.getLevel().setBlockAndUpdate(q.workPos(1, 0), Blocks.SNOW_BLOCK.defaultBlockState());
    int workY = q.workY;
    q.stopY = workY;
    h.assertTrue(q.start(r.p), "start");
    for (int i = 0; i < 300 && q.running; i++) q.tick();
    h.assertTrue(q.headX == 2 && q.headZ == 2, "head reached the batch");
    h.assertTrue(q.status.equals("complete") && q.workY == workY - 1, "snow excavation finished: " + q.status);
    h.assertValueEqual(count(q, Items.SNOWBALL), 7, "snow-layer and snow-block drops");
    h.assertValueEqual(count(q, Items.COBBLESTONE), 7, "stone still uses the pickaxe");
    h.assertValueEqual(q.credits, 55, "nine mined cells");
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void movingHeadAdvancesFractionallyAndStopsForObstacle(GameTestHelper h) {
    var r = rail(h, 5, 4);
    var q = r.q;
    layer(q, Blocks.STONE);
    q.start(r.p);
    double x = q.headX;
    q.tick();
    h.assertTrue(q.headX - x == .1875 && q.energy == 65533, "faster server movement at 16 EU per block");
    var p = q.relative(2, 1, q.getBlockPos().getY());
    h.getLevel().setBlockAndUpdate(p, Blocks.GLASS.defaultBlockState());
    double saved = q.headX;
    double eu = q.energy;
    q.tick();
    h.assertTrue(
        q.headX == saved && q.energy == eu && q.status.equals("blocked"),
        "obstacle pauses paid movement");
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void nativeEnergySinkAcceptsAndBoundsInput(GameTestHelper h) {
    var q = rig(h, false).q;
    q.energy = 65530;
    h.assertTrue(q.getSinkTier() == 1 && q.getDemandedEnergy() == 6, "LV sink");
    h.assertTrue(
        q.injectEnergy(Direction.NORTH, 32, 32) == 26 && q.energy == 65536, "no energy overflow");
    h.succeed();
  }

  @GameTest(template = ROOM, timeoutTicks = 200)
  public static void realBatboxPowersNativeQuarrySink(GameTestHelper h) {
    var q = rig(h, false).q;
    q.energy = 0;
    var p = q.getBlockPos().above();
    h.getLevel().setBlockAndUpdate(p, ic2.core.ref.Ic2Blocks.BATBOX.defaultBlockState());
    var bat =
        (ic2.core.block.wiring.tileentity.TileEntityElectricBatBox) h.getLevel().getBlockEntity(p);
    bat.energy.addEnergy(576);
    h.succeedWhen(
        () -> {
          h.assertTrue(q.energy == 576, "actual EU net delivered 18 packets");
          h.assertTrue(bat.energy.getEnergy() == 0, "source debited");
        });
  }

  @GameTest(template = ROOM)
  public static void breakingAssemblyReturnsCoreAndExactBeamCount(GameTestHelper h) {
    var q = rail(h, 5, 4).q;
    var pos = q.getBlockPos();
    h.getLevel().destroyBlock(pos, true);
    var items =
        h.getLevel()
            .getEntitiesOfClass(
                net.minecraft.world.entity.item.ItemEntity.class,
                new net.minecraft.world.phys.AABB(pos).inflate(2));
    int beams = 0, cores = 0;
    for (var e : items) {
      if (e.getItem().is(QuarryRegistry.BEAM_ITEM.get())) beams += e.getItem().getCount();
      if (e.getItem().is(QuarryRegistry.MINER_ITEM.get())) cores += e.getItem().getCount();
    }
    h.assertValueEqual(beams, 4, "return paid beams");
    h.assertValueEqual(cores, 1, "installed core returned once");
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void cancelledAssemblyKeepsAllBeamBlocks(GameTestHelper h) {
    var r = rig(h, true);
    for (int i = 1; i <= 3; i++) {
      h.getLevel()
          .setBlockAndUpdate(
              r.q.relative(i, 0, r.q.getBlockPos().getY()),
              QuarryRegistry.RAIL.get().defaultBlockState());
      h.getLevel()
          .setBlockAndUpdate(
              r.q.relative(1, i, r.q.getBlockPos().getY()),
              QuarryRegistry.BEAM
                  .get()
                  .defaultBlockState()
                  .setValue(QuarryTrack.AXIS, Direction.Axis.Z));
    }
    var target = r.q.relative(1, 2, r.q.getBlockPos().getY());
    Consumer<BreakBlockEvent> listener =
        e -> {
          if (e.getPos().equals(target)) e.setCanceled(true);
        };
    NeoForge.EVENT_BUS.addListener(listener);
    try {
      h.assertTrue(!r.q.assemble(r.p), "assembly cancelled");
      for (int i = 1; i <= 3; i++)
        h.assertTrue(
            h.getLevel()
                .getBlockState(r.q.relative(1, i, r.q.getBlockPos().getY()))
                .is(QuarryRegistry.BEAM.get()),
            "all paid beams remain");
      h.assertTrue(!r.q.assembled, "not assembled");
    } finally {
      NeoForge.EVENT_BUS.unregister(listener);
    }
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void layerRechecksNewlyFallenMaterialBeforeDescending(GameTestHelper h) {
    var q = rig(h, false).q;
    q.layerPending = true;
    int y = q.workY;
    h.getLevel().setBlockAndUpdate(q.workPos(0, 0), Blocks.SAND.defaultBlockState());
    q.running = true;
    q.tick();
    h.assertTrue(q.workY == y && !q.layerPending, "revisit remaining layer");
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void manualRestartResetsRefillLimit(GameTestHelper h) {
    var r = rig(h, false);
    var q = r.q;
    q.fluidPass = 3;
    q.layerPending = true;
    q.status = "inflow";
    layer(q, Blocks.STONE);
    h.assertTrue(q.start(r.p), "explicit restart");
    q.tick();
    h.assertTrue(
        q.running && q.fluidPass == 1 && !q.layerPending,
        "new refill budget after player intervention");
    h.succeed();
  }

  @GameTest(template = ROOM, timeoutTicks = 200)
  public static void realHoppersSupplyTntAndDrainOutput(GameTestHelper h) {
    var q = rig(h, false).q;
    put(q, TNT, ItemStack.EMPTY);
    put(q, OUTPUT, new ItemStack(Items.DIAMOND, 3));
    var above = q.getBlockPos().above();
    var below = q.getBlockPos().below();
    h.getLevel().setBlockAndUpdate(above, Blocks.HOPPER.defaultBlockState());
    h.getLevel().setBlockAndUpdate(below, Blocks.HOPPER.defaultBlockState());
    var top =
        (net.minecraft.world.level.block.entity.HopperBlockEntity)
            h.getLevel().getBlockEntity(above);
    var bottom =
        (net.minecraft.world.level.block.entity.HopperBlockEntity)
            h.getLevel().getBlockEntity(below);
    top.setItem(0, new ItemStack(Items.TNT, 4));
    h.succeedWhen(
        () -> {
          h.assertValueEqual(q.storage.stack(TNT).getCount(), 4, "TNT inserted by real hopper");
          h.assertValueEqual(count(q, Items.DIAMOND), 0, "output drained");
          h.assertValueEqual(bottom.getItem(0).getCount(), 3, "diamonds received");
        });
  }


  @GameTest(template = ROOM)
  public static void flowingWaterLevelCanChangeDuringTheBreakCallbacks(GameTestHelper h) {
    var q = rig(h, false).q;
    var level = h.getLevel();
    var water = q.workPos(1, 1);
    var stone = water.east();
    put(q, WATER, new ItemStack(Infrastructure.BORING_WATER.get()));
    level.setBlock(water, Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 2), 2 | 16);
    level.setBlock(stone, Blocks.STONE.defaultBlockState(), 2 | 16);
    Consumer<BreakBlockEvent> listener = event -> {
      if (event.getPos().equals(stone))
        level.setBlock(water, Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 4), 2 | 16);
    };
    NeoForge.EVENT_BUS.addListener(listener);
    try {
      h.assertTrue(work(q), q.status);
      h.assertTrue(level.getBlockState(water).isAir() && level.getBlockState(stone).isAir(),
          "both targets cleared despite same-water flow level update");
      h.assertTrue(q.energy == 65536 - 256 - 128 && q.credits == 63, "one fluid fee and one stone");
    } finally {
      NeoForge.EVENT_BUS.unregister(listener);
    }
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void sealsAnOpenGalleryBeforeWaterReachesTheWorkingFace(GameTestHelper h) {
    var q = rig(h, false).q;
    var level = h.getLevel();
    layer(q, Blocks.STONE);
    q.stopY = q.workY;
    q.liningEnabled = true;
    put(q, LINING, new ItemStack(Items.GLASS, 8));
    BlockPos wall = q.workPos(-1, 1);
    for (int distance = 0; distance <= 3; distance++) {
      var passage = wall.west(distance);
      for (var side : new Direction[] {Direction.NORTH, Direction.SOUTH, Direction.DOWN, Direction.UP})
        level.setBlock(passage.relative(side), Blocks.STONE.defaultBlockState(), 2 | 16);
    }
    var source = wall.west(3);
    level.setBlock(source.west(), Blocks.STONE.defaultBlockState(), 2 | 16);
    level.setBlock(source, Blocks.WATER.defaultBlockState(), 2 | 16);
    h.assertTrue(level.getBlockState(wall).isAir(), "inlet initially dry");
    h.assertTrue(work(q), q.status);
    h.assertTrue(level.getBlockState(wall).is(Blocks.GLASS) && level.getBlockState(source).is(Blocks.WATER)
        && level.getBlockState(q.workPos(0, 1)).isAir(), "seal before opening cut and keep exterior water");
    h.assertValueEqual(q.storage.stack(LINING).getCount(), 7, "one new wall");
    h.succeed();
  }

  @GameTest(template = ROOM, timeoutTicks = 220)
  public static void railCanDrainWaterInHeadClearanceAndFinishWithoutAnOperator(GameTestHelper h) {
    var r = rail(h, 3, 3);
    var q = r.q;
    var level = h.getLevel();
    q.stopY = q.workY - 1;
    put(q, WATER, new ItemStack(Infrastructure.BORING_WATER.get()));
    layer(q, Blocks.STONE);
    var inside = q.workPos(1, 1);
    level.setBlock(inside.above(), Blocks.WATER.defaultBlockState(), 2 | 16);
    level.setBlock(inside.below(), Blocks.GOLD_ORE.defaultBlockState(), 2 | 16);
    h.assertTrue(q.start(r.p), "start from menu and leave it running");
    h.succeedWhen(() -> {
      h.assertTrue(q.status.equals("complete") && !q.running, "expected completion: " + q.status);
      h.assertTrue(level.getBlockState(inside.above()).isAir() && level.getBlockState(inside).isAir()
          && level.getBlockState(inside.below()).isAir(), "head water and two excavation levels cleared");
      h.assertTrue(count(q, Items.COBBLESTONE) == 9 && count(q, Items.RAW_GOLD) == 1,
          "normal mining resumed below the water");
    });
  }

  @GameTest(template = ROOM)
  public static void deepRefillPumpsInBatchesAndKeepsTheWorkCursorAndPendingDrops(GameTestHelper h) {
    var r = rig(h, false);
    var q = r.q;
    var level = h.getLevel();
    q.workY = q.getBlockPos().getY() - 5;
    q.stopY = q.workY;
    var ore = q.workPos(1, 1);
    var diamondOre = Blocks.DIAMOND_ORE.defaultBlockState();
    level.setBlock(ore, diamondOre, 2 | 16);
    q.lootCache.put(ore, new QuarryWork.Loot(diamondOre, java.util.List.of(new ItemStack(Items.DIAMOND))));
    put(q, WATER, new ItemStack(Infrastructure.BORING_WATER.get()));
    for (int y = 1; y <= 4; y++)
      for (int x = 0; x < 3; x++)
        for (int z = 0; z < 3; z++)
          level.setBlock(q.workPos(x, z).above(y), Blocks.WATER.defaultBlockState(), 2 | 16);
    h.assertTrue(q.start(r.p), "begin below the flooded floors");
    q.timer = InfrastructureConfig.quarry.interval.get() - 1;
    q.tick();
    h.assertTrue(q.workY == q.stopY && !q.layerPending && q.credits == 0
        && q.lootCache.containsKey(ore) && level.getBlockState(ore).is(Blocks.DIAMOND_ORE),
        "first pump-only batch leaves depth, terrain and cached drops ready for the original cut");
    h.assertTrue(q.energy == 65536 - 27 * 256, "first batch pays for 27 water cells");
    q.timer = InfrastructureConfig.quarry.interval.get() - 1;
    q.tick();
    q.tick();
    h.assertTrue(q.status.equals("complete") && count(q, Items.DIAMOND) == 1 && q.credits == 63
        && q.energy == 65536 - 36 * 256 - 128, "complete cut after paying for only the remaining nine water cells and ore");
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void supplyMenuAndSaveKeepTheOriginalSlotAndAllReserveSlots(GameTestHelper h) {
    var r = rig(h, false);
    var q = r.q;
    put(q, LINING, new ItemStack(Items.GLASS, 64));
    put(q, TNT, new ItemStack(Items.TNT, 64));
    var menu = new QuarryMenu(1, r.p.getInventory(), q.getBlockPos(), q);
    h.assertTrue(!menu.getSlot(LINING).isActive() && menu.clickMenuButton(r.p, 12),
        "supplies have their own tab");
    h.assertTrue(menu.getSlot(TNT_RESERVE).isActive() && !menu.getSlot(OUTPUT).isActive(),
        "supply slots and products are separated");
    var handoff = menu.getSlot(QuarryMenu.PLAYER_START);
    handoff.setByPlayer(new ItemStack(Items.GLASS, 64));
    h.assertTrue(!menu.quickMoveStack(r.p, QuarryMenu.PLAYER_START).isEmpty(), "shift-click building blocks");
    handoff.setByPlayer(new ItemStack(Items.TNT, 64));
    h.assertTrue(!menu.quickMoveStack(r.p, QuarryMenu.PLAYER_START).isEmpty(), "shift-click TNT");
    var data = q.saveWithoutMetadata(h.getLevel().registryAccess());
    var restored = new QuarryEntity(q.getBlockPos(), q.getBlockState());
    restored.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, h.getLevel().registryAccess(), data));
    h.assertTrue(restored.storage.stack(LINING).is(Items.GLASS)
        && restored.storage.stack(LINING + 1).getCount() == 64
        && restored.storage.stack(TNT_RESERVE).getCount() == 64, "old and new slot IDs survive reload");
    h.succeed();
  }

  @GameTest(template = ROOM, timeoutTicks = 220)
  public static void topAndSideHoppersFillSeparateReservesAndBottomKeepsSupplies(GameTestHelper h) {
    var q = rig(h, false).q;
    put(q, TNT, new ItemStack(Items.TNT, 64));
    put(q, LINING, new ItemStack(Items.GLASS, 64));
    var pos = q.getBlockPos();
    var level = h.getLevel();
    var hopper = Blocks.HOPPER.defaultBlockState();
    level.setBlockAndUpdate(pos.above(), hopper);
    level.setBlockAndUpdate(pos.east(), hopper.setValue(HopperBlock.FACING, Direction.WEST));
    level.setBlockAndUpdate(pos.below(), hopper);
    var top = (net.minecraft.world.level.block.entity.HopperBlockEntity) level.getBlockEntity(pos.above());
    var side = (net.minecraft.world.level.block.entity.HopperBlockEntity) level.getBlockEntity(pos.east());
    var below = (net.minecraft.world.level.block.entity.HopperBlockEntity) level.getBlockEntity(pos.below());
    top.setItem(0, new ItemStack(Items.TNT, 4));
    side.setItem(0, new ItemStack(Items.GLASS, 4));
    side.setItem(1, new ItemStack(Items.SAND, 3));
    h.succeedWhen(() -> {
      h.assertValueEqual(q.storage.stack(TNT_RESERVE).getCount(), 4, "top TNT joins reserve");
      h.assertValueEqual(q.storage.stack(LINING + 1).getCount(), 4, "side glass joins reserve");
      h.assertTrue(below.isEmpty() && side.getItem(1).getCount() == 3, "bottom cannot pull supplies, and sand stays out");
    });
  }

  @GameTest(template = ROOM)
  public static void menuPresetsAndCustomSamplesDiscardOnlyFutureMatchingDrops(GameTestHelper h) {
    var r = rig(h, false);
    var q = r.q;
    var level = h.getLevel();
    var menu = new QuarryMenu(1, r.p.getInventory(), q.getBlockPos(), q);
    h.assertTrue(!menu.clickMenuButton(r.p, 7) && menu.clickMenuButton(r.p, 11),
        "common samples are set on the output tab");
    h.assertTrue(menu.clickMenuButton(r.p, 7) && menu.clickMenuButton(r.p, 8) && q.discardEnabled,
        "both presets enable filtration with one click each");
    menu.setCarried(new ItemStack(Items.ANDESITE, 12));
    menu.clicked(SIZE + 2, 0, net.minecraft.world.inventory.ContainerInput.PICKUP, r.p);
    h.assertTrue(menu.getCarried().getCount() == 12, "the custom sample costs no material");
    put(q, OUTPUT, new ItemStack(Items.COBBLESTONE, 11));
    Block[] ores = {Blocks.STONE, Blocks.DEEPSLATE, Blocks.ANDESITE, Blocks.DIAMOND_ORE};
    for (int i = 0; i < ores.length; i++)
      level.setBlock(q.workPos(i % 3, i / 3), ores[i].defaultBlockState(), 2 | 16);
    h.assertTrue(work(q), q.status);
    h.assertTrue(count(q, Items.COBBLESTONE) == 11 && count(q, Items.COBBLED_DEEPSLATE) == 0
        && count(q, Items.ANDESITE) == 0 && count(q, Items.DIAMOND) == 1 && q.credits == 60,
        "existing cargo and wanted ores kept, filtered items still cost a blast");
    h.assertTrue(menu.clickMenuButton(r.p, 7), "toggle just cobblestone back to keep");
    level.setBlock(q.workPos(0, 0), Blocks.STONE.defaultBlockState(), 2 | 16);
    h.assertTrue(work(q) && count(q, Items.COBBLESTONE) == 12, "cobblestone collected again");
    h.assertTrue(q.discards(new ItemStack(Items.ANDESITE)), "custom sample retained");
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void bedrockGapsContinueBelowAndChargeOnlyStone(GameTestHelper h) {
    var r = rig(h, false); var q = r.q;
    layer(q, Blocks.STONE);
    var bedrock = q.workPos(1, 1);
    h.getLevel().setBlockAndUpdate(bedrock, Blocks.BEDROCK.defaultBlockState());
    h.getLevel().setBlockAndUpdate(bedrock.below(), Blocks.DIAMOND_ORE.defaultBlockState());
    q.stopY = q.workY - 1;
    q.running = true;
    for (int i = 0; i < 100; i++) q.tick();
    h.assertTrue(q.status.equals("complete"), "passed bedrock layer: " + q.status);
    h.assertTrue(h.getLevel().getBlockState(bedrock).is(Blocks.BEDROCK), "bedrock preserved");
    h.assertTrue(h.getLevel().getBlockState(bedrock.below()).isAir(), "ore below bedrock cleared");
    h.assertTrue(count(q, Items.COBBLESTONE) == 8 && count(q, Items.DIAMOND) == 1, "all recoverable drops");
    h.assertTrue(q.credits == 55 && q.energy == 65536 - 9 * 128, "bedrock costs nothing");
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void solidBedrockLayerDoesNotPreventDeeperMining(GameTestHelper h) {
    var q = rig(h, false).q;
    layer(q, Blocks.BEDROCK);
    var below = q.workPos(0, 0).below();
    h.getLevel().setBlockAndUpdate(below, Blocks.STONE.defaultBlockState());
    q.stopY = q.workY - 1; q.running = true;
    for (int i = 0; i < 100; i++) q.tick();
    h.assertTrue(q.status.equals("complete") && h.getLevel().getBlockState(below).isAir(), "descend past complete bedrock layer");
    h.assertTrue(count(q, Items.COBBLESTONE) == 1 && q.credits == 63, "only stone charged");
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void railBedrockGapsFinishAllCells(GameTestHelper h) {
    var q = rail(h, 6, 3).q;
    layer(q, Blocks.STONE);
    var bedrock = q.workPos(4, 1);
    h.getLevel().setBlockAndUpdate(bedrock, Blocks.BEDROCK.defaultBlockState());
    h.getLevel().setBlockAndUpdate(bedrock.below(), Blocks.DIAMOND_ORE.defaultBlockState());
    q.stopY = q.workY - 1; q.running = true;
    for (int i = 0; i < 500; i++) q.tick();
    h.assertTrue(q.status.equals("complete") && count(q, Items.COBBLESTONE) == 17 && count(q, Items.DIAMOND) == 1, "all rail cells clear through bedrock");
    h.assertTrue(h.getLevel().getBlockState(bedrock).is(Blocks.BEDROCK), "preserved");
    h.succeed();
  }

  static net.minecraft.world.level.block.entity.ChestBlockEntity outputChest(QuarryEntity q, Direction side) {
    var p = q.getBlockPos().relative(side);
    q.getLevel().setBlockAndUpdate(p, Blocks.CHEST.defaultBlockState());
    return (net.minecraft.world.level.block.entity.ChestBlockEntity)q.getLevel().getBlockEntity(p);
  }

  @GameTest(template = ROOM)
  public static void automaticOutputHandlesPartialCapacityWithoutLoss(GameTestHelper h) {
    var q = rig(h, false).q;
    var chest = outputChest(q, Direction.EAST);
    for (int i = 0; i < 27; i++) chest.setItem(i, new ItemStack(Items.COBBLESTONE, 64));
    chest.setItem(0, new ItemStack(Items.COBBLESTONE, 60));
    put(q, OUTPUT, new ItemStack(Items.COBBLESTONE, 64));
    q.outputSide = Direction.EAST.ordinal() + 1;
    q.outputProducts();
    h.assertTrue(chest.getItem(0).getCount() == 64 && count(q, Items.COBBLESTONE) == 60, "only four moved");
    q.outputProducts();
    h.assertTrue(count(q, Items.COBBLESTONE) == 60, "blocked output keeps remainder");
    chest.setItem(1, ItemStack.EMPTY); q.outputProducts();
    h.assertTrue(chest.getItem(1).getCount() == 60 && count(q, Items.COBBLESTONE) == 0, "resumes without loss");
    h.assertTrue(q.energy == 65536, "output has no mining cost");
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void automaticOutputDisabledOrMissingTargetKeepsInventory(GameTestHelper h) {
    var q = rig(h, false).q;
    var chest = outputChest(q, Direction.EAST);
    put(q, OUTPUT, new ItemStack(Items.DIAMOND, 9));
    q.outputProducts();
    h.assertTrue(count(q, Items.DIAMOND) == 9 && chest.isEmpty(), "off by default");
    q.outputSide = Direction.WEST.ordinal() + 1; q.outputProducts();
    h.assertTrue(count(q, Items.DIAMOND) == 9, "wrong side retains products");
    q.outputSide = Direction.EAST.ordinal() + 1; q.outputProducts();
    h.assertTrue(count(q, Items.DIAMOND) == 0 && chest.getItem(0).getCount() == 9, "selected side only");
    h.assertTrue(q.storage.stack(TNT).getCount() == 16, "only products output");
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void automaticOutputUsesContainerSidedRules(GameTestHelper h) {
    var q = rig(h, false).q;
    var p = q.getBlockPos().east();
    h.getLevel().setBlockAndUpdate(p, Blocks.FURNACE.defaultBlockState());
    var furnace = (net.minecraft.world.level.block.entity.FurnaceBlockEntity)h.getLevel().getBlockEntity(p);
    put(q, OUTPUT, new ItemStack(Items.IRON_ORE, 8));
    put(q, OUTPUT + 1, new ItemStack(Items.COAL, 8));
    q.outputSide = Direction.EAST.ordinal() + 1; q.outputProducts();
    h.assertTrue(count(q, Items.IRON_ORE) == 8 && count(q, Items.COAL) == 0, "side accepts fuel only");
    h.assertTrue(furnace.getItem(1).getCount() == 8, "fuel correctly delivered");
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void discardIsOptInMatchesComponentsAndStillPays(GameTestHelper h) {
    var q = rig(h, false).q;
    q.setDiscardSample(0, new ItemStack(Items.COBBLESTONE, 64));
    layer(q, Blocks.STONE);
    h.assertTrue(work(q) && count(q, Items.COBBLESTONE) == 9, "samples inactive until enabled");
    q.discardEnabled = true; layer(q, Blocks.STONE);
    h.getLevel().setBlockAndUpdate(q.workPos(1,1), Blocks.DIAMOND_ORE.defaultBlockState());
    h.assertTrue(work(q), "discard batch");
    h.assertTrue(count(q, Items.COBBLESTONE) == 9 && count(q, Items.DIAMOND) == 1, "existing products retained and mineral collected");
    h.assertTrue(q.energy == 65536 - 18 * 128 && q.credits == 46, "discard pays full mining costs");
    var named = new ItemStack(Items.COBBLESTONE);
    named.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("keep me"));
    h.assertTrue(!q.discards(named), "components are not ignored");
    h.assertTrue(q.discardSample(0).getCount() == 1, "sample count normalized");
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void discardedWasteCanMineWithFullBufferButOreStillWaits(GameTestHelper h) {
    var q = rig(h, false).q;
    for (int i = OUTPUT; i < LINING; i++) put(q, i, new ItemStack(Items.DIRT, 64));
    q.setDiscardSample(0, new ItemStack(Items.COBBLESTONE)); q.discardEnabled = true;
    layer(q, Blocks.STONE); h.assertTrue(work(q), "all unwanted drops need no buffer");
    layer(q, Blocks.STONE); var ore = q.workPos(1,1);
    h.getLevel().setBlockAndUpdate(ore, Blocks.DIAMOND_ORE.defaultBlockState());
    double before = q.energy; int credits = q.credits;
    h.assertTrue(!work(q) && q.status.equals("cargo"), "valuable drop still blocked");
    h.assertTrue(q.energy == before && q.credits == credits && h.getLevel().getBlockState(ore).is(Blocks.DIAMOND_ORE), "whole batch waits without payment");
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void sampleClicksNeverConsumeOrCreateItemsAndHiddenSlotsRejectInput(GameTestHelper h) {
    var r = rig(h, false); var q = r.q;
    var m = new QuarryMenu(7, r.p.getInventory(), q.getBlockPos(), q);
    h.assertTrue(!m.slots.get(CORE).isActive(), "solo hides miner slot");
    h.assertTrue(m.clickMenuButton(r.p, 11), "output page");
    m.setCarried(new ItemStack(Items.COBBLESTONE, 32));
    m.clicked(SIZE, 0, net.minecraft.world.inventory.ContainerInput.PICKUP, r.p);
    h.assertTrue(m.getCarried().getCount() == 32 && q.discardSample(0).getCount() == 1, "copy only");
    m.clicked(TNT, 0, net.minecraft.world.inventory.ContainerInput.PICKUP, r.p);
    h.assertTrue(m.getCarried().getCount() == 32 && q.storage.stack(TNT).getCount() == 16, "hidden work slot blocked");
    m.setCarried(ItemStack.EMPTY);
    for (var input : net.minecraft.world.inventory.ContainerInput.values())
      if (input != net.minecraft.world.inventory.ContainerInput.PICKUP) m.clicked(SIZE, 0, input, r.p);
    h.assertTrue(m.getCarried().isEmpty() && q.discardSample(0).getCount() == 1, "no gesture extracts phantom");
    m.clicked(SIZE, 1, net.minecraft.world.inventory.ContainerInput.PICKUP, r.p);
    h.assertTrue(q.discardSample(0).isEmpty(), "right click clears");
    m.clickMenuButton(r.p, 10);
    m.setCarried(new ItemStack(Items.DIAMOND));
    m.clicked(SIZE, 0, net.minecraft.world.inventory.ContainerInput.PICKUP, r.p);
    h.assertTrue(q.discardSample(0).isEmpty(), "hidden samples reject input");
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void outputAndSamplesPersistWithSafeOldSaveDefaults(GameTestHelper h) {
    var q = rig(h, false).q;
    q.outputSide = Direction.NORTH.ordinal() + 1; q.discardEnabled = true;
    q.setDiscardSample(3, new ItemStack(Items.COBBLESTONE));
    put(q, OUTPUT, new ItemStack(Items.DIAMOND, 17));
    var tag = q.saveWithoutMetadata(h.getLevel().registryAccess());
    var copy = new QuarryEntity(q.getBlockPos(), q.getBlockState());
    copy.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, h.getLevel().registryAccess(), tag));
    h.assertTrue(copy.outputSide == q.outputSide && copy.discardEnabled && copy.discardSample(3).is(Items.COBBLESTONE) && count(copy, Items.DIAMOND) == 17, "settings and products restored");
    tag.remove("OutputSide"); tag.remove("DiscardEnabled"); tag.remove("DiscardSample3");
    copy.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, h.getLevel().registryAccess(), tag));
    h.assertTrue(copy.outputSide == 0 && !copy.discardEnabled && copy.discardSample(3).isEmpty(), "old save opts out");
    h.succeed();
  }

}
