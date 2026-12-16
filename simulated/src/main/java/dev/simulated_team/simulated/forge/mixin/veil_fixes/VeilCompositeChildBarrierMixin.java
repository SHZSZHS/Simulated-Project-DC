package dev.simulated_team.simulated.forge.mixin.veil_fixes;

import dev.simulated_team.simulated.Simulated;
import java.lang.reflect.Field;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Per-child diagnostics for the barrier wrapper that Veil's {@code CompositeReloadListener} hands to every wrapped
 * listener ({@code CompositeReloadListener$2}).
 * <p>
 * A child that reaches {@code wait} logs one {@code [VeilComposite] child '...' is entering ...} line and one
 * {@code ... barrier future ...} line; a child that never reaches {@code wait} is absent from that pair, which is
 * exactly the discrimination the composite-future check cannot make. The wrapper is behaviour-neutral: it logs, then
 * delegates to the real barrier.
 * <p>
 * The wrapper stores the child as the synthetic field {@code val$listener}, its own completion future as
 * {@code val$allComplete} and the delegate barrier as {@code val$preparationBarrier}; the fields are read reflectively
 * so this class does not depend on Veil's private member layout. {@code m_6769_} is the SRG runtime name of
 * {@code PreparationBarrier#wait}, which is what the compiled wrapper overrides; {@code remap = false} keeps it out of
 * the Minecraft refmap.
 */
@Mixin(targets = "foundry.veil.api.util.CompositeReloadListener$2", remap = false)
public class VeilCompositeChildBarrierMixin {

    private static final ThreadLocal<Long> SIMULATED_CHILD_WAIT_START = ThreadLocal.withInitial(() -> 0L);

    @Inject(method = "m_6769_", at = @At("HEAD"), require = 0, remap = false)
    private void simulated$childWaitEnter(final Object value, final CallbackInfoReturnable<CompletableFuture<?>> cir) {
        SIMULATED_CHILD_WAIT_START.set(System.nanoTime());

        final Object child = simulated$field(this, "val$listener");
        final Object allComplete = simulated$field(this, "val$allComplete");
        final boolean allCompleteDone = allComplete instanceof CompletableFuture<?> future && future.isDone();
        Simulated.LOGGER.info("[VeilComposite] child '{}' is entering the composite barrier on thread '{}' (allComplete.done={}, value={})",
                String.valueOf(child), Thread.currentThread().getName(), allCompleteDone, value);
    }

    @Inject(method = "m_6769_", at = @At("RETURN"), require = 0, remap = false)
    private void simulated$childWaitReturn(final Object value, final CallbackInfoReturnable<CompletableFuture<?>> cir) {
        final long elapsed = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - SIMULATED_CHILD_WAIT_START.get());
        SIMULATED_CHILD_WAIT_START.remove();

        final Object child = simulated$field(this, "val$listener");
        final CompletableFuture<?> waitFuture = cir.getReturnValue();
        final Object allComplete = simulated$field(this, "val$allComplete");
        final boolean allCompleteDone = allComplete instanceof CompletableFuture<?> future && future.isDone();
        Simulated.LOGGER.info("[VeilComposite] child '{}' barrier future returned after {} ms (waitFuture done={}, allComplete.done={})",
                String.valueOf(child), elapsed,
                waitFuture != null && waitFuture.isDone(), allCompleteDone);
        if (waitFuture != null) {
            waitFuture.whenComplete((ignored, throwable) -> {
                if (throwable != null) {
                    Simulated.LOGGER.warn("[VeilComposite] child '{}' barrier future failed: {}", String.valueOf(child), throwable);
                } else {
                    Simulated.LOGGER.info("[VeilComposite] child '{}' barrier future completed normally", String.valueOf(child));
                }
            });
        }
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
