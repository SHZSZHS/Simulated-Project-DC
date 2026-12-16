package dev.simulated_team.simulated.forge.mixin.reload_fixes;

import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;
import java.util.function.BiConsumer;

/**
 * Isolates one broken third-party renderer provider from the rest of the entity renderer map.
 * <p>
 * Vanilla builds the {@code EntityType -> EntityRenderer} map in a single
 * {@code PROVIDERS.forEach(...)} pass inside {@code EntityRenderers#createEntityRenderers}. Every
 * entry is wrapped in {@code try { builder.put(type, provider.create(ctx)) } catch (Exception e) {
 * throw new IllegalArgumentException("Failed to create model for " + key, e) }} - so <b>one</b>
 * provider that throws aborts the whole pass. The dispatcher only assigns the rebuilt map on
 * success, therefore a single bad renderer (e.g. a mod whose model layer was never baked) leaves
 * {@code EntityRenderDispatcher#renderers} empty and the very next frame crashes with
 * {@code NullPointerException: Cannot invoke "EntityRenderer.shouldRender(...)" because
 * "entityrenderer" is null} as soon as the client enters a world.
 * <p>
 * This mixin wraps that {@code Map#forEach} call: each entry is still created by vanilla's own
 * lambda, but a throwing entry is logged and skipped instead of taking every other renderer - the
 * client's own renderers and those of all other mods keep working.
 * <p>
 * The failed type is intentionally left out of the map (not replaced with a stand-in) so that the
 * failure stays visible; {@code render_fallback.EntityRenderDispatcherMixin} then supplies a lazy
 * invisible renderer for that single type, which keeps the client alive without hiding anything
 * else. Reference failure this was written for:
 * {@code Failed to create model for spore:reconstructor} caused by
 * {@code No model for layer spore:wombmodel#main}.
 */
@Mixin(EntityRenderers.class)
public abstract class EntityRenderersFaultIsolationMixin {

    private static final Logger SIMULATED_RENDERER_ISOLATION_LOGGER =
            LoggerFactory.getLogger("simulated/EntityRendererIsolation");

    /**
     * Remembers the provider context of the rebuild so the dispatcher level fallback can create an
     * invisible renderer for a type that had no (or a broken) provider.
     */
    @Inject(method = "createEntityRenderers", at = @At("HEAD"))
    private static void simulated$captureRendererContext(final EntityRendererProvider.Context context,
                                                         final CallbackInfoReturnable<Map<EntityType<?>, EntityRenderer<?>>> cir) {
        dev.simulated_team.simulated.client.render.RendererFallbacks.captureContext(context);
    }

    /**
     * Runs the vanilla per-entry consumer, but per entry: a {@link Throwable} from one provider only
     * drops that single entity type.
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    @Redirect(method = "createEntityRenderers",
            at = @At(value = "INVOKE", target = "Ljava/util/Map;forEach(Ljava/util/function/BiConsumer;)V"))
    private static void simulated$isolateProviderFailures(final Map providers, final BiConsumer action) {
        providers.forEach((Object rawType, Object rawProvider) -> {
            try {
                action.accept(rawType, rawProvider);
            } catch (final Throwable throwable) {
                final EntityType<?> type = rawType instanceof EntityType<?> entityType ? entityType : null;
                SIMULATED_RENDERER_ISOLATION_LOGGER.warn(
                        "[EntityRendererIsolation] renderer provider {} for entity type {} failed ({}); skipping this entity type so the remaining renderer map still loads",
                        rawProvider == null ? "<null provider>" : rawProvider.getClass().getName(),
                        type == null ? "<unknown type>" : String.valueOf(BuiltInRegistries.ENTITY_TYPE.getKey(type)),
                        simulated$describeFailure(throwable));
            }
        });
    }

    /** Compact {@code Exception: message <- cause: message ...} summary, no stack trace. */
    private static String simulated$describeFailure(final Throwable throwable) {
        final StringBuilder summary = new StringBuilder(throwable.getClass().getName());
        if (throwable.getMessage() != null) {
            summary.append(": ").append(throwable.getMessage());
        }
        Throwable cause = throwable.getCause();
        for (int depth = 0; cause != null && depth < 4; depth++) {
            summary.append(" <- ").append(cause.getClass().getName());
            if (cause.getMessage() != null) {
                summary.append(": ").append(cause.getMessage());
            }
            cause = cause.getCause();
        }
        return summary.toString();
    }
}
