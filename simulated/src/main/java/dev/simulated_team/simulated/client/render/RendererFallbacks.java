package dev.simulated_team.simulated.client.render;

import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Client side crash guard for the entity renderer registry.
 * <p>
 * The vanilla client builds its {@code EntityType -> EntityRenderer} lookup map in
 * {@code EntityRenderers#createEntityRenderers} and stores it in
 * {@code EntityRenderDispatcher#renderers}. If <b>any single</b> renderer provider throws (a broken
 * model layer, a hard crash in a mod's renderer constructor, ...), the exception escapes, the map
 * field keeps its initial empty value and the next frame crashes with
 * {@code NullPointerException: Cannot invoke "EntityRenderer.shouldRender(...)" because
 * "entityrenderer" is null} as soon as the client tries to render the first entity.
 * <p>
 * This class provides a single invisible fallback renderer per entity type so that a broken
 * provider can be isolated instead of taking the whole registry - and the game - down.
 */
public final class RendererFallbacks {

    private static final Logger LOGGER = LoggerFactory.getLogger("simulated/RenderFallbacks");

    private static final Map<EntityType<?>, EntityRenderer<?>> INVISIBLE_RENDERERS = new ConcurrentHashMap<>();
    private static final Set<EntityType<?>> REPORTED_TYPES = ConcurrentHashMap.newKeySet();

    private static volatile EntityRendererProvider.Context capturedContext;

    private RendererFallbacks() {
    }

    /**
     * Keeps the provider context of the most recent renderer map rebuild so that a fallback can be
     * created lazily later on (e.g. for an entity type that never registered a provider at all).
     */
    public static void captureContext(final EntityRendererProvider.Context context) {
        capturedContext = context;
    }

    public static EntityRendererProvider.Context context() {
        return capturedContext;
    }

    /**
     * Returns a stable, invisible renderer for {@code type}, or {@code null} when no provider
     * context has been captured yet (in which case the caller has to give up gracefully).
     */
    public static EntityRenderer<?> invisible(final EntityType<?> type, final EntityRendererProvider.Context context, final String reason) {
        final EntityRendererProvider.Context ctx = context != null ? context : capturedContext;
        if (ctx == null) {
            return null;
        }
        if (REPORTED_TYPES.add(type)) {
            LOGGER.warn("[RenderFallbacks] entity renderer for {} is unusable ({}); falling back to an invisible renderer so the client keeps running",
                    describe(type), reason);
        }
        return INVISIBLE_RENDERERS.computeIfAbsent(type, ignored -> new InvisibleEntityRenderer<Entity>(ctx));
    }

    private static Object describe(final EntityType<?> type) {
        if (type == null) {
            return "<unknown entity type>";
        }
        return BuiltInRegistries.ENTITY_TYPE.getKey(type);
    }
}
