package dev.firearms.client;

import dev.firearms.*;
import java.util.ArrayDeque;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Quaternionf;

/** Bounded, unsaved client particles driven only by accepted server shots. */
public final class ShotEffects {
    private static SpriteSet markSprites,caseSprites,traceSprites,smokeSprites;
    private static ClientLevel world;
    private static final ArrayDeque<Particle> marks=new ArrayDeque<>(),casings=new ArrayDeque<>(),tracers=new ArrayDeque<>(),smoke=new ArrayDeque<>();
    public static void install(IEventBus bus){
        bus.addListener((RegisterParticleProvidersEvent e)->{
            e.registerSpriteSet(Firearms.IMPACT.get(),sprites->{markSprites=sprites;return (o,l,x,y,z,dx,dy,dz,r)->null;});
            e.registerSpriteSet(Firearms.CASING.get(),sprites->{caseSprites=sprites;return (o,l,x,y,z,dx,dy,dz,r)->null;});
            e.registerSpriteSet(Firearms.TRACER.get(),sprites->{traceSprites=sprites;return (o,l,x,y,z,dx,dy,dz,r)->null;});
            e.registerSpriteSet(Firearms.SMOKE.get(),sprites->{smokeSprites=sprites;return (o,l,x,y,z,dx,dy,dz,r)->null;});
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Pre e)->{
            var level=Minecraft.getInstance().level;
            if(level!=world){clear();world=level;}
            RifleActions.tick();
            VulcanMotion.tick();
            marks.removeIf(p->!p.isAlive());casings.removeIf(p->!p.isAlive());tracers.removeIf(p->!p.isAlive());
            smoke.removeIf(p->!p.isAlive());
        });
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e)->clear());
        ShotVisual.receiver=ShotEffects::receive;
    }
    private static void clear(){VulcanMotion.clear();RifleActions.clear();for(var group:java.util.List.of(marks,casings,tracers,smoke)){group.forEach(Particle::remove);group.clear();}world=null;}
    private static void add(ArrayDeque<Particle> group,Particle particle,int limit){
        group.removeIf(p->!p.isAlive());while(group.size()>=limit)group.removeFirst().remove();
        group.addLast(particle);Minecraft.getInstance().particleEngine.add(particle);
    }
    private static void receive(ShotVisual shot){
        var mc=Minecraft.getInstance();var level=mc.level;
        if(level==null||markSprites==null||caseSprites==null||traceSprites==null)return;
        if(world!=level){clear();world=level;}
        if(mc.player==null||mc.player.position().distanceToSqr(shot.start())>128*128)return;
        var shooter=level.getEntity(shot.shooter());
        boolean mounted=shot.seatId()>=0;
        Vec3 mountedMuzzle=null;
        boolean rotary=false;
        if (mounted) {
            if (level.getEntity(shot.seatId()) instanceof GunnerSeat seat) {
                float partial=mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
                if (seat.isVulcan()) {
                    rotary=true;
                    var spin=VulcanMotion.confirm(seat,partial,shot.roundsFired());
                    if (shooter!=null) {
                        float angle=spin.angle((double)seat.tickCount+partial)+spin.barrelOffset();
                        mountedMuzzle=HeavyMachineGunRenderer.modelToWorld(seat,shooter,partial,HeavyMachineGunRenderer.vulcanTip(angle));
                        ejectMounted(mc,seat,shooter,partial,HeavyMachineGunRenderer.VULCAN_PORT,0,shot.roundsFired()>2?2:1);
                    }
                } else {
                    var cycle=MountedGunMotion.confirm(seat,partial);
                    if (shooter!=null) {
                        float kick=cycle.displayKick((double)seat.tickCount+partial);
                        mountedMuzzle=HeavyMachineGunRenderer.modelToWorld(seat,shooter,partial,HeavyMachineGunRenderer.HEAVY_TIP,kick);
                        ejectMounted(mc,seat,shooter,partial,HeavyMachineGunRenderer.HEAVY_PORT,kick,1);
                    }
                }
            }
        } else {
            CarbineThirdPerson.shot(shot.shooter());
        }
        Vec3 forward=shot.end().subtract(shot.start()).normalize();
        Vec3 side=new Vec3(-forward.z,0,forward.x).normalize().scale(shot.leftHand()?-1:1);
        boolean first=shot.shooter()==mc.player.getId()&&mc.options.getCameraType().isFirstPerson();
        double reach=first?(shot.boltAction()?.85:.65):(shot.boltAction()?1.65:1.45);
        Vec3 muzzle=shot.start().add(forward.scale(reach)).add(side.scale(first?.16:.30)).add(0,shot.boltAction()?-.30:-.22,0);
        if (mountedMuzzle!=null) {
            muzzle=mountedMuzzle;
            reach=muzzle.distanceTo(shot.start());
        }
        // Held models extend much farther than the eye ray's old 0.45-block offset.
        // If the barrel would enter nearby cover, keep the short visual on the hit side.
        if(shot.start().distanceTo(shot.end())<reach+.25)muzzle=shot.end().subtract(forward.scale(.18));
        var muzzleHit=level.clip(new net.minecraft.world.level.ClipContext(shot.start(),muzzle,
                net.minecraft.world.level.ClipContext.Block.COLLIDER,net.minecraft.world.level.ClipContext.Fluid.NONE,mc.player));
        if(muzzleHit.getType()!=net.minecraft.world.phys.HitResult.Type.MISS)muzzle=muzzleHit.getLocation().subtract(forward.scale(.04));
        // Do not start a cosmetic streak beyond a very close authoritative impact.
        if(shot.start().distanceToSqr(shot.end())>.7*.7){
            add(tracers,new Trace(level,muzzle,shot.end()),32);
            if(smokeSprites!=null && !rotary)add(smoke,new SmokeTrail(level,muzzle,shot.end()),24);
        }
        Vec3 eject=shot.start().add(forward.scale(.20)).add(side.scale(.23)).add(0,-.17,0);
        if(shot.boltAction())RifleActions.confirm(shot);
        else if (!mounted) add(casings,new Casing(level,eject,side.scale(.13).add(forward.scale(.025)).add(0,.10,0)),96);
        if(shot.face()>=0&&shot.face()<6&&level.hasChunkAt(shot.block())&&Block.getId(level.getBlockState(shot.block()))==shot.blockState())
            add(marks,new Mark(level,shot),128);
    }
    private static void ejectMounted(Minecraft mc,GunnerSeat seat,net.minecraft.world.entity.Entity shooter,float partial,
                                    Vec3 port,float kick,int count) {
        float yaw=(float)Math.toRadians(-shooter.getViewYRot(partial));
        float pitch=(float)Math.toRadians(-shooter.getViewXRot(partial));
        Vec3 at=HeavyMachineGunRenderer.modelToWorld(seat,shooter,partial,port,kick);
        var random=seat.level().getRandom();
        for (int i=0; i<count; i++) {
            var velocity=new Vec3(.17+random.nextDouble()*.045,.14+random.nextDouble()*.035,-.035-.055*i).xRot(pitch).yRot(yaw);
            add(casings,new Casing(mc.level,at,velocity).scale(seat.isVulcan() ? .74f : 1.25f),96);
        }
    }

    static void ejectRifle(ShotVisual shot,net.minecraft.world.entity.LivingEntity shooter) {
        var mc=Minecraft.getInstance();if(mc.level==null||caseSprites==null||shooter.level()!=mc.level)return;
        // Use the current extraction port, not the location where the player fired half a second ago.
        Vec3 forward=shooter.getLookAngle(),side=new Vec3(-forward.z,0,forward.x).normalize().scale(shot.leftHand()?-1:1);
        Vec3 at=shooter.getEyePosition().add(forward.scale(.70)).add(side.scale(.20)).add(0,-.30,0);
        add(casings,new Casing(mc.level,at,side.scale(.09).add(forward.scale(-.015)).add(0,.15,0)).scale(.55f),96);
    }
    private static final class Mark extends SingleQuadParticle {
        private final ShotVisual shot;
        private final Quaternionf orientation;
        Mark(ClientLevel level,ShotVisual shot){
            super(level,shot.end().x,shot.end().y,shot.end().z,markSprites.first());this.shot=shot;
            var normal=Direction.from3DDataValue(shot.face()).getUnitVec3();
            setPos(x+normal.x*.0025,y+normal.y*.0025,z+normal.z*.0025);xo=x;yo=y;zo=z;
            orientation=new Quaternionf().rotationTo(0,0,1,(float)normal.x,(float)normal.y,(float)normal.z).rotateZ(random.nextFloat()*6.283185f);
            hasPhysics=false;quadSize=.065f+random.nextFloat()*.015f;lifetime=300;
        }
        @Override public void tick(){
            if(Minecraft.getInstance().level!=level||!level.hasChunkAt(shot.block())||Block.getId(level.getBlockState(shot.block()))!=shot.blockState()){remove();return;}
            super.tick();alpha=Math.min(1,(lifetime-age)/40f);
        }
        @Override public void extract(QuadParticleRenderState state,Camera camera,float partial){extractRotatedQuad(state,camera,orientation,partial);}
        @Override protected Layer getLayer(){return Layer.TRANSLUCENT;}
    }
    private static final class Casing extends SingleQuadParticle {
        Casing(ClientLevel level,Vec3 at,Vec3 velocity){
            super(level,at.x,at.y,at.z,caseSprites.first());setParticleSpeed(velocity.x,velocity.y,velocity.z);
            setSize(.045f,.08f);quadSize=.075f;lifetime=45;gravity=.9f;friction=.97f;roll=random.nextFloat()*6.28f;oRoll=roll;
        }
        @Override public void tick(){super.tick();oRoll=roll;if(!onGround)roll+=.65f;alpha=Math.min(1,(lifetime-age)/10f);}
        @Override protected Layer getLayer(){return Layer.TRANSLUCENT;}
    }
    private static final class Trace extends SingleQuadParticle {
        private final Vec3 start,end;
        Trace(ClientLevel level,Vec3 start,Vec3 end){
            super(level,start.x,start.y,start.z,traceSprites.first());this.start=start;this.end=end;
            hasPhysics=false;quadSize=.025f;lifetime=(int)Math.ceil(start.distanceTo(end)/24)+1;
            setBoundingBox(new net.minecraft.world.phys.AABB(start,end).inflate(.2));
        }
        @Override public void tick(){if(age++>=lifetime)remove();}
        @Override public void extract(QuadParticleRenderState state,Camera camera,float partial){
            double distance=start.distanceTo(end);if(distance<.01)return;
            Vec3 direction=end.subtract(start).scale(1/distance);
            double head=Math.min(distance,24*(age+partial+.1));
            double tail=Math.max(0,head-1.15);Quaternionf q=new Quaternionf(camera.rotation());
            alpha=Math.max(0,Math.min(1,lifetime-age-partial));
            for(double p=tail;p<=head;p+=.05){
                Vec3 pos=start.add(direction.scale(p)).subtract(camera.position());
                extractRotatedQuad(state,q,(float)pos.x,(float)pos.y,(float)pos.z,partial);
            }
        }
        @Override protected int getLightCoords(float partial){return 15728880;}
        @Override protected Layer getLayer(){return Layer.TRANSLUCENT;}
    }
    /** At most 48 small soft quads for the first 10 metres; no entities or ballistic simulation. */
    private static final class SmokeTrail extends SingleQuadParticle {
        private final Vec3 start,direction;
        private final double distance;
        private final float phase;
        SmokeTrail(ClientLevel level,Vec3 start,Vec3 end){
            super(level,start.x,start.y,start.z,smokeSprites.first());this.start=start;
            direction=end.subtract(start).normalize();distance=Math.min(10,start.distanceTo(end));
            phase=random.nextFloat()*6.28f;hasPhysics=false;lifetime=12;
            setBoundingBox(new net.minecraft.world.phys.AABB(start,start.add(direction.scale(distance))).inflate(.25));
        }
        @Override public void tick(){if(age++>=lifetime)remove();}
        @Override public void extract(QuadParticleRenderState state,Camera camera,float partial){
            float t=age+partial,f=Math.clamp(t/lifetime,0,1);
            alpha=.32f*(1-f)*(1-f);quadSize=.10f+.04f*f;
            Quaternionf q=new Quaternionf(camera.rotation());
            double head=Math.min(distance,24*(t+.1));
            int count=Math.min(48,(int)Math.ceil(head/.22));
            for(int i=0;i<count;i++){
                double d=(i+.5)*head/count;
                Vec3 pos=start.add(direction.scale(d)).add(Math.sin(phase+d)*f*.025,f*.075,Math.cos(phase+d)*f*.025).subtract(camera.position());
                extractRotatedQuad(state,q,(float)pos.x,(float)pos.y,(float)pos.z,partial);
            }
        }
        @Override protected Layer getLayer(){return Layer.TRANSLUCENT;}
    }
}
