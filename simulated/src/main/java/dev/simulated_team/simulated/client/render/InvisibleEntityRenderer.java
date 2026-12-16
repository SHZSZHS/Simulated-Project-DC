package dev.simulated_team.simulated.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

/**
 * A renderer that draws nothing.
 * <p>
 * Used as a last-resort replacement when another mod's entity renderer provider throws while the
 * client builds its {@code EntityType -> EntityRenderer} map (for example a provider that bakes a
 * model layer which is not present in the {@code EntityModelSet} of the current pack).
 * Without a replacement the whole map would stay empty and every single entity would crash the
 * client with a {@code NullPointerException} inside {@code EntityRenderDispatcher#shouldRender}.
 */
public class InvisibleEntityRenderer<T extends Entity> extends EntityRenderer<T> {

    private static final ResourceLocation TEXTURE = new ResourceLocation("minecraft", "textures/misc/white.png");

    public InvisibleEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(T entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        // Intentionally empty - this renderer only exists to keep the dispatcher map complete.
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return TEXTURE;
    }
}
