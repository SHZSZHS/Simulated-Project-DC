package dev.simulated_team.simulated.forge.mixin.veil_fixes;

import dev.simulated_team.simulated.Simulated;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Re-entrancy circuit breaker for Veil's resource manager.
 * <p>
 * {@code VeilResourceManagerImpl#reloadClient} builds its future as
 * {@code supplyAsync(scan).thenCompose(barrier::wait).thenAcceptAsync(apply)}, so it is not recursive by design.
 * The stacks in the 5.11.21 {@code latest.log} that look like recursion are the 54 per-pack
 * {@code IllegalArgumentException: Wrong filesystem} traces thrown inside {@code loadPack} and caught there; the
 * javap of Veil 1.0.0.296 confirms {@code loadPack} never calls back into {@code reloadClient}/{@code reloadServer}
 * (see {@code :simulated:build} notes). The guard is kept anyway because it is cheap and turns a would-be
 * stack-overflow/hang on the render thread into a single WARN line:
 * <ul>
 *     <li>a per-thread depth counter is incremented on entry of {@code reloadClient}/{@code reloadServer} and
 *     decremented on every normal return;</li>
 *     <li>a second entry on the same thread while the first one is still executing means the resource manager
 *     re-entered itself - the call is cancelled with an already-completed future (no barrier is entered, no
 *     second scan is started) and a WARN is printed once per thread.</li>
 * </ul>
 * <p>
 * <b>Currently unregistered</b> from {@code simulated-forge.mixins.json} for the {@code [VeilComposite]} diagnostics
 * experiment: it is the only code in this mod that can complete a Veil child future without entering the barrier, and
 * the 5.11.21 retest log shows it never fired (0 hits). Keep the class compiled; re-add its entry to the {@code client}
 * array once the per-child log proves the child chain enters the barrier on its own.
 * {@code remap = false} because the target is a mod class: Veil ships unobfuscated, so {@code reloadClient} and
 * {@code reloadServer} are the real runtime names and must not be run through the Minecraft refmap.
 * {@code require = 0} keeps the mod loadable when Veil changes those methods in a future version.
 */
@Mixin(targets = "foundry.veil.impl.resource.VeilResourceManagerImpl", remap = false)
public class VeilResourceReentrancyMixin {

    /**
     * Per-thread entry depth of the Veil reload entry points. Only touched from the thread that is running the
     * reload, which is either a {@code Worker-*} thread (first scan) or the render thread (single-listener apply).
     */
    private static final ThreadLocal<Integer> SIMULATED_RELOAD_DEPTH = ThreadLocal.withInitial(() -> 0);

    /**
     * One WARN per thread and per JVM run: a recursion, if it ever shows up again, must not spam the log.
     */
    private static final ThreadLocal<Boolean> SIMULATED_REENTRY_REPORTED = ThreadLocal.withInitial(() -> Boolean.FALSE);

    @Inject(method = "reloadClient", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void simulated$enterReloadClient(final PreparableReloadListener.PreparationBarrier preparationBarrier,
                                             final ResourceManager resourceManager,
                                             final ProfilerFiller preparationsProfiler,
                                             final ProfilerFiller reloadProfiler,
                                             final Executor backgroundExecutor,
                                             final Executor gameExecutor,
                                             final CallbackInfoReturnable<CompletableFuture<Void>> cir) {
        if (simulated$enter("reloadClient")) {
            cir.setReturnValue(CompletableFuture.completedFuture(null));
            cir.cancel();
        }
    }

    @Inject(method = "reloadClient", at = @At("RETURN"), require = 0, remap = false)
    private void simulated$exitReloadClient(final PreparableReloadListener.PreparationBarrier preparationBarrier,
                                            final ResourceManager resourceManager,
                                            final ProfilerFiller preparationsProfiler,
                                            final ProfilerFiller reloadProfiler,
                                            final Executor backgroundExecutor,
                                            final Executor gameExecutor,
                                            final CallbackInfoReturnable<CompletableFuture<Void>> cir) {
        simulated$exit();
    }

    @Inject(method = "reloadServer", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void simulated$enterReloadServer(final PreparableReloadListener.PreparationBarrier preparationBarrier,
                                             final ResourceManager resourceManager,
                                             final ProfilerFiller preparationsProfiler,
                                             final ProfilerFiller reloadProfiler,
                                             final Executor backgroundExecutor,
                                             final Executor gameExecutor,
                                             final CallbackInfoReturnable<CompletableFuture<Void>> cir) {
        if (simulated$enter("reloadServer")) {
            cir.setReturnValue(CompletableFuture.completedFuture(null));
            cir.cancel();
        }
    }

    @Inject(method = "reloadServer", at = @At("RETURN"), require = 0, remap = false)
    private void simulated$exitReloadServer(final PreparableReloadListener.PreparationBarrier preparationBarrier,
                                            final ResourceManager resourceManager,
                                            final ProfilerFiller preparationsProfiler,
                                            final ProfilerFiller reloadProfiler,
                                            final Executor backgroundExecutor,
                                            final Executor gameExecutor,
                                            final CallbackInfoReturnable<CompletableFuture<Void>> cir) {
        simulated$exit();
    }

    /**
     * @return {@code true} when this is a re-entrant call that must be cancelled, {@code false} when the caller
     * may proceed
     */
    private static boolean simulated$enter(final String method) {
        final int depth = SIMULATED_RELOAD_DEPTH.get();
        final int next = depth + 1;
        SIMULATED_RELOAD_DEPTH.set(next);

        if (depth == 0) {
            Simulated.LOGGER.debug("[Veil] {} entered on thread {}", method, Thread.currentThread().getName());
            return false;
        }

        final Thread thread = Thread.currentThread();
        // Restore the counter before cancelling: the HEAD injector returns without running the body, so no RETURN
        // injector fires for this frame and the depth must not stay incremented.
        SIMULATED_RELOAD_DEPTH.set(depth);
        if (!Boolean.TRUE.equals(SIMULATED_REENTRY_REPORTED.get())) {
            SIMULATED_REENTRY_REPORTED.set(Boolean.TRUE);
            Simulated.LOGGER.warn("[Veil] recursive resource reload blocked (depth {}) - {} re-entered itself on "
                            + "thread '{}'; returning an already-completed future so the reload chain can finish",
                    next, method, thread.getName());
        }
        return true;
    }

    private static void simulated$exit() {
        final int depth = SIMULATED_RELOAD_DEPTH.get();
        if (depth <= 1) {
            SIMULATED_RELOAD_DEPTH.set(0);
            // Forget the report once the thread is back to idle so a later recursion is visible again.
            SIMULATED_REENTRY_REPORTED.set(Boolean.FALSE);
        } else {
            SIMULATED_RELOAD_DEPTH.set(depth - 1);
        }
    }
}
