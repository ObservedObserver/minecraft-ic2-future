package ic2.core.block.wireless;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import ic2.core.IC2;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;

/** World geometry, so a long link remains visible even when neither endpoint is in view. */
public final class WirelessBeamRenderer {
  private static final Identifier TEXTURE = IC2.getIdentifier("textures/models/wireless_beam.png");
  private static final ContextKey<List<Strip>> STRIPS =
      new ContextKey<>(IC2.getIdentifier("wireless_beams"));
  private static ClientLevel snapshotLevel;
  private static List<WirelessBeamPayload.Beam> snapshot = List.of();
  private static long receivedAt;

  private record Strip(Vec3 start, Vec3 end, Vec3 side, int color, float alpha, float width) {}

  public static void clear() {
    snapshotLevel = null;
    snapshot = List.of();
  }

  public static void receive(WirelessBeamPayload payload) {
    var level = Minecraft.getInstance().level;
    if (level == null || !level.dimension().identifier().equals(payload.dimension())) return;
    snapshotLevel = level;
    snapshot = payload.beams();
    receivedAt = level.getGameTime();
  }

  public static void extract(ExtractLevelRenderStateEvent event) {
    var strips = new ArrayList<Strip>();
    event.getRenderState().setRenderData(STRIPS, strips);
    if (snapshotLevel != event.getLevel()) {
      clear();
      return;
    }
    double elapsed =
        event.getLevel().getGameTime()
            - receivedAt
            + event.getDeltaTracker().getGameTimeDeltaPartialTick(false);
    // Lost server refreshes must not leave ghost beams. Paused worlds do not age.
    if (elapsed > 20 || elapsed < 0) return;
    var camera = event.getCamera().position();
    double time =
        (event.getLevel().getGameTime() % 1200)
            + event.getDeltaTracker().getGameTimeDeltaPartialTick(false);
    for (var beam : snapshot) {
      var origin = beam.start();
      var delta = beam.end().subtract(origin);
      double length = delta.length();
      if (length < .01) continue;
      var direction = delta.scale(1 / length);
      double projected = camera.subtract(origin).dot(direction);
      double perpendicular = camera.distanceToSqr(origin.add(direction.scale(projected)));
      double radius = WirelessBeamPayload.VIEW_DISTANCE;
      if (perpendicular >= radius * radius) continue;
      double half = Math.sqrt(radius * radius - perpendicular);
      double from = Math.max(0, projected - half), to = Math.min(length, projected + half);
      if (from >= to) continue;
      var a = origin.add(direction.scale(from));
      var b = origin.add(direction.scale(to));
      if (!event.getFrustum().isVisible(new AABB(a, b).inflate(.15))) continue;
      var side = direction.cross(camera.subtract(a));
      if (side.lengthSqr() < 1e-8) side = direction.cross(new Vec3(0, 1, 0));
      if (side.lengthSqr() < 1e-8) side = direction.cross(new Vec3(1, 0, 0));
      side = side.normalize();
      float activity = WirelessActivity.intensity(beam.age() + elapsed);
      int color = color(beam.tier());
      strips.add(new Strip(a, b, side, color, .08f + .30f * activity, .10f));
      strips.add(new Strip(a, b, side, color, .25f + .65f * activity, .025f));
      // Moving highlights do not modulate the brightness of the entire beam or restart on receipt.
      if (activity > 0) {
        double phase = time * .1 % 4;
        for (double s = Math.floor((from - phase) / 4) * 4 + phase; s < to; s += 4) {
          double start = Math.max(from, s), end = Math.min(to, s + .65);
          if (start < end)
            strips.add(
                new Strip(
                    origin.add(direction.scale(start)),
                    origin.add(direction.scale(end)),
                    side,
                    pale(color),
                    .85f * activity,
                    .036f));
        }
      }
    }
  }

  public static int color(int tier) {
    return switch (tier) {
      case 1 -> 0xff8a45; // copper: warm orange
      case 2 -> 0xffd45a; // gold: amber
      case 3 -> 0xff4658; // composite: coral red
      default -> 0x58bfff; // lapotron: ice blue
    };
  }

  private static int pale(int color) {
    return (((color >> 16 & 255) + 255) / 2 << 16)
        | (((color >> 8 & 255) + 255) / 2 << 8)
        | ((color & 255) + 255) / 2;
  }

  public static void submit(SubmitCustomGeometryEvent event) {
    var strips = event.getLevelRenderState().getRenderData(STRIPS);
    if (strips == null || strips.isEmpty()) return;
    var camera = event.getLevelRenderState().cameraRenderState.pos;
    var poses = event.getPoseStack();
    // Use native emissive + OIT pipelines, with normal depth testing (no through-wall overlay).
    event
        .getSubmitNodeCollector()
        .submitCustomGeometry(
            poses,
            RenderTypes.entityTranslucentEmissive(TEXTURE),
            (pose, vertices) -> {
              for (var strip : strips) {
                var a = strip.start.subtract(camera);
                var b = strip.end.subtract(camera);
                var side = strip.side.scale(strip.width);
                int rgba = ((int) (255 * strip.alpha) << 24) | strip.color;
                vertex(vertices, pose, a.subtract(side), rgba, 0, 0);
                vertex(vertices, pose, a.add(side), rgba, 1, 0);
                vertex(vertices, pose, b.add(side), rgba, 1, 1);
                vertex(vertices, pose, b.subtract(side), rgba, 0, 1);
              }
            });
  }

  private static void vertex(
      VertexConsumer vertices, PoseStack.Pose pose, Vec3 p, int color, float u, float v) {
    vertices
        .addVertex(pose, (float) p.x, (float) p.y, (float) p.z)
        .setColor(color)
        .setUv(u, v)
        .setOverlay(OverlayTexture.NO_OVERLAY)
        .setLight(0xF000F0)
        .setNormal(pose, 0, 1, 0);
  }
}
