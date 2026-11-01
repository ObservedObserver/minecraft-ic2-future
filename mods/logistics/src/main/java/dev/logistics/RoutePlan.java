package dev.logistics;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Endpoints describe belt surface levels. A descending block lives in the lower cell. */
public final class RoutePlan {
    public record Cell(BlockPos pos, Direction facing, ConveyorBlock.Shape shape) {
        public BlockState state(Tier tier) {
            return Logistics.BELTS.get(tier.ordinal()).get().defaultBlockState()
                .setValue(ConveyorBlock.FACING, facing).setValue(ConveyorBlock.SHAPE, shape);
        }
    }
    public static List<Cell> plan(BlockPos start, BlockPos end, Direction fallback) {
        int dx = end.getX()-start.getX(), dz = end.getZ()-start.getZ(), dy = end.getY()-start.getY();
        int distance = Math.abs(dx)+Math.abs(dz);
        if(distance > 63 || Math.abs(dy) > distance) return List.of();
        var directions = new ArrayList<Direction>();
        for(int i=0;i<Math.abs(dx);i++) directions.add(dx>0?Direction.EAST:Direction.WEST);
        for(int i=0;i<Math.abs(dz);i++) directions.add(dz>0?Direction.SOUTH:Direction.NORTH);
        var result = new ArrayList<Cell>();
        BlockPos cursor=start;
        int remaining=Math.abs(dy);
        for(int i=0;i<directions.size();i++) {
            Direction d=directions.get(i);
            // Keep the corner flat: slopes cannot accept a perpendicular input.
            boolean corner=i>0 && directions.get(i-1)!=d;
            boolean slope=remaining>0&&!corner;
            var shape=slope?(dy>0?ConveyorBlock.Shape.ASCENDING:ConveyorBlock.Shape.DESCENDING):ConveyorBlock.Shape.STRAIGHT;
            BlockPos base=slope&&dy<0?cursor.below():cursor;
            result.add(new Cell(base,d,shape));
            cursor=cursor.relative(d).offset(0,slope?Integer.signum(dy):0,0);
            if(slope)remaining--;
        }
        if(remaining>0)return List.of();
        result.add(new Cell(cursor,directions.isEmpty()?fallback:directions.getLast(),ConveyorBlock.Shape.STRAIGHT));
        return List.copyOf(result);
    }
    public static boolean clear(Level level, Cell c) {
        if(!level.isInWorldBounds(c.pos()) || !level.getWorldBorder().isWithinBounds(c.pos()) || !level.hasChunkAt(c.pos()))return false;
        // Air only avoids silently replacing plants, fluids, inventory blocks or another player's route.
        if(!level.getBlockState(c.pos()).isAir())return false;
        if(c.shape().slope() && (!level.isInWorldBounds(c.pos().above())||!level.getBlockState(c.pos().above()).isAir()))return false;
        // A neighboring lower ramp can occupy this air cell.
        var below=level.getBlockState(c.pos().below());
        return !(below.getBlock() instanceof ConveyorBlock && below.getValue(ConveyorBlock.SHAPE).slope());
    }
}
