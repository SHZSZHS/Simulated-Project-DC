package dev.simulated_team.simulated.forge.reload;

import dev.simulated_team.simulated.Simulated;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;

/**
 * Wrapper around a vanilla {@link PreparableReloadListener} that makes the reload chain unable to hang.
 * <p>
 * Vanilla's {@code SimpleReloadInstance} only finishes when <b>every</b> listener has (a) called
 * {@code PreparationBarrier#wait(...)} during its prepare step and (b) completed the future returned by
 * {@code reload(...)}. A listener whose prepare step never returns - a swallowed exception in a
 * {@code CompletableFuture} chain, a deadlocked watcher thread, a scan that waits for a resource that the
 * reload itself is supposed to produce, ... - therefore keeps the whole chain (and the loading overlay) alive
 * forever, with no crash report, no exception and idle worker threads.
 * <p>
 * This wrapper hands {@link ReloadGuardRegistry} everything it needs to observe that state: the real barrier
 * (through a pass-through {@link TrackingBarrier}), the listener name and a stub future that is returned to
 * {@code SimpleReloadInstance} instead of the original one. When the original future completes, the stub is
 * completed normally (behaviour identical to vanilla).
 * <p>
 * <b>Root-cause compensation for failed listeners:</b> when the delegate's future completes exceptionally
 * before the delegate ever called {@code PreparationBarrier#wait(...)} (Veil's {@code reloadClient}/
 * {@code reloadServer} chain failing in {@code MultiPackResourceManager.<init>} is exactly that case), the
 * wrapper enters the barrier on its behalf with an empty prepare result. That removes the listener from
 * {@code SimpleReloadInstance}'s pending set, so {@code allPreparations} completes and the reload finishes
 * normally instead of pinning the loading screen forever; the failed listener's apply step is skipped because
 * its own chain has already failed. The same compensation covers a delegate that throws synchronously or
 * returns {@code null}. It runs at most once per listener ({@link #barrierCompensated}).
 * <p>
 * <b>Per-listener barrier fallback (on by default):</b> a listener whose prepare step never reaches
 * {@code PreparationBarrier#wait(...)} keeps {@code SimpleReloadInstance#allPreparations} incomplete forever with
 * no exception and no thread to dump - Veil's {@code CompositeReloadListener[VeilResourceManager Client,
 * VeilResourceManager Server]} does exactly that in the 5.11.21 pack. After
 * {@code -Dsimulated.reload.barrierFallbackMs} (default 30 s, 0 disables) such a listener is released: the barrier
 * is entered on its behalf and its stub future is completed, so the reload finishes; its apply step is skipped
 * because its prepare chain never produced a result. A slow but working listener is untouched - it either already
 * entered the barrier or its future completes before the timeout.
 * <p>
 * <b>Whole-chain forced release stays opt-in.</b> With {@code -Dsimulated.reload.stallTimeoutMs} unset (the
 * default {@code 0}) {@link ReloadGuardRegistry} never completes an unfinished listener's future by timeout; a
 * positive timeout opts in to the unconditional forced release.
 * <p>
 * The wrapper is transparent for everything else: {@link #getName()} and {@link #delegate()} return the
 * original values, and the delegate still receives the very same barrier, managers, profilers and executors.
 */
public final class GuardedReloadListener implements PreparableReloadListener {

    /**
     * Milliseconds after which a listener that has still not entered
     * {@code PreparationBarrier#wait(...)} is released anyway.
     * <p>
     * A listener that never calls {@code wait(...)} keeps {@code SimpleReloadInstance#allPreparations} incomplete
     * for the whole {@code allOf(...)}, i.e. forever - the barrier cannot unblock it and there is no exception to
     * compensate. That is exactly the behaviour observed with Veil 1.0.0.296 in the 5.11.21 pack (its composite
     * listener stays pending with a still-uncompleted future and no thread doing any work for it), so this escape
     * hatch is <b>on by default</b>, per listener, and only for the "never waited" case: a listener that merely is
     * slow still finishes normally and its apply step still runs. The released listener's apply step is skipped -
     * exactly like the exception compensation - because its prepare chain never produced a result.
     * <p>
     * {@code -Dsimulated.reload.barrierFallbackMs=0} disables it; the guard then only diagnoses.
     */
    private static final long BARRIER_FALLBACK_MS =
            Long.getLong("simulated.reload.barrierFallbackMs", 30_000L);

    private final PreparableReloadListener delegate;
    private final String name;
    /** Vanilla core listener: the fallback may diagnose it but must never skip its apply step. */
    private final boolean coreListener;
    /** Guards the "enter the barrier on behalf of a listener that never entered it" step: it runs at most once. */
    private final AtomicBoolean barrierCompensated = new AtomicBoolean();
    /** Daemon so the watchdog can never keep the JVM alive. */
    private static volatile ScheduledExecutorService fallbackScheduler;

    public GuardedReloadListener(final PreparableReloadListener delegate) {
        this.delegate = delegate;
        this.name = resolveName(delegate);
        this.coreListener = ReloadGuardExemptions.isExempt(this.name, delegate == null ? null : delegate.getClass().getName());
    }

    public PreparableReloadListener delegate() {
        return this.delegate;
    }

    @Override
    public String getName() {
        return this.name;
    }

    @Override
    public CompletableFuture<Void> reload(final PreparableReloadListener.PreparationBarrier preparationBarrier,
                                          final ResourceManager resourceManager,
                                          final ProfilerFiller preparationsProfiler,
                                          final ProfilerFiller reloadProfiler,
                                          final Executor backgroundExecutor,
                                          final Executor gameExecutor) {
        final long startedAt = System.nanoTime();
        final TrackingBarrier tracker = new TrackingBarrier(preparationBarrier, this.barrierCompensated);
        CompletableFuture<Void> original;
        try {
            original = this.delegate.reload(tracker, resourceManager, preparationsProfiler, reloadProfiler,
                    backgroundExecutor, gameExecutor);
        } catch (final Throwable throwable) {
            Simulated.LOGGER.error("[ReloadGuard] listener '{}' threw while starting its reload; marking it as "
                    + "complete so the reload chain cannot hang", this.name, throwable);
            simulated$enterBarrierOnBehalf(preparationBarrier, gameExecutor,
                    "it threw before starting its prepare step");
            return CompletableFuture.completedFuture(null);
        }

        if (original == null) {
            Simulated.LOGGER.error("[ReloadGuard] listener '{}' returned a null reload future; marking it as complete "
                    + "so the reload chain cannot hang", this.name);
            simulated$enterBarrierOnBehalf(preparationBarrier, gameExecutor,
                    "it returned a null reload future without entering the barrier");
            return CompletableFuture.completedFuture(null);
        }

        final CompletableFuture<Void> settled = new CompletableFuture<>();
        final ReloadGuardRegistry.Entry entry =
                ReloadGuardRegistry.INSTANCE.track(this.name, preparationBarrier, tracker, original, settled, startedAt,
                        this.coreListener);
        final ScheduledFuture<?> fallback = scheduleBarrierFallback(
                preparationBarrier, gameExecutor, tracker, original, entry, startedAt);
        original.whenComplete((value, throwable) -> {
            if (fallback != null) {
                fallback.cancel(false);
            }
            if (throwable != null) {
                final Throwable cause = unwrap(throwable);
                final StackTraceElement[] frames = cause.getStackTrace();
                final String firstFrame = frames.length == 0 ? "<no frames>" : frames[0].toString();
                Simulated.LOGGER.error("[ReloadGuard] listener '{}' failed after {} ms: {}: {} (first frame: {})",
                        this.name, elapsedMillis(startedAt), cause.getClass().getName(), cause.getMessage(), firstFrame,
                        cause);
                if (!tracker.waited()) {
                    // The delegate failed before it ever entered the barrier: allPreparations would never
                    // complete, which is the actual cause of the permanent loading screen. Enter the barrier for
                    // it with an empty prepare result so the reload can finish; the failed listener's apply step
                    // is skipped because its own chain has already failed.
                    simulated$enterBarrierOnBehalf(preparationBarrier, gameExecutor,
                            "it failed before calling PreparationBarrier#wait(...)");
                } else {
                    Simulated.LOGGER.error("[ReloadGuard] listener '{}' had already entered the reload barrier before "
                            + "failing, so allPreparations can complete without compensation; only its apply step is "
                            + "skipped.", this.name);
                }
            }
            ReloadGuardRegistry.INSTANCE.untrack(entry);
            settled.complete(null);
        });
        return settled;
    }

    /**
     * Enters the vanilla {@link PreparableReloadListener.PreparationBarrier} on behalf of a listener that failed
     * before calling {@code wait(...)} itself, so {@code SimpleReloadInstance#allPreparations} can complete.
     * <p>
     * Runs on {@code gameExecutor} (the apply executor handed to {@link #reload}): vanilla registers the
     * listener's barrier bookkeeping and its apply continuation on that executor, so the barrier must be entered
     * from the same thread a healthy listener would use; the completion callback of the delegate future, by
     * contrast, runs on whichever worker thread completed it.
     * <p>
     * The value is an already-completed future instead of {@code null}: the result is never consumed (the
     * listener's own chain failed) and a non-null value cannot trip a {@code requireNonNull} in a barrier
     * implementation.
     */
    private void simulated$enterBarrierOnBehalf(final PreparableReloadListener.PreparationBarrier preparationBarrier,
                                                final Executor gameExecutor,
                                                final String reason) {
        if (!this.barrierCompensated.compareAndSet(false, true)) {
            return;
        }
        Simulated.LOGGER.error("[ReloadGuard] entering the reload barrier on behalf of '{}' with an empty prepare "
                + "result because {}; without this SimpleReloadInstance#allPreparations can never complete and the "
                + "loading screen stays up forever. Its apply step is skipped - it has already failed.", this.name, reason);
        try {
            final Runnable enterBarrier = () -> {
                try {
                    preparationBarrier.wait(CompletableFuture.completedFuture(null));
                } catch (final Throwable barrierFailure) {
                    Simulated.LOGGER.error("[ReloadGuard] failed to enter the barrier on behalf of '{}'", this.name,
                            barrierFailure);
                }
            };
            if (gameExecutor != null) {
                gameExecutor.execute(enterBarrier);
            } else {
                enterBarrier.run();
            }
        } catch (final Throwable schedulingFailure) {
            Simulated.LOGGER.error("[ReloadGuard] could not schedule the barrier compensation for '{}'", this.name,
                    schedulingFailure);
        }
    }

    /**
     * Schedules the per-listener "never entered the barrier" escape hatch.
     *
     * @return the scheduled task, or {@code null} when the fallback is disabled
     */
    private ScheduledFuture<?> scheduleBarrierFallback(final PreparableReloadListener.PreparationBarrier preparationBarrier,
                                                       final Executor gameExecutor,
                                                       final TrackingBarrier tracker,
                                                       final CompletableFuture<Void> original,
                                                       final ReloadGuardRegistry.Entry entry,
                                                       final long startedAt) {
        if (BARRIER_FALLBACK_MS <= 0L) {
            return null;
        }
        try {
            return fallbackScheduler().schedule(
                    () -> simulated$barrierFallbackCheck(preparationBarrier, gameExecutor, tracker, original, entry, startedAt),
                    BARRIER_FALLBACK_MS, TimeUnit.MILLISECONDS);
        } catch (final Throwable schedulingFailure) {
            Simulated.LOGGER.error("[ReloadGuard] could not schedule the barrier fallback for '{}'", this.name,
                    schedulingFailure);
            return null;
        }
    }

    /**
     * Releases a listener that has still not called {@code PreparationBarrier#wait(...)} after
     * {@link #BARRIER_FALLBACK_MS}.
     * <p>
     * Only the "never waited" case is released: if the delegate completed normally (or exceptionally, which the
     * completion callback already compensated) or if it already entered the barrier, this does nothing and the
     * listener keeps its normal apply step. That is what distinguishes this from the unconditional forced release
     * in {@link ReloadGuardRegistry} and why it is safe to have on by default: a listener that is merely slow is
     * not touched, a listener that can never finish its prepare step no longer pins the loading screen.
     */
    private void simulated$barrierFallbackCheck(final PreparableReloadListener.PreparationBarrier preparationBarrier,
                                                final Executor gameExecutor,
                                                final TrackingBarrier tracker,
                                                final CompletableFuture<Void> original,
                                                final ReloadGuardRegistry.Entry entry,
                                                final long startedAt) {
        if (tracker.waited() || original.isDone() || this.barrierCompensated.get()) {
            // The listener already entered the barrier, already finished (the completion callback handles
            // exceptional completions), or has been compensated by the completion callback.
            return;
        }
        if (this.coreListener) {
            // A vanilla listener that is merely slow must keep its apply step: skipping ModelManager's apply
            // leaves the world with invisible, non-interactive blocks (observed in the 5.11.21 retest).
            Simulated.LOGGER.warn("[ReloadGuard] listener '{}' has not entered the reload barrier after {} ms but is "
                            + "a core reload listener; the guard will not skip its apply step (exempt from "
                            + "-Dsimulated.reload.barrierFallbackMs).", this.name, elapsedMillis(startedAt));
            return;
        }
        Simulated.LOGGER.error("[ReloadGuard] listener '{}' has not entered the reload barrier after {} ms: its "
                        + "prepare chain never completed, entering the barrier on its behalf; its apply step will be "
                        + "skipped. Tune with -Dsimulated.reload.barrierFallbackMs=<ms> (0 disables).",
                this.name, elapsedMillis(startedAt));
        simulated$enterBarrierOnBehalf(preparationBarrier, gameExecutor,
                "its prepare chain never completed after " + elapsedMillis(startedAt) + " ms");
        ReloadGuardRegistry.INSTANCE.untrack(entry);
        entry.settled.complete(null);
    }

    private static ScheduledExecutorService fallbackScheduler() {
        ScheduledExecutorService scheduler = fallbackScheduler;
        if (scheduler != null) {
            return scheduler;
        }
        synchronized (GuardedReloadListener.class) {
            if (fallbackScheduler == null) {
                fallbackScheduler = Executors.newSingleThreadScheduledExecutor(task -> {
                    final Thread thread = new Thread(task, "Simulated-ReloadGuard-Fallback");
                    thread.setDaemon(true);
                    thread.setPriority(Thread.MIN_PRIORITY);
                    return thread;
                });
            }
            scheduler = fallbackScheduler;
        }
        return scheduler;
    }

    private static Throwable unwrap(final Throwable throwable) {
        Throwable current = throwable;
        while ((current instanceof java.util.concurrent.CompletionException
                || current instanceof java.util.concurrent.ExecutionException) && current.getCause() != null) {
            current = current.getCause();
        }
        return current;
    }

    private static long elapsedMillis(final long startedAt) {
        return (System.nanoTime() - startedAt) / 1_000_000L;
    }

    /**
     * Pass-through barrier that remembers whether the delegate ever entered it. The registry uses this to report
     * "never reached wait" listeners, and {@link #reload} uses it to decide whether a failed listener needs the
     * barrier entered on its behalf (a delegate that already waited must not wait twice).
     */
    static final class TrackingBarrier implements PreparableReloadListener.PreparationBarrier {

        private final PreparableReloadListener.PreparationBarrier delegate;
        private final AtomicBoolean compensated;
        private volatile boolean waited;

        TrackingBarrier(final PreparableReloadListener.PreparationBarrier delegate, final AtomicBoolean compensated) {
            this.delegate = delegate;
            this.compensated = compensated;
        }

        boolean waited() {
            return this.waited;
        }

        @Override
        public <T> CompletableFuture<T> wait(final T value) {
            if (this.compensated.get()) {
                // The guard already entered the barrier for this listener (its prepare chain never completed or
                // it failed before waiting). Entering it a second time would advance SimpleReloadInstance's
                // count twice and corrupt the reload; hand back an already-completed future instead.
                Simulated.LOGGER.debug("[ReloadGuard] suppressing a second barrier entry for a listener whose "
                        + "prepare step was already compensated");
                return CompletableFuture.completedFuture(value);
            }
            this.waited = true;
            return this.delegate.wait(value);
        }
    }

    private static String resolveName(final PreparableReloadListener listener) {
        try {
            final String resolved = listener.getName();
            if (resolved != null && !resolved.isBlank()) {
                return resolved;
            }
        } catch (final Throwable ignored) {
            // fall through to the class name
        }
        return listener.getClass().getName();
    }
}
