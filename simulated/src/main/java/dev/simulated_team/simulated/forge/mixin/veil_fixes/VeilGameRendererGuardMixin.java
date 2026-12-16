package dev.simulated_team.simulated.forge.mixin.veil_fixes;

import net.minecraft.client.renderer.GameRenderer;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/**
 * Skips the whole frame while Veil has not created its {@code VeilRenderer} yet.
 *
 * <p>Veil injects {@code veil$updateGuiCamera} into {@code GameRenderer#render(FJZ)V} right after the
 * {@code Lighting.setupFor3DItems()} call and dereferences {@code VeilRenderSystem.renderer()} there
 * without a null check. The renderer is only created from the {@code RegisterClientReloadListenersEvent}
 * listener ({@code VeilClient#initRenderer}), so on a pack where that event never fires (Forge refuses
 * every client event once a mod-loading stage threw) {@code renderer()} stays null and the very first
 * frame dies with {@code NullPointerException: Cannot invoke
 * "foundry.veil.api.client.render.VeilRenderer.getCameraMatrices()" because "renderer" is null}.
 * Returning from {@code render} at HEAD renders nothing for that frame instead of crashing; as soon as
 * Veil's renderer exists this check stops firing, so a healthy client never notices it.</p>
 *
 * <p>Deliberately reflection-based: referencing {@code VeilRenderSystem} directly would link this mixin
 * (and therefore {@code GameRenderer}) against Veil at class load time. If Veil is absent the resolver
 * fails once and the guard disables itself instead of black-screening a pack that has no Veil at all.</p>
 */
@Mixin(value = GameRenderer.class, priority = 2000)
public class VeilGameRendererGuardMixin {

    @Unique
    private static MethodHandle simulated$veilRenderer;

    @Unique
    private static boolean simulated$veilRendererResolverFailed;

    @Unique
    private static boolean simulated$veilRendererMissingReported;

    @Unique
    private static boolean simulated$veilRendererMissing() {
        if (simulated$veilRendererResolverFailed) {
            return false;
        }
        if (simulated$veilRenderer == null) {
            try {
                final Class<?> renderSystem = Class.forName("foundry.veil.api.client.render.VeilRenderSystem");
                final Class<?> rendererType = Class.forName("foundry.veil.api.client.render.VeilRenderer");
                simulated$veilRenderer = MethodHandles.publicLookup()
                        .findStatic(renderSystem, "renderer", MethodType.methodType(rendererType));
            } catch (final Throwable throwable) {
                simulated$veilRendererResolverFailed = true;
                return false;
            }
        }
        try {
            return simulated$veilRenderer.invoke() == null;
        } catch (final Throwable throwable) {
            return false;
        }
    }

    @Inject(method = "render(FJZ)V", at = @At("HEAD"), cancellable = true)
    private void simulated$skipFrameWithoutVeilRenderer(final float partialTicks, final long nanoTime,
                                                        final boolean renderLevel, final CallbackInfo ci) {
        if (!simulated$veilRendererMissing()) {
            if (simulated$veilRendererMissingReported) {
                simulated$veilRendererMissingReported = false;
                LoggerFactory.getLogger("simulated").info("Veil's renderer is available again; resuming frame rendering");
            }
            return;
        }

        if (!simulated$veilRendererMissingReported) {
            simulated$veilRendererMissingReported = true;
            LoggerFactory.getLogger("simulated").warn("Skipping frames because Veil's renderer is still null (Veil never finished initialising); "
                    + "nothing is rendered until it exists instead of letting Veil's GameRenderer hook throw a NullPointerException");
        }
        ci.cancel();
    }
}
