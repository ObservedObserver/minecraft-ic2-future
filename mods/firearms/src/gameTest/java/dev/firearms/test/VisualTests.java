package dev.firearms.test;

import dev.firearms.ShotVisual;
import io.netty.buffer.Unpooled;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import static dev.firearms.test.CarbineTests.check;

final class VisualTests {
    static void install(Map<String,Consumer<GameTestHelper>> cases) {
        cases.put("shot_visual_no_surface_packet",h->{
            var sent=new ShotVisual(412,new Vec3(-130.125,64.75,301.5),new Vec3(-112.875,68.0625,340.25),new BlockPos(-113,68,340),-1,0,true,true,128,-1,1);
            roundtrip(h,sent);h.succeed();
        });
        cases.put("shot_visual_surface_packet",h->{
            int state=Block.getId(Blocks.STONE.defaultBlockState());
            for(var face:Direction.values()){
                var sent=new ShotVisual(2048,new Vec3(17.25,-10.5,-8.75),new Vec3(21.125,-8.0625,-9),new BlockPos(21,-9,-9),face.get3DDataValue(),state,false,false,42,307,4);
                roundtrip(h,sent);
            }
            h.succeed();
        });
    }
    private static void roundtrip(GameTestHelper h,ShotVisual sent) {
        var buffer=new RegistryFriendlyByteBuf(Unpooled.buffer(),h.getLevel().registryAccess());
        try {
            ShotVisual.CODEC.encode(buffer,sent);
            var received=ShotVisual.CODEC.decode(buffer);
            check(received.equals(sent),"shot presentation preserves shooter, vectors, block position/state, signed face and handedness");
            check(buffer.readableBytes()==0,"one complete packet consumed");
        } finally {buffer.release();}
    }
}
