package dev.simulated_team.simulated.forge.reload;

import dev.simulated_team.simulated.Simulated;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import net.minecraft.server.packs.resources.PreparableReloadListener;

/**
 * Watchdog for the vanilla resource reload chain.
 * <p>
 * Every listener that is handed to {@code SimpleReloadInstance} is wrapped in a {@link GuardedReloadListener}
 * and registered here. A single daemon thread watches the registered listeners: a listener that is still in its
 * prepare step after 20 s and 40 s is reported together with the names of everything else that is still pending,
 * and the first time that happens a filtered thread dump is printed.
 * <p>
 * Forced recovery is <b>opt-in and off by default</b>. A 400+ mod pack can legitimately spend two or three
 * minutes in one reload; completing the future of a listener that is merely slow hands the rest of the reload a
 * half-initialised state (missing models, a half-built entity renderer map) that crashes much later - for
 * example {@code ItemInHandRenderer} casting a substituted {@code EntityRenderer} to {@code PlayerRenderer} -
 * and the original culprit is unrecoverable. Only an explicit, positive
 * {@code -Dsimulated.reload.stallTimeoutMs=<ms>} enables the old behaviour: a listener that has not completed
 * after that many milliseconds is treated as stuck, the registry enters the vanilla preparation barrier on its
 * behalf and completes its stub future, which lets the rest of the reload finish instead of pinning the game on
 * the loading screen forever.
 * <p>
 * With the default timeout of {@code 0} the registry <b>never</b> completes a listener's future - it only logs,
 * which is what is needed to identify and then fix the real culprit at the source.
 */
public final class ReloadGuardRegistry {

    public static final ReloadGuardRegistry INSTANCE = new ReloadGuardRegistry();

    /**
     * Milliseconds a listener may stay in its prepare step before it is forcibly released.
     * <p>
     * {@code 0} (the default) means <b>never force</b>: slow reloads are diagnosed, not cut short. Forcing is
     * only available when the user explicitly opts in with a positive
     * {@code -Dsimulated.reload.stallTimeoutMs=<ms>}.
     */
    private static final long STALL_TIMEOUT_MS =
            Long.getLong("simulated.reload.stallTimeoutMs", 0L);
    private static final long FIRST_WARNING_MS = 20_000L;
    private static final long SECOND_WARNING_MS = 40_000L;
    /** Large enough to always contain the render thread and the reload workers of a 400+ mod pack. */
    private static final int MAX_DUMPED_THREADS = 64;
    private static final int MAX_FRAMES_PER_THREAD = 20;
    /** Max thread names logged at the 40 s "never reached wait" diagnostic. */
    private static final int MAX_REPORTED_THREAD_NAMES = 40;

    /** The shared stall timeout, used by {@code VeilReloadGuardMixin} so that both watchdogs agree. */
    public static long stallTimeoutMs() {
        return STALL_TIMEOUT_MS;
    }

    private final Map<Long, Entry> pending = new ConcurrentHashMap<>();
    private final AtomicLong entryIds = new AtomicLong();
    /** Set once when the "never reached the barrier" list has been reported for the current reload. */
    private volatile boolean waitReported;
    private final AtomicLong reloads = new AtomicLong();
    private final Object stackDumpLock = new Object();

    private volatile Thread watchdog;
    private volatile boolean stackDumped;

    private ReloadGuardRegistry() {
    }

    /**
     * Wraps the listener list that {@code SimpleReloadInstance} is about to consume.
     *
     * @param listeners the original list, may be immutable
     * @return a new modifiable list holding {@link GuardedReloadListener} wrappers (or the original list when
     * there is nothing to wrap)
     */
    public List<PreparableReloadListener> guardListeners(final List<PreparableReloadListener> listeners) {
        if (listeners == null || listeners.isEmpty()) {
            return listeners;
        }

        final List<PreparableReloadListener> guarded = new ArrayList<>(listeners.size());
        int wrapped = 0;
        for (final PreparableReloadListener listener : listeners) {
            if (listener == null) {
                continue;
            }
            if (listener instanceof GuardedReloadListener) {
                guarded.add(listener);
                continue;
            }
            guarded.add(new GuardedReloadListener(listener));
            wrapped++;
        }

        if (wrapped > 0) {
            final long reloadId = this.reloads.incrementAndGet();
            this.waitReported = false;
            Simulated.LOGGER.info("[ReloadGuard] resource reload #{}: guarding {} of {} listeners (forced release: {})",
                    reloadId, wrapped, listeners.size(),
                    STALL_TIMEOUT_MS > 0L ? STALL_TIMEOUT_MS + " ms" : "disabled (diagnostics only)");
        }
        ensureWatchdog();
        return guarded;
    }

    Entry track(final String name,
                final PreparableReloadListener.PreparationBarrier barrier,
                final GuardedReloadListener.TrackingBarrier tracker,
                final CompletableFuture<Void> original,
                final CompletableFuture<Void> settled,
                final long startedAtNanos,
                final boolean coreListener) {
        final Entry entry = new Entry(this.entryIds.incrementAndGet(), name, barrier, tracker, original, settled,
                startedAtNanos, coreListener);
        this.pending.put(entry.id, entry);
        ensureWatchdog();
        return entry;
    }

    void untrack(final Entry entry) {
        if (entry != null) {
            this.pending.remove(entry.id);
        }
    }

    private void ensureWatchdog() {
        if (this.watchdog != null) {
            return;
        }
        synchronized (this) {
            if (this.watchdog != null) {
                return;
            }
            final Thread thread = new Thread(this::watchLoop, "Simulated-ReloadGuard");
            thread.setDaemon(true);
            thread.setPriority(Thread.MIN_PRIORITY);
            this.watchdog = thread;
            thread.start();
        }
    }

    private void watchLoop() {
        while (true) {
            try {
                Thread.sleep(250L);
            } catch (final InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                return;
            }
            try {
                tick();
            } catch (final Throwable throwable) {
                Simulated.LOGGER.error("[ReloadGuard] watchdog tick failed", throwable);
            }
        }
    }

    private void tick() {
        if (this.pending.isEmpty()) {
            return;
        }

        final long now = System.nanoTime();
        for (final Entry entry : this.pending.values()) {
            if (entry.original.isDone()) {
                continue;
            }
            final long elapsedMs = (now - entry.startedAtNanos) / 1_000_000L;
            if (elapsedMs >= FIRST_WARNING_MS && entry.warningStage < 1) {
                entry.warningStage = 1;
                logStillPending(entry, elapsedMs);
            } else if (elapsedMs >= SECOND_WARNING_MS && entry.warningStage < 2) {
                entry.warningStage = 2;
                logStillPending(entry, elapsedMs);
                if (STALL_TIMEOUT_MS <= 0L) {
                    // Forced recovery is disabled, so this warning is the last automatic diagnostic: keep the
                    // one-time filtered thread dump that the forced path used to produce.
                    dumpThreadsOnce();
                }
            }
            // Forced release is opt-in. With the default timeout of 0 an unfinished listener is only reported
            // (see logStillPending); its future is never completed, because a slow reload is not a broken one.
            if (STALL_TIMEOUT_MS > 0L && elapsedMs >= STALL_TIMEOUT_MS && !entry.forced) {
                force(entry, elapsedMs);
            }
        }
    }

    private void logStillPending(final Entry entry, final long elapsedMs) {
        final List<String> names = new ArrayList<>();
        final List<Entry> neverWaited = new ArrayList<>();
        for (final Entry other : this.pending.values()) {
            if (!other.original.isDone()) {
                names.add(other.name);
                if (other.tracker != null && !other.tracker.waited()) {
                    neverWaited.add(other);
                }
            }
        }
        names.sort(Comparator.naturalOrder());
        neverWaited.sort(Comparator.comparing(candidate -> candidate.name));
        Simulated.LOGGER.warn("[ReloadGuard] '{}' has been in its prepare step for {} s; still pending: {}",
                entry.name, elapsedMs / 1000L, names);
        if (entry.warningStage >= 2 && !this.waitReported && !neverWaited.isEmpty()) {
            this.waitReported = true;
            final List<String> neverWaitedNames = new ArrayList<>(neverWaited.size());
            for (final Entry candidate : neverWaited) {
                neverWaitedNames.add(candidate.name);
            }
            Simulated.LOGGER.error("[ReloadGuard] listeners that never reached PreparationBarrier#wait(...) after "
                    + "{} s (one of them is what keeps SimpleReloadInstance#allPreparations incomplete, and the "
                    + "guard cannot fix that without skipping the listener's apply step): {}",
                    elapsedMs / 1000L, neverWaitedNames);
            // Per-listener future state: distinguishes "still running somewhere" (done=false) from "completed
            // but its chain never reached the barrier" (done=true) and from a cancelled chain. No thread dump
            // frames of the culprit are ever available when no thread is executing it, so this is the only
            // remaining evidence for that class of stall.
            for (final Entry candidate : neverWaited) {
                Simulated.LOGGER.error("[ReloadGuard]     '{}': prepare future done={} cancelled={} exceptional={} "
                                + "enteredBarrier={} coreListener={}", candidate.name, candidate.original.isDone(),
                        candidate.original.isCancelled(), candidate.original.isCompletedExceptionally(),
                        candidate.tracker.waited(), candidate.coreListener);
            }
            Simulated.LOGGER.error("[ReloadGuard] thread names at {} s (ranked, up to {}): {}",
                    elapsedMs / 1000L, MAX_REPORTED_THREAD_NAMES, threadNames());
        }
    }

    /** Thread names, interesting threads first (render/main/workers), capped so a 400-mod pack stays readable. */
    private static List<String> threadNames() {
        final List<String> names = new ArrayList<>();
        for (final Thread thread : Thread.getAllStackTraces().keySet()) {
            names.add(thread.getName());
        }
        names.sort(Comparator.comparingInt(ReloadGuardRegistry::threadRank).thenComparing(Comparator.naturalOrder()));
        return names.size() <= MAX_REPORTED_THREAD_NAMES
                ? names
                : new ArrayList<>(names.subList(0, MAX_REPORTED_THREAD_NAMES));
    }

    private void force(final Entry entry, final long elapsedMs) {
        entry.forced = true;
        Simulated.LOGGER.error("[ReloadGuard] listener '{}' did not finish its prepare step after {} s - entering the "
                        + "vanilla preparation barrier for it and completing its reload future so the remaining "
                        + "listeners can run and the loading screen can close. Its own apply step will be skipped. "
                        + "Tune with -Dsimulated.reload.stallTimeoutMs=<ms>.",
                entry.name, elapsedMs / 1000L);
        try {
            entry.barrier.<Void>wait(null);
        } catch (final Throwable throwable) {
            Simulated.LOGGER.error("[ReloadGuard] failed to enter the preparation barrier for '{}'", entry.name, throwable);
        }
        entry.settled.complete(null);
        untrack(entry);
        dumpThreadsOnce();
    }

    /**
     * Prints a filtered thread dump exactly once per JVM: on the first forced recovery, or - when forced
     * recovery is disabled - on the 40 s warning of the first listener that reaches it. The stack of the stuck
     * listener is otherwise impossible to obtain from a frozen client: no crash report is written because
     * nothing throws.
     */
    private void dumpThreadsOnce() {
        synchronized (this.stackDumpLock) {
            if (this.stackDumped) {
                return;
            }
            this.stackDumped = true;
        }

        Simulated.LOGGER.error("[ReloadGuard] ---- filtered thread dump (printed once) ----");
        final Map<Thread, StackTraceElement[]> allStacks = Thread.getAllStackTraces();
        final List<String> veilThreads = new ArrayList<>();
        for (final Map.Entry<Thread, StackTraceElement[]> snapshot : allStacks.entrySet()) {
            if (hasVeilFrame(snapshot.getValue())) {
                veilThreads.add(snapshot.getKey().getName());
            }
        }
        Simulated.LOGGER.error("[ReloadGuard] thread dump source: {} live threads, {} with foundry.veil frames: {}",
                allStacks.size(), veilThreads.size(), veilThreads);
        final List<Map.Entry<Thread, StackTraceElement[]>> interesting = new ArrayList<>();
        for (final Map.Entry<Thread, StackTraceElement[]> snapshot : allStacks.entrySet()) {
            if (isInteresting(snapshot.getKey(), snapshot.getValue())) {
                interesting.add(snapshot);
            }
        }
        // The render thread (and the server/main threads) are the ones that actually block the loading screen;
        // they must not be squeezed out by a hundred idle worker threads.
        interesting.sort(Comparator.comparingInt(snapshot -> threadRank(snapshot.getKey().getName())));
        int printed = 0;
        for (final Map.Entry<Thread, StackTraceElement[]> snapshot : interesting) {
            final Thread thread = snapshot.getKey();
            final StackTraceElement[] stack = snapshot.getValue();
            if (printed >= MAX_DUMPED_THREADS) {
                Simulated.LOGGER.error("[ReloadGuard] ... further threads omitted");
                break;
            }
            printed++;
            Simulated.LOGGER.error("[ReloadGuard] thread '{}' state={}", thread.getName(), thread.getState());
            int frames = 0;
            for (final StackTraceElement frame : stack) {
                if (frames++ >= MAX_FRAMES_PER_THREAD) {
                    Simulated.LOGGER.error("[ReloadGuard]     ...");
                    break;
                }
                Simulated.LOGGER.error("[ReloadGuard]     at {}", frame);
            }
        }
        Simulated.LOGGER.error("[ReloadGuard] ---- end of thread dump ----");
    }

    private static boolean hasVeilFrame(final StackTraceElement[] stack) {
        for (final StackTraceElement frame : stack) {
            if (frame.getClassName().startsWith("foundry.veil")) {
                return true;
            }
        }
        return false;
    }

    private static boolean isInteresting(final Thread thread, final StackTraceElement[] stack) {
        final String threadName = thread.getName();
        if (threadName.startsWith("Worker") || threadName.startsWith("Render thread")
                || threadName.startsWith("main") || threadName.startsWith("Simulated")) {
            return true;
        }
        for (final StackTraceElement frame : stack) {
            final String className = frame.getClassName();
            if (className.startsWith("dev.simulated_team") || className.startsWith("foundry.veil")
                    || className.startsWith("net.minecraft.server.packs") || className.startsWith("net.minecraft.client")
                    || className.startsWith("com.simibubi")) {
                return true;
            }
        }
        return false;
    }

    private static int threadRank(final String threadName) {
        if (threadName.startsWith("Render thread")) {
            return 0;
        }
        if (threadName.startsWith("main")) {
            return 1;
        }
        if (threadName.startsWith("Server thread")) {
            return 2;
        }
        if (threadName.startsWith("Simulated")) {
            return 3;
        }
        if (threadName.startsWith("Worker")) {
            return 5;
        }
        return 4;
    }

    static final class Entry {

        final long id;
        final String name;
        final PreparableReloadListener.PreparationBarrier barrier;
        final GuardedReloadListener.TrackingBarrier tracker;
        final CompletableFuture<Void> original;
        final CompletableFuture<Void> settled;
        final long startedAtNanos;
        final boolean coreListener;
        int warningStage;
        boolean forced;

        Entry(final long id,
              final String name,
              final PreparableReloadListener.PreparationBarrier barrier,
              final GuardedReloadListener.TrackingBarrier tracker,
              final CompletableFuture<Void> original,
              final CompletableFuture<Void> settled,
              final long startedAtNanos,
              final boolean coreListener) {
            this.id = id;
            this.name = name;
            this.barrier = barrier;
            this.tracker = tracker;
            this.original = original;
            this.settled = settled;
            this.startedAtNanos = startedAtNanos;
            this.coreListener = coreListener;
        }
    }
}
