package dev.firearms;

import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.*;

@Mod(Firearms.ID)
public final class Firearms {
    public static final String ID = "firearms";
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    public static final DeferredRegister<DataComponentType<?>> COMPONENTS = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, ID);
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> ROUNDS = COMPONENTS.register("rounds", () -> DataComponentType.<Integer>builder().persistent(Codec.intRange(0,30)).networkSynchronized(ByteBufCodecs.VAR_INT).build());
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> INSERTED = COMPONENTS.register("inserted", () -> DataComponentType.<Boolean>builder().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());
    public static final DeferredItem<Item> CARBINE = ITEMS.registerItem("service_carbine", p -> new Item(p.stacksTo(1)));
    public static final DeferredItem<Item> AMMO = ITEMS.registerSimpleItem("rifle_round");
    public static final DeferredItem<MagazineItem> MAGAZINE = ITEMS.registerItem("carbine_magazine", p -> new MagazineItem(p.stacksTo(1)));
    public static final DeferredHolder<SoundEvent,SoundEvent> SHOT = sound("carbine_shot"), RELOAD = sound("carbine_reload"), EMPTY = sound("carbine_empty"), LOAD = sound("magazine_load"), HIT = sound("hit"), HEAD = sound("headshot"), DISTANT = sound("carbine_distant"), MAG_OUT = sound("mag_out"), MAG_IN = sound("mag_in"), BOLT = sound("bolt");
    private static DeferredHolder<SoundEvent,SoundEvent> sound(String s) { return SOUNDS.register(s, () -> SoundEvent.createVariableRangeEvent(id(s))); }
    public static Identifier id(String s) { return Identifier.fromNamespaceAndPath(ID,s); }
    public static int rounds(ItemStack s) { return Math.clamp(s.getOrDefault(ROUNDS.get(),0),0,30); }
    public static ItemStack magazine(int n) { ItemStack s = new ItemStack(MAGAZINE.get()); s.set(ROUNDS.get(),Math.clamp(n,0,30)); return s; }
    public Firearms(IEventBus bus) {
        COMPONENTS.register(bus); ITEMS.register(bus); SOUNDS.register(bus);
        TABS.register("main", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.firearms")).icon(() -> new ItemStack(CARBINE.get())).displayItems((p,out) -> { out.accept(CARBINE.get()); out.accept(MAGAZINE.get()); out.accept(magazine(30)); out.accept(AMMO.get()); }).build()); TABS.register(bus);
        bus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar("2").playToServer(GunInput.TYPE,GunInput.CODEC,GunInput::handle).playToClient(GunFeedback.TYPE,GunFeedback.CODEC,GunFeedback::handle));
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> { if(e.getEntity() instanceof net.minecraft.server.level.ServerPlayer p) GunService.tick(p); });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerRespawnEvent e) -> GunService.clear(e.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent e) -> GunService.clear(e.getEntity().getUUID()));
    }
}
