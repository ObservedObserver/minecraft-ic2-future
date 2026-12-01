package dev.music;

import com.google.common.collect.ImmutableSet;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.*;

@Mod(Music.ID)
public final class Music {
    public static final String ID = "music";
    public static final Catalog CATALOG = Catalog.load();
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    public static final DeferredRegister<PoiType> POIS = DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE, ID);
    public static final DeferredRegister<VillagerProfession> PROFESSIONS = DeferredRegister.create(Registries.VILLAGER_PROFESSION, ID);
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);
    public static final DeferredItem<Item> TICKET = ITEMS.registerSimpleItem("live_ticket");
    public static final DeferredBlock<RecordCabinetBlock> CABINET = BLOCKS.registerBlock("record_cabinet", RecordCabinetBlock::new,
        () -> BlockBehaviour.Properties.of().strength(2.5f).sound(SoundType.WOOD));
    public static final DeferredItem<BlockItem> CABINET_ITEM = ITEMS.registerSimpleBlockItem(CABINET);
    public static final DeferredHolder<PoiType, PoiType> POI = POIS.register("record_cabinet",
        () -> new PoiType(ImmutableSet.copyOf(CABINET.get().getStateDefinition().getPossibleStates()), 1, 1));
    public static final DeferredHolder<VillagerProfession, VillagerProfession> MERCHANT = PROFESSIONS.register("record_merchant",
        () -> new VillagerProfession(Component.translatable("entity.music.villager.record_merchant"),
            h -> h.is(POI.unwrapKey().orElseThrow()), h -> h.is(POI.unwrapKey().orElseThrow()), ImmutableSet.of(), ImmutableSet.of(),
            SoundEvents.VILLAGER_WORK_LIBRARIAN, new Int2ObjectOpenHashMap<>()));
    public static final Map<String, DeferredItem<Item>> DISCS = new LinkedHashMap<>();
    static {
        for (Catalog.Track track : CATALOG.tracks()) {
            SOUNDS.register("record." + track.id(), () -> SoundEvent.createVariableRangeEvent(id("record." + track.id())));
            DISCS.put(track.id(), ITEMS.registerItem("disc_" + track.id(),
                p -> new Item(p.stacksTo(1).jukeboxPlayable(ResourceKey.create(Registries.JUKEBOX_SONG, id(track.id()))))));
        }
        TABS.register("records", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.music"))
            .icon(() -> new ItemStack(TICKET.get())).displayItems((p, out) -> {
                out.accept(TICKET.get()); out.accept(CABINET_ITEM.get()); DISCS.values().forEach(i -> out.accept(i.get()));
            }).build());
    }
    public Music(IEventBus bus) {
        BLOCKS.register(bus); ITEMS.register(bus); POIS.register(bus);
        PROFESSIONS.register(bus); SOUNDS.register(bus); TABS.register(bus);
    }
    public static Identifier id(String path) { return Identifier.fromNamespaceAndPath(ID, path); }
}
