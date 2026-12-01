package ic2.mixin;

import ic2.core.block.tileentity.Ic2TileEntityBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NyliumBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(NyliumBlock.class)
public abstract class CropNyliumBedMixin {
  @Inject(method = "canBeNylium", at = @At("RETURN"), cancellable = true)
  private static void ic2$preserveCultivationBed(
      BlockState state, LevelReader world, BlockPos pos, CallbackInfoReturnable<Boolean> result) {
    if (result.getReturnValueZ() || !world.getBlockState(pos.above()).is(Blocks.FARMLAND)) return;
    if (world.getBlockState(pos.above(2)).getBlock() instanceof Ic2TileEntityBlock rack
        && rack.getCropType() != null) result.setReturnValue(true);
  }
}
