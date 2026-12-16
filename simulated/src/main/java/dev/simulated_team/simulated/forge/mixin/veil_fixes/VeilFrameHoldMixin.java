package dev.simulated_team.simulated.forge.mixin.veil_fixes;

import dev.simulated_team.simulated.Simulated;
import foundry.veil.api.client.render.VeilRenderSystem;
import foundry.veil.impl.client.imgui.VeilImGuiImpl;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Skips the mouse turn while Veil has not finished initialising.
 *
 * <p>Veil injects into {@code MouseHandler#turnPlayer} and calls {@code Veil#endImGui()} there, which
 * dereferences the ImGui instance without a null check. On 1.20.1 that instance only exists after
 * Veil compiled its shader programs, so a pack that reaches its first frames earlier dies with
 * {@code NullPointerException: ... VeilImGuiImpl.get() is null}. Skipping the mouse turn until Veil
 * is ready keeps rendering (and therefore Veil's own render-thread tasks) running, unlike holding the
 * whole frame, and stops firing as soon as Veil is up.</p>
 */
@Mixin(value = MouseHandler.class, priority = 500)
public class VeilFrameHoldMixin {

    private static final long SIMULATED_HOLD_TIMEOUT_NANOS = 300_000_000_000L;

    private static long simulated$holdStart;
    private static boolean simulated$reported;

    // 1.20.1 declares MouseHandler#turnPlayer as "private void turnPlayer()", so the handler takes a
    // plain CallbackInfo; the earlier CallbackInfoReturnable<Double> form failed to apply at runtime.
    @Inject(method = "turnPlayer", at = @At("HEAD"), cancellable = true)
    private void simulated$skipMouseTurnUntilVeilIsReady(final CallbackInfo ci) {
        if (VeilRenderSystem.renderer() != null && VeilImGuiImpl.get() != null) {
            if (simulated$reported) {
                Simulated.LOGGER.info("Veil is ready after skipping the mouse turn for {} ms",
                        simulated$holdStart == 0L ? 0L : (System.nanoTime() - simulated$holdStart) / 1_000_000L);
                simulated$holdStart = 0L;
                simulated$reported = false;
            }
            return;
        }

        final long now = System.nanoTime();
        if (simulated$holdStart == 0L) {
            simulated$holdStart = now;
        }
        if (now - simulated$holdStart > SIMULATED_HOLD_TIMEOUT_NANOS) {
            return;
        }
        if (!simulated$reported) {
            Simulated.LOGGER.info("Skipping the mouse turn until Veil finished initialising (its renderer is not available yet)");
            simulated$reported = true;
        }
        ci.cancel();
    }

    /**
     * Guards the exact call site of the crash: Veil injects into {@code MouseHandler#xpos()} and
     * {@code #ypos()} (both fold into {@code handler$...$cancelMouseX}), where it calls
     * {@code Veil#endImGui()} without a null check. {@code turnPlayer} calls {@code xpos()} early in
     * its body, so cancelling the turn above normally prevents this, but any other caller (or a race
     * where ImGui disappears between our check and Veil's) would still reach it. Returning 0 for the
     * axis while ImGui is missing keeps Veil's callback from ever running.
     *
     * <p>This mixin declares {@code priority = 2000} so it is applied before Veil's default-priority
     * mixin; at equal priority the order follows config loading and Veil won, which is how the crash
     * slipped past the {@code turnPlayer} guard.</p>
     */
    @Inject(method = {"xpos", "ypos"}, at = @At("HEAD"), cancellable = true)
    private void simulated$guardMouseAxisUntilVeilIsReady(final CallbackInfoReturnable<Double> cir) {
        if (VeilImGuiImpl.get() == null) {
            cir.setReturnValue(0.0D);
            cir.cancel();
        }
    }

    /**
     * Veil also wraps {@code onPress}/{@code onScroll} and calls {@code Veil#endImGui()} at the tail of
     * both handlers, so clicking the window to focus it during the initial resource reload died the
     * same way. Dropping those callbacks while ImGui is missing is harmless: nothing in the game can
     * use the mouse before the first frame anyway.
     */
    @Inject(method = "onPress", at = @At("HEAD"), cancellable = true, require = 0)
    private void simulated$skipPressUntilVeilIsReady(final long window, final int button, final int action,
                                                     final int mods, final CallbackInfo ci) {
        if (VeilImGuiImpl.get() == null) {
            ci.cancel();
        }
    }

    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true, require = 0)
    private void simulated$skipScrollUntilVeilIsReady(final long window, final double xOffset,
                                                      final double yOffset, final CallbackInfo ci) {
        if (VeilImGuiImpl.get() == null) {
            ci.cancel();
        }
    }
}
