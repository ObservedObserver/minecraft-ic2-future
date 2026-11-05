package ic2.core.gametest;

import static ic2.core.entity.boring.BoringParts.*;

import ic2.api.item.ElectricItem;
import ic2.compat.GameTest;
import ic2.core.entity.boring.*;
import ic2.core.ref.*;
import java.util.function.Consumer;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;

public final class BoringMachineGameTests {
  private static final String ROOM = "gametest/boring16x10x16";

  private record Rig(BoringMachineEntity m, ServerPlayer p) {}

  private static Rig rig(GameTestHelper h, int size) {
    for (int x = 0; x < 16; x++)
      for (int z = 0; z < 16; z++) {
        h.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
        for (int y = 2; y < 10; y++) h.setBlock(new BlockPos(x, y, z), Blocks.AIR);
      }
    var p = h.makeMockServerPlayerInLevel();
    p.setGameMode(GameType.SURVIVAL);
    p.setPos(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(1, 2, 1))));
    var m = new BoringMachineEntity(Ic2Entities.BORING_MACHINE, h.getLevel());
    m.place(h.absolutePos(new BlockPos(8, 2, 10)), Direction.NORTH, p.getUUID());
    m.inventory.setItem(
        HEAD,
        new ItemStack(
            size == 3
                ? Ic2Items.BORING_HEAD_3
                : size == 4 ? Ic2Items.BORING_HEAD_4 : Ic2Items.BORING_HEAD_5));
    m.inventory.setItem(BATTERY, new ItemStack(Ic2Items.ENERGY_CRYSTAL));
    m.inventory.setItem(DRILL, new ItemStack(Ic2Items.DIAMOND_DRILL));
    m.inventory.setItem(REAR, new ItemStack(Ic2Items.BORING_CARGO));
    m.energy = 65536;
    h.getLevel().addFreshEntity(m);
    p.startRiding(m);
    return new Rig(m, p);
  }

  private static void layer(Rig r, Block block, int d) {
    int n = r.m.headSize(), lo = -(n - 1) / 2;
    for (int x = lo; x < lo + n; x++)
      for (int y = 0; y < n; y++)
        r.m.level().setBlock(r.m.cell(x, y, d), block.defaultBlockState(), 2 | 16);
  }

  private static int count(BoringMachineEntity m, Item item) {
    int total = 0;
    for (int i = CARGO; i < SIZE; i++)
      if (m.inventory.getItem(i).is(item)) total += m.inventory.getItem(i).getCount();
    return total;
  }

  private static void assertMine(GameTestHelper h, int n) {
    var r = rig(h, n);
    layer(r, Blocks.STONE, 3);
    var start = r.m.anchor();
    h.assertTrue(BoringWork.advance(r.m, r.p), "advance: " + r.m.status());
    h.assertTrue(r.m.anchor().equals(start.north()), "exactly one world block");
    h.assertValueEqual(count(r.m, Items.COBBLESTONE), n * n, "exact head area drops");
    h.assertTrue(
        r.m.shapes(r.m.anchor(), n, Direction.NORTH).get(1).getXsize() == n,
        "physical shield width");
    h.assertTrue(
        r.m.shapes(r.m.anchor(), n, Direction.NORTH).get(1).getYsize() == n,
        "physical shield height");
    h.assertTrue(
        r.m.shapes(r.m.anchor(), n, Direction.NORTH).getFirst().getXsize() == 3,
        "body width unchanged");
    r.p.stopRiding();
    r.m.discard();
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void headThreeCutsNineAndKeepsBody(GameTestHelper h) {
    assertMine(h, 3);
  }

  @GameTest(template = ROOM)
  public static void headFourCutsSixteenOnIntegerGrid(GameTestHelper h) {
    assertMine(h, 4);
  }

  @GameTest(template = ROOM)
  public static void headFiveCutsTwentyFiveAndKeepsBody(GameTestHelper h) {
    assertMine(h, 5);
  }

  @GameTest(template = ROOM)
  public static void emptyEnergyChangesNothing(GameTestHelper h) {
    var r = rig(h, 3);
    layer(r, Blocks.STONE, 3);
    r.m.energy = 0;
    var before = r.m.anchor();
    h.assertTrue(!BoringWork.advance(r.m, r.p), "must wait");
    h.assertTrue(r.m.anchor().equals(before), "no movement");
    h.assertTrue(h.getLevel().getBlockState(r.m.cell(0, 0, 3)).is(Blocks.STONE), "no excavation");
    r.m.discard();
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void fullCargoChangesNothing(GameTestHelper h) {
    var r = rig(h, 3);
    layer(r, Blocks.DIAMOND_ORE, 3);
    for (int i = CARGO; i < SIZE; i++) r.m.inventory.setItem(i, new ItemStack(Items.DIRT, 64));
    double eu = r.m.energy;
    h.assertTrue(!BoringWork.advance(r.m, r.p), "full cargo");
    h.assertTrue(r.m.energy == eu, "no energy spent");
    h.assertTrue(
        h.getLevel().getBlockState(r.m.cell(0, 0, 3)).is(Blocks.DIAMOND_ORE), "ore retained");
    r.m.discard();
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void containersAndBedrockStopWholeStep(GameTestHelper h) {
    var r = rig(h, 3);
    layer(r, Blocks.STONE, 3);
    var p = r.m.cell(1, 1, 3);
    h.getLevel().setBlockAndUpdate(p, Blocks.CHEST.defaultBlockState());
    h.assertTrue(!BoringWork.advance(r.m, r.p), "container rejected");
    h.assertTrue(
        h.getLevel().getBlockState(r.m.cell(-1, 0, 3)).is(Blocks.STONE), "no partial digging");
    h.getLevel().setBlockAndUpdate(p, Blocks.BEDROCK.defaultBlockState());
    h.assertTrue(!BoringWork.advance(r.m, r.p), "bedrock rejected");
    r.m.discard();
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void breakProtectionCancelsWholeStep(GameTestHelper h) {
    var r = rig(h, 3);
    layer(r, Blocks.STONE, 3);
    var target = r.m.cell(0, 0, 3);
    Consumer<BreakBlockEvent> listener =
        e -> {
          if (e.getPos().equals(target)) e.setCanceled(true);
        };
    NeoForge.EVENT_BUS.addListener(listener);
    try {
      h.assertTrue(!BoringWork.advance(r.m, r.p), "cancelled event");
      h.assertTrue(h.getLevel().getBlockState(target).is(Blocks.STONE), "protected terrain intact");
      h.assertTrue(r.m.energy == 65536, "no cost");
    } finally {
      NeoForge.EVENT_BUS.unregister(listener);
      r.m.discard();
    }
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void iridiumSilkModeUsesInstalledTool(GameTestHelper h) {
    var r = rig(h, 3);
    var drill = new ItemStack(Ic2Items.IRIDIUM_DRILL);
    drill.enchant(
        h.getLevel()
            .registryAccess()
            .lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(Enchantments.SILK_TOUCH),
        1);
    r.m.inventory.setItem(DRILL, drill);
    layer(r, Blocks.DIAMOND_ORE, 3);
    h.assertTrue(BoringWork.advance(r.m, r.p), "mine silk");
    h.assertValueEqual(count(r.m, Items.DIAMOND_ORE), 9, "silk ore");
    h.assertValueEqual(count(r.m, Items.DIAMOND), 0, "no duplicate fortune");
    h.assertTrue(ElectricItem.manager.getCharge(drill) == 0, "drill charge not double spent");
    r.m.discard();
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void inputLeaseAndDismountStopMovement(GameTestHelper h) {
    var r = rig(h, 3);
    layer(r, Blocks.STONE, 3);
    layer(r, Blocks.STONE, 4);
    var start = r.m.anchor();
    r.m.input(r.p, 1);
    r.m.tick();
    h.assertTrue(r.m.anchor().equals(start.north()), "input drives");
    for (int i = 0; i < 90; i++) r.m.tick();
    h.assertTrue(r.m.anchor().equals(start.north()), "expired input cannot drive again");
    r.p.stopRiding();
    r.m.input(r.p, 1);
    r.m.tick();
    h.assertTrue(r.m.anchor().equals(start.north()), "dismounted driver ignored");
    r.m.discard();
    h.succeed();
  }

  private static void starterTunnel(Rig r) {
    int n = r.m.headSize(), lo = -(n - 1) / 2;
    for (int d = -1; d <= 2; d++)
      for (int x = lo - 1; x <= lo + n; x++)
        for (int y = -1; y <= n; y++)
          if (x == lo - 1 || x == lo + n || y == -1 || y == n)
            r.m.level().setBlock(r.m.cell(x, y, d), Blocks.STONE.defaultBlockState(), 2 | 16);
  }

  private static void environmental(Rig r) {
    starterTunnel(r);
    r.m.inventory.setItem(WATER, new ItemStack(Ic2Items.BORING_WATER));
    r.m.inventory.setItem(COOLING, new ItemStack(Ic2Items.BORING_COOLING));
    r.m.inventory.setItem(LINING, new ItemStack(Ic2Items.BORING_LINING));
    r.m.inventory.setItem(MATERIAL, new ItemStack(Items.STONE_BRICKS, 64));
  }

  @GameTest(template = ROOM)
  public static void waterWithoutModulesLeavesWorldIntact(GameTestHelper h) {
    var r = rig(h, 3);
    layer(r, Blocks.WATER, 3);
    h.assertTrue(!BoringWork.advance(r.m, r.p), "no modules");
    h.assertTrue(h.getLevel().getBlockState(r.m.cell(0, 0, 3)).is(Blocks.WATER), "water retained");
    r.m.discard();
    h.succeed();
  }

  @GameTest(template = ROOM, timeoutTicks = 100)
  public static void seaStepStaysDryAfterFluidTicks(GameTestHelper h) {
    var r = rig(h, 3);
    environmental(r);
    int n = 3;
    for (int d = 3; d <= 5; d++)
      for (int x = -3; x <= 3; x++)
        for (int y = 0; y < 5; y++)
          h.getLevel().setBlock(r.m.cell(x, y, d), Blocks.WATER.defaultBlockState(), 2 | 16);
    var dry = r.m.cell(0, 1, 3);
    var cap = r.m.cell(0, 1, 4);
    h.assertTrue(BoringWork.advance(r.m, r.p), "water advance " + r.m.status());
    h.assertTrue(
        h.getLevel().getBlockState(cap).is(Blocks.STONE_BRICKS), "paid physical front seal");
    r.p.stopRiding();
    h.runAfterDelay(
        45,
        () -> {
          h.assertTrue(
              h.getLevel().getFluidState(dry).isEmpty(), "dry after 45 ticks and dismount");
          h.assertTrue(
              h.getLevel().getBlockState(cap).is(Blocks.STONE_BRICKS), "seal persists stopped");
          r.m.discard();
          h.succeed();
        });
  }

  @GameTest(template = ROOM, timeoutTicks = 100)
  public static void dryForwardCavityAlsoGetsFrontSeal(GameTestHelper h) {
    var r = rig(h, 3);
    environmental(r);
    layer(r, Blocks.STONE, 3);
    var cap = r.m.cell(0, 1, 4);
    var dry = r.m.cell(0, 1, 3);
    h.getLevel().setBlock(r.m.cell(2, 1, 4), Blocks.WATER.defaultBlockState(), 2 | 16);
    h.assertTrue(BoringWork.advance(r.m, r.p), "seal dry cavity");
    h.getLevel()
        .scheduleTick(r.m.cell(2, 1, 3), net.minecraft.world.level.material.Fluids.WATER, 1);
    h.runAfterDelay(
        40,
        () -> {
          h.assertTrue(
              h.getLevel().getBlockState(cap).is(Blocks.STONE_BRICKS), "future inflow blocked");
          h.assertTrue(h.getLevel().getFluidState(dry).isEmpty(), "stays dry");
          r.m.discard();
          h.succeed();
        });
  }

  @GameTest(template = ROOM)
  public static void missingMaterialsDoesNotOpenSea(GameTestHelper h) {
    var r = rig(h, 3);
    environmental(r);
    r.m.inventory.setItem(MATERIAL, new ItemStack(Items.STONE_BRICKS, 1));
    layer(r, Blocks.WATER, 3);
    h.assertTrue(!BoringWork.advance(r.m, r.p), "missing material");
    h.assertTrue(
        h.getLevel().getBlockState(r.m.cell(0, 0, 3)).is(Blocks.WATER), "water not opened");
    h.assertValueEqual(r.m.inventory.getItem(MATERIAL).getCount(), 1, "no partial spend");
    r.m.discard();
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void lavaNeedsCorrectDrillAndProducesObsidian(GameTestHelper h) {
    var r = rig(h, 3);
    environmental(r);
    layer(r, Blocks.LAVA, 3);
    r.m.inventory.setItem(DRILL, new ItemStack(Ic2Items.DRILL));
    h.assertTrue(!BoringWork.advance(r.m, r.p), "basic drill cannot mine cooled source");
    r.m.inventory.setItem(DRILL, new ItemStack(Ic2Items.DIAMOND_DRILL));
    h.assertTrue(BoringWork.advance(r.m, r.p), "diamond drill handles source " + r.m.status());
    h.assertValueEqual(count(r.m, Items.OBSIDIAN), 9, "lava source conserves cooled product");
    r.m.discard();
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void nativeSaveLoadPreservesItemsEnergyAndStops(GameTestHelper h) {
    var r = rig(h, 4);
    environmental(r);
    r.m.energy = 12345.5;
    var battery = r.m.inventory.getItem(BATTERY);
    ElectricItem.manager.charge(battery, 4321, Integer.MAX_VALUE, true, false);
    r.m.input(r.p, 1);
    var out =
        TagValueOutput.createWithContext(ProblemReporter.DISCARDING, h.getLevel().registryAccess());
    r.m.save(out);
    var data = out.buildResult();
    r.p.stopRiding();
    r.m.discard();
    var restored = new BoringMachineEntity(Ic2Entities.BORING_MACHINE, h.getLevel());
    restored.load(
        TagValueInput.create(ProblemReporter.DISCARDING, h.getLevel().registryAccess(), data));
    h.assertTrue(restored.energy == 12345.5, "fractional buffer");
    h.assertTrue(
        ElectricItem.manager.getCharge(restored.inventory.getItem(BATTERY)) == 4321,
        "battery preserved");
    h.assertValueEqual(restored.headSize(), 4, "head persisted");
    h.assertTrue(restored.owns(r.p), "owner persisted");
    var pos = restored.position();
    restored.tick();
    h.assertTrue(
        restored.position().equals(pos) && restored.status().equals("idle"), "not resumed");
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void cargoModuleCannotBeRemovedWithOverflow(GameTestHelper h) {
    var r = rig(h, 3);
    r.p.stopRiding();
    r.m.inventory.setItem(30, new ItemStack(Items.DIAMOND));
    h.assertTrue(!r.m.canChange(REAR, ItemStack.EMPTY), "occupied extension cannot be hidden");
    r.m.inventory.setItem(30, ItemStack.EMPTY);
    h.assertTrue(r.m.canChange(REAR, ItemStack.EMPTY), "empty extension removable");
    r.m.discard();
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void actualPlayerInteractionBoardsAndOpensMenu(GameTestHelper h) {
    var r = rig(h, 3);
    r.p.stopRiding();
    r.p.setPos(r.m.position().add(0, 0, 2));
    r.p.interactOn(r.m, InteractionHand.MAIN_HAND, Vec3.ZERO);
    h.assertTrue(r.p.getVehicle() == r.m, "native interact boards");
    r.m.open(r.p);
    h.assertTrue(r.p.containerMenu instanceof BoringMenu, "native menu provider");
    h.assertTrue(!r.m.isVehicle(), "assembly requires parked exit");
    r.p.closeContainer();
    r.m.discard();
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void enclosedWaterPocketNeedsOnlyWaterModule(GameTestHelper h) {
    var r = rig(h, 3);
    starterTunnel(r);
    r.m.inventory.setItem(WATER, new ItemStack(Ic2Items.BORING_WATER));
    for (int x = -2; x <= 2; x++)
      for (int y = -1; y <= 3; y++)
        h.getLevel().setBlock(r.m.cell(x, y, 3), Blocks.STONE.defaultBlockState(), 2 | 16);
    layer(r, Blocks.STONE, 4);
    var target = r.m.cell(0, 1, 3);
    h.getLevel().setBlock(target, Blocks.WATER.defaultBlockState(), 2 | 16);
    h.assertTrue(BoringWork.advance(r.m, r.p), "naturally enclosed water: " + r.m.status());
    h.assertTrue(h.getLevel().getFluidState(target).isEmpty(), "water removed");
    r.m.discard();
    h.succeed();
  }

  @GameTest(template = ROOM, timeoutTicks = 100)
  public static void gravelAboveExcavationFallsNormally(GameTestHelper h) {
    var r = rig(h, 3);
    layer(r, Blocks.STONE, 3);
    var gravel = r.m.cell(0, 3, 3);
    h.getLevel().setBlock(gravel, Blocks.GRAVEL.defaultBlockState(), 2 | 16);
    h.assertTrue(BoringWork.advance(r.m, r.p), "dig support");
    r.p.stopRiding();
    h.runAfterDelay(
        30,
        () -> {
          h.assertTrue(
              !h.getLevel().getBlockState(gravel).is(Blocks.GRAVEL),
              "normal shape update schedules falling");
          r.m.discard();
          h.succeed();
        });
  }

  @GameTest(template = ROOM)
  public static void supplyCanUseMatchingMaterialFromCargo(GameTestHelper h) {
    var r = rig(h, 5);
    environmental(r);
    r.m.inventory.setItem(MATERIAL, new ItemStack(Items.STONE_BRICKS, 1));
    r.m.inventory.setItem(9, new ItemStack(Items.STONE_BRICKS, 64));
    layer(r, Blocks.WATER, 3);
    h.assertTrue(BoringWork.advance(r.m, r.p), "cargo material supply: " + r.m.status());
    h.assertTrue(
        count(r.m, Items.STONE_BRICKS) + r.m.inventory.getItem(MATERIAL).getCount() < 65,
        "cargo materials consumed");
    r.m.discard();
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void batteryFeedsBufferOnlyUnderLiveControl(GameTestHelper h) {
    var r = rig(h, 3);
    r.m.energy = 0;
    var battery = r.m.inventory.getItem(BATTERY);
    ElectricItem.manager.charge(battery, 5000, Integer.MAX_VALUE, true, false);
    layer(r, Blocks.STONE, 3);
    r.m.tick();
    h.assertTrue(
        r.m.energy == 0 && ElectricItem.manager.getCharge(battery) == 5000,
        "idle consumes nothing");
    r.m.input(r.p, 1);
    r.m.tick();
    h.assertTrue(
        r.m.energy == 512 && ElectricItem.manager.getCharge(battery) == 4488,
        "tier three supplies 512 EU and waits for full step");
    r.m.input(r.p, 0);
    r.m.tick();
    h.assertTrue(r.m.energy == 512, "released key stops energy use");
    r.m.discard();
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void menuEnergyAtMaximumRemainsPositive(GameTestHelper h) {
    var r = rig(h, 3);
    r.p.stopRiding();
    var menu = new BoringMenu(7, r.p.getInventory(), r.m);
    h.assertValueEqual(menu.data.get(0), 4096, "16 EU units fit short packet");
    h.assertTrue((short) menu.data.get(0) * 16 == 65536, "wire round trip");
    r.m.discard();
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void dismantleRetainsBufferAndFuelInChassis(GameTestHelper h) {
    var r = rig(h, 3);
    r.p.stopRiding();
    r.p.setPos(r.m.position().add(0, 0, 3));
    r.p.setShiftKeyDown(true);
    r.m.energy = 12345.5;
    h.assertTrue(
        r.m.hurtServer(h.getLevel(), h.getLevel().damageSources().playerAttack(r.p), 1),
        "owner dismantles");
    var drops =
        h.getLevel()
            .getEntitiesOfClass(
                net.minecraft.world.entity.item.ItemEntity.class,
                r.m.getBoundingBox().inflate(3),
                e -> e.getItem().is(Ic2Items.BORING_MACHINE));
    h.assertValueEqual(drops.size(), 1, "one chassis");
    var restored = new BoringMachineEntity(Ic2Entities.BORING_MACHINE, h.getLevel());
    restored.restoreChassis(drops.getFirst().getItem());
    h.assertTrue(restored.energy == 12345.5, "buffer carried by chassis");
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void strangerCannotDriveConfigureOrDismantle(GameTestHelper h) {
    var r = rig(h, 3);
    var stranger = h.makeMockPlayer(GameType.SURVIVAL);
    var before = r.m.anchor();
    r.m.input(stranger, 1);
    r.m.tick();
    h.assertTrue(r.m.anchor().equals(before), "stranger input ignored");
    h.assertTrue(!r.m.editable(stranger), "no inventory access");
    h.assertTrue(
        !r.m.hurtServer(h.getLevel(), h.getLevel().damageSources().playerAttack(stranger), 1),
        "no dismantle");
    r.m.discard();
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void downshiftBlocksWhenNewHeadHitsRock(GameTestHelper h) {
    var r = rig(h, 3);
    r.p.stopRiding();
    h.getLevel().setBlock(r.m.cell(2, 2, 2), Blocks.STONE.defaultBlockState(), 2 | 16);
    h.assertTrue(
        !r.m.canChange(HEAD, new ItemStack(Ic2Items.BORING_HEAD_5)),
        "new head checks extended reach");
    r.m.discard();
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void fortuneCacheSurvivesReverseAndNativeSave(GameTestHelper h) {
    var r = rig(h, 3);
    r.m.inventory.setItem(DRILL, new ItemStack(Ic2Items.IRIDIUM_DRILL));
    layer(r, Blocks.DIAMOND_ORE, 3);
    for (int i = CARGO; i < SIZE; i++) r.m.inventory.setItem(i, new ItemStack(Items.DIRT, 64));
    h.assertTrue(!BoringWork.advance(r.m, r.p), "full cargo caches a roll");
    var out =
        TagValueOutput.createWithContext(ProblemReporter.DISCARDING, h.getLevel().registryAccess());
    r.m.save(out);
    var before = out.buildResult().getListOrEmpty("PendingLoot");
    h.assertTrue(!before.isEmpty(), "pending loot stored");
    r.m.input(r.p, -1);
    r.m.tick();
    var after =
        TagValueOutput.createWithContext(ProblemReporter.DISCARDING, h.getLevel().registryAccess());
    r.m.save(after);
    h.assertTrue(
        before.equals(after.buildResult().getListOrEmpty("PendingLoot")),
        "reverse does not reroll or clear pending drops");
    r.m.discard();
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void lowCeilingDismountDoesNotTeleportAboveRoof(GameTestHelper h) {
    var r = rig(h, 3);
    r.m.positionRider(r.p);
    var seat = r.p.position();
    for (int x = 2; x <= 14; x++)
      for (int z = 4; z <= 15; z++) {
        h.setBlock(new BlockPos(x, 5, z), Blocks.STONE);
        if (x < 7 || x > 9 || z < 8 || z > 11)
          for (int y = 2; y < 5; y++) h.setBlock(new BlockPos(x, y, z), Blocks.STONE);
      }
    var exit = r.m.getDismountLocationForPassenger(r.p);
    h.assertTrue(exit.y <= seat.y, "never teleport above low ceiling");
    h.assertTrue(h.getLevel().getFluidState(BlockPos.containing(exit)).isEmpty(), "no fluid exit");
    r.m.discard();
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void callbackCannotSpendOurMaterialsForFreeWalls(GameTestHelper h) {
    var r = rig(h, 3);
    environmental(r);
    layer(r, Blocks.WATER, 3);
    var start = r.m.anchor();
    Consumer<net.neoforged.neoforge.event.level.BlockEvent.EntityPlaceEvent> listener =
        e -> {
          if (e.getEntity() == r.p) r.m.inventory.setItem(MATERIAL, ItemStack.EMPTY);
        };
    NeoForge.EVENT_BUS.addListener(listener);
    try {
      h.assertTrue(!BoringWork.advance(r.m, r.p), "changed input rejected");
      h.assertTrue(r.m.anchor().equals(start), "no movement");
      h.assertTrue(
          h.getLevel().getBlockState(r.m.cell(0, 0, 3)).is(Blocks.WATER), "no free drainage");
    } finally {
      NeoForge.EVENT_BUS.unregister(listener);
      r.m.discard();
    }
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void callbackCannotRemoveRequiredFloorAfterPreflight(GameTestHelper h) {
    var r = rig(h, 3);
    layer(r, Blocks.STONE, 3);
    var floor = r.m.cell(0, -1, 1);
    Consumer<BreakBlockEvent> listener =
        e -> {
          if (e.getPlayer() == r.p)
            h.getLevel().setBlock(floor, Blocks.AIR.defaultBlockState(), 2 | 16);
        };
    NeoForge.EVENT_BUS.addListener(listener);
    try {
      h.assertTrue(!BoringWork.advance(r.m, r.p), "changed support rejected");
      h.assertTrue(
          h.getLevel().getBlockState(r.m.cell(0, 0, 3)).is(Blocks.STONE),
          "no digging after invalidation");
    } finally {
      NeoForge.EVENT_BUS.unregister(listener);
      r.m.discard();
    }
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void firstSeaEntryRejectsOpenRearJoint(GameTestHelper h) {
    var r = rig(h, 3);
    environmental(r);
    layer(r, Blocks.WATER, 3);
    var gap = r.m.cell(2, 1, 2);
    h.getLevel().setBlock(gap, Blocks.AIR.defaultBlockState(), 2 | 16);
    h.assertTrue(!BoringWork.advance(r.m, r.p), "open rear must stop");
    h.assertTrue(r.m.status().equals("rear_seal"), "specific rear seal reason");
    h.assertTrue(h.getLevel().getBlockState(r.m.cell(0, 0, 3)).is(Blocks.WATER), "front retained");
    r.m.discard();
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void continuousSeaStepsRefillSupplySelection(GameTestHelper h) {
    var r = rig(h, 3);
    environmental(r);
    r.m.inventory.setItem(MATERIAL, new ItemStack(Items.STONE_BRICKS, 14));
    r.m.inventory.setItem(9, new ItemStack(Items.STONE_BRICKS, 64));
    r.m.inventory.setItem(10, new ItemStack(Items.STONE_BRICKS, 64));
    for (int d = 3; d <= 8; d++)
      for (int x = -2; x <= 2; x++)
        for (int y = 0; y <= 3; y++)
          h.getLevel().setBlock(r.m.cell(x, y, d), Blocks.WATER.defaultBlockState(), 2 | 16);
    var start = r.m.anchor();
    for (int i = 0; i < 4; i++)
      h.assertTrue(BoringWork.advance(r.m, r.p), "continuous sea step " + i + ": " + r.m.status());
    h.assertTrue(r.m.anchor().equals(start.north(4)), "four consecutive sea steps");
    h.assertTrue(!r.m.inventory.getItem(MATERIAL).isEmpty(), "selection refilled");
    r.m.discard();
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void lootEvaluationCannotRestoreRemovedCargo(GameTestHelper h) throws Exception {
    var r = rig(h, 3);
    layer(r, Blocks.STONE, 3);
    r.m.inventory.setItem(CARGO, new ItemStack(Items.DIAMOND, 4));
    var field = BoringMachineEntity.class.getDeclaredField("lootCache");
    field.setAccessible(true);
    @SuppressWarnings("unchecked")
    var cache = (java.util.Map<BlockPos, BoringWork.Loot>) field.get(r.m);
    var drops =
        new java.util.AbstractList<ItemStack>() {
          public int size() {
            return 1;
          }

          public ItemStack get(int i) {
            r.m.inventory.setItem(CARGO, ItemStack.EMPTY);
            return new ItemStack(Items.COBBLESTONE);
          }
        };
    cache.put(
        r.m.cell(-1, 0, 3),
        new BoringWork.Loot(
            Blocks.STONE.defaultBlockState(), r.m.inventory.getItem(DRILL).copy(), drops));
    h.assertTrue(!BoringWork.advance(r.m, r.p), "loot callback invalidates commit");
    h.assertValueEqual(count(r.m, Items.DIAMOND), 0, "external removal never restored");
    h.assertTrue(
        h.getLevel().getBlockState(r.m.cell(-1, 0, 3)).is(Blocks.STONE), "terrain unchanged");
    r.m.discard();
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void callbackCannotPlaceBulkheadInsideEntity(GameTestHelper h) {
    var r = rig(h, 3);
    environmental(r);
    layer(r, Blocks.WATER, 3);
    var target = r.m.cell(0, 1, 4);
    var pig =
        net.minecraft.world.entity.EntityTypes.PIG.create(
            h.getLevel(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
    pig.setPos(Vec3.atBottomCenterOf(r.m.cell(5, 0, -1)));
    h.getLevel().addFreshEntity(pig);
    Consumer<net.neoforged.neoforge.event.level.BlockEvent.EntityPlaceEvent> listener =
        e -> {
          if (e.getEntity() == r.p) pig.setPos(Vec3.atBottomCenterOf(target));
        };
    NeoForge.EVENT_BUS.addListener(listener);
    try {
      h.assertTrue(!BoringWork.advance(r.m, r.p), "occupied cap rejects commit");
      h.assertTrue(h.getLevel().getBlockState(target).isAir(), "no suffocation block");
    } finally {
      NeoForge.EVENT_BUS.unregister(listener);
      pig.discard();
      r.m.discard();
    }
    h.succeed();
  }
}
