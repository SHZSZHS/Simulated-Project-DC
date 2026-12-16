package dev.eriksonn.aeronautics.mixin.render.vanilla;

import dev.eriksonn.aeronautics.index.client.AeroRenderTypes;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Skips the ghost levitite layer in the vanilla chunk pass.
 *
 * <p>1.21's mixin called {@code flag1.set(false)} inside the chunk-layer loop; 1.20.1 has no such flag,
 * so the whole layer pass is cancelled here. The ghost pass itself is drawn explicitly by
 * {@code VanillaChunkedSubLevelRenderDataMixin}, and drawing it twice double-composites the translucent
 * outline (the "extra transparent layer" artifact on contraptions).
 *
 * <p>The levitite shader uniforms used to be fed from this mixin too; the injection point reused local
 * slots and produced invalid bytecode (VerifyError), so they are now set by
 * {@code AeroRenderTypes.LevititeShaderState#setupRenderState()}.
 */
@Mixin(value = LevelRenderer.class, priority = 990)
public class LevelRendererMixin {

    @Inject(method = "renderChunkLayer", at = @At("HEAD"), cancellable = true)
    private void aeronautics$skipLevititeGhostPass(final RenderType renderType, final com.mojang.blaze3d.vertex.PoseStack poseStack,
                                                   final double x, final double y, final double z,
                                                   final org.joml.Matrix4f projectionMatrix, final CallbackInfo ci) {
        if (renderType == AeroRenderTypes.levititeGhosts()) {
            ci.cancel();
        }
    }
}
