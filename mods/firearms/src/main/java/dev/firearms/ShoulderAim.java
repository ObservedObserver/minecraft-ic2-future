package dev.firearms;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** The client camera and the authoritative server shot use the same geometry. */
public final class ShoulderAim {
    public static final double RANGE=64, IDLE_DISTANCE=4, AIM_DISTANCE=2.05, SHOULDER=.90, HEIGHT=.46;
    private static final double CAMERA_RADIUS=.1, CLEARANCE=.04, MIN_FORWARD=.25;
    private ShoulderAim() {}

    public record ShotSolution(Vec3 cameraPos, Vec3 target, Vec3 direction, boolean blocked) {}

    public static boolean eligible(Player player) {
        return player.isAlive()&&!player.isSpectator()&&!player.isPassenger()&&!player.isSleeping()
                &&!player.isSwimming()&&!player.isFallFlying()&&player.getPose()!=Pose.SWIMMING
                &&GunDefinitions.isGun(player.getMainHandItem());
    }

    public static Vec3 cameraPosition(Level level,Entity shooter,Vec3 eye,float yaw,float pitch,float blend) {
        double amount=Math.clamp(blend,0,1), angle=Math.toRadians(yaw);
        Vec3 forward=Vec3.directionFromRotation(pitch,yaw);
        Vec3 right=new Vec3(-Math.cos(angle),0,-Math.sin(angle));
        Vec3 offset=forward.scale(-(IDLE_DISTANCE+(AIM_DISTANCE-IDLE_DISTANCE)*amount))
                .add(right.scale(SHOULDER*amount)).add(0,HEIGHT*amount,0);
        return clipCameraOffset(level,shooter,eye,offset);
    }

    public static Vec3 clipCameraOffset(Level level, Entity shooter, Vec3 eye, Vec3 offset) {
        double length=offset.length(), fraction=1;
        // Sweep eight corners, not just the centre: the lens cannot slip through a wall edge.
        for(int i=0;i<8;i++) {
            Vec3 corner=new Vec3((i&1)==0?-CAMERA_RADIUS:CAMERA_RADIUS,(i&2)==0?-CAMERA_RADIUS:CAMERA_RADIUS,(i&4)==0?-CAMERA_RADIUS:CAMERA_RADIUS);
            Vec3 start=eye.add(corner), desired=start.add(offset);
            if(!level.hasChunkAt(BlockPos.containing(start))) {fraction=0;break;}
            Vec3 end=loadedEnd(level,start,desired);
            var hit=level.clip(new ClipContext(start,end,ClipContext.Block.VISUAL,ClipContext.Fluid.NONE,shooter));
            double distance=start.distanceTo(hit.getType()==HitResult.Type.MISS?end:hit.getLocation());
            if(distance<length-1.0e-6) fraction=Math.min(fraction,Math.max(0,(distance-CLEARANCE)/length));
        }
        return eye.add(offset.scale(fraction));
    }

    public static ShotSolution solve(Level level,Entity shooter,Vec3 eye,float yaw,float pitch,float blend) {
        return solveFromCamera(level,shooter,eye,cameraPosition(level,shooter,eye,yaw,pitch,blend),yaw,pitch);
    }

    public static ShotSolution solveFromCamera(Level level,Entity shooter,Vec3 eye,Vec3 cameraPos,float yaw,float pitch) {
        double range=shooter instanceof LivingEntity living?GunDefinitions.of(living.getMainHandItem()).range():RANGE;
        Vec3 forward=Vec3.directionFromRotation(pitch,yaw);
        if(!level.hasChunkAt(BlockPos.containing(eye))||!level.hasChunkAt(BlockPos.containing(cameraPos)))
            return new ShotSolution(cameraPos,eye.add(forward.scale(MIN_FORWARD)),forward,true);
        Vec3 offset=cameraPos.subtract(eye);
        // Intersect the camera ray with the eye-centred range sphere. Moving the camera
        // backwards must never grant additional weapon range.
        double projection=offset.dot(forward);
        double distance=Math.max(0,-projection+Math.sqrt(Math.max(0,projection*projection+range*range-offset.lengthSqr())));
        Vec3 target=pickAimPoint(level,shooter,cameraPos,forward,distance);
        // A wall between the camera and the player's forward plane must not turn a
        // shot backwards into the player. Keep the weapon pointed forwards instead.
        boolean behind=target.subtract(eye).dot(forward)<MIN_FORWARD;
        if(behind) target=eye.add(forward.scale(MIN_FORWARD));
        Vec3 delta=target.subtract(eye);
        if(delta.lengthSqr()>range*range) {delta=delta.normalize().scale(range);target=eye.add(delta);}
        Vec3 actualEnd=loadedEnd(level,eye,target);
        var actualHit=level.clip(new ClipContext(eye,actualEnd,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,shooter));
        boolean blocked=behind||actualEnd.distanceToSqr(target)>.0001
                ||actualHit.getType()!=HitResult.Type.MISS&&eye.distanceToSqr(actualHit.getLocation())+.01<eye.distanceToSqr(target);
        return new ShotSolution(cameraPos,target,delta.normalize(),blocked);
    }

    public static Vec3 pickAimPoint(Level level, Entity shooter, Vec3 origin, Vec3 forward, double distance) {
        Vec3 end=loadedEnd(level,origin,origin.add(forward.scale(distance)));
        var cameraHit=level.clip(new ClipContext(origin,end,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,shooter));
        if(cameraHit.getType()!=HitResult.Type.MISS) end=cameraHit.getLocation();
        Vec3 target=end;
        double nearest=origin.distanceToSqr(target);
        for(var entity:level.getEntities(shooter,new AABB(origin,end).inflate(1),e->e instanceof LivingEntity&&e.isAlive()&&!e.isSpectator())) {
            var hit=entity.getBoundingBox().clip(origin,end);
            if(hit.isPresent()&&origin.distanceToSqr(hit.get())<nearest) {target=hit.get();nearest=origin.distanceToSqr(target);}
        }
        return target;
    }

    /** Traverse chunk boundaries exactly, including narrow diagonal crossings. */
    static Vec3 loadedEnd(Level level,Vec3 start,Vec3 end) {
        Vec3 delta=end.subtract(start);
        BlockPos block=BlockPos.containing(start);
        int x=block.getX()>>4,z=block.getZ()>>4;
        if(!loaded(level,x,z))return start;
        int stepX=Double.compare(delta.x,0),stepZ=Double.compare(delta.z,0);
        double tx=stepX==0?Double.POSITIVE_INFINITY:((stepX>0?(x+1)*16.0:x*16.0)-start.x)/delta.x;
        double tz=stepZ==0?Double.POSITIVE_INFINITY:((stepZ>0?(z+1)*16.0:z*16.0)-start.z)/delta.z;
        double dx=stepX==0?Double.POSITIVE_INFINITY:16/Math.abs(delta.x);
        double dz=stepZ==0?Double.POSITIVE_INFINITY:16/Math.abs(delta.z);
        while(Math.min(tx,tz)<=1) {
            double t=Math.min(tx,tz);
            boolean crossX=tx<=tz,crossZ=tz<=tx;
            if(crossX&&!loaded(level,x+stepX,z)||crossZ&&!loaded(level,x,z+stepZ)
                    ||crossX&&crossZ&&!loaded(level,x+stepX,z+stepZ))
                return start.add(delta.scale(Math.max(0,t-.001/Math.max(.001,delta.length()))));
            if(crossX){x+=stepX;tx+=dx;}
            if(crossZ){z+=stepZ;tz+=dz;}
        }
        return end;
    }
    private static boolean loaded(Level level,int x,int z){return level.hasChunkAt(new BlockPos(x*16,0,z*16));}
}
