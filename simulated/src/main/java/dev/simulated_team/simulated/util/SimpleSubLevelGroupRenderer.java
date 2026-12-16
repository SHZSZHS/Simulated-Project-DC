package dev.simulated_team.simulated.util;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.engine_room.flywheel.api.visualization.VisualizationManager;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.entity.EntitySubLevelUtil;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.mixinhelpers.sublevel_render.vanilla.VanillaSubLevelBlockEntityRenderer;
import dev.ryanhcode.sable.mixinterface.BlockEntityRenderDispatcherExtension;
import dev.ryanhcode.sable.neoforge.mixinhelper.compatibility.flywheel.SubLevelEmbedding;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.render.SubLevelRenderData;
import dev.ryanhcode.sable.sublevel.render.dispatcher.SubLevelRenderDispatcher;
import dev.ryanhcode.sable.sublevel.render.dispatcher.VanillaSubLevelRenderDispatcher;
import dev.ryanhcode.sable.sublevel.render.vanilla.VanillaSingleSubLevelRenderData;
import dev.simulated_team.simulated.mixin_interface.diagram.LightTextureExtension;
import dev.simulated_team.simulated.mixin_interface.diagram.VisualManagerExtension;
import dev.simulated_team.simulated.mixin_interface.diagram.VisualizationManagerExtension;
import foundry.veil.api.client.render.framebuffer.AdvancedFbo;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.*;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.*;

import java.util.Collection;
import java.util.List;

public class SimpleSubLevelGroupRenderer {
    private static final Matrix4f TRANSFORM = new Matrix4f();
    private static final Matrix4f BACKUP_PROJECTION = new Matrix4f();
    public static boolean RENDERING_SIMPLE = false;

    /**
     * 实体归属判定：既包含 Sable 归属到该子世界的实体，也包含贴在该子世界外壳上的悬挂实体。
     * <p>
     * 结构图解/画/展示框被 HangingEntity 推到墙面前 0.46875 格，正好落在 plot 包围盒之外，Sable 的
     * {@code getContaining} / {@code getTrackingOrVehicleSubLevel} 都返回 null，于是图解本体不会被画进自己的截图里
     * （1.21.1 里能画出来）。这里对"悬挂实体 + 紧贴 plot 包围盒"补一条判定。
     */
    private static boolean belongsTo(final Entity entity, final ClientSubLevel subLevel, final AABB plotBounds) {
        if (Sable.HELPER.getContaining(entity) == subLevel || Sable.HELPER.getTrackingOrVehicleSubLevel(entity) == subLevel) {
            return true;
        }
        return entity instanceof HangingEntity && plotBounds.inflate(1.0).intersects(entity.getBoundingBox());
    }

    /**
     * @return the chain of sub-levels that should render with a given sub-level into a diagram
     */
    public static Collection<ClientSubLevel> getRenderedChain(final ClientSubLevel subLevel) {
        final ObjectOpenHashSet<ClientSubLevel> visited = new ObjectOpenHashSet<>();
        final ObjectOpenHashSet<ClientSubLevel> frontier = new ObjectOpenHashSet<>();

        frontier.add(subLevel);

        while (!frontier.isEmpty()) {
            final ClientSubLevel current = frontier.iterator().next();

            frontier.remove(current);
            visited.add(current);

            final Iterable<SubLevel> intersecting = Sable.HELPER.getAllIntersecting(current.getLevel(), new BoundingBox3d(current.boundingBox()));

            // Intersecting dependencies
            for (final SubLevel neighbor : intersecting) {
                final ClientSubLevel serverNeighbor = (ClientSubLevel) neighbor;

                if (!visited.contains(serverNeighbor)) {
                    frontier.add(serverNeighbor);
                }
            }
        }

        return visited;
    }

    public static void renderChain(final SubLevel subLevel, final AdvancedFbo fbo, final Matrix4f modelView, final Matrix4f projectionMat, final Vector3d cameraPosition, final Quaternionf orientation, final float partialTicks) {
        final ClientSubLevel clientSubLevel = (ClientSubLevel) subLevel;
        final ClientLevel level = clientSubLevel.getLevel();
        final Collection<ClientSubLevel> subLevels = SimpleSubLevelGroupRenderer.getRenderedChain(clientSubLevel);

        renderGroup(level, subLevels, fbo, modelView, projectionMat, cameraPosition, orientation, partialTicks, true);
    }

    public static void renderGroup(final ClientLevel level, final Collection<ClientSubLevel> subLevels, final AdvancedFbo fbo, final Matrix4f modelView, final Matrix4f projectionMat, final Vector3d cameraPosition, final Quaternionf orientation, final float partialTicks, final boolean renderPlayers) {
        // Finish anything previously being rendered for safety
        final MultiBufferSource.BufferSource bufferSource = Minecraft.getInstance().renderBuffers().bufferSource();
        bufferSource.endBatch();

        if (subLevels.isEmpty()) {
            AdvancedFbo.unbind();
            return;
        }

        final Minecraft minecraft = Minecraft.getInstance();
        final GameRenderer gameRenderer = minecraft.gameRenderer;
        final LightTexture lightTexture = gameRenderer.lightTexture();
        final VanillaSubLevelBlockEntityRenderer beRenderer = new VanillaSubLevelBlockEntityRenderer(minecraft.getBlockEntityRenderDispatcher(), minecraft.renderBuffers(), new Long2ObjectOpenHashMap<>());

        final PoseStack poseStack = new PoseStack();
        poseStack.mulPoseMatrix(TRANSFORM.set(modelView)); // TODO(1.20.1 port): 1.20.1 是 mulPoseMatrix
        poseStack.mulPose(orientation);

        BACKUP_PROJECTION.set(RenderSystem.getProjectionMatrix());
        gameRenderer.resetProjectionMatrix(TRANSFORM.set(projectionMat));

        // TODO(1.20.1 port): Veil 1.0.0.296 的 CameraMatrices 没有 backup/restore；
        //  本方法并不修改 CameraMatrices，故原先的备份/恢复是对称空操作，直接省略。

        // TODO(1.20.1 port): 1.20.1 的 RenderSystem.getModelViewStack() 返回 PoseStack（Matrix4fStack 是 1.20.2+）
        final PoseStack modelViewStack = RenderSystem.getModelViewStack();
        modelViewStack.pushPose();
        modelViewStack.setIdentity();
        modelViewStack.mulPoseMatrix(poseStack.last().pose());
        RenderSystem.applyModelViewMatrix();

        // TODO(1.20.1 port): VeilRenderer#getDynamicBufferManger/#getDynamicFbo 在 Veil 1.0.0.296 不存在，直接绑定传入的 FBO
        fbo.bind(true);

        try {
            Lighting.setupNetherLevel(RenderSystem.getModelViewMatrix()); // TODO(1.20.1 port): 1.20.1 需要传入当前 modelView 矩阵
            ((LightTextureExtension) lightTexture).simulated$makeDiagramLightTexture(0.65f);

            SimpleSubLevelGroupRenderer.RENDERING_SIMPLE = true;
            for (final RenderType layer : RenderType.chunkBufferLayers()) {
                layer.setupRenderState();
                final ShaderInstance shader = RenderSystem.getShader();
                // TODO(1.20.1 port): 1.20.1 的 ShaderInstance 没有 setDefaultUniforms，按原版 LevelRenderer#renderChunkLayer 手工设置 uniform
                if (shader.MODEL_VIEW_MATRIX != null) {
                    shader.MODEL_VIEW_MATRIX.set(RenderSystem.getModelViewMatrix());
                }
                if (shader.PROJECTION_MATRIX != null) {
                    shader.PROJECTION_MATRIX.set(projectionMat);
                }
                if (shader.COLOR_MODULATOR != null) {
                    shader.COLOR_MODULATOR.set(RenderSystem.getShaderColor());
                }
                if (shader.TEXTURE_MATRIX != null) {
                    shader.TEXTURE_MATRIX.set(RenderSystem.getTextureMatrix());
                }
                if (shader.GLINT_ALPHA != null) {
                    shader.GLINT_ALPHA.set(RenderSystem.getShaderGlintAlpha());
                }
                if (shader.FOG_START != null) {
                    shader.FOG_START.set(RenderSystem.getShaderFogStart());
                }
                if (shader.FOG_END != null) {
                    shader.FOG_END.set(RenderSystem.getShaderFogEnd());
                }
                if (shader.FOG_COLOR != null) {
                    shader.FOG_COLOR.set(RenderSystem.getShaderFogColor());
                }
                if (shader.FOG_SHAPE != null) {
                    shader.FOG_SHAPE.set(RenderSystem.getShaderFogShape().getIndex());
                }
                if (shader.GAME_TIME != null) {
                    shader.GAME_TIME.set(RenderSystem.getShaderGameTime());
                }
                RenderSystem.setupShaderLights(shader);
                shader.apply();
                SubLevelRenderDispatcher.get().renderSectionLayer(subLevels, layer, shader, cameraPosition.x, cameraPosition.y, cameraPosition.z, RenderSystem.getModelViewMatrix(), projectionMat, partialTicks);

                // single block sub-levels
                final VertexConsumer consumer = bufferSource.getBuffer(layer);

                for (final ClientSubLevel sublevel : subLevels) {
                    final SubLevelRenderData data = sublevel.getRenderData();

                    if (!(data instanceof final VanillaSingleSubLevelRenderData singleRenderData)) {
                        continue;
                    }

                    singleRenderData.renderSingleBlock(layer, consumer, modelView, cameraPosition.x, cameraPosition.y, cameraPosition.z);
                }

                bufferSource.endBatch(layer);
                shader.clear();
                layer.clearRenderState();
            }
            ((LightTextureExtension) lightTexture).simulated$makeDiagramLightTexture(1.0f);
            SimpleSubLevelGroupRenderer.RENDERING_SIMPLE = false;

            final VisualizationManager visualizationManager = VisualizationManager.get(level);

            // Render block-entities with visuals normally
            if (visualizationManager instanceof final VisualizationManagerExtension extension) {
                extension.sable$setDrawingDiagram(true);

                for (final ClientSubLevel beSubLevel : subLevels) {
                    final BlockEntityRenderDispatcherExtension dispatcher = (BlockEntityRenderDispatcherExtension) beRenderer.getBlockEntityRenderDispatcher();

                    final SubLevelEmbedding embeddingInfo = ((VisualManagerExtension) visualizationManager.blockEntities()).sable$getBEEmbeddingInfo(beSubLevel);

                    if (embeddingInfo == null) {
                        continue;
                    }

                    final Vector3d chunkOffset = new Vector3d();
                    final Matrix4f transformation = new Matrix4f();
                    final Matrix4f transformationInverse = new Matrix4f();

                    final SubLevelRenderData data = beSubLevel.getRenderData();

                    beSubLevel.renderPose().rotationPoint().negate(chunkOffset.zero());
                    data.getTransformation(cameraPosition.x, cameraPosition.y, cameraPosition.z, transformation);

                    final Vector3f c = transformation.invert(transformationInverse).transformPosition(new Vector3f());
                    dispatcher.sable$setCameraPosition(new Vec3(c.x - chunkOffset.x(), c.y - chunkOffset.y(), c.z - chunkOffset.z()));

                    final PoseStack beMatrices = new PoseStack();
                    beMatrices.pushPose();
                    beMatrices.mulPoseMatrix(transformation); // TODO(1.20.1 port): 1.20.1 是 mulPoseMatrix
                    beRenderer.renderBlockEntities(embeddingInfo.blockEntities(), beMatrices, partialTicks, -chunkOffset.x, -chunkOffset.y, -chunkOffset.z);
                    beMatrices.popPose();

                    dispatcher.sable$setCameraPosition(null);
                }
            }

            // Render normal block-entities
            SubLevelRenderDispatcher.get().renderBlockEntities(subLevels, beRenderer, cameraPosition.x, cameraPosition.y, cameraPosition.z, partialTicks);

            // 实体着色器读取的是 RenderSystem 的 model-view 矩阵；方块阶段之后渲染方块实体/光照可能改动过它，
            // 这里按方块阶段用过的矩阵（modelView * orientation）再应用一次，保证实体和方块处在同一相机坐标系。
            modelViewStack.pushPose();
            modelViewStack.setIdentity();
            modelViewStack.mulPoseMatrix(poseStack.last().pose());
            RenderSystem.applyModelViewMatrix();

            for (final ClientSubLevel entitySubLevel : subLevels) {
                final AABB plotBounds = entitySubLevel.getPlot().getBoundingBox().toAABB();
                final List<Entity> entities = level.getEntitiesOfClass(Entity.class, plotBounds.inflate(16.0));
                // 子世界内部实体的坐标落在 plot 空间（约 2 千万），而捕获用的相机是世界空间
                // （DiagramScreen#renderContents 用 renderPose 把 LOCAL_CAMERA_POSITION 变换过去）。
                // 主世界的实体（玩家等）本来就是世界坐标，直接相减即可；plot 空间的实体必须先投影到世界空间，
                // 否则偏移量是 2 千万量级、被正交视野裁掉 —— 这正是"物理结构上的图解本体不入画"的原因。
                final Pose3dc entityRenderPose = entitySubLevel.renderPose(partialTicks);
                final AABB plotSpace = plotBounds.inflate(2.0);

                final PoseStack entityPoseStack = new PoseStack();
                entityPoseStack.pushPose();
                entityPoseStack.mulPoseMatrix(TRANSFORM.set(modelView)); // TODO(1.20.1 port): 1.20.1 是 mulPoseMatrix

                for (final Entity entity : entities) {
                    if (!belongsTo(entity, entitySubLevel, plotBounds)) {
                        continue;
                    }

                    if (!renderPlayers && entity instanceof Player) {
                        continue;
                    }

                    // TODO(1.20.1 port): 1.20.1 没有 TickRateManager（ClientLevel#tickRateManager 是 1.20.3+），统一使用客户端 partial tick
                    final float partialTick = minecraft.getFrameTime();
                    final Vector3d entityPos = new Vector3d(
                            Mth.lerp(partialTick, entity.xOld, entity.getX()),
                            Mth.lerp(partialTick, entity.yOld, entity.getY()),
                            Mth.lerp(partialTick, entity.zOld, entity.getZ()));
                    final boolean inPlotSpace = plotSpace.contains(entityPos.x, entityPos.y, entityPos.z);
                    if (inPlotSpace) {
                        entityRenderPose.transformPosition(entityPos);
                    }

                    final double entityX = entityPos.x - cameraPosition.x;
                    final double entityY = entityPos.y - cameraPosition.y;
                    final double entityZ = entityPos.z - cameraPosition.z;
                    final float entityYaw = Mth.lerp(partialTick, entity.yRotO, entity.getYRot());

                    // TODO(1.20.1 port): LevelRenderer#renderEntity 在 1.20.1 是 private，改用公开的 EntityRenderDispatcher#render
                    if (inPlotSpace) {
                        // 位置已经投影到世界空间，但实体自身的 yaw/pitch 还是 plot 空间的；相机矩阵里乘的是
                        // renderPose⁻¹（世界→视图），所以实体的朝向必须再补一个 renderPose 的旋转，
                        // 否则结构一旋转，实体就相对方块"歪"过去了（实测用户反馈）。
                        // 平移放在旋转里侧：modelview * R * T(R⁻¹ · offset) == modelview * T(offset) * R。
                        final Quaternionf plotRotation = new Quaternionf(entityRenderPose.orientation());
                        final Quaternionf inversePlotRotation = plotRotation.conjugate(new Quaternionf());
                        final Vector3d localOffset = inversePlotRotation.transform(
                                new Vector3d(entityX, entityY, entityZ), new Vector3d());
                        entityPoseStack.pushPose();
                        entityPoseStack.mulPose(plotRotation);
                        minecraft.getEntityRenderDispatcher().render(entity, localOffset.x, localOffset.y, localOffset.z,
                                entityYaw, partialTick, entityPoseStack, bufferSource,
                                minecraft.getEntityRenderDispatcher().getPackedLightCoords(entity, partialTick));
                        entityPoseStack.popPose();
                    } else {
                        minecraft.getEntityRenderDispatcher().render(entity, entityX, entityY, entityZ, entityYaw, partialTick, entityPoseStack,
                                bufferSource, minecraft.getEntityRenderDispatcher().getPackedLightCoords(entity, partialTick));
                    }
                }
                entityPoseStack.popPose();
            }

            modelViewStack.popPose();
            RenderSystem.applyModelViewMatrix();

            if (visualizationManager instanceof final VisualizationManagerExtension extension) {
                extension.sable$setDrawingDiagram(false);
            }

            bufferSource.endBatch();
        } finally {
            if (level.effects().constantAmbientLight()) {
                Lighting.setupNetherLevel(RenderSystem.getModelViewMatrix()); // TODO(1.20.1 port): 1.20.1 需要传入当前 modelView 矩阵
            } else {
                Lighting.setupLevel(RenderSystem.getModelViewMatrix());
            }

            // matrices.restore(BACKUP_CAMERA_MATRICES) 在 Veil 1.0.0.296 不存在且无对应修改，省略

            modelViewStack.popPose();
            RenderSystem.applyModelViewMatrix();

            gameRenderer.resetProjectionMatrix(BACKUP_PROJECTION);
            AdvancedFbo.unbind();

            lightTexture.updateLightTexture(partialTicks);
        }
    }
}

