package ic2.core.gametest;

import ic2.api.crops.Crops;
import ic2.api.item.ElectricItem;
import ic2.compat.GameTest;
import ic2.core.IC2;
import ic2.core.block.tileentity.Ic2TileEntityBlock;
import ic2.core.crop.TileEntityCrop;
import ic2.core.ref.Ic2Blocks;
import ic2.core.ref.Ic2Items;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class CropFieldNotesGameTests {
  private static final BlockPos SOURCE = new BlockPos(1, 2, 1);
  private static final BlockPos TARGET = new BlockPos(3, 2, 1);
  private static final String SPECIES = "bell_chorus";

  private static TileEntityCrop rack(GameTestHelper h, BlockPos p) {
    h.setBlock(p.below(2), Blocks.END_STONE);
    h.setBlock(p.below(), Blocks.FARMLAND);
    h.setBlock(p.south().below(), Blocks.WATER);
    h.setBlock(
        p,
        Ic2Blocks.CROP_STICK.defaultBlockState().setValue(Ic2TileEntityBlock.CROSSING_BASE, false));
    return h.getBlockEntity(p, TileEntityCrop.class);
  }

  private static void use(GameTestHelper h, ServerPlayer p, BlockPos at) {
    var pos = h.absolutePos(at);
    p.setPos(Vec3.atCenterOf(pos).add(0, 0, 1));
    var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
    String held = p.getMainHandItem().toString();
    var result =
        p.gameMode.useItemOn(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
    h.assertTrue(
        result.consumesAction(),
        "server dispatcher: "
            + held
            + " on "
            + at
            + " state "
            + h.getBlockState(at)
            + " result "
            + result);
  }

  private static boolean knows(ServerPlayer p, String id) {
    var adv = p.level().getServer().getAdvancements().get(IC2.getIdentifier("field_notes/" + id));
    return p.getAdvancements().getOrStartProgress(adv).isDone();
  }

  private static ItemStack analyzer(ServerPlayer player) {
    ItemStack stack = new ItemStack(Ic2Items.CROPNALYZER);
    ElectricItem.manager.charge(stack, 100000, 2, true, false);
    player.setItemInHand(InteractionHand.MAIN_HAND, stack);
    return stack;
  }

  @GameTest(template = "gametest/empty7x7x7", batch = "crop_field_notes")
  public static void twoGrowersExchangeASeedAndKeepSeparateFieldNotes(GameTestHelper h) {
    var breeder = h.makeMockServerPlayerInLevel();
    var buyer = h.makeMockServerPlayerInLevel();
    breeder.setGameMode(GameType.SURVIVAL);
    buyer.setGameMode(GameType.SURVIVAL);
    var card = Crops.instance.getCropCard("ic2", SPECIES);
    // This fixture is a previously bred plant. The breeding tests exercise the first generation.
    var mother = rack(h, SOURCE).transformCropBlock(card, card.getMaxAge());
    mother.setStatGrowth(7);
    mother.setStatGain(11);
    mother.setStatResistance(31);
    mother.setScanLevel(4);
    var tool = analyzer(breeder);
    double charge = ElectricItem.manager.getCharge(tool);
    use(h, breeder, SOURCE);
    h.assertTrue(ElectricItem.manager.getCharge(tool) < charge, "scanning used electricity");
    h.assertTrue(
        knows(breeder, SPECIES) && !knows(buyer, SPECIES), "field note belongs to the reader");
    breeder.getAdvancements().save();
    breeder.getAdvancements().reload(h.getLevel().getServer().getAdvancements());
    h.assertTrue(
        knows(breeder, SPECIES), "discovery survived saving and reloading personal advancements");

    h.assertTrue(mother.pick(), "uprooted mature seed stock");
    var bag =
        h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(mother.getBlockPos())).stream()
            .filter(e -> e.getItem().is(Ic2Items.CROP_SEED_BACK))
            .findFirst()
            .orElseThrow();
    bag.setNoPickUpDelay();
    bag.playerTouch(breeder);
    var inventory = breeder.getInventory().getNonEquipmentItems();
    var received =
        inventory.stream().filter(s -> s.is(Ic2Items.CROP_SEED_BACK)).findFirst().orElseThrow();
    var traded = breeder.drop(received.split(1), false, net.minecraft.util.Prediction.SERVER_ONLY);
    traded.setNoPickUpDelay();
    traded.playerTouch(buyer);
    var purchased =
        buyer.getInventory().getNonEquipmentItems().stream()
            .filter(s -> s.is(Ic2Items.CROP_SEED_BACK))
            .findFirst()
            .orElseThrow();
    buyer.setItemInHand(InteractionHand.MAIN_HAND, purchased);
    rack(h, TARGET);
    use(h, buyer, TARGET);
    var offspring = h.getBlockEntity(TARGET, TileEntityCrop.class);
    h.assertTrue(
        offspring.getCrop() == card
            && offspring.getStatGrowth() == 7
            && offspring.getStatGain() == 11
            && offspring.getStatResistance() == 31
            && offspring.getScanLevel() == 4,
        "buyer planted traded genetics");
    h.assertTrue(!knows(buyer, SPECIES), "planting alone did not grant field notes");
    analyzer(buyer);
    use(h, buyer, TARGET);
    h.assertTrue(knows(buyer, SPECIES), "buyer discovered traded plant with their own analyzer");
    buyer.setShiftKeyDown(true);
    use(h, buyer, TARGET);
    h.succeed();
  }

  @GameTest(template = "gametest/empty7x7x7", batch = "crop_field_notes")
  public static void wildFloweringAzaleaDoesNotRecordACross(GameTestHelper h) {
    var p = h.makeMockServerPlayerInLevel();
    p.setGameMode(GameType.SURVIVAL);
    rack(h, SOURCE);
    p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Blocks.FLOWERING_AZALEA));
    use(h, p, SOURCE);
    analyzer(p);
    use(h, p, SOURCE);
    h.assertTrue(!knows(p, "flowering_azalea"), "wild specimen gives no recorded cross");
    h.succeed();
  }
}
