package dev.simulated_team.simulated.mixin.render_fallback;

import dev.simulated_team.simulated.client.render.RendererFallbacks;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Last line of defence: never hand a {@code null} renderer back to the level renderer for a normal
 * entity type (the player is deliberately exempt, see below).
 * <p>
 * {@code EntityRenderDispatcher#shouldRender} dereferences the result of {@code getRenderer(entity)}
 * unconditionally, so a single entity type without a registered renderer crashes the client the
 * moment it enters the world. This injects an invisible fallback instead - the affected entity
 * simply does not draw.
 * <p>
 * The player is exempt: several call sites cast the player renderer to {@code PlayerRenderer}, most
 * importantly {@code ItemInHandRenderer#renderHandsWithItems}, which runs every frame while a
 * {@code LocalPlayer} exists. Substituting an {@code InvisibleEntityRenderer} there turns a missing
 * renderer into a {@code ClassCastException} while entering the world.
 */
@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherMixin {

    private static final Logger SIMULATED_LOGGER = LoggerFactory.getLogger("simulated/RenderFallbacks");

    @SuppressWarnings({"unchecked", "rawtypes"})
    @Inject(method = "getRenderer", at = @At("RETURN"), cancellable = true)
    private void simulated$fallbackRenderer(final Entity entity, final CallbackInfoReturnable<EntityRenderer<?>> cir) {
        if (cir.getReturnValue() != null) {
            return;
        }

        // Never substitute the player: ItemInHandRenderer#renderHandsWithItems casts getRenderer(player) to
        // PlayerRenderer on every frame, and other code does the same (e.g.
        // LaunchedPlungerEntityRenderer). Returning an InvisibleEntityRenderer would therefore throw
        // ClassCastException on the next frame and take the client down while entering the world, so a player
        // without a renderer is left as null (the renderer map is incomplete; the real cause stays visible).
        if (entity.getType() == EntityType.PLAYER) {
            SIMULATED_LOGGER.error("[RenderFallbacks] no renderer is registered for {} (renderer map incomplete); "
                            + "refusing the invisible fallback because it would be cast to PlayerRenderer",
                    BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()));
            return;
        }

        final EntityRenderer<?> fallback = RendererFallbacks.invisible(entity.getType(), RendererFallbacks.context(),
                "no renderer registered");
        if (fallback != null) {
            cir.setReturnValue(fallback);
            return;
        }

        SIMULATED_LOGGER.error("[RenderFallbacks] entity type {} has no renderer and no fallback could be created (renderer context not captured yet)",
                BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()));
    }
}
