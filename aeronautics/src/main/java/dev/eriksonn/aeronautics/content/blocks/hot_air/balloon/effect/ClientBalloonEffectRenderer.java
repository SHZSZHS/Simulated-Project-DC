package dev.eriksonn.aeronautics.content.blocks.hot_air.balloon.effect;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.eriksonn.aeronautics.Aeronautics;
import dev.eriksonn.aeronautics.config.AeroConfig;
import dev.eriksonn.aeronautics.content.blocks.hot_air.BlockEntityLiftingGasProvider;
import dev.eriksonn.aeronautics.content.blocks.hot_air.balloon.Balloon;
import dev.eriksonn.aeronautics.content.blocks.hot_air.balloon.ClientBalloon;
import dev.eriksonn.aeronautics.content.blocks.hot_air.balloon.map.BalloonMap;
import dev.simulated_team.simulated.util.ShaderCompat;
import foundry.veil.api.client.render.VeilRenderSystem;
import foundry.veil.api.client.render.framebuffer.AdvancedFbo;
import foundry.veil.api.client.render.framebuffer.FramebufferAttachmentDefinition;
import foundry.veil.api.client.render.post.PostPipeline;
import foundry.veil.api.client.render.post.PostProcessingManager;
import foundry.veil.api.client.render.shader.program.ShaderProgram;
import foundry.veil.api.event.VeilRenderLevelStageEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

public class ClientBalloonEffectRenderer {

    private static final ResourceLocation FBO_ID = Aeronautics.path("soft_light");
    private static final ResourceLocation POST_SHADER_ID = Aeronautics.path("soft_light");

    private static final ResourceLocation SIDE_TEXTURE = Aeronautics.path("textures/special/heat_overlay.png");
    private static final ResourceLocation TOP_TEXTURE = Aeronautics.path("textures/special/lava_still.png");

    private static final ResourceLocation SHADER_ID = Aeronautics.path("hot_air_overlay");

    @Nullable
    private static AdvancedFbo overlayFbo;

    private static boolean depthTextureUnsupported;
    private static boolean overlayFboUnavailable;
    private static boolean shaderPackNoticeLogged;
    private static boolean shaderMissingLogged;
    private static boolean pipelineMissingLogged;
    private static boolean regionMissingLogged;
    private static boolean effectReportLogged;
    private static boolean heatReportLogged;
    private static long lastEmptyReport;

    public static void onRenderLevelStage(final VeilRenderLevelStageEvent.Stage stage,
                                          final Matrix4fc frustumMatrix,
                                          final Matrix4fc projectionMatrix,
                                          final int renderTick) {
        if (stage != VeilRenderLevelStageEvent.Stage.AFTER_SOLID_BLOCKS) {
            return;
        }

        if (!AeroConfig.client().enableHotAirRendering.get()) {
            freeFbo();
            return;
        }


        // 1.21.1 also skips the overlay entirely while a shader pack is active (Veil.IRIS && Iris.isPackInUseQuick()).
        // On 1.20.1 that silently removed the heat haze for every Oculus user, so the overlay is attempted anyway;
        // createOverlayFbo() already falls back to a depth renderbuffer and finally disables itself instead of
        // crashing when the driver refuses the attachment.
        if (ShaderCompat.isShaderPackActive() && !shaderPackNoticeLogged) {
            shaderPackNoticeLogged = true;
            Aeronautics.LOGGER.info("[hot_air] rendering the balloon heat overlay while a shader pack is active");
        }

        final Minecraft minecraft = Minecraft.getInstance();
        final ClientLevel level = minecraft.level;
        if (level == null) {
            freeFbo();
            return;
        }

        final BalloonMap ballonMap = BalloonMap.MAP.get(level);
        if (ballonMap.isEmpty()) {
            if (System.currentTimeMillis() - lastEmptyReport >= 6000L) {
                lastEmptyReport = System.currentTimeMillis();
                Aeronautics.LOGGER.info("[hot_air] no client balloons are tracked, the heat overlay has nothing to draw");
            }
            freeFbo();
            return;
        }

        if (!effectReportLogged) {
            effectReportLogged = true;
            int tracked = 0;
            for (final Balloon ignored : ballonMap.getBalloons()) {
                tracked++;
            }
            Aeronautics.LOGGER.info("[hot_air] tracking {} client balloon(s)", tracked);
        }

        final Window window = minecraft.getWindow();
        if (overlayFbo == null || overlayFbo.getWidth() != window.getWidth() || overlayFbo.getHeight() != window.getHeight()) {
            freeFbo();
            overlayFbo = createOverlayFbo(window.getWidth(), window.getHeight());
            if (overlayFbo == null) {
                return;
            }
        }

        renderBalloonEffects(ballonMap, frustumMatrix, projectionMatrix, renderTick);
    }

    /**
     * Renders the balloon effects for a given balloon map
     * @param balloonMap the balloon map to render effects for
     * @param frustumMatrix the model view matrix
     * @param projectionMatrix the projection matrix
     * @param renderTick the render-tick
     */
    private static void renderBalloonEffects(final BalloonMap balloonMap, final Matrix4fc frustumMatrix, final Matrix4fc projectionMatrix, final int renderTick) {
        final Minecraft minecraft = Minecraft.getInstance();
        final float partialTicks = minecraft.getFrameTime();

        final ShaderProgram shader = VeilRenderSystem.setShader(SHADER_ID);
        if (shader == null) {
            if (!shaderMissingLogged) {
                shaderMissingLogged = true;
                Aeronautics.LOGGER.warn("[hot_air] shader program {} is unavailable, the heat overlay is skipped", SHADER_ID);
            }
            return;
        }

        overlayFbo.bind(false);
        // Keep the overlay clear colour at alpha 0 (matching the reference 1.20.1 implementation). The
        // fog colour that happens to be current here would otherwise tint every pixel the overlay
        // geometry does not cover, because soft_light blends with (1 - overlayAlpha).
        RenderSystem.clearColor(0.0F, 0.0F, 0.0F, 0.0F);
        overlayFbo.clear();

        RenderSystem.setShaderTexture(0, SIDE_TEXTURE);
        RenderSystem.setShaderTexture(1, TOP_TEXTURE);
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();

        GL30.glCullFace(GL11.GL_FRONT);

        // Polygon offset to be before blocks
        RenderSystem.polygonOffset(-0.5F, -30.0F);
        RenderSystem.enablePolygonOffset();

        final float scrollAmount = (renderTick + partialTicks) / -20.0f;

        // The TODO here used to doubt whether Veil 1.0.0.296 really forwards these bytes. It does:
        // ShaderProgram#setFloat is a default method that resolves the location with
        // glGetUniformLocation and writes it with glProgramUniform1f (javap on the shipped Veil jar),
        // and the hot_air_overlay program does use both uniforms.
        shader.setFloat("Scroll", (float) (Math.floor(scrollAmount * 16.0f) / 16.0f));

        final float brightness = 0.85f;
        final float alpha = 1.0f;
        RenderSystem.setShaderColor(brightness, brightness, brightness, alpha);

        final Matrix4f modelViewMat = new Matrix4f(frustumMatrix);
        final Matrix4f projMat = new Matrix4f(projectionMatrix);

        for (final Balloon balloon : balloonMap.getBalloons()) {
            final ClientBalloon clientBalloon = (ClientBalloon) balloon;

            final HeatedCulledRenderRegion renderRegion = clientBalloon.getRenderRegion();

            if (renderRegion == null) {
                if (!regionMissingLogged) {
                    regionMissingLogged = true;
                    Aeronautics.LOGGER.warn("[hot_air] client balloon has no render region yet, the heat overlay is skipped");
                }
                continue;
            }

            float filledPercent = 0.0f;

            // These should all have the same client predicted volume, but we pick the max
            // to be safe
            for (final BlockEntityLiftingGasProvider heater : balloon.getHeaters()) {
                filledPercent = Math.max(filledPercent, (float) heater.getClientPredictedVolume() / balloon.getCapacity());
            }

            filledPercent = Mth.clamp(filledPercent, 0.0f, 1.0f);
            final float cutoffY = (1.0f - filledPercent) * (balloon.getHeight() + 1.0f);
            shader.setFloat("CutoffY", cutoffY);

            // One-shot diagnostic: a filled percentage of exactly 0 makes CutoffY sit above the whole
            // balloon, so every fragment is discarded and nothing at all is drawn - without any warning.
            if (!heatReportLogged) {
                heatReportLogged = true;
                Aeronautics.LOGGER.info("[hot_air] overlay balloon: filled={} cutoffY={} height={} capacity={} heaters={}",
                        filledPercent, cutoffY, balloon.getHeight(), balloon.getCapacity(), balloon.getHeaters().size());
            }

            renderRegion.render(modelViewMat, projMat);
        }

        // Cleanup render state
        RenderSystem.polygonOffset(0.0F, 0.0F);
        RenderSystem.disablePolygonOffset();
        GL30.glCullFace(GL11.GL_BACK);
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        AdvancedFbo.unbind();

        applyHeatingToScreen();
    }

    private static void applyHeatingToScreen() {
        final PostProcessingManager manager = VeilRenderSystem.renderer().getPostProcessingManager();
        final PostPipeline pipeline = manager.getPipeline(POST_SHADER_ID);
        if (pipeline == null) {
            if (!pipelineMissingLogged) {
                pipelineMissingLogged = true;
                Aeronautics.LOGGER.warn("[hot_air] post pipeline {} is unavailable, the heat overlay is skipped", POST_SHADER_ID);
            }
            return;
        }

        // Veil 1.0.0.296 does expose the shared context (PostProcessingManager#getContext); binding the
        // heat FBO here is what feeds the soft_light post stage its input texture.
        final PostPipeline.Context context = manager.getContext();
        if (overlayFbo != null) {
            context.setFramebuffer(FBO_ID, overlayFbo);
        }

        manager.runPipeline(pipeline);
    }

    /**
     * Allocates the full-screen overlay target.
     *
     * <p>The 1.21.1 version of this class could assume a depth <em>texture</em> attachment was always
     * accepted. With Veil 1.0.0.296 on this pack (Oculus + ComplementaryShaders) the driver rejects it
     * with {@code GL_FRAMEBUFFER_INCOMPLETE_ATTACHMENT}, which used to take the whole game down the
     * first time a heater was lit. Try the depth texture first, fall back to a depth renderbuffer and,
     * if even that fails, disable the overlay for this session instead of crashing.
     */
    @Nullable
    private static AdvancedFbo createOverlayFbo(final int width, final int height) {
        if (depthTextureUnsupported) {
            return buildOverlayFboWithRenderBuffer(width, height);
        }

        try {
            // Veil 1.20.1 keeps the previously requested colour format (RGBA8) for the depth attachment
            // unless the format is stated explicitly, which is what produced
            // GL_FRAMEBUFFER_INCOMPLETE_ATTACHMENT here. Stating DEPTH_COMPONENT makes the depth
            // *texture* attachable again, so soft_light can sample the real overlay depth instead of
            // running on the renderbuffer fallback.
            return AdvancedFbo.withSize(width, height)
                    .addColorTextureBuffer()
                    .setFormat(FramebufferAttachmentDefinition.Format.DEPTH_COMPONENT)
                    .setDepthTextureBuffer()
                    .build(true);
        } catch (final RuntimeException textureFailure) {
            depthTextureUnsupported = true;
            Aeronautics.LOGGER.warn("[hot_air] depth-texture overlay FBO rejected ({}); falling back to a depth renderbuffer", textureFailure.toString());
            return buildOverlayFboWithRenderBuffer(width, height);
        }
    }

    @Nullable
    private static AdvancedFbo buildOverlayFboWithRenderBuffer(final int width, final int height) {
        if (overlayFboUnavailable) {
            return null;
        }

        try {
            return AdvancedFbo.withSize(width, height)
                    .addColorTextureBuffer()
                    .setDepthRenderBuffer()
                    .build(true);
        } catch (final RuntimeException renderBufferFailure) {
            overlayFboUnavailable = true;
            Aeronautics.LOGGER.error("[hot_air] cannot allocate the balloon overlay FBO, hot air overlay disabled for this session", renderBufferFailure);
            return null;
        }
    }

    private static void freeFbo() {
        if (overlayFbo != null) {
            overlayFbo.free();
        }

        overlayFbo = null;
    }
}



