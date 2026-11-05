package dev.packaging.client;

import dev.packaging.*;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.*;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;

public final class CrateRenderer implements BlockEntityRenderer<CrateEntity, CrateRenderer.State> {
    public static final class State extends BlockEntityRenderState {
        final ItemStackRenderState item = new ItemStackRenderState();
        Direction facing = Direction.NORTH;
    }
    private final ItemModelResolver resolver;
    public CrateRenderer(BlockEntityRendererProvider.Context context) { resolver = context.itemModelResolver(); }
    public State createRenderState() { return new State(); }
    public void extractRenderState(CrateEntity entity, State state, float partial, Vec3 camera, ModelFeatureRenderer.CrumblingOverlay overlay) {
        BlockEntityRenderer.super.extractRenderState(entity, state, partial, camera, overlay);
        state.facing = entity.getBlockState().getValue(CrateBlock.FACING);
        // The visible label is outside the opaque crate; sample its exposed face.
        state.lightCoords = net.minecraft.util.LightCoordsUtil.getLightCoords(entity.getLevel(), entity.getBlockPos().relative(state.facing));
        state.item.clear();
        if (entity.cargo != null && Vec3.atCenterOf(entity.getBlockPos()).distanceToSqr(camera) <= 32 * 32)
            resolver.updateForTopItem(state.item, entity.cargo.sample(), ItemDisplayContext.FIXED, entity.getLevel(), null, 0);
    }
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.item.isEmpty()) return;
        pose.pushPose();
        pose.translate(.5 + state.facing.getStepX() * .505, .5, .5 + state.facing.getStepZ() * .505);
        pose.rotateDegrees(Axis.YP, 180f - state.facing.toYRot());
        // Match vanilla ItemFrameRenderer: FIXED transform followed by a 0.5 scale.
        pose.scale(.5f, .5f, .5f);
        state.item.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        pose.popPose();
    }
}
