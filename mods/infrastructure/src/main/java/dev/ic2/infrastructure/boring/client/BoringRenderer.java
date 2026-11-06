package dev.ic2.infrastructure.boring.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.ic2.infrastructure.Infrastructure;
import dev.ic2.infrastructure.boring.BoringMachineEntity;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

public final class BoringRenderer
    extends EntityRenderer<BoringMachineEntity, BoringRenderer.State> {
  private static final Identifier TEXTURE = Infrastructure.id("textures/entity/tunnel_boring.png");
  private final Model<State> model =
      new Model<State>(TunnelBoringModelLayer.bakeDefault(), RenderTypes::entityCutout) {
        @Override
        public void setupAnim(State s) {
          super.setupAnim(s);
          TunnelBoringModelLayer.selectHead(root, s.head);
          if ((s.parts & 1) == 0) root.getChild("head_" + s.head).visible = false;
          root.getChild("battery").visible = (s.parts & 2) != 0;
          root.getChild("water").visible = (s.parts & 8) != 0;
          root.getChild("cooling").visible = (s.parts & 16) != 0;
          root.getChild("lining").visible = (s.parts & 32) != 0;
          root.getChild("cargo").visible = (s.parts & 64) != 0 && (s.parts & 128) == 0;
          root.getChild("generator").visible = (s.parts & 128) != 0;
        }
      };

  public static final class State extends EntityRenderState {
    public float yaw;
    public int head, parts;
  }

  public BoringRenderer(EntityRendererProvider.Context ctx) {
    super(ctx);
    shadowRadius = 1.5F;
  }

  @Override
  public State createRenderState() {
    return new State();
  }

  @Override
  public void extractRenderState(BoringMachineEntity e, State s, float partial) {
    super.extractRenderState(e, s, partial);
    s.yaw = e.getYRot();
    s.head = e.headSize();
    s.parts = e.parts();
  }

  @Override
  public void submit(
      State s, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
    pose.pushPose();
    pose.rotateDegrees(Axis.YP, 180 - s.yaw);
    pose.translate(0, 1.5, 0);
    pose.scale(-1, -1, 1);
    collector.submitModel(
        model, s, pose, TEXTURE, s.lightCoords, OverlayTexture.NO_OVERLAY, s.outlineColor);
    pose.popPose();
    super.submit(s, pose, collector, camera);
  }
}
