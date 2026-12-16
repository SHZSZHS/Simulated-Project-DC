package dev.simulated_team.simulated.content.blocks.lasers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.simibubi.create.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import dev.engine_room.flywheel.lib.transform.TransformStack;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.SubLevelHelper;
import dev.ryanhcode.sable.util.SableDistUtil;
import dev.simulated_team.simulated.index.SimRenderTypes;
import net.createmod.catnip.data.Couple;
import net.createmod.catnip.render.SuperRenderTypeBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector4f;

public abstract class AbstractLaserRenderer<T extends AbstractLaserBlockEntity> extends SmartBlockEntityRenderer<T> {
    public AbstractLaserRenderer(final BlockEntityRendererProvider.Context context) {
        super(context);
    }

    /**
     * Draws the beam of this laser (and, in subclasses, its lens).
     *
     * <p>This used to be reached through {@link #renderSafe}. Embeddium/Flerovium decide visibility per
     * 16x16x16 chunk section, so a laser whose section is culled is never submitted to the block entity
     * dispatcher and {@link #shouldRenderOffScreen()} is never consulted - the lens and the beam then
     * disappear purely depending on where the camera looks. The world render stage pass in
     * {@code SimulatedCommonClientEvents} walks every loaded laser and calls this method instead, which
     * keeps the geometry on screen with or without section culling.
     */
    public void renderLaser(final T blockEntity, final float partialTicks, final PoseStack pose, final MultiBufferSource buffer, final int light, final int overlay) {
        final LaserBehaviour laser = blockEntity.getAllBehaviours().stream().filter(behaviour -> behaviour instanceof LaserBehaviour).map(behaviour -> (LaserBehaviour) behaviour).findFirst().orElse(null);

        if (laser != null && laser.shouldCast()) {
            final Vector4f colors = this.getColors(blockEntity, partialTicks);

            if (colors.w > 0) { // alpha > 0
                pose.pushPose();

                this.transformPose(blockEntity, laser, pose);
                final float distance = this.getLaserLength(laser);
                this.createLaser(colors, pose, buffer, laser.getRange(), distance );

                pose.popPose();
            }
        }
    }

    @Override
    protected void renderSafe(final T blockEntity, final float partialTicks, final PoseStack pose, final MultiBufferSource buffer, final int light, final int overlay) {
        super.renderSafe(blockEntity, partialTicks, pose, buffer, light, overlay);

        // Draw on the regular path too: this is the only path that reaches block entities of Sable
        // sub-levels (their chunks are not part of the main level's section list). The world render stage
        // pass skips whatever was drawn here, so nothing is rendered twice.
        this.renderLaser(blockEntity, partialTicks, pose, buffer, light, overlay);
        blockEntity.markRenderedByBlockEntityRenderer();
    }

    public abstract Vector4f getColors(T blockEntity, float partialTicks);

    public float getLaserLength(final LaserBehaviour laser) {
        float laserRange = laser.getRange();

        final HitResult hr = this.getRenderedHitResult(laser);
        final Couple<Vec3> positions = laser.getLaserPositions().get();
        if (hr != null && !hr.getType().equals(HitResult.Type.MISS)) {
            Vec3 hitPos = hr.getLocation();
            if (laser.getVirtualHitPos() != Vec3.ZERO) {
                hitPos = laser.getVirtualHitPos();
            }

            laserRange = (float) Math.sqrt(Sable.HELPER.distanceSquaredWithSubLevels(SableDistUtil.getClientLevel(), positions.getFirst(), hitPos)) - 0.1f;
        } else if (laser.getVirtualHitPos() != Vec3.ZERO) {
            final Vec3 hitPos = laser.getVirtualHitPos();

            laserRange = (float) Math.sqrt(Sable.HELPER.distanceSquaredWithSubLevels(SableDistUtil.getClientLevel(), positions.getFirst(), hitPos)) - 0.1f;
        }

        return laserRange;
    }

    public abstract float getLaserScale(final LaserBehaviour laser);

    public HitResult getRenderedHitResult(final LaserBehaviour laser) {
        return laser.getClosestHitResult();
    }

    protected void transformPose(final T blockEntity, final LaserBehaviour laser, final PoseStack pose) {
        final Direction facing = blockEntity.getDirection();

        pose.translate(0.5, 0.5, 0.5);

        TransformStack.of(pose)
                .rotate(facing.getRotation())
                .rotateXDegrees(-90)
                .translate(0, 0, 0.5 - 0.0625);

        final float scale = this.getLaserScale(laser);
        pose.scale(scale, scale, 1);

        pose.translate(-0.5, -0.5, 0.0);
    }

    protected void createLaser(final Vector4f color, final PoseStack pose, final MultiBufferSource buffer, final float maxLength, final float length) {
        final boolean shadersActive = SimRenderTypes.shadersActive();
        final VertexConsumer builder;
        if (buffer instanceof final SuperRenderTypeBuffer superRenderTypeBuffer) {
            builder = superRenderTypeBuffer.getLateBuffer(SimRenderTypes.laser(shadersActive));
        } else {
            builder = buffer.getBuffer(SimRenderTypes.laser(shadersActive));
        }

        final float lengthFrac = length / maxLength;
        final float offset = lengthFrac / 10;
        final float endU = 1f + 1f / length; // frag shader uses v > 1 to taper off

        final float red = color.x();
        final float blue = color.y();
        final float green = color.z();
        final float alpha = color.w();
        final float endAlpha = alpha * (1 - lengthFrac);
        pose.pushPose();
        final Quaternionf rotationQuat = Axis.ZN.rotationDegrees(90);

        for (int i = 0; i < 4; i++) {
            final Matrix4f matrix = pose.last().pose();

            if (shadersActive) {
                // Iris cannot combine a shader pack with Simulated's custom core shader.
                // Reproduce the custom shader's final-block taper in geometry while using
                // the standard NEW_ENTITY vertex layout expected by shader packs.
                final float endZ = length + 0.5f;
                final float taperZ = Math.max(0.0f, length);
                final float taperFraction = endZ > 0.0f ? taperZ / endZ : 0.0f;
                final float taperLeft = -offset * taperFraction;
                final float taperRight = 1.0f + offset * taperFraction;
                final float taperY = -offset * taperFraction;
                final float taperAlpha = alpha + taperFraction * (endAlpha - alpha);

                this.shaderPackLaserVertex(builder, pose, matrix, 0.0f, 0.0f, 0.0f, red, green, blue, alpha);
                this.shaderPackLaserVertex(builder, pose, matrix, 1.0f, 0.0f, 0.0f, red, green, blue, alpha);
                this.shaderPackLaserVertex(builder, pose, matrix, taperRight, taperY, taperZ, red, green, blue, taperAlpha);
                this.shaderPackLaserVertex(builder, pose, matrix, taperLeft, taperY, taperZ, red, green, blue, taperAlpha);

                this.shaderPackLaserVertex(builder, pose, matrix, taperLeft, taperY, taperZ, red, green, blue, taperAlpha);
                this.shaderPackLaserVertex(builder, pose, matrix, taperRight, taperY, taperZ, red, green, blue, taperAlpha);
                this.shaderPackLaserVertex(builder, pose, matrix, 1.0f + offset, -offset, endZ, red, green, blue, 0.0f);
                this.shaderPackLaserVertex(builder, pose, matrix, -offset, -offset, endZ, red, green, blue, 0.0f);
            } else {
                builder.vertex(matrix, 0, 0f, 0).uv(0, endU).color(red, green, blue, alpha).endVertex();
                builder.vertex(matrix, 1, 0f, 0).uv(0, endU).color(red, green, blue, alpha).endVertex();
                // offset makes the end of the laser spread out, helping reduce z-fighting
                builder.vertex(matrix, 1 + offset, -offset, length + 0.5f).uv(endU, endU).color(red, green, blue, endAlpha).endVertex();
                builder.vertex(matrix, -offset, -offset, length + 0.5f).uv(endU, endU).color(red, green, blue, endAlpha).endVertex();
            }

            pose.translate(0.5, 0.5, 0.5);
            pose.mulPose(rotationQuat);
            pose.translate(-0.5, -0.5, -0.5);
        }
        pose.popPose();
    }

    private void shaderPackLaserVertex(final VertexConsumer builder, final PoseStack pose, final Matrix4f matrix,
                                       final float x, final float y, final float z,
                                       final float red, final float green, final float blue, final float alpha) {
        builder.vertex(matrix, x, y, z)
                .color(red, green, blue, alpha)
                .uv(0.5f, 0.5f)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT)
                .normal(pose.last().normal(), 0.0f, 1.0f, 0.0f)
                .endVertex();
    }

    @Override
    public boolean shouldRenderOffScreen(final @NotNull T blockEntity) {
        return true;
    }

    @Override
    public int getViewDistance() {
        // Beams reach several hundred blocks; distance culling (Flerovium / Chloride tile culling) stops
        // consulting the dispatcher once this budget is exhausted, so keep it above the usable beam length.
        return 1024;
    }
}
