package dev.simulated_team.simulated.forge.mixin.sable_fixes;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.render.vanilla.VanillaSingleSubLevelRenderData;
import dev.simulated_team.simulated.Simulated;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Diagnostic only (no behaviour change): single-block sub-levels (1x1x1 plot bounds) use
 * {@link VanillaSingleSubLevelRenderData} and are drawn through
 * {@code VanillaSubLevelRenderDispatcher.renderAfterSections} instead of the chunked path.
 *
 * <p>This logs whether that path is reached and how far it gets:
 * <ul>
 *   <li>{@code rebuild} (called on creation, bounds changes and our chunk-arrival rebuild):
 *       the block state cached from the plot position.</li>
 *   <li>{@code renderSingleBlock} HEAD (aggregated every 5 s): how many calls arrive per layer,
 *       how many have AIR / a non-MODEL render shape, and a sample state.</li>
 *   <li>the {@code tesselateBlock} call site: whether the layer check passed and geometry was
 *       actually sent to the tessellator.</li>
 * </ul>
 *
 * <p>{@code remap = false} because Sable ships un-obfuscated.
 */
@Mixin(targets = "dev.ryanhcode.sable.sublevel.render.vanilla.VanillaSingleSubLevelRenderData", remap = false)
public class SableSingleRenderDiagnosticsMixin {

    private static final AtomicLong SIMULATED$RENDER_CALLS = new AtomicLong();
    private static final AtomicLong SIMULATED$TESSELATE_CALLS = new AtomicLong();
    private static final AtomicLong SIMULATED$RENDER_RETURNS = new AtomicLong();
    private static final AtomicLong SIMULATED$AIR = new AtomicLong();
    private static final AtomicLong SIMULATED$NON_MODEL = new AtomicLong();
    private static final Set<String> SIMULATED$LAYERS = ConcurrentHashMap.newKeySet();
    private static volatile String simulated$sample = null;
    private static long simulated$lastRenderLog = 0L;
    private static long simulated$lastRebuildLog = 0L;

    @Shadow
    @Final
    private ClientSubLevel subLevel;

    @Shadow
    private BlockState singleBlockState;

    @Shadow
    private BlockPos singleBlockPos;

    @Inject(method = "renderSingleBlock", at = @At("HEAD"))
    private void simulated$onRenderHead(final RenderType layer, final VertexConsumer consumer, final Matrix4f modelView,
                                        final double camX, final double camY, final double camZ, final CallbackInfo ci) {
        try {
            SIMULATED$RENDER_CALLS.incrementAndGet();
            final BlockState state = this.singleBlockState;
            if (state == null || state.isAir()) {
                SIMULATED$AIR.incrementAndGet();
            } else if (state.getRenderShape() != RenderShape.MODEL) {
                SIMULATED$NON_MODEL.incrementAndGet();
            }
            if (layer != null) {
                SIMULATED$LAYERS.add(layer.toString());
            }
            if (simulated$sample == null) {
                simulated$sample = "subLevel=" + (this.subLevel == null ? null : this.subLevel.getUniqueId())
                        + " pos=" + this.singleBlockPos
                        + " state=" + state
                        + " shape=" + (state == null ? null : state.getRenderShape())
                        + " layer=" + layer;
            }
            final long now = System.currentTimeMillis();
            if (now - simulated$lastRenderLog >= 5000L) {
                simulated$lastRenderLog = now;
                final String sample = simulated$sample;
                simulated$sample = null;
                final Set<String> layers = new LinkedHashSet<>(SIMULATED$LAYERS);
                SIMULATED$LAYERS.clear();
                Simulated.LOGGER.info("[SableSingle] render calls={} tesselate={} returns={} air={} nonModel={} layers={} sample={}",
                        SIMULATED$RENDER_CALLS.getAndSet(0),
                        SIMULATED$TESSELATE_CALLS.getAndSet(0),
                        SIMULATED$RENDER_RETURNS.getAndSet(0),
                        SIMULATED$AIR.getAndSet(0),
                        SIMULATED$NON_MODEL.getAndSet(0),
                        layers, sample);
            }
        } catch (Throwable ignored) {
        }
    }

    @Inject(method = "renderSingleBlock", require = 0, at = @At(value = "INVOKE",
            target = "Ldev/ryanhcode/sable/platform/SableSubLevelRenderPlatform;tesselateBlock(Ldev/ryanhcode/sable/sublevel/render/vanilla/SingleBlockSubLevelWrapper;Lnet/minecraft/client/resources/model/BakedModel;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;Lnet/minecraft/util/RandomSource;JILnet/minecraft/client/renderer/RenderType;)V"))
    private void simulated$onTesselate(final CallbackInfo ci) {
        try {
            SIMULATED$TESSELATE_CALLS.incrementAndGet();
        } catch (Throwable ignored) {
        }
    }

    @Inject(method = "renderSingleBlock", at = @At("RETURN"))
    private void simulated$onRenderReturn(final RenderType layer, final VertexConsumer consumer, final Matrix4f modelView,
                                          final double camX, final double camY, final double camZ, final CallbackInfo ci) {
        try {
            SIMULATED$RENDER_RETURNS.incrementAndGet();
        } catch (Throwable ignored) {
        }
    }

    @Inject(method = "rebuild", at = @At("RETURN"))
    private void simulated$onRebuild(final CallbackInfo ci) {
        try {
            final long now = System.currentTimeMillis();
            if (now - simulated$lastRebuildLog < 2000L) {
                return;
            }
            simulated$lastRebuildLog = now;
            final BlockState state = this.singleBlockState;
            Simulated.LOGGER.info("[SableSingle] rebuild subLevel={} pos={} state={} air={} shape={} bbox={}",
                    this.subLevel == null ? null : this.subLevel.getUniqueId(),
                    this.singleBlockPos,
                    state,
                    state == null || state.isAir(),
                    state == null ? null : state.getRenderShape(),
                    this.subLevel == null ? null : this.subLevel.getPlot().getBoundingBox());
        } catch (Throwable ignored) {
        }
    }
}
