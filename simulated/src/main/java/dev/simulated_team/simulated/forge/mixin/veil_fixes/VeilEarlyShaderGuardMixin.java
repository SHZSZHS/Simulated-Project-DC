package dev.simulated_team.simulated.forge.mixin.veil_fixes;

import foundry.veil.api.client.render.VeilRenderSystem;
import foundry.veil.impl.client.render.shader.SimpleShaderProcessor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Guards Veil's fallback shader processor against running before Veil itself is initialised.
 *
 * <p>On 1.21.1 Veil initialises early enough that every {@code ShaderInstance} is created after
 * {@link VeilRenderSystem#renderer()} has been assigned. On 1.20.1 the vanilla {@code GameRenderer}
 * preloads {@code shaders/core/blit_screen.json} from inside {@code Minecraft}'s constructor, which
 * happens *before* mod loading finishes. If anything has already forced {@code ShaderInstance} to
 * load at that point, Veil's {@code setupFallbackProcessor} runs with a null renderer and throws
 * {@code NullPointerException: ... VeilRenderSystem.renderer() is null}, which aborts startup with
 * "could not preload blit shader".</p>
 *
 * <p>Skipping the processor while Veil has no renderer keeps the vanilla shader intact; Veil installs
 * the processor itself once {@link VeilRenderSystem} is ready, so the shader sources it manages still
 * receive the usual modifications.</p>
 */
@Mixin(value = SimpleShaderProcessor.class)
public class VeilEarlyShaderGuardMixin {

    @Inject(remap = false, method = "setup", at = @At("HEAD"), cancellable = true)
    private static void simulated$skipSetupBeforeVeilInit(final ResourceProvider provider, final CallbackInfo ci) {
        if (VeilRenderSystem.renderer() == null) {
            ci.cancel();
        }
    }

    @Inject(remap = false, method = "modify", at = @At("HEAD"), cancellable = true)
    private static void simulated$skipModifyBeforeVeilInit(final ResourceLocation shaderId, final String source,
                                                           final CallbackInfoReturnable<String> cir) {
        if (VeilRenderSystem.renderer() == null) {
            cir.setReturnValue(source);
        }
    }
}
