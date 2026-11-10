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
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

public final class QuarryGameTests {
  static final String ROOM = "gametest/boring16x10x16";

  record Rig(QuarryEntity q, ServerPlayer p) {}

  static Rig rig(GameTestHelper h, boolean controller) {
    for (int x = 0; x < 16; x++)
      for (int z = 0; z < 16; z++)
        for (int y = 2; y < 10; y++) h.setBlock(new BlockPos(x, y, z), Blocks.AIR);
    var pos = h.absolutePos(new BlockPos(7, 7, 11));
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
    for (int s = OUTPUT; s < SIZE; s++) {
      var stack = q.storage.stack(s);
      if (stack.is(i)) n += stack.getCount();
    }
    return n;
  }

  static Rig rail(GameTestHelper h, int w, int d) {
    var r = rig(h, true);
    for (int x = 1; x <= w; x++)
      h.getLevel()
          .setBlockAndUpdate(
              r.q.relative(x, 0, r.q.getBlockPos().getY()),
              QuarryRegistry.RAIL
                  .get()
                  .defaultBlockState()
                  .setValue(QuarryTrack.AXIS, r.q.right().getAxis()));
    for (int z = 1; z <= d; z++)
      h.getLevel()
          .setBlockAndUpdate(
              r.q.relative(1, z, r.q.getBlockPos().getY()),
              QuarryRegistry.BEAM
                  .get()
                  .defaultBlockState()
                  .setValue(QuarryTrack.AXIS, r.q.forward().getAxis()));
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
    for (int i = OUTPUT; i < SIZE; i++) put(q, i, new ItemStack(Items.DIRT, 64));
    h.assertTrue(!work(q) && q.status.equals("cargo"), "wait cargo");
    h.assertTrue(q.energy == 65536 && q.credits == 0 && q.lootCache.size() > 0, "cache no debit");
    put(q, OUTPUT, ItemStack.EMPTY);
    h.assertTrue(work(q), "retry after unloading");
    h.assertValueEqual(count(q, Items.DIAMOND), 9, "normal diamonds, no fortune");
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void waterRequiresExistingModuleAndNoTnt(GameTestHelper h) {
    var q = rig(h, false).q;
    layer(q, Blocks.WATER);
    h.assertTrue(!work(q) && q.status.equals("water"), "module needed");
    put(q, WATER, new ItemStack(Infrastructure.BORING_WATER.get()));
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
    h.assertTrue(!work(q) && q.status.equals("cooling"), "cooling needed");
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
  public static void chestAndBedrockPreventEntireBatch(GameTestHelper h) {
    var q = rig(h, false).q;
    layer(q, Blocks.STONE);
    var p = q.workPos(1, 1);
    h.getLevel().setBlockAndUpdate(p, Blocks.CHEST.defaultBlockState());
    h.assertTrue(!work(q), "container protected");
    h.getLevel().setBlockAndUpdate(p, Blocks.BEDROCK.defaultBlockState());
    h.assertTrue(!work(q), "bedrock protected");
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
                .setValue(QuarryTrack.AXIS, q.right().getAxis()));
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
    for (int i = OUTPUT; i < SIZE; i++) put(q, i, new ItemStack(Items.DIRT, 64));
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
  public static void movingHeadAdvancesFractionallyAndStopsForObstacle(GameTestHelper h) {
    var r = rail(h, 5, 4);
    var q = r.q;
    layer(q, Blocks.STONE);
    q.start(r.p);
    double x = q.headX;
    q.tick();
    h.assertTrue(q.headX > x && q.headX - x <= .125, "real server incremental position");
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
}
