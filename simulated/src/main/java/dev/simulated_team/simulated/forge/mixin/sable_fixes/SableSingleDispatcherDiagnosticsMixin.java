package dev.simulated_team.simulated.forge.mixin.sable_fixes;

import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.render.SubLevelRenderData;
import dev.ryanhcode.sable.sublevel.render.vanilla.VanillaChunkedSubLevelRenderData;
import dev.ryanhcode.sable.sublevel.render.vanilla.VanillaSingleSubLevelRenderData;
import dev.simulated_team.simulated.Simulated;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Diagnostic only (no behaviour change): logs the single-block render pipeline wiring on the
 * dispatcher:
 * <ul>
 *   <li>{@code createRenderData} RETURN: which implementation (single vs chunked) a sub-level gets.</li>
 *   <li>{@code renderSectionLayer} HEAD: whether the renderer calls this at all and which layers reach it.</li>
 *   <li>{@code renderAfterSections} HEAD: whether the 1.20.1 hook is invoked and what
 *       {@code singleBlockLayers} contains at that moment.</li>
 * </ul>
 *
 * <p>{@code remap = false} because Sable ships un-obfuscated.
 */
@Mixin(targets = "dev.ryanhcode.sable.sublevel.render.dispatcher.VanillaSubLevelRenderDispatcher", remap = false)
public class SableSingleDispatcherDiagnosticsMixin {

    private static long simulated$lastAfterSectionsLog = 0L;
    private static long simulated$lastSectionLayerLog = 0L;

    @Shadow
    private Set<RenderType> singleBlockLayers;

    @Inject(method = "createRenderData", at = @At("RETURN"))
    private void simulated$onCreateRenderData(final ClientSubLevel subLevel,
                                              final CallbackInfoReturnable<SubLevelRenderData> cir) {
        try {
            final SubLevelRenderData data = cir.getReturnValue();
            Simulated.LOGGER.info("[SableSingle] createRenderData subLevel={} bbox={} data={}",
                    subLevel == null ? null : subLevel.getUniqueId(),
                    subLevel == null ? null : subLevel.getPlot().getBoundingBox(),
                    data == null ? null : data.getClass().getSimpleName());
        } catch (Throwable ignored) {
        }
    }

    @Inject(method = "renderSectionLayer", at = @At("HEAD"))
    private void simulated$onRenderSectionLayer(final Iterable<ClientSubLevel> sublevels, final RenderType renderType,
                                                final ShaderInstance shader, final double cameraX, final double cameraY,
                                                final double cameraZ, final Matrix4f modelView, final Matrix4f projection,
                                                final float partialTicks, final CallbackInfo ci) {
        try {
            final long now = System.currentTimeMillis();
            if (now - simulated$lastSectionLayerLog < 2000L) {
                return;
            }
            simulated$lastSectionLayerLog = now;
            int single = 0;
            int chunked = 0;
            int other = 0;
            int nullable = 0;
            for (final ClientSubLevel sub : sublevels) {
                final SubLevelRenderData data = sub == null ? null : sub.getRenderData();
                if (data == null) {
                    nullable++;
                } else if (data instanceof VanillaSingleSubLevelRenderData) {
                    single++;
                } else if (data instanceof VanillaChunkedSubLevelRenderData) {
                    chunked++;
                } else {
                    other++;
                }
            }
            Simulated.LOGGER.info("[SableSingle] sectionLayer type={} singles={} chunked={} other={} null={}",
                    renderType, single, chunked, other, nullable);
        } catch (Throwable ignored) {
        }
    }

    @Inject(method = "renderAfterSections", at = @At("HEAD"))
    private void simulated$onRenderAfterSections(final Iterable<ClientSubLevel> sublevels, final double cameraX,
                                                 final double cameraY, final double cameraZ, final Matrix4f modelView,
                                                 final Matrix4f projection, final float partialTicks, final CallbackInfo ci) {
        try {
            final long now = System.currentTimeMillis();
            if (now - simulated$lastAfterSectionsLog < 2000L) {
                return;
            }
            simulated$lastAfterSectionsLog = now;
            final Set<String> layers = new LinkedHashSet<>();
            if (this.singleBlockLayers != null) {
                for (final RenderType type : this.singleBlockLayers) {
                    layers.add(String.valueOf(type));
                }
            }
            int single = 0;
            int chunked = 0;
            int other = 0;
            int nullable = 0;
            for (final ClientSubLevel sub : sublevels) {
                final SubLevelRenderData data = sub == null ? null : sub.getRenderData();
                if (data == null) {
                    nullable++;
                } else if (data instanceof VanillaSingleSubLevelRenderData) {
                    single++;
                } else if (data instanceof VanillaChunkedSubLevelRenderData) {
                    chunked++;
                } else {
                    other++;
                }
            }
            Simulated.LOGGER.info("[SableSingle] afterSections called layers={} singles={} chunked={} other={} null={}",
                    layers, single, chunked, other, nullable);
        } catch (Throwable ignored) {
        }
    }
}
