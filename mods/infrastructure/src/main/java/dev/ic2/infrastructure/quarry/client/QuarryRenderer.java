package dev.ic2.infrastructure.quarry.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.ic2.infrastructure.Infrastructure;
import dev.ic2.infrastructure.quarry.*;
import java.util.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.*;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.*;

public final class QuarryRenderer
    implements BlockEntityRenderer<QuarryEntity, QuarryRenderer.State> {
  private final ItemModelResolver resolver;
  private static final List<String> PARTS =
      List.of("miner", "beam", "drive", "saddle", "end", "mount", "water", "cooling");

  public static final class State extends BlockEntityRenderState {
    final Map<String, ItemStackRenderState> parts = new HashMap<>();
    boolean controller, assembled, left, water, cooling;
    int width, depth;
    float angle;
    double x, z;
  }

  public QuarryRenderer(BlockEntityRendererProvider.Context context) {
    resolver = context.itemModelResolver();
  }

  public State createRenderState() {
    return new State();
  }

  public void extractRenderState(
      QuarryEntity q,
      State s,
      float partial,
      Vec3 camera,
      ModelFeatureRenderer.CrumblingOverlay overlay) {
    BlockEntityRenderer.super.extractRenderState(q, s, partial, camera, overlay);
    s.controller = q.controller;
    s.assembled = q.assembled;
    s.left = q.leftHanded();
    s.width = q.width;
    s.depth = q.depth;
    s.x = q.renderX(partial);
    s.z = q.renderZ(partial);
    s.angle = 180 - q.forward().toYRot();
    s.water = !q.storage.stack(QuarryStorage.WATER).isEmpty();
    s.cooling = !q.storage.stack(QuarryStorage.COOLING).isEmpty();
    for (String g : PARTS) {
      var stack = new ItemStack(Items.PAPER);
      stack.set(DataComponents.ITEM_MODEL, Infrastructure.id("quarry_visual_" + g));
      var render = s.parts.computeIfAbsent(g, k -> new ItemStackRenderState());
      resolver.updateForTopItem(render, stack, ItemDisplayContext.NONE, q.getLevel(), null, 0);
    }
  }

  private void part(
      State s, PoseStack pose, SubmitNodeCollector c, String name, double x, double y, double z) {
    double[] t = QuarryTransforms.get(name);
    pose.pushPose();
    pose.translate(x, y, z);
    if (name.equals("drive") || (name.equals("end") && s.left))
      pose.rotateDegrees(Axis.YP, 180);
    pose.translate(t[1], t[2], t[3]);
    pose.scale((float) (1 / t[0]), (float) (1 / t[0]), (float) (1 / t[0]));
    s.parts.get(name).submit(pose, c, s.lightCoords, OverlayTexture.NO_OVERLAY, 0);
    pose.popPose();
  }

  public void submit(State s, PoseStack pose, SubmitNodeCollector c, CameraRenderState camera) {
    pose.pushPose();
    pose.translate(.5, 0, .5);
    pose.rotateDegrees(Axis.YP, s.angle);
    if (s.controller && s.assembled) {
      int sign = s.left ? -1 : 1;
      double x = sign * s.x;
      part(s, pose, c, "drive", x, 0, 0);
      for (int z = 1; z <= s.depth; z++) part(s, pose, c, "beam", x, .5, -z);
      part(s, pose, c, "saddle", x, .5, -s.z);
      part(s, pose, c, "miner", x, -.8125, -s.z);
      part(s, pose, c, "end", sign * (s.width + .5), 0, 0);
      modules(s, pose, c, x, -.8125, -s.z);
    } else if (!s.controller) {
      part(s, pose, c, "mount", 0, 0, 0);
      modules(s, pose, c, 0, 0, 0);
    }
    pose.popPose();
  }

  private void modules(State s, PoseStack p, SubmitNodeCollector c, double x, double y, double z) {
    if (s.water) part(s, p, c, "water", x - .875, y + .2, z);
    if (s.cooling) part(s, p, c, "cooling", x + .875, y + .2, z);
  }

  public AABB getRenderBoundingBox(QuarryEntity q) {
    if (!q.controller || !q.assembled) return new AABB(q.getBlockPos()).inflate(2);
    return new AABB(q.getBlockPos())
        .minmax(new AABB(q.relative(q.width, q.depth, q.getBlockPos().getY())))
        .inflate(2);
  }

  public int getViewDistance() {
    return 128;
  }
}
