package dev.firearms;

import java.util.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.network.PacketDistributor;

/** The server owns inventory, cadence, obstruction and damage. No client-supplied hit targets. */
public final class GunService {
    public static final ResourceKey<DamageType> BULLET = ResourceKey.create(Registries.DAMAGE_TYPE,Firearms.id("bullet"));
    public static final TagKey<EntityType<?>> HEADS = TagKey.create(Registries.ENTITY_TYPE,Firearms.id("headshot_targets"));
    private static final Map<UUID,State> STATES = new HashMap<>();
    public static final int INTERVAL=3, RELOAD_TICKS=44, EMPTY_RELOAD_TICKS=56;
    private static final class State {
        int nextShot, finish, start, duration; ItemStack gun, magazine, original; int slot;
    }
    private static State state(ServerPlayer p) {return STATES.computeIfAbsent(p.getUUID(),k->new State());}
    public static void clear(UUID id) {STATES.remove(id);}
    private static boolean ready(ServerPlayer p) {return p.isAlive() && !p.isSpectator() && !p.isPassenger() && p.containerMenu==p.inventoryMenu && p.getMainHandItem().is(Firearms.CARBINE.get()) && !p.isUsingItem();}
    public static void cancel(ServerPlayer p) {State s=state(p);s.gun=null;s.magazine=null;s.original=null;s.finish=0; feedback(p,5,Firearms.rounds(p.getMainHandItem()));}
    private static void feedback(ServerPlayer p,int k,int t) {PacketDistributor.sendToPlayer(p,new GunFeedback(k,t));}
    private static boolean denyReload(ServerPlayer p){feedback(p,9,0);return false;}
    public static boolean reload(ServerPlayer p) {
        if(!ready(p)) return denyReload(p);
        State s=state(p); if(s.gun!=null || p.tickCount<s.nextShot) return denyReload(p);
        int best=-1, count=0;
        for(int i=0;i<36;i++) {var m=p.getInventory().getItem(i); if(m.is(Firearms.MAGAZINE.get()) && Firearms.rounds(m)>count) {best=i;count=Firearms.rounds(m);}}
        if(best<0) {feedback(p,6,0);return false;}
        var gun=p.getMainHandItem(); if(Firearms.rounds(gun)>=count) return denyReload(p);
        s.gun=gun;s.original=gun.copy();s.slot=best;s.magazine=p.getInventory().getItem(best).copy();
        int duration=Firearms.rounds(gun)==0?EMPTY_RELOAD_TICKS:RELOAD_TICKS;s.finish=p.tickCount+duration;s.start=p.tickCount;s.duration=duration;
        feedback(p,4,duration);
        return true;
    }
    public static void tick(ServerPlayer p) {
        State s=STATES.get(p.getUUID());if(s==null||s.gun==null) return;
        if(!ready(p)||p.getMainHandItem()!=s.gun||!ItemStack.matches(s.gun,s.original)||!ItemStack.matches(p.getInventory().getItem(s.slot),s.magazine)) {cancel(p);return;}
        var cue=ReloadTimeline.cue(p.tickCount-s.start,s.duration==EMPTY_RELOAD_TICKS);
        if(cue!=null)p.level().playSound(p,p.blockPosition(),cue,SoundSource.PLAYERS,.55f,1);
        if(p.tickCount>=s.finish) {
            // One atomic exchange: the replacement's slot always accommodates the old magazine.
            ItemStack old=s.gun.getOrDefault(Firearms.INSERTED.get(),false)?Firearms.magazine(Firearms.rounds(s.gun)):ItemStack.EMPTY;
            s.gun.set(Firearms.ROUNDS.get(),Firearms.rounds(s.magazine));s.gun.set(Firearms.INSERTED.get(),true);
            p.getInventory().setItem(s.slot,old);p.getInventory().setChanged();cancel(p);
        }
    }
    public static boolean fire(ServerPlayer p, boolean aiming) {return fire(p,aiming,-1);}
    private static boolean reject(ServerPlayer p,int sequence) {
        if(sequence>=0)PacketDistributor.sendToPlayer(p,new GunFeedback(8,0,sequence,Firearms.rounds(p.getMainHandItem())));
        return false;
    }
    public static boolean fire(ServerPlayer p, boolean aiming,int sequence) {
        if(!ready(p)||CarbineItem.worn(p.getMainHandItem())) return reject(p,sequence);
        State s=state(p); // Tolerate one tick of packet scheduling jitter without advancing the cadence budget.
        if(s.gun!=null||p.tickCount+1<s.nextShot) return reject(p,sequence);
        s.nextShot=Math.max(p.tickCount,s.nextShot)+INTERVAL;
        ItemStack gun=p.getMainHandItem();int rounds=Firearms.rounds(gun);
        if(rounds==0) {PacketDistributor.sendToPlayer(p,new GunFeedback(3,0,sequence,0));return false;}
        gun.set(Firearms.WEAR.get(),CarbineItem.wear(gun)+1);
        gun.set(Firearms.ROUNDS.get(),rounds-1);p.getInventory().setChanged();
        var level=p.level();var rng=p.getRandom();
        float spread=aiming?.15f:1.6f;
        if(!p.onGround()) spread+=2; else if(p.getDeltaMovement().horizontalDistanceSqr()>.005) spread+=.6f;
        Vec3 direction=Vec3.directionFromRotation(p.getXRot()+(rng.nextFloat()-.5f)*spread,p.getYRot()+(rng.nextFloat()-.5f)*spread);
        Vec3 eye=p.getEyePosition();
        // Stop before any unloaded chunk; ray queries must not load terrain for a shot.
        double range=64;
        for(int d=1;d<=64;d++) if(!level.hasChunkAt(net.minecraft.core.BlockPos.containing(eye.add(direction.scale(d))))) {range=d-1;break;}
        Vec3 end=eye.add(direction.scale(range));
        var block=level.clip(new ClipContext(eye,end,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p));
        if(block.getType()!=HitResult.Type.MISS) end=block.getLocation();
        LivingEntity target=null; Vec3 hit=end;double nearest=eye.distanceToSqr(end);
        for(var e:level.getEntities(p,new AABB(eye,end).inflate(1),e->e instanceof LivingEntity && e.isAlive() && !e.isSpectator())) {
            var at=e.getBoundingBox().clip(eye,end);
            if(at.isPresent()&&eye.distanceToSqr(at.get())<nearest) {target=(LivingEntity)e;hit=at.get();nearest=eye.distanceToSqr(hit);}
        }
        int kind=0;
        if(target!=null && (!(target instanceof Player victim)||p.canHarmPlayer(victim))) {
            boolean head=isHead(target,hit);
            float damage=damage(Math.sqrt(nearest),head);
            var source=new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(BULLET),p);
            if(target.hurtServer(level,source,damage)) kind=target.isAlive()?(head?2:1):7;
        }
        level.playSound(sequence>=0?p:null,p.getX(),p.getY(),p.getZ(),Firearms.DISTANT.get(),SoundSource.PLAYERS,2f,.98f+rng.nextFloat()*.04f);
        if(target==null&&block.getType()==HitResult.Type.BLOCK) {
            var state=level.getBlockState(block.getBlockPos());
            level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK,state),hit.x,hit.y,hit.z,5,.025,.025,.025,.04);
        }
        boolean surface=target==null&&block.getType()==HitResult.Type.BLOCK;
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p,new ShotVisual(p.getId(),eye,hit,block.getBlockPos(),surface?block.getDirection().get3DDataValue():-1,surface?net.minecraft.world.level.block.Block.getId(level.getBlockState(block.getBlockPos())):0,p.getMainArm()==HumanoidArm.LEFT));
        PacketDistributor.sendToPlayer(p,new GunFeedback(kind,0,sequence,rounds-1));return true;
    }
    public static float damage(double distance,boolean head) {return (float)(3.5*Math.clamp(1-(distance-32)*.6/32,.4,1)*(head?6:1));}
    public static boolean isHead(LivingEntity entity,Vec3 hit) {
        // Explicit humanoid whitelist. Unknown mobs and all players keep body damage.
        var b=entity.getBoundingBox();return entity.getType().builtInRegistryHolder().is(HEADS)&&hit.y>=b.maxY-b.getYsize()*.23;
    }
}
