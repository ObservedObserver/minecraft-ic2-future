package dev.ic2.infrastructure.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.ic2.infrastructure.quarry.QuarryFluidControl;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FlowingFluid.class)
abstract class QuarryFluidSourceMixin {
  @WrapOperation(
      method = "getNewLiquid",
      at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/event/EventHooks;canCreateFluidSource(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z"),
      require = 1)
  private boolean ic2Infrastructure$preventRefill(
      ServerLevel level, BlockPos source, BlockState state, Operation<Boolean> original,
      @Local(argsOnly = true) BlockPos target) {
    return original.call(level, source, state)
        && !QuarryFluidControl.preventsSourceAt(level, target, state.getFluidState());
  }

  @Inject(method = "spreadTo", at = @At("HEAD"), cancellable = true)
  private void ic2Infrastructure$keepCutClear(
      LevelAccessor level, BlockPos target, BlockState state, Direction direction,
      FluidState fluid, CallbackInfo ci) {
    if (level instanceof ServerLevel server
        && QuarryFluidControl.preventsSpreadTo(server, target, state, fluid)) ci.cancel();
  }
}
