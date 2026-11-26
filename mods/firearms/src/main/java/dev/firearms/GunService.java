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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.network.PacketDistributor;

/** The server owns inventory, cadence, obstruction and damage. No client-supplied hit targets. */
public final class GunService {
    public static final ResourceKey<DamageType> BULLET = ResourceKey.create(Registries.DAMAGE_TYPE,Firearms.id("bullet"));
    public static final TagKey<EntityType<?>> HEADS = TagKey.create(Registries.ENTITY_TYPE,Firearms.id("headshot_targets"));
    private static final Map<UUID,State> STATES = new HashMap<>();
    public static final int INTERVAL=3, RELOAD_TICKS=26, EMPTY_RELOAD_TICKS=34;
    public static final int AIM_POSE_TTL=15;
    private static final class State {
        int nextShot, finish, start, duration; ItemStack gun, magazine, original; int slot;
        boolean aiming; int aimExpires, nextAimBroadcast;
        net.minecraft.server.level.ServerLevel aimLevel;
        ItemStack aimGun;
    }
    private static State state(ServerPlayer p) {return STATES.computeIfAbsent(p.getUUID(),k->new State());}
    public static void clear(UUID id) {STATES.remove(id);}
    public static void clear(ServerPlayer player) {setAimPose(player,false);clear(player.getUUID());}
    public static boolean isAiming(ServerPlayer player) {
        State s=STATES.get(player.getUUID());
        return s!=null&&s.aiming&&player.tickCount<s.aimExpires&&s.aimLevel==player.level()
                &&s.aimGun==player.getMainHandItem()&&ready(player)&&ShoulderAim.eligible(player)&&s.gun==null;
    }
    public static void setAimPose(ServerPlayer player,boolean aiming) {
        State existing=STATES.get(player.getUUID());
        boolean raised=aiming&&ready(player)&&ShoulderAim.eligible(player)&&(existing==null||existing.gun==null);
        if(existing==null&&!raised)return;
        State s=state(player);
        boolean changed=s.aiming!=raised;
        s.aiming=raised;AimMovement.apply(player,raised);
        if(raised) {s.aimExpires=player.tickCount+AIM_POSE_TTL;s.aimLevel=player.level();s.aimGun=player.getMainHandItem();}
        else {s.aimExpires=0;s.aimLevel=null;s.aimGun=null;}
        if(changed||raised&&player.tickCount>=s.nextAimBroadcast) {
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(player,new AimPose(player.getId(),raised));
            s.nextAimBroadcast=player.tickCount+5;
        }
    }
    private static boolean ready(ServerPlayer p) {return p.isAlive() && !p.isSpectator() && !p.isPassenger() && p.containerMenu==p.inventoryMenu && GunDefinitions.isGun(p.getMainHandItem()) && !p.isUsingItem();}
    public static void cancel(ServerPlayer p) {State s=state(p);s.gun=null;s.magazine=null;s.original=null;s.finish=0; feedback(p,5,Firearms.rounds(p.getMainHandItem()));}
    private static void feedback(ServerPlayer p,int k,int t) {PacketDistributor.sendToPlayer(p,new GunFeedback(k,t));}
    private static boolean denyReload(ServerPlayer p){feedback(p,9,0);return false;}
    public static boolean reload(ServerPlayer p) {
        if(!ready(p)) return denyReload(p);
        State s=state(p); if(s.gun!=null || p.tickCount<s.nextShot) return denyReload(p);
        if(GunDefinitions.isRifle(p.getMainHandItem()))return startRifleReload(p,s)||denyReload(p);
        int best=-1, count=0;
        for(int i=0;i<36;i++) {var m=p.getInventory().getItem(i); if(Ammunition.canReload(p.getMainHandItem(),m) && Firearms.rounds(m)>count) {best=i;count=Firearms.rounds(m);}}
        if(best<0) {feedback(p,6,0);return false;}
        var gun=p.getMainHandItem(); if(Firearms.rounds(gun)>=count) return denyReload(p);
        s.gun=gun;s.original=gun.copy();s.slot=best;s.magazine=p.getInventory().getItem(best).copy();
        int duration=ReloadTimeline.duration(Ammunition.magazineCapacity(s.magazine),Firearms.rounds(gun)==0);s.finish=p.tickCount+duration;s.start=p.tickCount;s.duration=duration;
        setAimPose(p,false);
        PacketDistributor.sendToPlayer(p,new GunFeedback(4,duration,-1,-1,Ammunition.magazineCapacity(s.magazine)));
        return true;
    }
    private static boolean startRifleReload(ServerPlayer p,State s) {
        var gun=p.getMainHandItem();if(!GunDefinitions.isRifle(gun)||Firearms.rounds(gun)>=5)return false;
        for(int i=0;i<36;i++)if(p.getInventory().getItem(i).is(Firearms.RIFLE_AMMO.get())) {
            s.gun=gun;s.original=gun.copy();s.slot=i;s.magazine=p.getInventory().getItem(i).copy();s.start=p.tickCount;s.duration=18;s.finish=p.tickCount+18;setAimPose(p,false);feedback(p,4,18);return true;
        }
        feedback(p,6,0);return false;
    }
    public static void tick(ServerPlayer p) {
        State s=STATES.get(p.getUUID());if(s==null)return;
        if(s.aiming&&!isAiming(p))setAimPose(p,false);
        AimMovement.apply(p,isAiming(p));
        if(s.gun==null)return;
        if(!ready(p)||p.getMainHandItem()!=s.gun||!ItemStack.matches(s.gun,s.original)||!ItemStack.matches(p.getInventory().getItem(s.slot),s.magazine)) {cancel(p);return;}
        if(GunDefinitions.isRifle(s.gun)) {
            if(p.tickCount>=s.finish){s.gun.set(Firearms.ROUNDS.get(),Firearms.rounds(s.gun)+1);p.getInventory().getItem(s.slot).shrink(1);p.getInventory().setChanged();p.level().playSound(null,p.blockPosition(),Firearms.LOAD.get(),SoundSource.PLAYERS,.6f,1);cancel(p);startRifleReload(p,s);}
            return;
        }
        var cue=ReloadTimeline.cue(p.tickCount-s.start,s.duration);
        if(cue!=null)p.level().playSound(p,p.blockPosition(),cue,SoundSource.PLAYERS,.55f,1);
        if(p.tickCount>=s.finish) {
            // One atomic exchange: the replacement's slot always accommodates the old magazine.
            ItemStack old=s.gun.getOrDefault(Firearms.INSERTED.get(),false)?Firearms.magazine(Firearms.rounds(s.gun),Firearms.magazineType(s.gun)):ItemStack.EMPTY;
            s.gun.set(Firearms.MAGAZINE_CAPACITY.get(),Ammunition.magazineCapacity(s.magazine));s.gun.set(Firearms.ROUNDS.get(),Firearms.rounds(s.magazine));s.gun.set(Firearms.INSERTED.get(),true);
            p.getInventory().setItem(s.slot,old);p.getInventory().setChanged();cancel(p);
        }
    }
    public static boolean fire(ServerPlayer p, boolean aiming) {return fire(p,aiming,-1);}
    private static boolean reject(ServerPlayer p,int sequence) {
        if(sequence>=0)PacketDistributor.sendToPlayer(p,new GunFeedback(8,0,sequence,Firearms.rounds(p.getMainHandItem())));
        return false;
    }
    public static boolean fire(ServerPlayer p, boolean aiming,int sequence) {
        return fire(p,aiming,sequence,null);
    }
    public static boolean fireShoulder(ServerPlayer p,ShoulderInput input) {
        if(!validShoulderInput(p,input))return reject(p,input.sequence());
        var solution=ShoulderAim.solve(p.level(),p,p.getEyePosition(),input.yaw(),input.pitch(),input.blend());
        return fire(p,input.aiming(),input.sequence(),solution.direction());
    }
    public static boolean validShoulderInput(ServerPlayer p,ShoulderInput input) {
        return input.sequence()>=0&&Float.isFinite(input.blend())&&input.blend()>=0&&input.blend()<=1
                &&Float.isFinite(input.yaw())&&Float.isFinite(input.pitch())&&Math.abs(input.pitch())<=90
                &&Math.abs(net.minecraft.util.Mth.wrapDegrees(input.yaw()-p.getYRot()))<=8
                &&Math.abs(input.pitch()-p.getXRot())<=8&&ShoulderAim.eligible(p)&&ready(p);
    }
    private static boolean fire(ServerPlayer p,boolean aiming,int sequence,Vec3 shoulderDirection) {
        if(!ready(p)||CarbineItem.worn(p.getMainHandItem())) return reject(p,sequence);
        State s=state(p); // Tolerate one tick of packet scheduling jitter without advancing the cadence budget.
        if(s.gun!=null||p.tickCount+1<s.nextShot) return reject(p,sequence);
        s.nextShot=Math.max(p.tickCount,s.nextShot)+GunDefinitions.of(p.getMainHandItem()).interval();
        ItemStack gun=p.getMainHandItem();int rounds=Firearms.rounds(gun);
        if(rounds==0) {PacketDistributor.sendToPlayer(p,new GunFeedback(3,0,sequence,0));return false;}
        gun.set(Firearms.WEAR.get(),CarbineItem.wear(gun)+1);
        gun.set(Firearms.ROUNDS.get(),rounds-1);p.getInventory().setChanged();
        var rng=p.getRandom();
        float spread=GunDefinitions.spread(gun,aiming,p.onGround(),p.getDeltaMovement().horizontalDistanceSqr()>.005);
        float pitch=p.getXRot(),yaw=p.getYRot();
        if(shoulderDirection!=null) {
            pitch=(float)-Math.toDegrees(Math.atan2(shoulderDirection.y,Math.sqrt(shoulderDirection.horizontalDistanceSqr())));
            yaw=(float)Math.toDegrees(Math.atan2(-shoulderDirection.x,shoulderDirection.z));
        }
        Vec3 direction=Vec3.directionFromRotation(pitch+(rng.nextFloat()-.5f)*spread,yaw+(rng.nextFloat()-.5f)*spread);
        int kind = resolveShot(p, GunDefinitions.of(gun), direction, sequence, shoulderDirection!=null);
        PacketDistributor.sendToPlayer(p,new GunFeedback(kind,0,sequence,rounds-1));return true;
    }

    private record RoundHit(int kind, Vec3 eye, Vec3 hit, BlockHitResult block, BlockState surface) {}

    static int resolveShot(ServerPlayer p, GunDefinitions.Profile profile, Vec3 direction, int sequence, boolean shoulder) {
        var result = castRound(p, profile, direction, shoulder);
        boolean mounted = profile == GunDefinitions.HEAVY_MACHINE_GUN;
        var sound = mounted ? Firearms.SHOT : profile.boltAction() ? Firearms.RIFLE_DISTANT : Firearms.DISTANT;
        float soundPitch = (mounted ? .84f : .98f) + p.getRandom().nextFloat()*.04f;
        p.level().playSound(sequence>=0?p:null,p.getX(),p.getY(),p.getZ(),sound.get(),SoundSource.PLAYERS,2f,soundPitch);
        showShot(p, result, profile, sequence, mounted, 1);
        return result.kind();
    }

    static void fireVulcanBatch(ServerPlayer player, int rounds) {
        var random = player.getRandom();
        for (int i = 1; i <= rounds; i++) {
            float pitch = player.getXRot() + (random.nextFloat() - .5f) * GunDefinitions.VULCAN_SPREAD;
            float yaw = player.getYRot() + (random.nextFloat() - .5f) * GunDefinitions.VULCAN_SPREAD;
            var result = castRound(player, GunDefinitions.VULCAN, Vec3.directionFromRotation(pitch, yaw), false);
            // One representative tracer and impact per server tick, including a short final batch.
            if (i == rounds) showShot(player, result, GunDefinitions.VULCAN, -1, true, rounds);
        }
    }

    private static RoundHit castRound(ServerPlayer p, GunDefinitions.Profile profile, Vec3 direction, boolean shoulder) {
        var level=p.level();
        Vec3 eye=p.getEyePosition();
        // Stop before any unloaded chunk; ray queries must not load terrain for a shot.
        double range=profile.range();
        if (profile != GunDefinitions.VULCAN) {
            for(int d=1;d<=range;d++) if(!level.hasChunkAt(net.minecraft.core.BlockPos.containing(eye.add(direction.scale(d))))) {range=d-1;break;}
        }
        Vec3 end=eye.add(direction.scale(range));
        if (shoulder || profile == GunDefinitions.VULCAN) end=ShoulderAim.loadedEnd(level,eye,end);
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
            float damage=GunDefinitions.damage(profile,Math.sqrt(nearest),head);
            var source=new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(BULLET),p);
            if(target.hurtServer(level,source,damage)) kind=target.isAlive()?(head?2:1):7;
        }
        BlockState surface = target == null && block.getType() == HitResult.Type.BLOCK ? level.getBlockState(block.getBlockPos()) : null;
        if (surface != null && surface.is(BulletBlocks.FRAGILE)) p.gameMode.destroyBlock(block.getBlockPos());
        return new RoundHit(kind, eye, hit, block, surface);
    }

    private static void showShot(ServerPlayer player, RoundHit result, GunDefinitions.Profile profile,
                                 int sequence, boolean mounted, int rounds) {
        var hit = result.hit();
        var surface = result.surface();
        if (surface != null) player.level().sendParticles(
                new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, surface),
                hit.x, hit.y, hit.z, 5, .025, .025, .025, .04);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new ShotVisual(player.getId(), result.eye(), hit,
                result.block().getBlockPos(), surface == null ? -1 : result.block().getDirection().get3DDataValue(),
                surface == null ? 0 : Block.getId(surface), player.getMainArm() == HumanoidArm.LEFT,
                profile.boltAction(), sequence, mounted && player.getVehicle() instanceof GunnerSeat seat ? seat.getId() : -1, rounds));
    }
    public static float damage(double distance,boolean head) {return GunDefinitions.damage(new ItemStack(Firearms.CARBINE.get()),distance,head);}
    public static boolean isHead(LivingEntity entity,Vec3 hit) {
        // Explicit humanoid whitelist. Unknown mobs and all players keep body damage.
        var b=entity.getBoundingBox();return entity.getType().builtInRegistryHolder().is(HEADS)&&hit.y>=b.maxY-b.getYsize()*.23;
    }
}
