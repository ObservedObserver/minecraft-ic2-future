package dev.firearms.test;
import dev.firearms.*;
import java.util.*;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
@Mod("firearms_tests")
public final class CarbineTests {
    static final Map<String,Consumer<GameTestHelper>> CASES=new LinkedHashMap<>();
    static {
        VulcanTests.install(CASES);
        FlamethrowerTests.install(CASES);HeavyMachineGunTests.install(CASES);SurvivalTests.install(CASES);AmmunitionTests.install(CASES);VisualTests.install(CASES);ShoulderTests.install(CASES);CaliberTests.install(CASES);RifleTests.install(CASES);AttachmentTests.install(CASES);ExpandedMagazineTests.install(CASES);AimGlassTests.install(CASES);
        CASES.put("magazine_load_conserves",h->{var p=player(h);var m=Firearms.magazine(28);p.getInventory().setItem(1,new ItemStack(Firearms.AMMO.get(),5));check(MagazineItem.loadOne(p,m)&&MagazineItem.loadOne(p,m),"load two");check(!MagazineItem.loadOne(p,m)&&Firearms.rounds(m)==30&&p.getInventory().getItem(1).getCount()==3,"full stops, no loss");h.succeed();});
        CASES.put("magazine_without_ammo",h->{var p=player(h);var m=Firearms.magazine(5);check(!MagazineItem.loadOne(p,m)&&Firearms.rounds(m)==5,"no free ammo");h.succeed();});
        CASES.put("empty_reload",h->{var p=player(h);p.getInventory().setItem(1,Firearms.magazine(30));check(GunService.reload(p),"start");advance(p,56);check(Firearms.rounds(p.getMainHandItem())==30&&p.getInventory().getItem(1).isEmpty(),"insert existing magazine");h.succeed();});
        CASES.put("full_inventory_swap",h->{var p=player(h);loaded(p,18);for(int i=1;i<36;i++)p.getInventory().setItem(i,new ItemStack(Items.STONE,64));p.getInventory().setItem(10,Firearms.magazine(30));check(GunService.reload(p),"full inventory accepts exchange");advance(p,44);check(Firearms.rounds(p.getMainHandItem())==30&&Firearms.rounds(p.getInventory().getItem(10))==18,"preserve old partial magazine");h.succeed();});
        CASES.put("cancel_reload",h->{var p=player(h);loaded(p,18);p.getInventory().setItem(1,Firearms.magazine(30));GunService.reload(p);advance(p,20);GunService.cancel(p);advance(p,60);check(Firearms.rounds(p.getMainHandItem())==18&&Firearms.rounds(p.getInventory().getItem(1))==30,"cancel preserves both");h.succeed();});
        CASES.put("changed_inventory_aborts",h->{var p=player(h);loaded(p,18);p.getInventory().setItem(1,Firearms.magazine(30));GunService.reload(p);p.getInventory().setItem(1,new ItemStack(Items.DIAMOND));advance(p,60);check(Firearms.rounds(p.getMainHandItem())==18&&p.getInventory().getItem(1).is(Items.DIAMOND),"do not overwrite changed slot");h.succeed();});
        CASES.put("switch_gun_aborts",h->{var p=player(h);var old=p.getMainHandItem();p.getInventory().setItem(1,Firearms.magazine(30));GunService.reload(p);p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(Firearms.CARBINE.get()));advance(p,60);check(Firearms.rounds(old)==0&&Firearms.rounds(p.getInventory().getItem(1))==30,"no reload transfer");h.succeed();});
        CASES.put("cadence_and_consumption",h->{var p=player(h);loaded(p,3);check(GunService.fire(p,true),"first shot");check(!GunService.fire(p,true),"same tick rejected");advance(p,1);check(!GunService.fire(p,true),"early shot rejected");advance(p,2);check(GunService.fire(p,true)&&Firearms.rounds(p.getMainHandItem())==1,"second shot spends once");h.succeed();});
        CASES.put("empty_cannot_fire",h->{var p=player(h);check(!GunService.fire(p,true)&&Firearms.rounds(p.getMainHandItem())==0,"empty");h.succeed();});
        CASES.put("reload_blocks_firing",h->{var p=player(h);loaded(p,5);p.getInventory().setItem(1,Firearms.magazine(30));GunService.reload(p);check(!GunService.fire(p,true)&&Firearms.rounds(p.getMainHandItem())==5,"no shooting during reload");h.succeed();});
        CASES.put("predicted_input_cannot_bypass_cadence",h->{var p=player(h);loaded(p,3);check(GunService.fire(p,true,42),"predicted first accepted");check(!GunService.fire(p,true,43)&&Firearms.rounds(p.getMainHandItem())==2,"predicted spam rejected without spend");advance(p,3);check(GunService.fire(p,true,44)&&Firearms.rounds(p.getMainHandItem())==1,"next prediction accepted on schedule");h.succeed();});
        CASES.put("jitter_tolerance_preserves_rate_budget",h->{var p=player(h);loaded(p,30);int accepted=0;for(int tick=0;tick<20;tick++){if(GunService.fire(p,true,tick))accepted++;advance(p,1);}check(accepted==7&&Firearms.rounds(p.getMainHandItem())==23,"one-tick grace cannot compound into faster sustained fire");h.succeed();});
        CASES.put("cancel_after_visual_insertion",h->{var p=player(h);loaded(p,7);p.getInventory().setItem(1,Firearms.magazine(30));check(GunService.reload(p),"start");advance(p,19);GunService.cancel(p);advance(p,40);check(Firearms.rounds(p.getMainHandItem())==7&&Firearms.rounds(p.getInventory().getItem(1))==30,"animation must not mutate ownership before commit");h.succeed();});
        CASES.put("predicted_shot_during_reload_rejected",h->{var p=player(h);loaded(p,7);p.getInventory().setItem(1,Firearms.magazine(30));GunService.reload(p);advance(p,18);check(!GunService.fire(p,true,5)&&Firearms.rounds(p.getMainHandItem())==7,"visual seating is not ready to shoot");advance(p,8);check(GunService.fire(p,true,6)&&Firearms.rounds(p.getMainHandItem())==29,"completion permits fire");h.succeed();});
        CASES.put("components_save_reload",h->{var s=new ItemStack(Firearms.CARBINE.get());s.set(Firearms.ROUNDS.get(),17);s.set(Firearms.INSERTED.get(),true);var ops=h.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);var tag=ItemStack.CODEC.encodeStart(ops,s).getOrThrow();var copy=ItemStack.CODEC.parse(ops,tag).getOrThrow();check(Firearms.rounds(copy)==17&&copy.get(Firearms.INSERTED.get()),"components survive codec");h.succeed();});
        CASES.put("distance_falloff",h->{check(Math.abs(GunService.damage(16,false)-7)<.001&&Math.abs(GunService.damage(48,false)-4.9)<.001&&Math.abs(GunService.damage(64,false)-2.8)<.001,"near/mid/far independent expected values");h.succeed();});
        CASES.put("native_headshot",h->{var p=player(h);loaded(p,1);var skeleton=EntityTypes.SKELETON.create(h.getLevel(),EntitySpawnReason.COMMAND);skeleton.setNoAi(true);skeleton.setPos(p.getX(),p.getY(),p.getZ()+4);h.getLevel().addFreshEntity(skeleton);check(GunService.fire(p,true)&&!skeleton.isAlive(),"unarmoured skeleton headshot through real damage pipeline");skeleton.discard();h.succeed();});
        CASES.put("head_whitelist",h->{var z=EntityTypes.ZOMBIE.create(h.getLevel(),EntitySpawnReason.COMMAND);z.setPos(0,10,0);var b=z.getBoundingBox();check(GunService.isHead(z,new Vec3(0,b.maxY-.1,0))&&!GunService.isHead(z,new Vec3(0,10.5,0)),"head and body");var cow=EntityTypes.COW.create(h.getLevel(),EntitySpawnReason.COMMAND);check(!GunService.isHead(cow,cow.getEyePosition()),"unknown geometry not head");h.succeed();});
        CASES.put("body_damage_and_continuous_hits",h->shoot(h,false));
        CASES.put("wall_blocks_damage",h->shoot(h,true));
    }
    public CarbineTests(IEventBus bus) {
        bus.addListener((RegisterEvent e)->{if(e.getRegistryKey()==Registries.TEST_FUNCTION)CASES.forEach((n,t)->e.register(Registries.TEST_FUNCTION,Firearms.id(n),()->t));});
        bus.addListener((RegisterGameTestsEvent e)->{var env=e.registerEnvironment(Firearms.id("tests"),new TestEnvironmentDefinition.AllOf(List.of()));CASES.forEach((n,t)->e.registerTest(Firearms.id(n),new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION,Firearms.id(n)),new TestData<>(env,Firearms.id("empty"),200,0,true))));});
    }
    static void check(boolean c,String s){if(!c)throw new IllegalStateException(s);}
    static ServerPlayer player(GameTestHelper h) {
        var p=h.makeMockServerPlayerInLevel();p.setGameMode(GameType.SURVIVAL);p.setPos(h.absoluteVec(new Vec3(2,2,2)));p.setYRot(0);p.setXRot(0);p.setOnGround(true);
        net.neoforged.neoforge.network.registration.ChannelAttributes.getOrCreateAdHocChannels(p.connection.getConnection()).add(GunFeedback.TYPE.id());
        net.neoforged.neoforge.network.registration.ChannelAttributes.getOrCreateAdHocChannels(p.connection.getConnection()).add(ShotVisual.TYPE.id());
        net.neoforged.neoforge.network.registration.ChannelAttributes.getOrCreateAdHocChannels(p.connection.getConnection()).add(AimPose.TYPE.id());
        p.getInventory().clearContent();p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(Firearms.CARBINE.get()));GunService.clear(p.getUUID());return p;
    }
    static void loaded(ServerPlayer p,int n){p.getMainHandItem().set(Firearms.ROUNDS.get(),n);p.getMainHandItem().set(Firearms.INSERTED.get(),true);}
    static void advance(ServerPlayer p,int n){p.tickCount+=n;GunService.tick(p);}
    static void shoot(GameTestHelper h,boolean wall) {
        var p=player(h);loaded(p,10);
        var cow=EntityTypes.COW.create(h.getLevel(),EntitySpawnReason.COMMAND);cow.setNoAi(true);cow.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(40);cow.setHealth(40);cow.setPos(p.getX(),p.getY()+.8,p.getZ()+4);h.getLevel().addFreshEntity(cow);float initial=cow.getHealth();
        // The shooter stands on an integer x edge; cover both sides of ADS spread.
        if(wall)for(int x=1;x<=3;x++)for(int y=2;y<=5;y++)h.setBlock(new BlockPos(x,y,4),Blocks.STONE);
        GunService.fire(p,true);advance(p,4);GunService.fire(p,true);
        check(wall?cow.getHealth()==initial:Math.abs(cow.getHealth()-(initial-14))<.01,"two independent body hits, wall protection");cow.discard();h.succeed();
    }
}
