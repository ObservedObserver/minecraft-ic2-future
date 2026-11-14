package dev.firearms.test;
import dev.firearms.*;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.GameType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import static dev.firearms.test.CarbineTests.*;
final class AimGlassTests {
 static void install(Map<String,Consumer<GameTestHelper>> tests){
  tests.put("aim_speed_and_cleanup",h->{var p=player(h);double base=p.getAttributeValue(Attributes.MOVEMENT_SPEED);p.setSprinting(true);GunService.setAimPose(p,true);check(!p.isSprinting()&&Math.abs(p.getAttributeValue(Attributes.MOVEMENT_SPEED)-base*.3)<1e-5,"aim speed and sprint");GunService.setAimPose(p,true);check(Math.abs(p.getAttributeValue(Attributes.MOVEMENT_SPEED)-base*.3)<1e-5,"no stacking");advance(p,16);check(Math.abs(p.getAttributeValue(Attributes.MOVEMENT_SPEED)-base)<1e-5,"heartbeat expiry removes modifier");GunService.setAimPose(p,true);GunService.clear(p);check(Math.abs(p.getAttributeValue(Attributes.MOVEMENT_SPEED)-base)<1e-5,"disconnect cleanup");h.succeed();});
  tests.put("bullet_breaks_glass_and_panes",h->{for(var block:new net.minecraft.world.level.block.Block[]{Blocks.GLASS,Blocks.GLASS_PANE,Blocks.STAINED_GLASS.pick(net.minecraft.world.item.DyeColor.BLUE),Blocks.STAINED_GLASS_PANE.pick(net.minecraft.world.item.DyeColor.RED),Blocks.TINTED_GLASS}){var p=player(h);p.setPos(p.getX()+.5,p.getY(),p.getZ()+.5);loaded(p,1);var pos=BlockPos.containing(p.getEyePosition().add(0,0,4));h.getLevel().setBlock(pos,block.defaultBlockState(),3);check(GunService.fire(p,true),"shot");check(h.getLevel().getBlockState(pos).isAir(),"break "+block);check(Firearms.rounds(p.getMainHandItem())==0,"one round spent");}h.succeed();});
  tests.put("bullet_keeps_stone_and_adventure_glass",h->{for(boolean adventure:new boolean[]{false,true}){var p=player(h);p.setPos(p.getX()+.5,p.getY(),p.getZ()+.5);if(adventure)p.setGameMode(GameType.ADVENTURE);loaded(p,1);var pos=BlockPos.containing(p.getEyePosition().add(0,0,4));var block=adventure?Blocks.GLASS:Blocks.STONE;h.getLevel().setBlock(pos,block.defaultBlockState(),3);GunService.fire(p,true);check(h.getLevel().getBlockState(pos).is(block),"solid/protected block retained");h.getLevel().removeBlock(pos,false);}h.succeed();});
  tests.put("glass_stops_current_bullet",h->{var p=player(h);p.setPos(p.getX()+.5,p.getY(),p.getZ()+.5);loaded(p,1);var near=BlockPos.containing(p.getEyePosition().add(0,0,3));var far=near.offset(0,0,2);h.getLevel().setBlock(near,Blocks.GLASS.defaultBlockState(),3);h.getLevel().setBlock(far,Blocks.GLASS.defaultBlockState(),3);GunService.fire(p,true);check(h.getLevel().getBlockState(near).isAir()&&h.getLevel().getBlockState(far).is(Blocks.GLASS),"no unrequested penetration");h.succeed();});
 }
}
