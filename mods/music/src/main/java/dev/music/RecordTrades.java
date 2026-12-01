package dev.music;

import java.util.*;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.*;
import net.minecraft.world.item.trading.*;

/** Stable catalogue order; reconciliation preserves uses and demand across catalogue upgrades. */
public final class RecordTrades {
    public record Disc(Item item, int tickets) {
        public Disc {
            if (tickets < 1 || tickets > 64) throw new IllegalArgumentException("Ticket price must fit one stack");
        }
    }
    private record Listing(Item payment, int count, Item result, int stock, int xp) {}
    public static boolean owns(Villager villager) {
        return villager.getVillagerData().profession().is(Music.MERCHANT.unwrapKey().orElseThrow());
    }
    public static void reconcile(Villager villager, MerchantOffers offers) {
        var discs = Music.CATALOG.tracks().stream()
            .map(t -> new Disc(Music.DISCS.get(t.id()).get(), t.tickets())).toList();
        reconcile(offers, villager.getVillagerData().level(), discs);
    }
    public static void reconcile(MerchantOffers offers, int level, List<Disc> discs) {
        var e = Music.CATALOG.economy();
        List<Listing> desired = new ArrayList<>();
        desired.add(new Listing(Items.EMERALD, 64, Music.TICKET.get(), e.ticket_stock(), e.ticket_xp()));
        desired.add(new Listing(Items.EMERALD, e.jukebox_emeralds(), Items.JUKEBOX, e.equipment_stock(), e.equipment_xp()));
        desired.add(new Listing(Items.EMERALD, e.note_block_emeralds(), Items.NOTE_BLOCK, e.equipment_stock(), e.equipment_xp()));
        if (level >= 2) for (Disc disc : discs)
            desired.add(new Listing(Music.TICKET.get(), disc.tickets(), disc.item(), e.disc_stock(), e.disc_xp()));
        Map<Item, MerchantOffer> previous = new IdentityHashMap<>();
        for (MerchantOffer offer : offers) previous.putIfAbsent(offer.getResult().getItem(), offer);
        List<MerchantOffer> next = new ArrayList<>();
        for (Listing listing : desired) {
            MerchantOffer old = previous.get(listing.result());
            if (old != null && old.getBaseCostA().is(listing.payment()) && old.getBaseCostA().getCount() == listing.count()
                && old.getResult().getCount() == 1 && old.getCostB().isEmpty()
                && old.getMaxUses() == listing.stock() && old.getXp() == listing.xp() && old.getPriceMultiplier() == 0f) {
                next.add(old);
            } else {
                next.add(new MerchantOffer(new ItemCost(listing.payment(), listing.count()), Optional.empty(),
                    new ItemStack(listing.result()), old == null ? 0 : old.getUses(), listing.stock(), listing.xp(), 0f,
                    old == null ? 0 : old.getDemand()));
            }
        }
        // Preserve object identity when unchanged, including during an active menu transaction.
        if (!offers.equals(next)) { offers.clear(); offers.addAll(next); }
    }
    private RecordTrades() {}
}
