package dev.firearms.test;

import dev.firearms.*;
import io.netty.buffer.Unpooled;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import static dev.firearms.test.CarbineTests.*;

final class ShoulderTests {
    static void install(Map<String,Consumer<GameTestHelper>> cases) {
        cases.put("shoulder_packet_roundtrip",h->{
            var buffer=new RegistryFriendlyByteBuf(Unpooled.buffer(),h.getLevel().registryAccess());
            try {
                var sent=new ShoulderInput(987,true,.375f,-179.75f,89.5f);
                ShoulderInput.CODEC.encode(buffer,sent);
                check(ShoulderInput.CODEC.decode(buffer).equals(sent)&&buffer.readableBytes()==0,"camera intent packet roundtrip");
                var pose=new AimPose(12345,true);AimPose.CODEC.encode(buffer,pose);
                check(AimPose.CODEC.decode(buffer).equals(pose)&&buffer.readableBytes()==0,"remote pose packet roundtrip");
            } finally {buffer.release();}
            h.succeed();
        });
        cases.put("shoulder_invalid_input_preserves_shot",h->{
            var p=elevated(h,80);loaded(p,3);
            ShoulderInput[] invalid={new ShoulderInput(1,true,Float.NaN,0,0),new ShoulderInput(2,true,1,Float.POSITIVE_INFINITY,0),
                    new ShoulderInput(3,true,1,0,Float.NaN),new ShoulderInput(4,true,-.01f,0,0),new ShoulderInput(5,true,1.01f,0,0),
                    new ShoulderInput(6,true,1,45,0),new ShoulderInput(7,true,1,0,9),new ShoulderInput(8,true,1,0,91),new ShoulderInput(-1,true,1,0,0)};
            for(var input:invalid)check(!GunService.fireShoulder(p,input),"reject malformed or mismatched camera intent");
            check(Firearms.rounds(p.getMainHandItem())==3&&CarbineItem.wear(p.getMainHandItem())==0,"invalid input never spends ammo or wear");
            check(GunService.fireShoulder(p,input(50)),"invalid input does not reserve cadence");
            check(Firearms.rounds(p.getMainHandItem())==2&&CarbineItem.wear(p.getMainHandItem())==1,"valid input consumes exactly one");
            h.succeed();
        });
        cases.put("shoulder_native_rotation_wrap",h->{
            var p=player(h);p.setYRot(179);p.setXRot(-89);
            check(GunService.validShoulderInput(p,new ShoulderInput(0,true,1,-179,-90)),"yaw wrap and valid pitch endpoint");
            check(!GunService.validShoulderInput(p,new ShoulderInput(0,true,1,-179,-91)),"pitch outside engine range rejected");h.succeed();
        });
        cases.put("shoulder_supported_player_modes",h->{
            var p=player(h);check(ShoulderAim.eligible(p),"standing gun eligible");
            p.setPose(Pose.CROUCHING);check(ShoulderAim.eligible(p),"crouching supported");
            p.setPose(Pose.SWIMMING);check(!ShoulderAim.eligible(p),"crawl pose excluded");
            p.setPose(Pose.STANDING);p.setSwimming(true);check(!ShoulderAim.eligible(p),"swimming excluded");
            p.setSwimming(false);p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.STICK));check(!ShoulderAim.eligible(p),"non-gun excluded");h.succeed();
        });
        cases.put("shoulder_near_mid_far_convergence",h->{
            var p=elevated(h,100);loadLane(p,70);loaded(p,3);
            for(int distance:new int[]{2,16,48}) {
                var target=cow(h,p,distance);float health=target.getHealth();
                var solution=ShoulderAim.solve(p.level(),p,p.getEyePosition(),0,0,1);
                check(!solution.blocked()&&target.getBoundingBox().inflate(.001).contains(solution.target()),"camera finds target at "+distance+"; box="+target.getBoundingBox()+"; solution="+solution);
                check(target.getBoundingBox().clip(p.getEyePosition(),p.getEyePosition().add(solution.direction().scale(64))).isPresent(),"eye ray converges at "+distance);
                check(GunService.fireShoulder(p,input(distance))&&target.getHealth()<health,"actual server shot hits crosshair target at "+distance);
                target.discard();advance(p,3);
            }
            h.succeed();
        });
        cases.put("shoulder_cover_blocks_eye_shot",h->{
            var p=elevated(h,120);loadLane(p,12);loaded(p,1);var target=cow(h,p,6);float health=target.getHealth();
            BlockPos wall=BlockPos.containing(p.getEyePosition().add(0,0,1));p.level().setBlock(wall,Blocks.STONE.defaultBlockState(),3);
            var solution=ShoulderAim.solve(p.level(),p,p.getEyePosition(),0,0,1);
            check(target.getBoundingBox().inflate(.001).contains(solution.target()),"offset camera can see around cover");
            check(solution.blocked(),"eye-to-target obstruction is reported");
            check(GunService.fireShoulder(p,input(1))&&target.getHealth()==health,"shoulder visibility cannot shoot through cover");
            check(Firearms.rounds(p.getMainHandItem())==0&&CarbineItem.wear(p.getMainHandItem())==1,"blocked shot still consumes one round");
            p.level().setBlock(wall,Blocks.AIR.defaultBlockState(),3);target.discard();h.succeed();
        });
        cases.put("shoulder_range_stays_eye_centred",h->{
            var p=elevated(h,140);loadLane(p,76);loaded(p,1);var target=cow(h,p,70);float health=target.getHealth();
            var solution=ShoulderAim.solve(p.level(),p,p.getEyePosition(),0,0,1);
            check(Math.abs(solution.target().distanceTo(p.getEyePosition())-64)<.001,"camera retreat cannot extend range");
            check(GunService.fireShoulder(p,input(1))&&target.getHealth()==health,"beyond-range target remains unharmed");target.discard();h.succeed();
        });
        cases.put("shoulder_camera_wall_clearance",h->{
            var p=elevated(h,160);loadLane(p,8);Vec3 eye=p.getEyePosition();
            var open=ShoulderAim.cameraPosition(p.level(),p,eye,0,0,1);
            check(open.distanceTo(eye.add(-.90,.46,-2.05))<.0001,"open-space lower-left avatar composition");
            BlockPos origin=BlockPos.containing(eye);int wallZ=origin.getZ()-1;
            for(int x=-2;x<=1;x++)for(int y=-1;y<=1;y++)p.level().setBlock(new BlockPos(origin.getX()+x,origin.getY()+y,wallZ),Blocks.STONE.defaultBlockState(),3);
            var clipped=ShoulderAim.cameraPosition(p.level(),p,eye,0,0,1);
            check(clipped.z>wallZ+1.1&&clipped.distanceTo(eye)<1,"camera corners retain wall clearance");
            for(int x=-2;x<=1;x++)for(int y=-1;y<=1;y++)p.level().setBlock(new BlockPos(origin.getX()+x,origin.getY()+y,wallZ),Blocks.AIR.defaultBlockState(),3);
            h.succeed();
        });
        cases.put("shoulder_near_obstacle_never_reverses",h->{
            var p=elevated(h,180);loadLane(p,8);Vec3 eye=p.getEyePosition(),camera=eye.add(-.65,.18,-2.2);
            BlockPos wall=BlockPos.containing(camera.add(0,0,.5));p.level().setBlock(wall,Blocks.STONE.defaultBlockState(),3);
            var solution=ShoulderAim.solveFromCamera(p.level(),p,eye,camera,0,0);
            check(solution.direction().z>.99&&solution.blocked(),"camera-side obstruction never generates backward shot");
            p.level().setBlock(wall,Blocks.AIR.defaultBlockState(),3);h.succeed();
        });
        cases.put("shoulder_and_first_person_share_cadence",h->{
            var p=elevated(h,200);loaded(p,3);
            check(GunService.fireShoulder(p,input(1))&&!GunService.fire(p,true,2),"first-person packet cannot bypass shoulder shot cadence");
            advance(p,3);check(GunService.fire(p,true,3)&&!GunService.fireShoulder(p,input(4)),"shoulder packet cannot bypass first-person cadence");
            check(Firearms.rounds(p.getMainHandItem())==1&&CarbineItem.wear(p.getMainHandItem())==2,"one shared ammo and wear authority");h.succeed();
        });
        cases.put("shoulder_unloaded_chunk_boundary",h->{
            var p=elevated(h,220);var chunks=p.level().getChunkSource();
            int chunkX=p.blockPosition().getX()>>4,chunkZ=p.blockPosition().getZ()>>4;
            check(chunks.hasChunk(chunkX,chunkZ),"fixture begins in loaded terrain");
            int steps=0;while(chunks.hasChunk(chunkX+1,chunkZ)&&steps++<512)chunkX++;
            check(!chunks.hasChunk(chunkX+1,chunkZ),"locate a real loaded/unloaded boundary");
            double boundary=(chunkX+1)*16.0;p.setPos(boundary-.2,220,chunkZ*16.0+8);p.setYRot(90);loaded(p,1);
            int before=chunks.getLoadedChunksCount();
            var solution=ShoulderAim.solve(p.level(),p,p.getEyePosition(),90,0,1);
            check(solution.cameraPos().x<boundary-.1,"camera volume stops before unloaded neighbouring chunk");
            check(GunService.fireShoulder(p,new ShoulderInput(1,true,1,90,0)),"authoritative shot remains valid at chunk edge");
            check(chunks.getLoadedChunksCount()==before&&!chunks.hasChunk(chunkX+1,chunkZ),"camera, convergence and actual shot load no terrain");h.succeed();
        });
        cases.put("aim_pose_heartbeat_expires",h->{
            var p=player(h);GunService.setAimPose(p,true);check(GunService.isAiming(p),"aim begins");
            advance(p,10);GunService.setAimPose(p,true);advance(p,10);check(GunService.isAiming(p),"heartbeat extends pose");
            advance(p,5);check(!GunService.isAiming(p),"lost heartbeat expires after fifteen ticks");h.succeed();
        });
        cases.put("aim_pose_switch_reload_and_clear",h->{
            var p=player(h);loaded(p,3);GunService.setAimPose(p,true);
            p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Firearms.CARBINE.get()));GunService.tick(p);check(!GunService.isAiming(p),"switching to another gun clears old pose");
            GunService.setAimPose(p,true);p.getInventory().setItem(1,Firearms.magazine(30));check(GunService.reload(p)&&!GunService.isAiming(p),"reload lowers gun");
            GunService.setAimPose(p,true);check(!GunService.isAiming(p),"heartbeat cannot raise gun during reload");
            GunService.cancel(p);GunService.setAimPose(p,true);GunService.clear(p);check(!GunService.isAiming(p),"logout/respawn clear removes pose state");h.succeed();
        });
    }
    private static ShoulderInput input(int sequence){return new ShoulderInput(sequence,true,1,0,0);}
    private static ServerPlayer elevated(GameTestHelper h,int height){var p=player(h);p.setPos(p.getX()+.5,height,p.getZ()+.5);return p;}
    private static void loadLane(ServerPlayer p,int length) {
        // Test fixtures deliberately load their lane; production ray queries only inspect loaded chunks.
        for(int z=-8;z<=length;z+=4)for(int x:new int[]{-4,4}) {
            BlockPos pos=BlockPos.containing(p.position().add(x,0,z));p.level().getChunk(pos.getX()>>4,pos.getZ()>>4);
        }
    }
    private static Cow cow(GameTestHelper h,ServerPlayer p,int distance) {
        var cow=EntityTypes.COW.create(h.getLevel(),EntitySpawnReason.COMMAND);cow.setNoAi(true);
        cow.setPos(p.getX()-.65,p.getEyeY()-.4,p.getZ()+distance);p.level().addFreshEntity(cow);return cow;
    }
}
