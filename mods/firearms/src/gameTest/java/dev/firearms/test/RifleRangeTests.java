package dev.firearms.test;

import dev.firearms.*;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import static dev.firearms.test.CarbineTests.*;

final class RifleRangeTests {
 static void install(Map<String,Consumer<GameTestHelper>> tests) {
  tests.put("rifle_range_damage_curve",h->{
   var gun=new ItemStack(Firearms.KAR98K.get());
   double[] distances={0,64,80,96,112,128,144,160};
   float[] damage={24,24,22.8f,21.6f,18,14.4f,10.8f,7.2f};
   for(int i=0;i<distances.length;i++) {
    check(Math.abs(GunDefinitions.damage(gun,distances[i],false)-damage[i])<.0001,"body damage at "+distances[i]);
    check(Math.abs(GunDefinitions.damage(gun,distances[i],true)-damage[i]*3)<.0001,"head multiplier at "+distances[i]);
   }
   for(double d=64;d<160;d+=.125)check(GunDefinitions.damage(gun,d+.125,false)<GunDefinitions.damage(gun,d,false),"falloff stays continuous and strictly decreasing");
   check(GunDefinitions.KAR98K.range()==160&&GunDefinitions.CARBINE.range()==64,"separate ranges");
   check(GunService.damage(32,false)==7&&Math.abs(GunService.damage(64,false)-2.8)<.0001,"carbine balance retained");
   h.succeed();
  });
  tests.put("rifle_long_range_first_person",h->range(h,false));
  tests.put("rifle_long_range_shoulder",h->range(h,true));
  tests.put("rifle_long_range_zombie_body_head",h->{
   var p=shooter(h);loadLane(p);
   for(int distance:new int[]{128,159})for(boolean head:new boolean[]{false,true}) {
    var z=EntityTypes.ZOMBIE.create(h.getLevel(),EntitySpawnReason.COMMAND);
    z.setNoAi(true);z.setNoGravity(true);z.setPersistenceRequired();
    z.setPos(p.getX(),p.getEyeY()-(head?1.85:.9),p.getZ()+distance);h.getLevel().addFreshEntity(z);
    int shots=0;
    while(z.isAlive()&&shots<5) {
     z.setInvulnerableTime(0);loaded(p,5);check(GunService.fire(p,true),"shot accepted");shots++;advance(p,24);
    }
    check(!z.isAlive()&&shots==(head?1:distance==128?2:3),"zombie at "+distance+", head="+head+", shots="+shots);
    z.discard();
   }
   h.succeed();
  });
  tests.put("rifle_long_range_wall_blocks",h->{
   var p=shooter(h);loadLane(p);var target=cow(h,p,128,false);
   var wall=BlockPos.containing(p.getEyePosition().add(0,0,110));
   h.getLevel().setBlock(wall,Blocks.STONE.defaultBlockState(),3);
   loaded(p,1);check(GunService.fire(p,true)&&target.getHealth()==100,"extended shot cannot pass through wall");
   h.getLevel().removeBlock(wall,false);target.discard();h.succeed();
  });
  tests.put("rifle_long_range_does_not_load_chunks",h->{
   var p=shooter(h);var chunks=h.getLevel().getChunkSource();
   int x=p.blockPosition().getX()>>4,z=p.blockPosition().getZ()>>4,steps=0;
   while(chunks.hasChunk(x+1,z)&&steps++<512)x++;
   check(!chunks.hasChunk(x+1,z),"find unloaded chunk");
   p.setPos((x+1)*16-.2,290,z*16+8);p.setYRot(-90);
   int before=chunks.getLoadedChunksCount();loaded(p,2);
   check(GunService.fire(p,true),"first person boundary shot");advance(p,24);
   check(GunService.fireShoulder(p,new ShoulderInput(2,true,1,-90,0)),"shoulder boundary shot");
   check(chunks.getLoadedChunksCount()==before&&!chunks.hasChunk(x+1,z),"neither shot loads terrain");h.succeed();
  });
 }
 private static ServerPlayer shooter(GameTestHelper h) {
  var p=player(h);p.setPos(p.getX()+.5,290,p.getZ()+.5);p.setNoGravity(true);
  p.setOnGround(true);p.setDeltaMovement(Vec3.ZERO);p.setXRot(0);p.setYRot(0);p.getRandom().setSeed(34291);
  p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Firearms.KAR98K.get()));return p;
 }
 private static void loadLane(ServerPlayer p) {
  for(int z=-8;z<=176;z+=4)for(int x:new int[]{-4,4})p.level().getChunk(BlockPos.containing(p.position().add(x,0,z)));
 }
 private static net.minecraft.world.entity.animal.cow.Cow cow(GameTestHelper h,ServerPlayer p,int distance,boolean shoulder) {
  var target=EntityTypes.COW.create(h.getLevel(),EntitySpawnReason.COMMAND);
  target.setNoAi(true);target.setNoGravity(true);target.setPersistenceRequired();
  target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);target.setHealth(100);
  target.setPos(p.getX()-(shoulder?.65:0),p.getEyeY()-.4,p.getZ()+distance);h.getLevel().addFreshEntity(target);return target;
 }
 private static void range(GameTestHelper h,boolean shoulder) {
  var p=shooter(h);loadLane(p);
  for(int distance:new int[]{96,112,128,159,162}) {
   var target=cow(h,p,distance,shoulder);loaded(p,1);
   boolean accepted=shoulder?GunService.fireShoulder(p,new ShoulderInput(distance,true,1,0,0)):GunService.fire(p,true);
   check(accepted&&Firearms.rounds(p.getMainHandItem())==0,"one accepted shot consumes one round");
   float loss=100-target.getHealth();
   if(distance<160)check(Math.abs(loss-GunDefinitions.damage(p.getMainHandItem(),distance,false))<.2,"actual damage at "+distance+" was "+loss);
   else check(loss==0,"beyond 160 remains out of range");
   target.discard();advance(p,24);
  }
  h.succeed();
 }
}
