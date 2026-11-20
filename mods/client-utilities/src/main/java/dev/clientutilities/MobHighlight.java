package dev.clientutilities;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.FilterMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.phase.FeatureRenderPhase;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.entity.PartEntity;
import org.joml.Vector4f;

public final class MobHighlight {
    private static final Identifier ID = Identifier.fromNamespaceAndPath(ClientUtilities.ID, "mob_highlight");
    private static final ContextKey<List<ModelPose<?>>> POSES = new ContextKey<>(ID);
    private static final RenderPipeline COMPOSITE = RenderPipeline.builder(RenderPipelines.POST_PROCESSING_SNIPPET)
        .withLocation(ID).withVertexShader("core/screenquad").withFragmentShader(ID)
        .withBindGroupLayout(BindGroupLayouts.IN_SAMPLER)
        .withColorTargetState(new ColorTargetState(Optional.of(BlendFunction.TRANSLUCENT), GpuFormat.RGBA8_UNORM, 7))
        .build();

    // Part renderers can belong to another mod's private registry. Capture the actual
    // renderer and animated pose while it extracts those parts for this world frame.
    private static List<ModelPose<?>> extractingParts;
    private static RenderTarget mask;

    static void register(IEventBus bus) {
        bus.addListener((RegisterRenderPipelinesEvent e) -> e.registerPipeline(COMPOSITE));
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (ExtractLevelRenderStateEvent e) -> {
            extractingParts = ClientUtilities.CONTROL.enabled(Controller.Feature.HIGHLIGHT) ? new ArrayList<>() : null;
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, MobHighlight::extract);
        NeoForge.EVENT_BUS.addListener(MobHighlight::render);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> release());
    }

    public static <S extends EntityRenderState> void capturePart(Entity part, EntityRenderer<?, S> renderer, S state) {
        if (extractingParts != null && part instanceof PartEntity<?> piece && piece.getParent() instanceof Mob mob && inRange(mob))
            extractingParts.add(new ModelPose<>(renderer, state));
    }

    private static boolean inRange(Mob mob) {
        var player = Minecraft.getInstance().player;
        int radius = ClientUtilities.config.highlightRange;
        return player != null && mob.level() == player.level() && mob.isAlive() && player.distanceToSqr(mob) <= radius * radius;
    }

    private static void extract(ExtractLevelRenderStateEvent event) {
        var poses = extractingParts;
        extractingParts = null;
        var mc = Minecraft.getInstance();
        if (poses == null || mc.player == null) return;
        var level = event.getLevel();
        var bounds = AABB.ofSize(mc.player.position(), 0, 0, 0).inflate(ClientUtilities.config.highlightRange);
        for (Mob mob : level.getEntitiesOfClass(Mob.class, bounds, MobHighlight::inRange)) {
            if (!event.getFrustum().isVisible(mob.getBoundingBox().inflate(0.5))) continue;
            float partial = event.getDeltaTracker().getGameTimeDeltaPartialTick(!level.tickRateManager().isEntityFrozen(mob));
            poses.add(extractPose(mc.getEntityRenderDispatcher().getRenderer(mob), mob, partial));
        }
        event.getRenderState().setRenderData(POSES, poses);
    }

    private static <S extends EntityRenderState> ModelPose<S> extractPose(EntityRenderer<? super Mob, S> renderer, Mob mob, float partial) {
        return new ModelPose<>(renderer, renderer.createRenderState(mob, partial));
    }

    private record ModelPose<S extends EntityRenderState>(EntityRenderer<?, S> renderer, S state) {
        void submit(PoseStack stack, CameraRenderState camera, SubmitNodeStorage storage) {
            var offset = renderer.getRenderOffset(state);
            stack.pushPose();
            int original = state.outlineColor;
            try {
                stack.translate(state.x - camera.pos.x + offset.x, state.y - camera.pos.y + offset.y, state.z - camera.pos.z + offset.z);
                state.outlineColor = -1;
                renderer.submit(state, stack, storage, camera);
            } finally {
                state.outlineColor = original;
                stack.popPose();
            }
        }
    }

    private static void render(RenderLevelStageEvent.AfterLevel event) {
        if (!ClientUtilities.CONTROL.enabled(Controller.Feature.HIGHLIGHT)) {
            release();
            return;
        }
        var level = event.getLevelRenderState();
        var poses = level.getRenderData(POSES);
        if (poses == null || poses.isEmpty()) return;
        // The world projection is still bound here, and the world frame (including
        // shader-pack lighting) is finished. The first-person hand draws afterwards.
        var modelView = RenderSystem.getModelViewStack();
        modelView.pushMatrix();
        try {
            modelView.mul(event.getModelViewMatrix());
            if (drawMask(level, poses)) composite();
        } finally {
            modelView.popMatrix();
        }
    }

    private static boolean drawMask(LevelRenderState level, List<ModelPose<?>> poses) {
        var game = Minecraft.getInstance().gameRenderer;
        var target = game.mainRenderTarget();
        if (mask == null) mask = new TextureTarget("Mob highlight", target.width, target.height, GpuFormat.RGBA8_UNORM, null);
        else if (mask.width != target.width || mask.height != target.height) mask.resize(target.width, target.height);

        // Only prepare the model silhouette. The normal world draws all other phases.
        var storage = new SubmitNodeStorage() {
            @Override public void drainPhases(Consumer<FeatureRenderPhase<?>> visitor) {
                for (var group : getSubmitsPerOrder().values())
                    if (!group.outline.isEmpty()) visitor.accept(group.outline);
            }
        };
        var stack = new PoseStack();
        for (var pose : poses) pose.submit(stack, level.cameraRenderState, storage);
        try (var frame = game.featureRenderDispatcher().prepareFrame(storage)) {
            if (!frame.hasAnyOutline()) return false;
            try (var pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
                    () -> "Mob silhouettes", mask.getColorTextureView(), Optional.of(new Vector4f(0.0f)), null, OptionalDouble.empty())) {
                RenderSystem.bindDefaultUniforms(pass);
                frame.executeOutline(pass);
            }
            return true;
        }
    }

    private static void composite() {
        var target = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        try (var pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
                () -> "Mob highlight overlay", target.getColorTextureView(), Optional.empty(), target.getDepthTextureView(), OptionalDouble.empty())) {
            pass.setPipeline(RenderSystem.getCompiledPipeline(COMPOSITE));
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("InSampler", mask.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
            pass.draw(3, 1, 0, 0);
        }
    }

    private static void release() {
        if (mask != null) {
            mask.destroyBuffers();
            mask = null;
        }
    }
}
