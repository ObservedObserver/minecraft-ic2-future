package dev.music.test;

import dev.music.*;
import java.util.*;
import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.PoiTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.npc.villager.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.trading.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

@Mod("music_tests")
public final class MusicTests {
    private static final Map<String, Consumer<GameTestHelper>> CASES = new LinkedHashMap<>();
    // Ordinary items stand in for records only in service fixtures; production has no fake songs.
    private static final List<Item> FIXTURES = List.of(Items.APPLE, Items.CARROT, Items.POTATO, Items.BEETROOT,
        Items.WHEAT, Items.BREAD, Items.COAL, Items.CHARCOAL, Items.IRON_INGOT, Items.GOLD_INGOT, Items.DIAMOND, Items.LAPIS_LAZULI);
    private static List<RecordTrades.Disc> discs() {
        return FIXTURES.stream().map(i -> new RecordTrades.Disc(i, i == Items.DIAMOND ? 4 : 1)).toList();
    }
    static {
        CASES.put("novice_catalog", MusicTests::novice);
        CASES.put("all_songs_at_two", MusicTests::allSongs);
        CASES.put("same_price_selection", MusicTests::selection);
        CASES.put("expansion_preserves_stock", MusicTests::expansion);
        CASES.put("price_change_preserves_stock", MusicTests::repricing);
        CASES.put("offers_save_reload", MusicTests::saveReload);
        CASES.put("ticket_native_purchase_and_upgrade", MusicTests::purchase);
        CASES.put("hero_fixed_prices", MusicTests::hero);
        CASES.put("ordinary_villager_unchanged", MusicTests::ordinary);
        CASES.put("workstation_registration", MusicTests::workstation);
        CASES.put("native_restock", MusicTests::restock);
        CASES.put("insufficient_payment", MusicTests::insufficient);
    }
    public MusicTests(IEventBus bus) { bus.addListener(this::functions); bus.addListener(this::tests); }
    private void functions(RegisterEvent event) {
        if (event.getRegistryKey() == Registries.TEST_FUNCTION)
            CASES.forEach((name, test) -> event.register(Registries.TEST_FUNCTION, Music.id(name), () -> test));
    }
    private void tests(RegisterGameTestsEvent event) {
        var env = event.registerEnvironment(Music.id("tests"), new TestEnvironmentDefinition.AllOf(List.of()));
        CASES.forEach((name, test) -> event.registerTest(Music.id(name), new FunctionGameTestInstance(
            ResourceKey.create(Registries.TEST_FUNCTION, Music.id(name)), new TestData<>(env, Music.id("empty"), 200, 0, true))));
    }
    private static void check(boolean condition, String message) { if (!condition) throw new IllegalStateException(message); }
    private static Villager merchant(GameTestHelper h) {
        Villager v = new Villager(EntityTypes.VILLAGER, h.getLevel());
        v.setVillagerData(v.getVillagerData().withProfession(Music.MERCHANT).withLevel(1));
        v.setPos(h.absoluteVec(new net.minecraft.world.phys.Vec3(2, 2, 2)));
        return v;
    }
    private static void novice(GameTestHelper h) {
        var v = merchant(h); var offers = v.getOffers();
        check(offers.size() == 3, "Exactly three novice trades");
        check(offers.get(0).getResult().is(Music.TICKET.get()) && offers.get(0).getCostA().getCount() == 64, "64 emeralds per ticket");
        check(offers.get(1).getResult().is(Items.JUKEBOX) && offers.get(2).getResult().is(Items.NOTE_BLOCK), "Equipment available");
        check(v.getOffers().get(0) == offers.get(0), "Stable offer identity"); h.succeed();
    }
    private static void allSongs(GameTestHelper h) {
        var offers = new MerchantOffers(); RecordTrades.reconcile(offers, 1, discs());
        check(offers.size() == 3, "No records at level one");
        for (int level = 2; level <= 5; level++) {
            RecordTrades.reconcile(offers, level, discs());
            check(offers.size() == 15, "Every track available at every level from two");
            for (int i = 0; i < FIXTURES.size(); i++) check(offers.get(i+3).getResult().is(FIXTURES.get(i)), "Stable full catalogue order");
        }
        h.succeed();
    }
    private static void selection(GameTestHelper h) {
        var offers = new MerchantOffers(); RecordTrades.reconcile(offers, 2, discs());
        for (int i = 3; i < offers.size(); i++) {
            var o = offers.get(i);
            var selected = offers.getRecipeFor(o.getCostA(), ItemStack.EMPTY, i);
            check(selected == o, "Same-price choices preserve selected song");
            var input = o.getCostA();
            check(o.take(input, ItemStack.EMPTY) && input.isEmpty(), "Exact ticket consumption");
            check(o.assemble().is(FIXTURES.get(i-3)), "Correct output");
        }
        h.succeed();
    }
    private static void expansion(GameTestHelper h) {
        var offers = new MerchantOffers(); RecordTrades.reconcile(offers, 2, discs().subList(0, 2));
        var old = offers.get(3); old.setToOutOfStock();
        RecordTrades.reconcile(offers, 2, discs()); RecordTrades.reconcile(offers, 2, discs());
        check(offers.size() == 15 && offers.get(3) == old && old.isOutOfStock(), "Added tracks do not duplicate or restock existing offers"); h.succeed();
    }
    private static void repricing(GameTestHelper h) {
        var offers = new MerchantOffers(); RecordTrades.reconcile(offers, 2, List.of(new RecordTrades.Disc(Items.APPLE, 2)));
        offers.get(3).setToOutOfStock();
        RecordTrades.reconcile(offers, 2, List.of(new RecordTrades.Disc(Items.APPLE, 3)));
        check(offers.get(3).getCostA().getCount() == 3 && offers.get(3).isOutOfStock(), "Repricing does not reset sold stock"); h.succeed();
    }
    private static void saveReload(GameTestHelper h) {
        var offers = new MerchantOffers(); RecordTrades.reconcile(offers, 2, discs()); offers.get(4).increaseUses();
        var ops = h.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
        var encoded = MerchantOffers.CODEC.encodeStart(ops, offers).getOrThrow();
        var loaded = MerchantOffers.CODEC.parse(ops, encoded).getOrThrow();
        RecordTrades.reconcile(loaded, 2, discs());
        check(loaded.size() == 15 && loaded.get(4).getUses() == 1 && loaded.get(13).getCostA().getCount() == 4, "Saved uses and tier price preserved"); h.succeed();
    }
    private static void purchase(GameTestHelper h) {
        var v = merchant(h); var p = h.makeMockServerPlayerInLevel();
        v.setTradingPlayer(p); var menu = new MerchantMenu(1, p.getInventory(), v); p.containerMenu = menu;
        int purchases = 0;
        while (v.getVillagerData().level() < 2 && purchases < 10) {
            menu.setSelectionHint(0); menu.getSlot(0).set(new ItemStack(Items.EMERALD, 64)); menu.updateSellItem();
            check(menu.getSlot(2).getItem().is(Music.TICKET.get()), "Native menu offers ticket");
            menu.clicked(2, 0, ContainerInput.PICKUP, p); purchases++;
            check(menu.getSlot(0).getItem().isEmpty(), "Native result click consumes 64 emeralds");
        }
        check(v.getVillagerData().level() == 2 && purchases == 5, "Five ticket purchases unlock apprentice");
        check(menu.getCarried().is(Music.TICKET.get()) && menu.getCarried().getCount() == 5, "Purchased tickets retained");
        check(v.getOffers().get(0).getUses() == 5, "No free stock from level-up"); h.succeed();
    }
    private static void hero(GameTestHelper h) {
        var v = merchant(h); var p = h.makeMockServerPlayerInLevel();
        p.addEffect(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, 600, 4));
        v.mobInteract(p, InteractionHand.MAIN_HAND);
        check(v.getOffers().get(0).getCostA().getCount() == 64, "Hero does not discount ticket");
        check(v.getOffers().get(1).getCostA().getCount() == Music.CATALOG.economy().jukebox_emeralds(), "Fixed equipment price"); h.succeed();
    }
    private static void ordinary(GameTestHelper h) {
        var v = merchant(h);
        v.setVillagerData(v.getVillagerData().withProfession(h.getLevel().registryAccess(), VillagerProfession.FARMER));
        check(!v.getOffers().isEmpty() && v.getOffers().stream().noneMatch(o -> o.getResult().is(Music.TICKET.get())), "Farmer trades untouched"); h.succeed();
    }
    private static void workstation(GameTestHelper h) {
        var poi = PoiTypes.forState(Music.CABINET.get().defaultBlockState()).orElseThrow();
        check(poi.is(PoiTypeTags.ACQUIRABLE_JOB_SITE), "Cabinet registered as acquirable job site");
        check(Music.MERCHANT.get().heldJobSite().test(poi) && Music.MERCHANT.get().acquirableJobSite().test(poi), "Profession recognizes cabinet");
        for (var direction : net.minecraft.core.Direction.Plane.HORIZONTAL) {
            var state = Music.CABINET.get().defaultBlockState().setValue(RecordCabinetBlock.FACING, direction);
            check(PoiTypes.forState(state).orElseThrow().is(Music.POI.unwrapKey().orElseThrow()), "Every facing remains a working job site");
            check(state.rotate(net.minecraft.world.level.block.Rotation.CLOCKWISE_90).getValue(RecordCabinetBlock.FACING) == direction.getClockWise(), "Cabinet rotates its front");
        }
        h.succeed();
    }
    private static void restock(GameTestHelper h) {
        var v = merchant(h); var first = v.getOffers().get(0); first.setToOutOfStock();
        check(v.getOffers().get(0).isOutOfStock(), "Opening does not refill stock");
        v.restock();
        check(!first.isOutOfStock() && first.getCostA().getCount() == 64, "Native restock keeps fixed price"); h.succeed();
    }
    private static void insufficient(GameTestHelper h) {
        var offer = merchant(h).getOffers().get(0); var shortStack = new ItemStack(Items.EMERALD, 63);
        check(!offer.take(shortStack, ItemStack.EMPTY) && shortStack.getCount() == 63, "Insufficient emeralds unchanged");
        var offers = new MerchantOffers(); RecordTrades.reconcile(offers, 2, List.of(new RecordTrades.Disc(Items.APPLE, 4)));
        var tickets = new ItemStack(Music.TICKET.get(), 3);
        check(!offers.get(3).take(tickets, ItemStack.EMPTY) && tickets.getCount() == 3, "Insufficient tickets unchanged"); h.succeed();
    }
}
