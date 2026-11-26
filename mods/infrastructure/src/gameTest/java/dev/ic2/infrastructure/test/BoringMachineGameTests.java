package dev.ic2.infrastructure.test;

import static dev.ic2.infrastructure.boring.BoringParts.*;

import ic2.api.item.ElectricItem;
import ic2.compat.GameTest;
import dev.ic2.infrastructure.boring.*;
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

  record Rig(BoringMachineEntity m, ServerPlayer p) {}

  static Rig rig(GameTestHelper h, int size) {
    for (int x = 0; x < 16; x++)
      for (int z = 0; z < 16; z++) {
        h.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
        for (int y = 2; y < 10; y++) h.setBlock(new BlockPos(x, y, z), Blocks.AIR);
      }
    var p = h.makeMockServerPlayerInLevel();
    p.setGameMode(GameType.SURVIVAL);
    p.setPos(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(1, 2, 1))));
    var m = new BoringMachineEntity(dev.ic2.infrastructure.Infrastructure.BORING_ENTITY.get(), h.getLevel());
    m.place(h.absolutePos(new BlockPos(8, 2, 10)), Direction.NORTH, p.getUUID());
    m.inventory.setItem(
        HEAD,
        new ItemStack(
            size == 7 ? dev.ic2.infrastructure.Infrastructure.BORING_HEAD_7.get() : size == 3
                ? dev.ic2.infrastructure.Infrastructure.BORING_HEAD_3.get()
                : size == 4 ? dev.ic2.infrastructure.Infrastructure.BORING_HEAD_4.get() : dev.ic2.infrastructure.Infrastructure.BORING_HEAD_5.get()));
    m.inventory.setItem(BATTERY, new ItemStack(Ic2Items.ENERGY_CRYSTAL));
    m.inventory.setItem(DRILL, new ItemStack(Ic2Items.DIAMOND_DRILL));
    m.inventory.setItem(REAR, new ItemStack(dev.ic2.infrastructure.Infrastructure.BORING_CARGO.get()));
    m.energy = 65536;
    h.getLevel().addFreshEntity(m);
    p.startRiding(m);
    return new Rig(m, p);
  }

  static void material(Rig r, ItemStack stack) {
    r.m.inventory.setItem(MATERIAL, stack);
    r.m.selectMaterial(stack);
  }

  static void layer(Rig r, Block block, int d) {
    int n = r.m.headSize(), lo = -(n - 1) / 2;
    for (int x = lo; x < lo + n; x++)
      for (int y = 0; y < n; y++)
        r.m.level().setBlock(r.m.cell(x, y, d), block.defaultBlockState(), 2 | 16);
  }

  /** Existing transaction tests now wait for the paid, continuous travel to finish. */
  static boolean advance(Rig r) {
    boolean committed = BoringWork.advance(r.m, r.p);
    int ticks = 0;
    while (committed && r.m.inTransit() && ++ticks < 10000) {
      r.m.input(r.p, 1);
      r.m.tick();
    }
    if (r.m.inTransit()) throw new AssertionError("Travel did not finish: " + r.m.status());
    if (committed) r.m.input(r.p, 0);
    return committed;
  }

  @GameTest(template = ROOM)
  public static void heldInputKeepsUniformSpeedAcrossStepBoundary(GameTestHelper h) {
    var r=rig(h,3);layer(r,Blocks.STONE,3);layer(r,Blocks.STONE,4);
    var origin=r.m.position();var start=r.m.anchor();double previous=0;
    for(int i=0;i<80;i++){
      r.m.input(r.p,1);r.m.tick();double distance=r.m.position().distanceTo(origin);
      h.assertTrue(Math.abs(distance-previous-.025)<1e-7,"no movement gap or teleport at grid boundary");
      previous=distance;
    }
    h.assertTrue(r.m.anchor().equals(start.north(2)),"two completed grid cells");
    h.assertValueEqual(r.m.inventory.getItem(HEAD).getDamageValue(),18,"two real opening layers");
    h.assertTrue(r.m.energy==64056,"two fully paid steps");
    r.m.discard();h.succeed();
  }

  @GameTest(template = ROOM)
  public static void shieldsHaveIncreasingDurabilityAndSevenCutsFortyNine(GameTestHelper h) {
    Item[] heads={dev.ic2.infrastructure.Infrastructure.BORING_HEAD_3.get(),dev.ic2.infrastructure.Infrastructure.BORING_HEAD_4.get(),dev.ic2.infrastructure.Infrastructure.BORING_HEAD_5.get(),dev.ic2.infrastructure.Infrastructure.BORING_HEAD_7.get()};
    int[] maximum={8192,32768,131072,524288};
    for(int i=0;i<heads.length;i++)h.assertValueEqual(new ItemStack(heads[i]).getMaxDamage(),maximum[i],"shield capacity");
    var r=rig(h,7);layer(r,Blocks.STONE,3);
    h.assertValueEqual(r.m.headSize(),7,"real seven-block opening");
    h.assertTrue(advance(r),"seven-block excavation: "+r.m.status());
    h.assertValueEqual(count(r.m,Items.COBBLESTONE),49,"49 actual mined blocks");
    h.assertValueEqual(r.m.inventory.getItem(HEAD).getDamageValue(),49,"wear follows actual blocks");
    r.m.discard();h.succeed();
  }

  @GameTest(template = ROOM)
  public static void smoothTravelClearsFirstAndPausesAtFractionalPosition(GameTestHelper h) {
    var r=rig(h,3);layer(r,Blocks.STONE,3);
    var origin=r.m.position();var grid=r.m.anchor();var opening=r.m.cell(0,1,3);
    h.assertTrue(BoringWork.advance(r.m,r.p),"construction prepared");
    h.assertTrue(h.getLevel().getBlockState(opening).isAir(),"front cleared before vehicle movement");
    h.assertTrue(r.m.position().equals(origin)&&r.m.anchor().equals(grid),"no one-block teleport");
    double last=0;
    for(int i=1;i<=4;i++){
      r.m.input(r.p,1);r.m.tick();double distance=r.m.position().distanceTo(origin);
      h.assertTrue(Math.abs(distance-last-.025)<1e-7,"uniform 1/40-block server steps");last=distance;
    }
    double energy=r.m.energy;int wear=r.m.inventory.getItem(HEAD).getDamageValue();var paused=r.m.position();
    r.m.input(r.p,0);for(int i=0;i<10;i++)r.m.tick();
    h.assertTrue(r.m.position().equals(paused)&&r.m.inTransit(),"release stops at exact fractional position");
    h.assertTrue(r.m.energy==energy&&r.m.inventory.getItem(HEAD).getDamageValue()==wear,"pause neither spends nor repeats work");
    r.m.discard();h.succeed();
  }

  @GameTest(template = ROOM)
  public static void normalTravelTimeScalesWithHeadWidth(GameTestHelper h) {
    int[] sizes = {3, 4, 5, 7};
    int[] ticks = {40, 54, 67, 94};
    for (int i = 0; i < sizes.length; i++) {
      var r = rig(h, sizes[i]);
      layer(r, Blocks.STONE, 3);
      h.assertTrue(BoringWork.advance(r.m, r.p), "prepare diamond drill step");
      h.assertValueEqual(r.m.travelTicks(), ticks[i], "normal travel ticks for head " + sizes[i]);
      r.p.stopRiding();
      r.p.discard();
      r.m.discard();
    }
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void speedGearsIncreaseStepCostAndWear(GameTestHelper h) {
    int[] ticks={40,20,10},wear={9,14,18},cost={740,1480,2960};
    for(int gear=0;gear<3;gear++){
      var r=rig(h,3);r.m.speedGear=gear;layer(r,Blocks.STONE,3);
      h.assertTrue(BoringWork.advance(r.m,r.p),"gear preparation");
      h.assertValueEqual(r.m.travelTicks(),ticks[gear],"gear travel duration");
      h.assertValueEqual(r.m.inventory.getItem(HEAD).getDamageValue(),wear[gear],"extra per-block wear");
      h.assertTrue(r.m.energy==65536-cost[gear],"per-step energy multiplier");
      r.p.stopRiding();r.m.discard();r.p.discard();
    }
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void shieldBreaksAndStopsAfterLastCut(GameTestHelper h) {
    var r=rig(h,3);layer(r,Blocks.STONE,3);var origin=r.m.position();
    var head=r.m.inventory.getItem(HEAD);head.setDamageValue(head.getMaxDamage()-1);
    h.assertTrue(BoringWork.advance(r.m,r.p),"last cut commits");
    h.assertTrue(r.m.inventory.getItem(HEAD).isEmpty(),"broken shield disappears like a tool");
    h.assertTrue(!r.m.inTransit()&&r.m.position().equals(origin),"break stops the machine before travel");
    h.assertValueEqual(count(r.m,Items.COBBLESTONE),9,"last cut drops retained");
    h.assertTrue(!BoringWork.advance(r.m,r.p),"cannot work again without a shield");
    h.assertValueEqual(count(r.m,Items.COBBLESTONE),9,"no duplicate last-cut drops");
    r.m.discard();h.succeed();
  }

  @GameTest(template = ROOM)
  public static void failedStepDoesNotWearShieldOrBeginTravel(GameTestHelper h) {
    var r=rig(h,3);layer(r,Blocks.STONE,3);r.m.speedGear=2;r.m.energy=2959;
    r.m.inventory.getItem(HEAD).setDamageValue(123);
    h.assertTrue(!BoringWork.advance(r.m,r.p),"one EU short rejects entire turbo step");
    h.assertValueEqual(r.m.inventory.getItem(HEAD).getDamageValue(),123,"no wear on failed work");
    h.assertTrue(!r.m.inTransit()&&r.m.energy==2959,"no travel or energy spend");
    h.assertTrue(h.getLevel().getBlockState(r.m.cell(0,1,3)).is(Blocks.STONE),"unmined face retained");
    r.m.discard();h.succeed();
  }

  @GameTest(template = ROOM)
  public static void reversePartialTravelDoesNotRepeatMiningOrWear(GameTestHelper h) {
    var r=rig(h,3);layer(r,Blocks.STONE,3);var origin=r.m.position();
    h.assertTrue(BoringWork.advance(r.m,r.p),"prepare cut");
    for(int i=0;i<5;i++){r.m.input(r.p,1);r.m.tick();}
    double energy=r.m.energy;
    for(int i=0;i<5;i++){r.m.input(r.p,-1);r.m.tick();}
    h.assertTrue(!r.m.inTransit()&&r.m.position().equals(origin),"uniform reverse returns to origin");
    h.assertTrue(r.m.energy==energy-20,"reversal pays movement energy once");
    h.assertValueEqual(r.m.inventory.getItem(HEAD).getDamageValue(),9,"reverse does not wear shield");
    h.assertValueEqual(count(r.m,Items.COBBLESTONE),9,"mining not repeated");
    h.assertTrue(advance(r),"re-enter already excavated opening");
    h.assertValueEqual(r.m.inventory.getItem(HEAD).getDamageValue(),9,"air travel does not wear shield");
    h.assertValueEqual(count(r.m,Items.COBBLESTONE),9,"no duplicated drops on retry");
    r.m.discard();h.succeed();
  }

  @GameTest(template = ROOM)
  public static void partialTravelSaveRestoresWithoutDrivingOrRepaying(GameTestHelper h) {
    var r=rig(h,3);r.m.speedGear=1;layer(r,Blocks.STONE,3);
    h.assertTrue(BoringWork.advance(r.m,r.p),"prepare paid step");
    for(int i=0;i<5;i++){r.m.input(r.p,1);r.m.tick();}
    var position=r.m.position();double energy=r.m.energy;int damage=r.m.inventory.getItem(HEAD).getDamageValue();
    var out=TagValueOutput.createWithContext(ProblemReporter.DISCARDING,h.getLevel().registryAccess());r.m.save(out);
    r.p.stopRiding();r.m.discard();
    var restored=new BoringMachineEntity(dev.ic2.infrastructure.Infrastructure.BORING_ENTITY.get(),h.getLevel());
    restored.load(TagValueInput.create(ProblemReporter.DISCARDING,h.getLevel().registryAccess(),out.buildResult()));
    h.getLevel().addFreshEntity(restored);
    for(int i=0;i<10;i++)restored.tick();
    h.assertTrue(restored.position().equals(position)&&restored.inTransit(),"fractional position retained, no auto-drive");
    h.assertValueEqual(restored.speedGear,1,"gear persisted");
    r.p.startRiding(restored);
    while(restored.inTransit()){restored.input(r.p,1);restored.tick();}
    h.assertTrue(restored.energy==energy,"paid excavation not charged twice after load");
    h.assertValueEqual(restored.inventory.getItem(HEAD).getDamageValue(),damage,"wear not charged twice after load");
    h.assertValueEqual(count(restored,Items.COBBLESTONE),9,"drops persisted exactly once");
    restored.discard();h.succeed();
  }

  @GameTest(template = ROOM)
  public static void obstructionPausesPaidTravelWithoutMiningIt(GameTestHelper h) {
    var r=rig(h,3);layer(r,Blocks.STONE,3);
    h.assertTrue(BoringWork.advance(r.m,r.p),"prepared opening");
    var blocked=r.m.cell(0,1,3);h.getLevel().setBlock(blocked,Blocks.IRON_BLOCK.defaultBlockState(),2|16);
    var position=r.m.position();double energy=r.m.energy;
    for(int i=0;i<40;i++){r.m.input(r.p,1);r.m.tick();}
    var stopped=r.m.position();r.m.input(r.p,1);r.m.tick();
    h.assertTrue(r.m.position().equals(stopped)&&stopped.distanceTo(position)<1&&r.m.inTransit(),"new obstacle stops travel before collision");
    h.assertTrue(r.m.energy==energy,"blocked travel spends no additional EU");
    h.assertValueEqual(r.m.inventory.getItem(HEAD).getDamageValue(),9,"no additional head wear");
    h.assertTrue(h.getLevel().getBlockState(blocked).is(Blocks.IRON_BLOCK),"obstruction is not silently mined");
    r.m.discard();h.succeed();
  }

  @GameTest(template = ROOM)
  public static void gearChangeDoesNotAlterAnAlreadyPaidStep(GameTestHelper h) {
    var r=rig(h,3);r.m.speedGear=2;layer(r,Blocks.STONE,3);
    h.assertTrue(BoringWork.advance(r.m,r.p),"turbo preparation");
    for(int i=0;i<3;i++){r.m.input(r.p,1);r.m.tick();}
    var position=r.m.position();double energy=r.m.energy;r.m.speedGear=0;
    r.m.input(r.p,-1);r.m.tick();
    h.assertValueEqual(r.m.travelTicks(),10,"original travel speed locked for the paid step");
    h.assertTrue(Math.abs(r.m.position().distanceTo(position)-.1)<1e-7,"uniform original speed");
    h.assertTrue(r.m.energy==energy-80,"reversal cost uses original turbo gear");
    h.assertValueEqual(r.m.inventory.getItem(HEAD).getDamageValue(),18,"gear changes do not re-wear head");
    r.m.discard();h.succeed();
  }

  @GameTest(template = ROOM)
  public static void cancellingBeforeTravelDoesNotChargeAReversal(GameTestHelper h) {
    var r=rig(h,3);layer(r,Blocks.STONE,3);var origin=r.m.position();
    h.assertTrue(BoringWork.advance(r.m,r.p),"paid opening at zero travel progress");double energy=r.m.energy;
    r.m.input(r.p,-1);r.m.tick();
    h.assertTrue(!r.m.inTransit()&&r.m.position().equals(origin),"cancel remains at original grid");
    h.assertTrue(r.m.energy==energy,"zero-distance cancellation is not a reversal fee");
    h.assertValueEqual(r.m.inventory.getItem(HEAD).getDamageValue(),9,"completed opening still paid exactly once");
    r.m.discard();h.succeed();
  }

  @GameTest(template = ROOM)
  public static void removingEvenShieldPreservesMountAlignment(GameTestHelper h) {
    var r=rig(h,4);r.p.stopRiding();var original=r.m.position();
    h.assertTrue(r.m.canChange(HEAD,ItemStack.EMPTY),"head removal allowed on the grid");
    r.m.inventory.setItem(HEAD,ItemStack.EMPTY);
    h.assertTrue(r.m.position().equals(original),"removal does not shift the chassis sideways");
    h.assertValueEqual(r.m.headSize(),4,"empty mount preserves previous even alignment");
    r.m.discard();h.succeed();
  }

  @GameTest(template = ROOM)
  public static void headStackWithoutComponentsLoadsAtFullDurability(GameTestHelper h) {
    var data=new net.minecraft.nbt.CompoundTag();data.putString("id","ic2_infrastructure:boring_head_3");data.putInt("count",1);
    var ops=h.getLevel().registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);
    var stack=ItemStack.CODEC.parse(ops,data).getOrThrow();
    h.assertTrue(stack.is(dev.ic2.infrastructure.Infrastructure.BORING_HEAD_3.get()),"addon item ID decoded");
    h.assertValueEqual(stack.getMaxDamage(),8192,"new default durability component");
    h.assertValueEqual(stack.getDamageValue(),0,"head starts unworn");
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void sevenHeadRecipeUsesEightCarbonPlatesAndFiveHead(GameTestHelper h) {
    var slots=new java.util.ArrayList<ItemStack>();
    for(int i=0;i<9;i++)slots.add(new ItemStack(i==4?dev.ic2.infrastructure.Infrastructure.BORING_HEAD_5.get():Ic2Items.CARBON_PLATE));
    var input=net.minecraft.world.item.crafting.CraftingInput.of(3,3,slots);
    var recipe=h.getLevel().getServer().getRecipeManager()
        .getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING,input,h.getLevel()).orElseThrow();
    var result=recipe.value().assemble(input);
    h.assertTrue(result.is(dev.ic2.infrastructure.Infrastructure.BORING_HEAD_7.get())&&result.getCount()==1,"loaded recipe produces one seven-head");
    h.assertValueEqual(result.getMaxDamage(),524288,"crafted head has top durability");
    h.assertValueEqual(result.getDamageValue(),0,"crafted head is unworn");
    slots.set(0,ItemStack.EMPTY);
    h.assertTrue(!recipe.value().matches(net.minecraft.world.item.crafting.CraftingInput.of(3,3,slots),h.getLevel()),"cannot omit a carbon plate");
    h.succeed();
  }

  private static int count(BoringMachineEntity m, Item item) {
    int total = 0;
    for (int i = CARGO; i < CARGO_LIMIT; i++)
      if (m.inventory.getItem(i).is(item)) total += m.inventory.getItem(i).getCount();
    return total;
  }

  private static void assertMine(GameTestHelper h, int n) {
    var r = rig(h, n);
    layer(r, Blocks.STONE, 3);
    var start = r.m.anchor();
    h.assertTrue(advance(r), "advance: " + r.m.status());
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
    h.assertTrue(!advance(r), "must wait");
    h.assertTrue(r.m.anchor().equals(before), "no movement");
    h.assertTrue(h.getLevel().getBlockState(r.m.cell(0, 0, 3)).is(Blocks.STONE), "no excavation");
    r.m.discard();
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void fullCargoChangesNothing(GameTestHelper h) {
    var r = rig(h, 3);
    layer(r, Blocks.DIAMOND_ORE, 3);
    for (int i = CARGO; i < CARGO_LIMIT; i++) r.m.inventory.setItem(i, new ItemStack(Items.DIRT, 64));
    double eu = r.m.energy;
    h.assertTrue(!advance(r), "full cargo");
    h.assertTrue(r.m.energy == eu, "no energy spent");
    h.assertTrue(
        h.getLevel().getBlockState(r.m.cell(0, 0, 3)).is(Blocks.DIAMOND_ORE), "ore retained");
    r.m.discard();
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void cobwebDoesNotStopExcavation(GameTestHelper h) {
    var r = rig(h, 3);
    r.m.inventory.setItem(DRILL, new ItemStack(Ic2Items.DRILL));
    var start = r.m.anchor();
    var web = r.m.cell(0, 1, 3);
    var stone = r.m.cell(1, 0, 3);
    h.getLevel().setBlockAndUpdate(web, Blocks.COBWEB.defaultBlockState());
    h.getLevel().setBlockAndUpdate(stone, Blocks.STONE.defaultBlockState());

    h.assertTrue(advance(r), "a cobweb in the mine must not stop the machine: " + r.m.status());
    h.assertValueEqual(r.m.anchor(), start.north(), "machine advances a full block");
    h.assertTrue(h.getLevel().getBlockState(web).isAir(), "cobweb cleared");
    h.assertTrue(h.getLevel().getBlockState(stone).isAir(), "adjacent stone mined");
    h.assertValueEqual(count(r.m, Items.COBBLESTONE), 1, "stone drops collected");
    h.assertValueEqual(count(r.m, Items.STRING), 0, "no drops from using the wrong tool on a cobweb");
    h.assertValueEqual(r.m.inventory.getItem(HEAD).getDamageValue(), 2, "both blocks wear the head");
    h.assertTrue(r.m.energy == 65536 - r.m.workEnergy(180), "both blocks cost excavation energy");
    r.m.discard();
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void cobwebDoesNotStopLining(GameTestHelper h) {
    var r = rig(h, 3);
    environmental(r);
    naturalRoof(r);
    var cap = r.m.cell(0, 1, 4);
    h.getLevel().setBlock(cap, Blocks.COBWEB.defaultBlockState(), 2 | 16);
    h.getLevel().setBlock(cap.north(), Blocks.WATER.defaultBlockState(), 2 | 16);

    h.assertTrue(advance(r), "a cobweb must not block a bulkhead: " + r.m.status());
    h.assertTrue(h.getLevel().getBlockState(cap).is(Blocks.STONE_BRICKS), "bulkhead seals the opening");
    h.assertValueEqual(r.m.materialCount(), 63, "one block spent on the bulkhead");
    h.assertValueEqual(r.m.inventory.getItem(HEAD).getDamageValue(), 0, "lining does not wear the head");
    r.m.discard();
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void containersAndBedrockStopWholeStep(GameTestHelper h) {
    var r = rig(h, 3);
    layer(r, Blocks.STONE, 3);
    var p = r.m.cell(1, 1, 3);
    h.getLevel().setBlockAndUpdate(p, Blocks.CHEST.defaultBlockState());
    h.assertTrue(!advance(r), "container rejected");
    h.assertTrue(
        h.getLevel().getBlockState(r.m.cell(-1, 0, 3)).is(Blocks.STONE), "no partial digging");
    h.getLevel().setBlockAndUpdate(p, Blocks.BEDROCK.defaultBlockState());
    h.assertTrue(!advance(r), "bedrock rejected");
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
      h.assertTrue(!advance(r), "cancelled event");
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
    h.assertTrue(advance(r), "mine silk");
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
    var stopped = r.m.position();
    h.assertTrue(r.m.anchor().equals(start) && stopped.distanceTo(r.m.positionFor(start, 3, r.m.getDirection())) > 0, "input starts fractional travel");
    for (int i = 0; i < 90; i++) r.m.tick();
    stopped = r.m.position();
    h.assertTrue(r.m.anchor().equals(start) && r.m.inTransit(), "lease expires partway through the step");
    r.p.stopRiding();
    r.m.input(r.p, 1);
    r.m.tick();
    h.assertTrue(r.m.position().equals(stopped), "dismounted driver ignored");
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

  static void environmental(Rig r) {
    starterTunnel(r);
    r.m.inventory.setItem(WATER, new ItemStack(dev.ic2.infrastructure.Infrastructure.BORING_WATER.get()));
    r.m.inventory.setItem(COOLING, new ItemStack(dev.ic2.infrastructure.Infrastructure.BORING_COOLING.get()));
    r.m.inventory.setItem(LINING, new ItemStack(dev.ic2.infrastructure.Infrastructure.BORING_LINING.get()));
    material(r, new ItemStack(Items.STONE_BRICKS, 64));
  }

  private static void naturalRoof(Rig r) {
    int size = r.m.headSize(), lo = -(size - 1) / 2;
    for (int x = lo - 1; x <= lo + size; x++)
      for (int y = -1; y <= size; y++)
        if (x == lo - 1 || x == lo + size || y == -1 || y == size)
          r.m.level().setBlock(r.m.cell(x, y, 3), Blocks.STONE.defaultBlockState(), 18);
    layer(r, Blocks.STONE, 4);
  }

  @GameTest(template = ROOM)
  public static void roofLightsFollowEveryHeadWithoutWallStock(GameTestHelper h) {
    for (int size : new int[]{3, 4, 5, 7}) {
      var r = rig(h, size);
      r.m.inventory.setItem(LINING, new ItemStack(dev.ic2.infrastructure.Infrastructure.BORING_LINING.get()));
      r.m.inventory.setItem(LIGHTS + 8, new ItemStack(Items.PEARLESCENT_FROGLIGHT, 2));
      naturalRoof(r);
      var roof = r.m.cell(0, size, 3);
      h.assertTrue(advance(r), "gap-only mode on solid rock: " + r.m.status());
      h.assertTrue(h.getLevel().getBlockState(roof).is(Blocks.PEARLESCENT_FROGLIGHT), "flush center lamp");
      h.assertTrue(h.getLevel().getBlockState(roof.east()).is(Blocks.STONE), "single straight column");
      h.assertValueEqual(r.m.inventory.getItem(LIGHTS + 8).getCount(), 1, "only one light paid");
      r.p.stopRiding(); r.p.discard(); r.m.discard();
    }
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void emptyLampStationsAndRefillsKeepTheirSpacing(GameTestHelper h) {
    var r = rig(h, 3);
    r.m.place(h.absolutePos(new BlockPos(8, 2, 13)), Direction.NORTH, r.p.getUUID());
    r.m.inventory.setItem(LINING, new ItemStack(dev.ic2.infrastructure.Infrastructure.BORING_LINING.get()));
    for (int step = 0; step <= 8; step++) {
      naturalRoof(r);
      var roof = r.m.cell(0, 3, 3);
      if (step == 1) r.m.inventory.setItem(LIGHTS, new ItemStack(Items.SEA_LANTERN));
      h.assertTrue(advance(r), "advance on empty or refilled light rack: " + r.m.status());
      h.assertTrue(h.getLevel().getBlockState(roof).is(step == 8 ? Blocks.SEA_LANTERN : Blocks.STONE),
          "fixed lamp grid at step " + step);
    }
    h.assertTrue(r.m.inventory.getItem(LIGHTS).isEmpty(), "paid only at next station");
    r.m.discard(); h.succeed();
  }

  @GameTest(template = ROOM)
  public static void fullLiningChargesOneLampAndRollsBackTogether(GameTestHelper h) {
    var r = rig(h, 3);
    environmental(r); naturalRoof(r);
    r.m.liningMode = 2;
    material(r, new ItemStack(Items.BRICKS, 14));
    r.m.inventory.setItem(LIGHTS, new ItemStack(Items.GLOWSTONE));
    var roof = r.m.cell(0, 3, 3);
    h.assertTrue(!BoringWork.advance(r.m, r.p) && r.m.status().equals("material"), "one wall block short");
    h.assertTrue(r.m.energy == 65536 && r.m.materialCount() == 14 && r.m.has(LIGHTS)
        && h.getLevel().getBlockState(roof).is(Blocks.STONE), "failed ring consumes nothing");
    material(r, new ItemStack(Items.BRICKS, 15));
    h.assertTrue(advance(r), "15 bricks plus one glowstone complete a 16-block ring");
    h.assertTrue(h.getLevel().getBlockState(roof).is(Blocks.GLOWSTONE)
        && h.getLevel().getBlockState(roof.east()).is(Blocks.BRICKS), "light replaces exactly one wall");
    h.assertTrue(!r.m.has(LIGHTS) && r.m.materialCount() == 0, "separate stacks exhausted");
    r.m.discard(); h.succeed();
  }

  @GameTest(template = ROOM)
  public static void disablingTheLightsOrLiningKeepsTheLoadedLamp(GameTestHelper h) {
    var r = rig(h, 3);
    environmental(r);
    r.m.inventory.setItem(LIGHTS, new ItemStack(Items.VERDANT_FROGLIGHT));
    var menu = menu(r);
    menu.clickMenuButton(r.p, 12);
    menu.clickMenuButton(r.p, 7); menu.clickMenuButton(r.p, 7);
    h.assertValueEqual(r.m.lightSpacing(), 0, "lighting switched off");
    r.p.closeContainer(); r.p.startRiding(r.m);
    naturalRoof(r);
    var roof = r.m.cell(0, 3, 3);
    h.assertTrue(advance(r) && r.m.has(LIGHTS) && h.getLevel().getBlockState(roof).is(Blocks.STONE),
        "spacing off keeps natural rock and light stock");
    r.m.place(r.m.anchor(), Direction.NORTH, r.p.getUUID());
    menu = menu(r); menu.clickMenuButton(r.p, 12);
    menu.clickMenuButton(r.p, 7);
    menu.clickMenuButton(r.p, 0); menu.clickMenuButton(r.p, 0);
    h.assertTrue(r.m.lightSpacing() == 4 && r.m.liningMode == 0, "positive spacing with lining off");
    r.p.closeContainer(); r.p.startRiding(r.m);
    naturalRoof(r);
    roof = r.m.cell(0, 3, 3);
    h.assertTrue(advance(r) && r.m.has(LIGHTS) && h.getLevel().getBlockState(roof).is(Blocks.STONE),
        "disabling construction also disables lights");
    r.m.discard(); h.succeed();
  }

  @GameTest(template = ROOM)
  public static void lightRowSharesPagesAndRemembersSpacing(GameTestHelper h) {
    var r = rig(h, 3);
    r.m.inventory.setItem(LINING, new ItemStack(dev.ic2.infrastructure.Infrastructure.BORING_LINING_ADVANCED.get()));
    var menu = menu(r);
    h.assertTrue(!menu.getSlot(LIGHTS).isActive() && !menu.clickMenuButton(r.p, 7), "hidden controls");
    menu.clickMenuButton(r.p, 12); menu.clickMenuButton(r.p, 21);
    h.assertTrue(menu.getSlot(LIGHTS + 8).isActive() && !menu.getSlot(LIGHTS).mayPlace(new ItemStack(Items.TORCH)),
        "second material page shares the filtered light row");
    r.p.getInventory().setItem(9, new ItemStack(Items.OCHRE_FROGLIGHT, 19));
    menu.quickMoveStack(r.p, BoringMenu.PLAYER);
    menu.clickMenuButton(r.p, 20);
    h.assertValueEqual(menu.getSlot(LIGHTS).getItem().getCount(), 19, "same physical stack on both pages");
    h.assertTrue(!r.m.canChange(LINING, ItemStack.EMPTY), "cannot hide stocked lamp rack");
    for (int expected : new int[]{12, 0, 4}) {
      menu.clickMenuButton(r.p, 7);
      h.assertValueEqual(menu.data.get(12), expected, "spacing setting");
    }
    var out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, h.getLevel().registryAccess());
    r.m.save(out);
    var restored = new BoringMachineEntity(dev.ic2.infrastructure.Infrastructure.BORING_ENTITY.get(), h.getLevel());
    restored.load(TagValueInput.create(ProblemReporter.DISCARDING, h.getLevel().registryAccess(), out.buildResult()));
    h.assertValueEqual(restored.lightSpacing(), 4, "spacing saved");
    h.assertValueEqual(restored.inventory.getItem(LIGHTS).getCount(), 19, "lights saved");
    r.m.discard(); h.succeed();
  }

  @GameTest(template = ROOM)
  public static void liningUsesBricksInDeepslate(GameTestHelper h) {
    var r = rig(h, 3);
    environmental(r);
    r.m.liningMode = 2;
    material(r, new ItemStack(Items.BRICKS, 64));
    for (int x = -2; x <= 2; x++)
      for (int y = -1; y <= 3; y++)
        h.getLevel().setBlock(r.m.cell(x, y, 3), Blocks.DEEPSLATE.defaultBlockState(), 2 | 16);
    layer(r, Blocks.DEEPSLATE, 4);
    var start = r.m.anchor();
    var ring = r.m.cell(-2, 1, 3);
    var opening = r.m.cell(0, 1, 3);
    h.assertTrue(advance(r), "brick lining in deepslate: " + r.m.status());
    h.assertTrue(r.m.anchor().equals(start.north()), "one complete step");
    h.assertTrue(h.getLevel().getBlockState(ring).is(Blocks.BRICKS), "selected bricks form wall");
    h.assertTrue(h.getLevel().getBlockState(opening).isAir(), "deepslate opening excavated");
    h.assertValueEqual(r.m.inventory.getItem(MATERIAL).getCount(), 48, "sixteen wall blocks spent");
    h.assertValueEqual(count(r.m, Items.COBBLED_DEEPSLATE), 25, "opening and old wall drops retained");
    h.assertTrue(r.m.energy == 62876, "exact mining, placement and movement cost");
    r.m.discard();
    h.succeed();
  }

  private static void fullLiningTerrain(Rig r) {
    environmental(r);
    r.m.liningMode = 2;
    for (int x = -2; x <= 2; x++)
      for (int y = -1; y <= 3; y++)
        r.m.level().setBlock(r.m.cell(x, y, 3), Blocks.DEEPSLATE.defaultBlockState(), 2 | 16);
    layer(r, Blocks.DEEPSLATE, 4);
  }

  @GameTest(template = ROOM)
  public static void liningAcceptsOrdinaryFullBlocks(GameTestHelper h) {
    for (var block : new Block[] {Blocks.OAK_PLANKS, Blocks.CONCRETE.pick(DyeColor.RED), Blocks.TERRACOTTA,
        Blocks.POLISHED_DEEPSLATE, Blocks.SANDSTONE, Blocks.WOOL.pick(DyeColor.WHITE), Ic2Blocks.REINFORCED_STONE,
        Blocks.GLASS, Blocks.STONE_BRICKS}) {
      var r = rig(h, 3);
      fullLiningTerrain(r);
      material(r, new ItemStack(block, 64));
      var wall = r.m.cell(-2, 1, 3);
      h.assertTrue(advance(r), "full-block material " + block + ": " + r.m.status());
      h.assertTrue(h.getLevel().getBlockState(wall).is(block), "selected block actually placed");
      h.assertValueEqual(r.m.inventory.getItem(MATERIAL).getCount(), 48, "no free wall blocks");
      h.assertValueEqual(count(r.m, Items.COBBLED_DEEPSLATE), 25, "terrain drops retained");
      r.p.stopRiding();
      r.m.discard();
      r.p.discard();
    }
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void liningRejectsUnsafeBlocksWithoutSpending(GameTestHelper h) {
    for (var block : new Block[] {Blocks.STONE_SLAB, Blocks.STONE_BRICK_STAIRS, Blocks.GRAVEL,
        Blocks.SAND, Blocks.CONCRETE_POWDER.pick(DyeColor.WHITE), Blocks.CHEST, Blocks.SHULKER_BOX,
        Blocks.OAK_TRAPDOOR, Blocks.IRON_BARS}) {
      var r = rig(h, 3);
      fullLiningTerrain(r);
      int initial = Math.min(64, new ItemStack(block).getMaxStackSize());
      material(r, new ItemStack(block, initial));
      var start = r.m.anchor();
      var wall = r.m.cell(-2, 1, 3);
      h.assertTrue(!advance(r), "unsafe material rejected " + block);
      h.assertTrue(r.m.status().equals("material_invalid"), "specific invalid-material reason");
      h.assertTrue(r.m.anchor().equals(start) && r.m.energy == 65536, "no movement or EU spend");
      h.assertTrue(h.getLevel().getBlockState(wall).is(Blocks.DEEPSLATE), "no partial wall writes");
      h.assertValueEqual(r.m.inventory.getItem(MATERIAL).getCount(), initial, "no material spend");
      h.assertValueEqual(count(r.m, Items.COBBLED_DEEPSLATE), 0, "no premature mining drops");
      r.p.stopRiding();
      r.m.discard();
      r.p.discard();
    }
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void liningEmptyAndShortMaterialsHaveShortageReason(GameTestHelper h) {
    var r = rig(h, 3);
    fullLiningTerrain(r);
    material(r, ItemStack.EMPTY);
    h.assertTrue(!advance(r), "empty material rejected");
    h.assertTrue(r.m.status().equals("material"), "empty material is shortage");
    material(r, new ItemStack(Items.CONCRETE.pick(DyeColor.RED), 15));
    h.assertTrue(!advance(r), "one missing material blocks entire step");
    h.assertTrue(r.m.status().equals("material"), "valid concrete is shortage, not unsuitable");
    h.assertValueEqual(r.m.inventory.getItem(MATERIAL).getCount(), 15, "no partial consumption");
    h.assertTrue(r.m.energy == 65536, "no partial EU consumption");
    r.m.discard();
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void liningConsumesOnlyMatchingDedicatedSupply(GameTestHelper h) {
    var r = rig(h, 3);
    fullLiningTerrain(r);
    material(r, new ItemStack(Items.CONCRETE.pick(DyeColor.RED), 1));
    r.m.inventory.setItem(SUPPLY, new ItemStack(Items.CONCRETE.pick(DyeColor.RED), 64));
    r.m.inventory.setItem(CARGO + 1, new ItemStack(Items.BRICKS, 7));
    h.assertTrue(advance(r), "concrete consumes dedicated supply");
    h.assertValueEqual(r.m.materialCount(), 49, "65 input minus 16 placed");
    h.assertValueEqual(count(r.m, Items.CONCRETE.pick(DyeColor.RED)), 0, "remaining concrete moved into selection");
    h.assertValueEqual(count(r.m, Items.BRICKS), 7, "other materials not consumed");
    r.m.discard();
    h.succeed();
  }

  @GameTest(template = ROOM, timeoutTicks = 100)
  public static void concreteLiningSealsSeaAfterFluidTicks(GameTestHelper h) {
    var r = rig(h, 3);
    environmental(r);
    material(r, new ItemStack(Items.CONCRETE.pick(DyeColor.RED), 64));
    for (int d = 3; d <= 5; d++)
      for (int x = -3; x <= 3; x++)
        for (int y = 0; y < 5; y++)
          h.getLevel().setBlock(r.m.cell(x, y, d), Blocks.WATER.defaultBlockState(), 2 | 16);
    var dry = r.m.cell(0, 1, 3);
    var cap = r.m.cell(0, 1, 4);
    h.assertTrue(advance(r), "concrete sea step: " + r.m.status());
    r.p.stopRiding();
    h.runAfterDelay(45, () -> {
      h.assertTrue(h.getLevel().getFluidState(dry).isEmpty(), "dry after natural fluid ticks");
      h.assertTrue(h.getLevel().getBlockState(cap).is(Blocks.CONCRETE.pick(DyeColor.RED)), "paid concrete cap persists");
      r.m.discard();
      h.succeed();
    });
  }

  @GameTest(template = ROOM)
  public static void waterWithoutModulesLeavesWorldIntact(GameTestHelper h) {
    var r = rig(h, 3);
    layer(r, Blocks.WATER, 3);
    h.assertTrue(!advance(r), "no modules");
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
    h.assertTrue(advance(r), "water advance " + r.m.status());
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
  public static void connectedSideWaterSealsDryForwardCavity(GameTestHelper h) {
    var r = rig(h, 3);
    environmental(r);
    layer(r, Blocks.STONE, 3);
    var cap = r.m.cell(0, 1, 4);
    var dry = r.m.cell(0, 1, 3);
    h.getLevel().setBlock(r.m.cell(2, 1, 4), Blocks.WATER.defaultBlockState(), 2 | 16);
    h.assertTrue(advance(r), "seal dry cavity");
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
  public static void openingWaterPathDuringPreflightCancelsStep(GameTestHelper h) {
    var r = rig(h, 3);
    environmental(r);
    naturalRoof(r);
    layer(r, Blocks.STONE, 3);
    var opening = r.m.cell(0, 1, 3);
    var gap = r.m.cell(0, 1, 4);
    var barrier = gap.north();
    h.getLevel().setBlock(gap, Blocks.AIR.defaultBlockState(), 2 | 16);
    h.getLevel().setBlock(barrier, Blocks.STONE.defaultBlockState(), 2 | 16);
    Consumer<BreakBlockEvent> listener =
        event -> {
          if (event.getPlayer() == r.p && event.getPos().equals(opening))
            h.getLevel().setBlock(barrier, Blocks.WATER.defaultBlockState(), 2 | 16);
        };
    NeoForge.EVENT_BUS.addListener(listener);
    try {
      h.assertTrue(!advance(r) && r.m.status().equals("changed"), "changed flow path invalidates the dry plan");
      h.assertTrue(h.getLevel().getBlockState(opening).is(Blocks.STONE), "cut stays closed");
      h.assertValueEqual(r.m.materialCount(), 64, "no material spent");
    } finally {
      NeoForge.EVENT_BUS.unregister(listener);
      r.m.discard();
    }
    h.succeed();
  }

  @GameTest(template = ROOM, timeoutTicks = 100)
  public static void glassLiningOnlySealsWhenReachingConnectedWater(GameTestHelper h) {
    var r = rig(h, 3);
    environmental(r);
    material(r, new ItemStack(Items.GLASS, 64));
    var level = h.getLevel();
    var start = r.m.anchor();
    for (int d = 3; d <= 7; d++)
      for (int x = -2; x <= 2; x++)
        for (int y = -1; y <= 3; y++) {
          if (x == -2 || x == 2 || y == -1 || y == 3 || d == 7)
            level.setBlock(r.m.cell(x, y, d), Blocks.STONE.defaultBlockState(), 2 | 16);
        }
    var firstSide = r.m.cell(-2, 1, 3);
    var secondSide = r.m.cell(2, 1, 4);
    var dryOpening = r.m.cell(0, 1, 4);
    var barrier = r.m.cell(0, 1, 5);
    var cap = r.m.cell(0, 1, 6);
    var source = r.m.cell(0, 1, 7);
    level.setBlock(firstSide, Blocks.AIR.defaultBlockState(), 2 | 16);
    level.setBlock(secondSide, Blocks.AIR.defaultBlockState(), 2 | 16);
    level.setBlock(secondSide.east(), Blocks.STONE.defaultBlockState(), 2 | 16);
    layer(r, Blocks.STONE, 3);
    layer(r, Blocks.STONE, 5);
    level.setBlock(source, Blocks.WATER.defaultBlockState(), 2 | 16);

    h.assertTrue(advance(r), "first dry step: " + r.m.status());
    h.assertTrue(level.getBlockState(dryOpening).isAir(), "no glass across the dry passage");
    h.assertTrue(level.getBlockState(firstSide).is(Blocks.GLASS), "dry side gap lined");
    h.assertValueEqual(r.m.materialCount(), 63, "only one glass consumed on the first dry step");

    h.assertTrue(advance(r), "second dry step: " + r.m.status());
    h.assertTrue(level.getBlockState(secondSide).is(Blocks.GLASS), "next dry side gap lined");
    h.assertTrue(level.getBlockState(barrier).is(Blocks.STONE), "intact rock still seals the wet section");
    h.assertValueEqual(r.m.materialCount(), 62, "only two glass consumed across the dry steps");

    material(r, new ItemStack(Items.GLASS, 8));
    double energy = r.m.energy;
    h.assertTrue(!advance(r) && r.m.status().equals("material"), "cannot open the water with a short cap");
    h.assertTrue(r.m.anchor().equals(start.north(2)) && r.m.energy == energy,
        "missing glass leaves movement and energy untouched");
    h.assertTrue(level.getBlockState(barrier).is(Blocks.STONE) && level.getBlockState(cap).isAir(),
        "no partial excavation or sealing");
    h.assertValueEqual(r.m.materialCount(), 8, "no glass spent on the refused step");

    material(r, new ItemStack(Items.GLASS, 62));
    h.assertTrue(advance(r), "the same machine opens the wet section: " + r.m.status());
    h.assertValueEqual(r.m.anchor(), start.north(3), "all three steps completed");
    h.assertTrue(level.getBlockState(barrier).isAir(), "rock barrier excavated");
    for (int x = -1; x <= 1; x++)
      for (int y = -1; y <= 1; y++)
        h.assertTrue(level.getBlockState(cap.offset(x, y, 0)).is(Blocks.GLASS), "whole front sealed");
    h.assertValueEqual(r.m.materialCount(), 53, "nine additional blocks used on the wet step");
    h.assertValueEqual(r.m.inventory.getItem(HEAD).getDamageValue(), 18, "no dry glass was mined");
    level.scheduleTick(source, net.minecraft.world.level.material.Fluids.WATER, 1);
    r.p.stopRiding();
    h.runAfterDelay(45, () -> {
      h.assertTrue(level.getFluidState(barrier).isEmpty() && level.getFluidState(dryOpening).isEmpty(),
          "new cut and dry approach stay dry after fluid ticks");
      h.assertTrue(level.getFluidState(source).isSource(), "outside water remains");
      r.m.discard();
      h.succeed();
    });
  }

  @GameTest(template = ROOM)
  public static void missingMaterialsDoesNotOpenSea(GameTestHelper h) {
    var r = rig(h, 3);
    environmental(r);
    material(r, new ItemStack(Items.STONE_BRICKS, 1));
    layer(r, Blocks.WATER, 3);
    h.assertTrue(!advance(r), "missing material");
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
    h.assertTrue(!advance(r), "basic drill cannot mine cooled source");
    r.m.inventory.setItem(DRILL, new ItemStack(Ic2Items.DIAMOND_DRILL));
    h.assertTrue(advance(r), "diamond drill handles source " + r.m.status());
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
    var restored = new BoringMachineEntity(dev.ic2.infrastructure.Infrastructure.BORING_ENTITY.get(), h.getLevel());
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
    r.m.inventory.setItem(CARGO + 54, new ItemStack(Items.DIAMOND));
    h.assertTrue(!r.m.canChange(REAR, ItemStack.EMPTY), "occupied extension cannot be hidden");
    r.m.inventory.setItem(CARGO + 54, ItemStack.EMPTY);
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
    r.m.inventory.setItem(WATER, new ItemStack(dev.ic2.infrastructure.Infrastructure.BORING_WATER.get()));
    for (int x = -2; x <= 2; x++)
      for (int y = -1; y <= 3; y++)
        h.getLevel().setBlock(r.m.cell(x, y, 3), Blocks.STONE.defaultBlockState(), 2 | 16);
    layer(r, Blocks.STONE, 4);
    var target = r.m.cell(0, 1, 3);
    h.getLevel().setBlock(target, Blocks.WATER.defaultBlockState(), 2 | 16);
    h.assertTrue(advance(r), "naturally enclosed water: " + r.m.status());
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
    h.assertTrue(advance(r), "dig support");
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
  public static void supplyCanConsumeMultipleDedicatedSlots(GameTestHelper h) {
    var r = rig(h, 5);
    environmental(r);
    material(r, new ItemStack(Items.STONE_BRICKS, 1));
    r.m.inventory.setItem(SUPPLY, new ItemStack(Items.STONE_BRICKS, 64));
    layer(r, Blocks.WATER, 3);
    h.assertTrue(advance(r), "cargo material supply: " + r.m.status());
    h.assertTrue(
        r.m.materialCount() < 65,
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
    h.assertTrue(r.m.status().equals("charging"), "a held key reports that the buffer is charging");
    assertPowerMessage(h, r, "charging", 740, 228);
    r.m.input(r.p, 0);
    r.m.tick();
    h.assertTrue(r.m.energy == 512 && r.m.status().equals("idle"), "released key stops charging");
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
                e -> e.getItem().is(dev.ic2.infrastructure.Infrastructure.BORING_MACHINE.get()));
    h.assertValueEqual(drops.size(), 1, "one chassis");
    var restored = new BoringMachineEntity(dev.ic2.infrastructure.Infrastructure.BORING_ENTITY.get(), h.getLevel());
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
        !r.m.canChange(HEAD, new ItemStack(dev.ic2.infrastructure.Infrastructure.BORING_HEAD_5.get())),
        "new head checks extended reach");
    r.m.discard();
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void fortuneCacheSurvivesReverseAndNativeSave(GameTestHelper h) {
    var r = rig(h, 3);
    r.m.inventory.setItem(DRILL, new ItemStack(Ic2Items.IRIDIUM_DRILL));
    layer(r, Blocks.DIAMOND_ORE, 3);
    for (int i = CARGO; i < CARGO_LIMIT; i++) r.m.inventory.setItem(i, new ItemStack(Items.DIRT, 64));
    h.assertTrue(!advance(r), "full cargo caches a roll");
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
          if (e.getEntity() == r.p) material(r, ItemStack.EMPTY);
        };
    NeoForge.EVENT_BUS.addListener(listener);
    try {
      h.assertTrue(!advance(r), "changed input rejected");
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
      h.assertTrue(!advance(r), "changed support rejected");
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
  public static void sevenWideDrivesFromFloodedOpenEntrance(GameTestHelper h) {
    var r = rig(h, 7);
    r.m.inventory.setItem(LINING, new ItemStack(dev.ic2.infrastructure.Infrastructure.BORING_LINING.get()));
    material(r, new ItemStack(Items.STONE_BRICKS, 64));
    r.m.inventory.setItem(SUPPLY, new ItemStack(Items.STONE_BRICKS, 64));
    for (int d = -1; d <= 5; d++) layer(r, Blocks.WATER, d);
    var start = r.m.anchor();
    var opening = r.m.cell(0, 1, 3);
    var cap = r.m.cell(0, 1, 4);
    var rim = r.m.cell(4, 1, 3);
    h.assertTrue(!BoringWork.advance(r.m, r.p) && r.m.status().equals("water"), "missing pump");
    h.assertTrue(r.m.energy == 65536 && r.m.materialCount() == 128, "failed step costs nothing");
    h.assertTrue(h.getLevel().getBlockState(opening).is(Blocks.WATER), "water retained");
    r.m.inventory.setItem(WATER, new ItemStack(dev.ic2.infrastructure.Infrastructure.BORING_WATER.get()));
    r.m.inventory.setItem(MATERIAL, new ItemStack(Items.STONE_BRICKS, 1));
    r.m.inventory.setItem(SUPPLY, ItemStack.EMPTY);
    h.assertTrue(!BoringWork.advance(r.m, r.p) && r.m.status().equals("material"), "missing bricks");
    h.assertTrue(r.m.anchor().equals(start) && !r.m.inTransit()
        && r.m.energy == 65536 && r.m.materialCount() == 1
        && r.m.inventory.getItem(HEAD).getDamageValue() == 0, "failed step preserves travel, supplies, EU, and wear");
    h.assertTrue(h.getLevel().getBlockState(opening).is(Blocks.WATER)
        && h.getLevel().getBlockState(cap).is(Blocks.WATER)
        && h.getLevel().getBlockState(rim).isAir(), "failed step leaves the face, cap, and rim untouched");
    material(r, new ItemStack(Items.STONE_BRICKS, 64));
    r.m.inventory.setItem(SUPPLY, new ItemStack(Items.STONE_BRICKS, 64));
    h.assertTrue(advance(r), "drive through flooded start: " + r.m.status());
    h.assertTrue(h.getLevel().getBlockState(opening).isAir(), "pump cleared work face");
    h.assertTrue(h.getLevel().getBlockState(cap).is(Blocks.STONE_BRICKS), "front sealed");
    h.assertTrue(h.getLevel().getBlockState(rim).is(Blocks.STONE_BRICKS), "sides sealed");
    h.assertValueEqual(r.m.materialCount(), 128 - 49 - 23, "only new cap and missing rim paid");
    r.m.inventory.setItem(SUPPLY + 1, new ItemStack(Items.STONE_BRICKS, 64));
    h.assertTrue(advance(r), "next flooded face: " + r.m.status());
    h.assertValueEqual(r.m.anchor(), start.north(2), "paid travel finished twice");
    r.m.discard();
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void sevenWideDryCutIgnoresWaterBehindRoof(GameTestHelper h) {
    driveUnderRoofWater(h, false);
  }

  @GameTest(template = ROOM)
  public static void sevenWideSealsConnectedRoofWater(GameTestHelper h) {
    driveUnderRoofWater(h, true);
  }

  private static void driveUnderRoofWater(GameTestHelper h, boolean gap) {
    var r = rig(h, 7);
    r.m.inventory.setItem(WATER, new ItemStack(dev.ic2.infrastructure.Infrastructure.BORING_WATER.get()));
    r.m.inventory.setItem(LINING, new ItemStack(dev.ic2.infrastructure.Infrastructure.BORING_LINING.get()));
    material(r, new ItemStack(Items.STONE_BRICKS, 64));
    r.m.inventory.setItem(SUPPLY, new ItemStack(Items.STONE_BRICKS, 64));
    layer(r, Blocks.STONE, 3);
    for (int x = -4; x <= 4; x++)
      for (int y = -1; y <= 7; y++) {
        if (x == -4 || x == 4 || y == -1 || y == 7)
          h.getLevel().setBlock(r.m.cell(x, y, 4), Blocks.STONE.defaultBlockState(), 2 | 16);
        h.getLevel().setBlock(r.m.cell(x, y, 5), Blocks.STONE.defaultBlockState(), 2 | 16);
      }
    var water = r.m.cell(3, 7, 4);
    for (var side : Direction.values())
      h.getLevel().setBlock(water.relative(side), Blocks.STONE.defaultBlockState(), 2 | 16);
    h.getLevel().setBlock(water, Blocks.WATER.defaultBlockState(), 2 | 16);
    var start = r.m.anchor();
    if (gap) h.getLevel().setBlock(water.below(), Blocks.AIR.defaultBlockState(), 2 | 16);
    h.assertTrue(advance(r), "advance below roof source: " + r.m.status());
    h.assertTrue(h.getLevel().getBlockState(water.below()).is(gap ? Blocks.STONE_BRICKS : Blocks.STONE),
        "seal the gap or retain intact rock");
    h.assertTrue(h.getLevel().getBlockState(start.north(4).above()).is(gap ? Blocks.STONE_BRICKS : Blocks.AIR),
        "an isolated source cannot require an otherwise unnecessary bulkhead");
    h.assertValueEqual(r.m.anchor(), start.north(), "completed cut");
    h.assertTrue(h.getLevel().getBlockState(water).is(Blocks.WATER), "outside water untouched");
    r.m.discard();
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void continuousSeaStepsRefillSupplySelection(GameTestHelper h) {
    var r = rig(h, 3);
    environmental(r);
    material(r, new ItemStack(Items.STONE_BRICKS, 14));
    r.m.inventory.setItem(SUPPLY, new ItemStack(Items.STONE_BRICKS, 64));
    r.m.inventory.setItem(SUPPLY + 1, new ItemStack(Items.STONE_BRICKS, 64));
    for (int d = 3; d <= 8; d++)
      for (int x = -2; x <= 2; x++)
        for (int y = 0; y <= 3; y++)
          h.getLevel().setBlock(r.m.cell(x, y, d), Blocks.WATER.defaultBlockState(), 2 | 16);
    var start = r.m.anchor();
    for (int i = 0; i < 4; i++)
      h.assertTrue(advance(r), "continuous sea step " + i + ": " + r.m.status());
    h.assertTrue(r.m.anchor().equals(start.north(4)), "four consecutive sea steps");
    h.assertTrue(!r.m.liningMaterial().isEmpty(), "selection persists independently of empty first slot");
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
    h.assertTrue(!advance(r), "loot callback invalidates commit");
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
    h.getLevel().setBlock(target.north(), Blocks.WATER.defaultBlockState(), 2 | 16);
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
      h.assertTrue(!advance(r), "occupied cap rejects commit");
      h.assertTrue(h.getLevel().getBlockState(target).isAir(), "no suffocation block");
    } finally {
      NeoForge.EVENT_BUS.unregister(listener);
      pig.discard();
      r.m.discard();
    }
    h.succeed();
  }
  @GameTest(template = ROOM)
  public static void independentStorageHasPromisedCapacities(GameTestHelper h) {
    var r = rig(h, 3); r.p.stopRiding();
    h.assertValueEqual(r.m.cargoEnd() - CARGO, 108, "extended cargo");
    r.m.inventory.setItem(REAR, new ItemStack(dev.ic2.infrastructure.Infrastructure.BORING_GENERATOR.get()));
    h.assertValueEqual(r.m.cargoEnd() - CARGO, 54, "generator retains base cargo");
    h.assertValueEqual(r.m.supplyCapacity(), 0, "no installed lining module");
    r.m.inventory.setItem(LINING, new ItemStack(dev.ic2.infrastructure.Infrastructure.BORING_LINING.get()));
    h.assertValueEqual(r.m.supplyCapacity(), 27, "ordinary supply");
    r.m.inventory.setItem(LINING, new ItemStack(dev.ic2.infrastructure.Infrastructure.BORING_LINING_ADVANCED.get()));
    h.assertValueEqual(r.m.supplyCapacity(), 54, "advanced supply");
    r.m.discard(); h.succeed();
  }

  @GameTest(template = ROOM)
  public static void cargoDoesNotSubstituteForIndependentLiningStock(GameTestHelper h) {
    var r = rig(h, 3); fullLiningTerrain(r);
    material(r, new ItemStack(Items.BRICKS, 15));
    r.m.inventory.setItem(CARGO, new ItemStack(Items.BRICKS, 64));
    h.assertTrue(!advance(r) && r.m.status().equals("material"), "dedicated supply is one short");
    h.assertValueEqual(r.m.inventory.getItem(CARGO).getCount(), 64, "cargo stock untouched");
    h.assertValueEqual(r.m.materialCount(), 15, "supply rollback");
    r.m.discard(); h.succeed();
  }

  @GameTest(template = ROOM)
  public static void materialChoiceSurvivesDepletionAndRefill(GameTestHelper h) {
    var r = rig(h, 3); fullLiningTerrain(r); material(r, new ItemStack(Items.BRICKS, 16));
    h.assertTrue(advance(r), "exactly one lining ring");
    h.assertValueEqual(r.m.materialCount(), 0, "all physical bricks consumed");
    h.assertTrue(r.m.liningMaterial().is(Items.BRICKS), "empty stock retains sample");
    r.m.inventory.setItem(SUPPLY + 10, new ItemStack(Items.BRICKS, 45));
    h.assertValueEqual(r.m.materialCount(), 45, "refill anywhere in supply is recognized");
    h.assertTrue(r.m.inventory.getItem(MATERIAL).isEmpty(), "no fabricated real selection item");
    r.m.discard(); h.succeed();
  }

  @GameTest(template = ROOM)
  public static void liningDowngradeAndRemovalProtectAllStoredItems(GameTestHelper h) {
    var r = rig(h, 3); r.p.stopRiding();
    r.m.inventory.setItem(LINING, new ItemStack(dev.ic2.infrastructure.Infrastructure.BORING_LINING_ADVANCED.get()));
    r.m.inventory.setItem(supplySlot(53), new ItemStack(Items.BRICKS, 12));
    h.assertTrue(!r.m.canChange(LINING, new ItemStack(dev.ic2.infrastructure.Infrastructure.BORING_LINING.get())), "last advanced slot prevents downgrade");
    h.assertTrue(!r.m.canChange(LINING, ItemStack.EMPTY), "cannot hide stored supply");
    r.m.inventory.setItem(supplySlot(53), ItemStack.EMPTY);
    r.m.inventory.setItem(MATERIAL, new ItemStack(Items.BRICKS, 3));
    h.assertTrue(r.m.canChange(LINING, new ItemStack(dev.ic2.infrastructure.Infrastructure.BORING_LINING.get())), "base slots survive downgrade");
    h.assertTrue(!r.m.canChange(LINING, ItemStack.EMPTY), "base stock prevents removal");
    r.m.inventory.setItem(MATERIAL, ItemStack.EMPTY);
    h.assertTrue(r.m.canChange(LINING, ItemStack.EMPTY), "remembered sample does not obstruct removal");
    r.m.discard(); h.succeed();
  }

  private static BoringMenu menu(Rig r) {
    r.p.stopRiding(); r.p.setPos(r.m.position().add(0, 0, 3));
    var menu = new BoringMenu(7, r.p.getInventory(), r.m);
    r.p.containerMenu = menu; return menu;
  }

  @GameTest(template = ROOM)
  public static void hiddenTabAndPageRejectAllDirectInventoryClicks(GameTestHelper h) {
    var r = rig(h, 3); r.m.inventory.setItem(CARGO, new ItemStack(Items.DIAMOND, 17));
    r.m.inventory.setItem(CARGO + 27, new ItemStack(Items.EMERALD, 19)); var menu = menu(r);
    for (var input : net.minecraft.world.inventory.ContainerInput.values())
      menu.clicked(CARGO, 0, input, r.p);
    h.assertValueEqual(r.m.inventory.getItem(CARGO).getCount(), 17, "assembly cannot touch hidden cargo");
    h.assertTrue(menu.getCarried().isEmpty(), "hidden clicks create no carried stack");
    menu.clickMenuButton(r.p, 11);
    menu.clicked(CARGO + 27, 0, net.minecraft.world.inventory.ContainerInput.PICKUP, r.p);
    h.assertTrue(menu.getCarried().isEmpty(), "next page is inaccessible");
    menu.clicked(CARGO, 0, net.minecraft.world.inventory.ContainerInput.PICKUP, r.p);
    h.assertValueEqual(menu.getCarried().getCount(), 17, "visible cargo works");
    menu.clicked(CARGO, 0, net.minecraft.world.inventory.ContainerInput.PICKUP, r.p);
    menu.clickMenuButton(r.p, 21);
    menu.clicked(CARGO + 27, 0, net.minecraft.world.inventory.ContainerInput.PICKUP, r.p);
    h.assertValueEqual(menu.getCarried().getCount(), 19, "next page opens intentionally");
    r.m.discard(); h.succeed();
  }

  @GameTest(template = ROOM)
  public static void sampleSelectionNeverConsumesOrDuplicatesCarriedItems(GameTestHelper h) {
    var r = rig(h, 3); environmental(r); var menu = menu(r); menu.clickMenuButton(r.p, 12);
    var bricks = new ItemStack(Items.BRICKS, 23);
    menu.setCarried(bricks.copy());
    menu.clicked(BoringMenu.SAMPLE, 0, net.minecraft.world.inventory.ContainerInput.PICKUP, r.p);
    h.assertValueEqual(menu.getCarried().getCount(), 23, "selection consumes nothing");
    h.assertTrue(r.m.liningMaterial().is(Items.BRICKS), "new selection saved");
    h.assertValueEqual(r.m.inventory.getItem(MATERIAL).getCount(), 64, "old stock remains physical");
    menu.setCarried(ItemStack.EMPTY);
    for (var input : net.minecraft.world.inventory.ContainerInput.values())
      menu.clicked(BoringMenu.SAMPLE, 0, input, r.p);
    h.assertTrue(menu.getCarried().isEmpty(), "sample is not obtainable by any click type");
    h.assertTrue(menu.quickMoveStack(r.p, BoringMenu.SAMPLE).isEmpty(), "sample cannot shift transfer");
    menu.clicked(BoringMenu.SAMPLE, 1, net.minecraft.world.inventory.ContainerInput.PICKUP, r.p);
    h.assertTrue(r.m.liningMaterial().isEmpty(), "right click clears selection only");
    r.m.discard(); h.succeed();
  }

  @GameTest(template = ROOM)
  public static void shiftTransferRoutesOnlyToVisibleWarehouse(GameTestHelper h) {
    var r = rig(h, 3); environmental(r); var menu = menu(r);
    int playerSlot = BoringMenu.PLAYER;
    r.p.getInventory().setItem(9, new ItemStack(Items.BRICKS, 37));
    h.assertTrue(menu.quickMoveStack(r.p, playerSlot).isEmpty(), "assembly does not silently fill warehouses");
    menu.clickMenuButton(r.p, 11); menu.clickMenuButton(r.p, 21);
    h.assertTrue(!menu.quickMoveStack(r.p, playerSlot).isEmpty(), "shift fills viewed cargo page");
    h.assertValueEqual(r.m.inventory.getItem(CARGO + 27).getCount(), 37, "page two destination");
    h.assertTrue(r.m.inventory.getItem(CARGO).isEmpty(), "page one unaffected");
    r.p.getInventory().setItem(9, new ItemStack(Items.BRICKS, 23));
    menu.clickMenuButton(r.p, 12);
    h.assertTrue(!menu.quickMoveStack(r.p, playerSlot).isEmpty(), "shift into independent supply");
    h.assertValueEqual(r.m.inventory.getItem(SUPPLY).getCount(), 23, "separate supply slot");
    h.assertValueEqual(r.m.inventory.getItem(CARGO + 27).getCount(), 37, "cargo unchanged by supply input");
    r.m.discard(); h.succeed();
  }

  @GameTest(template = ROOM)
  public static void oldInventoryMigrationConservesComponentsAndAllItems(GameTestHelper h) {
    var r = rig(h, 3); environmental(r); material(r, new ItemStack(Items.BRICKS, 12));
    var named = new ItemStack(Items.BRICKS, 5);
    named.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("keep"));
    r.m.inventory.setItem(CARGO, new ItemStack(Items.BRICKS, 64));
    r.m.inventory.setItem(CARGO + 1, named.copy());
    r.m.inventory.setItem(35, new ItemStack(Items.DIAMOND, 41));
    var out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, h.getLevel().registryAccess()); r.m.save(out);
    var tag = out.buildResult(); tag.remove("StorageVersion"); tag.remove("LiningMaterial");
    var restored = new BoringMachineEntity(dev.ic2.infrastructure.Infrastructure.BORING_ENTITY.get(), h.getLevel());
    restored.load(TagValueInput.create(ProblemReporter.DISCARDING, h.getLevel().registryAccess(), tag));
    h.assertValueEqual(restored.materialCount(), 76, "old selection and matching cargo migrated once");
    h.assertTrue(restored.inventory.getItem(CARGO).isEmpty(), "migrated original removed");
    h.assertTrue(ItemStack.matches(restored.inventory.getItem(CARGO + 1), named), "different components remain cargo");
    h.assertValueEqual(restored.inventory.getItem(35).getCount(), 41, "last legacy cargo slot retained");
    var again = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, h.getLevel().registryAccess()); restored.save(again);
    restored.load(TagValueInput.create(ProblemReporter.DISCARDING, h.getLevel().registryAccess(), again.buildResult()));
    h.assertValueEqual(restored.materialCount(), 76, "migration not repeated after new save");
    r.m.discard(); h.succeed();
  }

  @GameTest(template = ROOM)
  public static void expandedStorageSavesHighSlotIdsAndEmptySelectionStock(GameTestHelper h) {
    var r = rig(h, 3); r.m.inventory.setItem(LINING, new ItemStack(dev.ic2.infrastructure.Infrastructure.BORING_LINING_ADVANCED.get()));
    r.m.inventory.setItem(CARGO_LIMIT - 1, new ItemStack(Items.DIAMOND, 17));
    r.m.inventory.setItem(supplySlot(53), new ItemStack(Items.BRICKS, 31));
    r.m.selectMaterial(new ItemStack(Items.OAK_PLANKS));
    r.m.toggleAutomatic(r.p);
    var out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, h.getLevel().registryAccess()); r.m.save(out);
    var restored = new BoringMachineEntity(dev.ic2.infrastructure.Infrastructure.BORING_ENTITY.get(), h.getLevel());
    restored.load(TagValueInput.create(ProblemReporter.DISCARDING, h.getLevel().registryAccess(), out.buildResult()));
    h.assertValueEqual(restored.inventory.getItem(CARGO_LIMIT - 1).getCount(), 17, "last cargo retained");
    h.assertValueEqual(restored.inventory.getItem(supplySlot(53)).getCount(), 31, "slot above byte range retained");
    h.assertTrue(restored.liningMaterial().is(Items.OAK_PLANKS) && restored.materialCount() == 0, "empty selected material remembered");
    h.assertTrue(!restored.automatic(), "automatic command never restored");
    r.m.discard(); h.succeed();
  }

  @GameTest(template = ROOM)
  public static void automaticDrivingContinuesWithNeutralHeartbeat(GameTestHelper h) {
    var r = rig(h, 3); layer(r, Blocks.STONE, 3); layer(r, Blocks.STONE, 4); var start = r.m.anchor();
    r.m.toggleAutomatic(r.p);
    for (int i = 0; i < 80; i++) { r.m.input(r.p, 0); r.m.tick(); }
    h.assertTrue(r.m.automatic() && r.m.anchor().equals(start.north(2)), "no held W needed for consecutive steps");
    h.assertValueEqual(count(r.m, Items.COBBLESTONE), 18, "each face collected once");
    r.m.toggleAutomatic(r.p); var position = r.m.position();
    for (int i = 0; i < 10; i++) { r.m.input(r.p, 0); r.m.tick(); }
    h.assertTrue(!r.m.automatic() && position.equals(r.m.position()), "toggle off stops and stays stopped");
    r.m.discard(); h.succeed();
  }

  @GameTest(template = ROOM)
  public static void turboAutomaticWaitsForBatteryAndResumes(GameTestHelper h) {
    var r = rig(h, 7);
    layer(r, Blocks.STONE, 3);
    layer(r, Blocks.STONE, 4);
    r.m.speedGear = 2;
    int stepCost = 15760;
    int travelTicks = 24;
    int waitTicks = 7;
    r.m.energy = stepCost - 512;
    ElectricItem.manager.charge(r.m.inventory.getItem(BATTERY), 40000, Integer.MAX_VALUE, true, false);
    var start = r.m.anchor();
    r.m.toggleAutomatic(r.p);
    for (int tick = 0; tick < travelTicks; tick++) {
      r.m.input(r.p, 0);
      r.m.tick();
    }
    h.assertTrue(r.m.anchor().equals(start.north()), "first turbo step completed in 24 ticks");
    var nextFace = r.m.cell(0, 1, 3);
    for (int tick = 0; tick < waitTicks; tick++) {
      r.m.input(r.p, 0);
      r.m.tick();
      h.assertTrue(r.m.status().equals("charging") && r.m.automatic(),
          "the battery can cover the next step, so cruise waits for its output");
      h.assertTrue(!r.m.inTransit() && r.m.level().getBlockState(nextFace).is(Blocks.STONE),
          "the next face stays intact during charging");
      h.assertValueEqual(r.m.inventory.getItem(HEAD).getDamageValue(), 98, "no wear while waiting");
      assertPowerMessage(h, r, "charging", stepCost, 3472 - 512 * tick);
    }
    for (int tick = 0; tick < travelTicks; tick++) {
      r.m.input(r.p, 0);
      r.m.tick();
    }
    h.assertTrue(r.m.automatic() && r.m.anchor().equals(start.north(2)), "second step resumes on its own");
    double remaining = r.m.energy + ElectricItem.manager.getCharge(r.m.inventory.getItem(BATTERY));
    h.assertTrue(remaining == stepCost - 512 + 40000 - 2 * stepCost, "only two completed steps cost EU");
    h.assertValueEqual(r.m.inventory.getItem(HEAD).getDamageValue(), 196, "each layer wears the head once");
    r.m.discard();
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void turboAutomaticStopsWhenBatteryCannotCoverStep(GameTestHelper h) {
    var r = rig(h, 3);
    layer(r, Blocks.STONE, 3);
    r.m.speedGear = 2;
    r.m.energy = 100;
    var battery = r.m.inventory.getItem(BATTERY);
    ElectricItem.manager.charge(battery, 2859, Integer.MAX_VALUE, true, false);
    var face = r.m.cell(0, 1, 3);
    r.m.toggleAutomatic(r.p);
    r.m.tick();
    h.assertTrue(!r.m.automatic() && r.m.status().equals("energy"), "combined energy is one EU short");
    assertPowerMessage(h, r, "energy", 2960, 1);
    h.assertTrue(!r.m.inTransit() && r.m.level().getBlockState(face).is(Blocks.STONE), "no excavation");
    h.assertTrue(r.m.energy + ElectricItem.manager.getCharge(battery) == 2959, "no work EU deducted");
    r.m.discard();
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void stepBeyondBufferCapacityReportsHowMuchTooLarge(GameTestHelper h) {
    var r = rig(h, 7);
    environmental(r);
    naturalRoof(r);
    r.m.speedGear = 2;
    material(r, new ItemStack(Items.STONE_BRICKS, 64));
    layer(r, Blocks.WATER, 3);
    layer(r, Blocks.WATER, 4);
    var face = r.m.cell(0, 1, 3);
    h.assertTrue(!advance(r), "full buffer cannot pay for this step");
    h.assertTrue(r.m.status().equals("energy_capacity"), "a larger battery alone cannot pay");
    assertPowerMessage(h, r, "energy_capacity", 70640, 5104);
    h.assertTrue(r.m.energy == 65536 && h.getLevel().getFluidState(face).isSource(),
        "no partial payment or excavation");
    r.m.discard();
    h.succeed();
  }

  private static void assertPowerMessage(
      GameTestHelper h, Rig r, String status, int cost, int deficit) {
    var server = new BoringMenu(1, r.p.getInventory(), r.m);
    var client = new BoringMenu(1, r.p.getInventory());
    for (int i = 0; i < server.data.getCount(); i++)
      client.data.set(i, (short) server.data.get(i));
    var details = (net.minecraft.network.chat.contents.TranslatableContents) client.statusMessage().getContents();
    h.assertValueEqual(details.getKey(), "boring.ic2_infrastructure." + status, "correct power status");
    h.assertValueEqual(details.getArgs()[0], cost, "full step cost survives signed-short sync");
    h.assertValueEqual(details.getArgs()[1], deficit, "exact deficit survives signed-short sync");
  }

  @GameTest(template = ROOM)
  public static void turboAutomaticCanWaitForBatteryAndGeneratorTogether(GameTestHelper h) {
    var r = rig(h, 3);
    layer(r, Blocks.STONE, 3);
    r.m.speedGear = 2;
    r.m.energy = 0;
    r.m.inventory.setItem(REAR, new ItemStack(dev.ic2.infrastructure.Infrastructure.BORING_GENERATOR.get()));
    r.m.inventory.setItem(FUEL, new ItemStack(Items.STICK, 2));
    var battery = new ItemStack(Ic2Items.RE_BATTERY);
    ElectricItem.manager.charge(battery, 1000, Integer.MAX_VALUE, true, false);
    r.m.inventory.setItem(BATTERY, battery);
    var start = r.m.anchor();
    r.m.toggleAutomatic(r.p);
    for (int tick = 0; tick < 195; tick++) {
      r.m.input(r.p, 0);
      r.m.tick();
      h.assertTrue(r.m.automatic() && r.m.status().equals("charging") && !r.m.inTransit(),
          "wait for both the burning fuel and the reserve fuel to feed the buffer");
    }
    h.assertTrue(r.m.energy == 2950 && r.m.inventory.getItem(FUEL).isEmpty(), "last stick is still burning");
    for (int tick = 0; tick < 10; tick++) {
      r.m.input(r.p, 0);
      r.m.tick();
    }
    h.assertTrue(r.m.anchor().equals(start.north()) && r.m.energy == 40, "generator and battery pay for one step");
    r.m.discard();
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void automaticLeaseExpiryAndReverseCancelCruise(GameTestHelper h) {
    var r = rig(h, 3); layer(r, Blocks.STONE, 3); r.m.toggleAutomatic(r.p);
    for (int i = 0; i < 9; i++) r.m.tick();
    h.assertTrue(!r.m.automatic(), "lease expiry turns automatic off");
    var position = r.m.position(); r.m.input(r.p, 0); r.m.tick();
    h.assertTrue(r.m.position().equals(position), "neutral reconnection never restarts");
    r.m.toggleAutomatic(r.p); r.m.input(r.p, -1); r.m.tick();
    h.assertTrue(!r.m.automatic() && r.m.position().z > position.z, "reverse cancels and returns smoothly");
    r.m.discard(); h.succeed();
  }

  @GameTest(template = ROOM)
  public static void automaticFullCargoStopsUntilExplicitRestart(GameTestHelper h) {
    var r = rig(h, 3); layer(r, Blocks.STONE, 3);
    for (int i = CARGO; i < r.m.cargoEnd(); i++) r.m.inventory.setItem(i, new ItemStack(Items.DIRT, 64));
    r.m.toggleAutomatic(r.p); r.m.tick();
    h.assertTrue(!r.m.automatic() && r.m.status().equals("cargo"), "full cargo ends auto mode");
    h.assertTrue(r.m.energy == 65536 && r.m.inventory.getItem(HEAD).getDamageValue() == 0, "failed work spends nothing");
    r.m.inventory.setItem(CARGO, ItemStack.EMPTY); var position = r.m.position();
    for (int i = 0; i < 10; i++) { r.m.input(r.p, 0); r.m.tick(); }
    h.assertTrue(position.equals(r.m.position()), "clearing cargo does not restart");
    r.m.toggleAutomatic(r.p); r.m.tick();
    h.assertTrue(r.m.automatic() && !r.m.position().equals(position), "explicit restart works");
    r.m.discard(); h.succeed();
  }

  @GameTest(template = ROOM)
  public static void automaticMaterialShortagePreservesWorldAndSelection(GameTestHelper h) {
    var r = rig(h, 3); fullLiningTerrain(r); material(r, new ItemStack(Items.BRICKS, 15));
    var wall = r.m.cell(-2, 1, 3); r.m.toggleAutomatic(r.p); r.m.tick();
    h.assertTrue(!r.m.automatic() && r.m.status().equals("material"), "supply shortage turns auto off");
    h.assertTrue(h.getLevel().getBlockState(wall).is(Blocks.DEEPSLATE), "no partial lining");
    h.assertValueEqual(r.m.materialCount(), 15, "no partial consumption");
    r.m.discard(); h.succeed();
  }

  @GameTest(template = ROOM)
  public static void automaticBrokenHeadKeepsFinalLootAndStops(GameTestHelper h) {
    var r = rig(h, 3); layer(r, Blocks.STONE, 3); var position = r.m.position();
    r.m.inventory.getItem(HEAD).setDamageValue(8191); r.m.toggleAutomatic(r.p); r.m.tick();
    h.assertTrue(!r.m.automatic() && r.m.status().equals("head_broken"), "broken head turns auto off");
    h.assertTrue(r.m.position().equals(position) && r.m.inventory.getItem(HEAD).isEmpty(), "head disappears before travel");
    h.assertValueEqual(count(r.m, Items.COBBLESTONE), 9, "final drops retained");
    r.m.discard(); h.succeed();
  }

  @GameTest(template = ROOM)
  public static void automaticEnergyEquipmentAndObstaclesStop(GameTestHelper h) {
    for (int reason = 0; reason < 3; reason++) {
      var r = rig(h, 3); layer(r, reason == 2 ? Blocks.BEDROCK : Blocks.STONE, 3);
      if (reason == 0) r.m.energy = 0;
      if (reason == 1) r.m.inventory.setItem(DRILL, ItemStack.EMPTY);
      var position = r.m.position(); r.m.toggleAutomatic(r.p); r.m.tick();
      h.assertTrue(!r.m.automatic() && position.equals(r.m.position()), "failed precondition stops cruise " + reason);
      h.assertTrue(r.m.status().equals(reason == 0 ? "energy" : reason == 1 ? "equipment" : "protected"), "visible stop reason");
      r.p.stopRiding(); r.m.discard(); r.p.discard();
    }
    h.succeed();
  }

  @GameTest(template = ROOM)
  public static void automaticDismountAndOpenMenuCancelImmediately(GameTestHelper h) {
    var r = rig(h, 3); layer(r, Blocks.STONE, 3); r.m.toggleAutomatic(r.p); r.m.tick();
    r.p.stopRiding(); var position = r.m.position(); r.m.tick();
    h.assertTrue(!r.m.automatic() && position.equals(r.m.position()), "dismounted machine remains stationary");
    r.p.startRiding(r.m); r.m.toggleAutomatic(r.p); r.m.open(r.p);
    h.assertTrue(!r.m.automatic() && !r.m.isVehicle(), "original menu entry stops and dismounts");
    h.assertTrue(r.p.containerMenu instanceof BoringMenu, "original menu entry retained");
    r.m.discard(); h.succeed();
  }

  @GameTest(template = ROOM)
  public static void checkboxBoardStartsAutomaticAndStatusLinksSelectTab(GameTestHelper h) {
    var r = rig(h, 3); var menu = menu(r);
    r.m.status("material"); menu.clickMenuButton(r.p, 5);
    h.assertValueEqual(menu.tab(), 2, "material warning opens supply tab");
    r.m.status("cargo"); menu.clickMenuButton(r.p, 5);
    h.assertValueEqual(menu.tab(), 1, "cargo warning opens cargo tab");
    menu.clickMenuButton(r.p, 10); menu.clickMenuButton(r.p, 4); menu.clickMenuButton(r.p, 2);
    h.assertTrue(r.m.automatic() && r.m.getControllingPassenger() == r.p, "checkbox and boarding enable automatic driving");
    r.m.discard(); h.succeed();
  }

}
