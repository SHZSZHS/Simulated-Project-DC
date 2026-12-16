package dev.simulated_team.simulated.forge.mixin.veil_fixes;

import dev.simulated_team.simulated.Simulated;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Read-only diagnostics for Veil's {@code CompositeReloadListener}.
 * <p>
 * The 5.11.21 world loads but physics-converted structures are invisible/non-interactive, and the only listener the
 * guard ever reports as never-entered is
 * {@code CompositeListener[VeilResourceManager Client,VeilResourceManager Server]}. This mixin answers, with a single
 * grep-able prefix ({@code [VeilComposite]}), whether the composite's returned future ever completes and what state
 * its children are in. It does not alter behaviour: no cancellation, no barrier entry, no completion.
 * <p>
 * {@code m_5540_} is the runtime (SRG) name of {@code PreparableReloadListener#reload}: Veil is compiled against the
 * SRG-named Minecraft classes, so the override keeps the {@code m_5540_} name in its class file. {@code remap = false}
 * keeps that name out of the Minecraft refmap, and {@code require = 0} keeps the mod loadable if Veil renames it.
 */
@Mixin(targets = "foundry.veil.api.util.CompositeReloadListener", remap = false)
public class VeilCompositeDiagnosticsMixin {

    /**
     * Daemon scheduler for the "future still pending" checks: never keeps the JVM alive after the game exits.
     */
    private static final ScheduledExecutorService SIMULATED_COMPOSITE_DIAG = Executors.newSingleThreadScheduledExecutor(runnable -> {
        final Thread thread = new Thread(runnable, "Simulated-VeilComposite-Diag");
        thread.setDaemon(true);
        thread.setPriority(Thread.MIN_PRIORITY);
        return thread;
    });

    @Inject(method = "m_5540_", at = @At("RETURN"), require = 0, remap = false)
    private void simulated$diagnoseComposite(final PreparableReloadListener.PreparationBarrier preparationBarrier,
                                             final ResourceManager resourceManager,
                                             final ProfilerFiller preparationsProfiler,
                                             final ProfilerFiller reloadProfiler,
                                             final Executor backgroundExecutor,
                                             final Executor gameExecutor,
                                             final CallbackInfoReturnable<CompletableFuture<Void>> cir) {
        final CompletableFuture<Void> future = cir.getReturnValue();
        if (future == null) {
            Simulated.LOGGER.info("[VeilComposite] reload() returned null on thread '{}'", Thread.currentThread().getName());
            return;
        }

        final String listeners = simulated$listenerNames(this);
        final long start = System.nanoTime();
        Simulated.LOGGER.info("[VeilComposite] reload() returned future on thread '{}' for listeners={} (done={}, cancelled={})",
                Thread.currentThread().getName(), listeners, future.isDone(), future.isCancelled());

        future.whenComplete((ignored, throwable) -> {
            final long elapsed = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
            if (throwable != null) {
                Simulated.LOGGER.warn("[VeilComposite] composite future completed exceptionally after {} ms for listeners={}: {}",
                        elapsed, listeners, throwable);
            } else {
                Simulated.LOGGER.info("[VeilComposite] composite future completed after {} ms for listeners={}", elapsed, listeners);
            }
        });

        for (final long delayMillis : new long[] {10_000L, 20_000L, 30_000L, 45_000L}) {
            SIMULATED_COMPOSITE_DIAG.schedule(() -> {
                if (future.isDone()) {
                    return;
                }
                final long elapsed = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
                Simulated.LOGGER.warn("[VeilComposite] composite future still pending after {} ms for listeners={}; "
                        + "waiting on the composite itself, not on the guard (thread '{}')",
                        elapsed, listeners, Thread.currentThread().getName());
            }, delayMillis, TimeUnit.MILLISECONDS);
        }
    }

    /**
     * @return the display names of the wrapped listeners, {@code []} if the field cannot be read
     */
    private static String simulated$listenerNames(final Object composite) {
        final Object array = simulated$field(composite, "listeners");
        if (!(array instanceof Object[] listeners)) {
            return "[]";
        }
        final List<String> names = new ArrayList<>(listeners.length);
        for (final Object listener : listeners) {
            names.add(String.valueOf(listener));
        }
        return names.toString();
    }

    private static Object simulated$field(final Object instance, final String name) {
        Class<?> type = instance.getClass();
        while (type != null) {
            try {
                final Field field = type.getDeclaredField(name);
                field.setAccessible(true);
                return field.get(instance);
            } catch (final ReflectiveOperationException ignored) {
                type = type.getSuperclass();
            }
        }
        return null;
    }
}
