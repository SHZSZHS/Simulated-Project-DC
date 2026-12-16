package dev.simulated_team.simulated.forge.mixin.veil_fixes;

import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.forge.reload.ReloadGuardRegistry;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Compatibility guard for Veil's client/server resource reload.
 * <p>
 * <b>Diagnostics only by default.</b> The timeout defaults to
 * {@link ReloadGuardRegistry#stallTimeoutMs()} - which is {@code 0} unless the user passes
 * {@code -Dsimulated.reload.stallTimeoutMs=<ms>}. With the default the future returned by Veil is forwarded
 * untouched: no barrier is entered behind Veil's back, no future is completed on its behalf.
 * <p>
 * Why the old "force" was wrong: {@code reloadClient} returns
 * {@code supplyAsync(scan).thenCompose(barrier::wait).thenAcceptAsync(apply)}, i.e. it enters the vanilla
 * {@code PreparationBarrier} itself and only then resolves. Completing that future from the outside (or entering
 * the barrier a second time) does not complete {@code SimpleReloadInstance.allPreparations}, because that future
 * is completed by the barrier's own {@code gameExecutor} task for the <i>listener</i>, not by the listener's
 * future. The 5.11.21 log shows the consequence: the force fired at 16:35:18.999, Veil's server child then threw
 * {@code UnsupportedOperationException} in KubeJS's {@code prioritizeKubeJsAssets}, and the client stayed on the
 * loading screen for another four minutes. Cutting a reload short also hands the rest of the chain a
 * half-initialised state (documented in {@link ReloadGuardRegistry}), which is why the force is opt-in.
 * <p>
 * The opt-in path ({@code -Dsimulated.veil.reloadTimeoutMs=<ms>} or the shared
 * {@code -Dsimulated.reload.stallTimeoutMs=<ms>}): if Veil's future has not completed after that many
 * milliseconds, the throwable/absence is logged and the vanilla barrier is re-entered so the loading screen can
 * close. It is a last resort, not a normal path.
 */
@Mixin(value = foundry.veil.impl.resource.VeilResourceManagerImpl.class, remap = false)
public class VeilReloadGuardMixin {

    /** {@code 0} means "never force": diagnostics only. */
    private static final long SIMULATED_TIMEOUT_MS =
            Long.getLong("simulated.veil.reloadTimeoutMs", ReloadGuardRegistry.stallTimeoutMs());

    private static final ScheduledExecutorService SIMULATED_WATCHDOG = Executors.newSingleThreadScheduledExecutor(runnable -> {
        final Thread thread = new Thread(runnable, "Simulated-VeilReloadWatchdog");
        thread.setDaemon(true);
        return thread;
    });

    @Inject(remap = false, method = "reloadClient", at = @At("RETURN"), cancellable = true)
    private void simulated$guardReloadClient(final PreparableReloadListener.PreparationBarrier preparationBarrier,
                                            final ResourceManager resourceManager,
                                            final ProfilerFiller preparationsProfiler,
                                            final ProfilerFiller reloadProfiler,
                                            final Executor backgroundExecutor,
                                            final Executor gameExecutor,
                                            final CallbackInfoReturnable<CompletableFuture<Void>> cir) {
        final CompletableFuture<Void> original = cir.getReturnValue();
        if (original == null || SIMULATED_TIMEOUT_MS <= 0L) {
            // Diagnostics only: leave Veil's future exactly as it is.
            return;
        }

        final CompletableFuture<Void> settled = new CompletableFuture<>();
        final AtomicBoolean barrierReentered = new AtomicBoolean(false);

        original.whenComplete((value, throwable) -> {
            try {
                if (throwable != null && barrierReentered.compareAndSet(false, true)) {
                    Simulated.LOGGER.error("[Veil] Resource scan failed, re-entering the vanilla reload barrier "
                            + "(forced recovery is enabled with {} ms). A mod hooking PackResources#listResources is "
                            + "the usual cause (for ModernFix set mixin.perf.resourcepacks=false in "
                            + "modernfix-mixins.properties).", SIMULATED_TIMEOUT_MS, throwable);
                    try {
                        preparationBarrier.<Void>wait(null);
                    } catch (final Throwable barrierFailure) {
                        Simulated.LOGGER.error("[Veil] Failed to re-enter the resource reload barrier", barrierFailure);
                    }
                }
            } finally {
                settled.complete(null);
            }
        });

        SIMULATED_WATCHDOG.schedule(() -> {
            if (settled.isDone()) {
                return;
            }
            if (barrierReentered.compareAndSet(false, true)) {
                Simulated.LOGGER.error("[Veil] Veil's client resource scan did not finish within {} ms; forcing the "
                        + "vanilla reload barrier so the loading screen can close instead of freezing forever. "
                        + "Set -Dsimulated.veil.reloadTimeoutMs=... to change the timeout, 0 disables the force.",
                        SIMULATED_TIMEOUT_MS);
                try {
                    preparationBarrier.<Void>wait(null);
                } catch (final Throwable barrierFailure) {
                    Simulated.LOGGER.error("[Veil] Failed to force the resource reload barrier", barrierFailure);
                }
            }
            settled.complete(null);
        }, SIMULATED_TIMEOUT_MS, TimeUnit.MILLISECONDS);

        cir.setReturnValue(settled);
    }
}
