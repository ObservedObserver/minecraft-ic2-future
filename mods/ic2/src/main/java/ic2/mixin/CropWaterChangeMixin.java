package ic2.mixin;

import ic2.core.block.tileentity.Ic2TileEntityBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LevelChunk.class)
public abstract class CropWaterChangeMixin {
  /**
   * Water borders the farmland one block below its rack, outside vanilla neighbour notifications.
   */
  @Inject(method = "setBlockState", at = @At("RETURN"))
  private void ic2$notifyWetlandRacks(
      BlockPos pos, BlockState state, int flags, CallbackInfoReturnable<BlockState> result) {
    BlockState old = result.getReturnValue();
    if (old == null || !(old.is(Blocks.WATER) || state.is(Blocks.WATER))) return;
    boolean wasSource = old.is(Blocks.WATER) && old.getFluidState().isSource();
    boolean isSource = state.is(Blocks.WATER) && state.getFluidState().isSource();
    if (wasSource == isSource
        || !(((LevelChunk) (Object) this).getLevel() instanceof ServerLevel world)) return;
    for (Direction side : Direction.Plane.HORIZONTAL) {
      BlockPos rack = pos.above().relative(side);
      if (!world.hasChunkAt(rack)) continue;
      BlockState crop = world.getBlockState(rack);
      if (crop.hasProperty(Ic2TileEntityBlock.ALGAE_LIGHT))
        world.scheduleTick(rack, crop.getBlock(), 1);
    }
  }
}
