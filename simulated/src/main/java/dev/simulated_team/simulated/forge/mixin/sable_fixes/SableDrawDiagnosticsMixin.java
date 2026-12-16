package dev.simulated_team.simulated.forge.mixin.sable_fixes;

import dev.ryanhcode.sable.sublevel.render.vanilla.VanillaChunkedSubLevelRenderData;
import dev.simulated_team.simulated.Simulated;
import it.unimi.dsi.fastutil.objects.ObjectList;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import org.joml.Matrix4f;
import org.joml.Vector3i;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.concurrent.atomic.AtomicLong;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Diagnostic only (no behaviour change): separates "sections allocated" from "sections actually compiled/drawn".
 *
 * <p>{@code getVisibleSectionCount()} is just {@code allRenderSections.size()} (allocation), so it cannot tell whether
 * a section ever compiled a non-empty {@code CompiledChunk}. This mixin measures the two things that can:
 *
 * <ul>
 *   <li>{@code compileSections} TAIL: per sub-level, count the sections whose {@code CompiledChunk} is not the shared
 *       {@code EMPTY} instance ({@code isSectionCompiled}) right after a compile pass, and log
 *       {@code [SableDraw] compile subLevel=... sections=N compiled=M} (throttled to 5 s).</li>
 *   <li>{@code renderChunkedSubLevel} RETURN: the int return value is the number of sections that produced geometry
 *       for that layer; aggregated per 5 s into {@code [SableDraw] draw layers=N sections=N zero=N}, i.e. "were there
 *       any draw calls with content at all".</li>
 * </ul>
 *
 * <p>{@code remap = false} because Sable ships un-obfuscated.
 */
@Mixin(targets = "dev.ryanhcode.sable.sublevel.render.vanilla.VanillaChunkedSubLevelRenderData", remap = false)
public class SableDrawDiagnosticsMixin {

    private static final AtomicLong SIMULATED$DRAW_LAYERS = new AtomicLong();
    private static final AtomicLong SIMULATED$DRAW_SECTIONS = new AtomicLong();
    private static final AtomicLong SIMULATED$DRAW_ZERO = new AtomicLong();
    private static long simulated$lastDrawLog = 0L;
    private static long simulated$lastCompileLog = 0L;
    private static long simulated$lastCompileCallLog = 0L;

    private static final Set<UUID> SIMULATED$DRAWN_THIS_WINDOW = new HashSet<>();

    @Shadow
    private Vector3i size;

    @Shadow
    private Vector3i chunkOrigin;

    @Shadow
    private ObjectList<ChunkRenderDispatcher.RenderChunk> dirtyRenderSections;

    /**
     * Runs even when {@code compileSections} returns early (empty dirty list), so it can tell "never called" apart from
     * "called but nothing to compile".
     */
    @Inject(method = "compileSections", at = @At("HEAD"))
    private void simulated$logCompileCall(final CallbackInfo ci) {
        final long now = System.currentTimeMillis();
        if (now - simulated$lastCompileCallLog < 2000L) {
            return;
        }
        simulated$lastCompileCallLog = now;
        try {
            final VanillaChunkedSubLevelRenderData self = (VanillaChunkedSubLevelRenderData) (Object) this;
            Simulated.LOGGER.info("[SableDraw] compile call subLevel={} dirty={}",
                    self.getSubLevel() == null ? null : self.getSubLevel().getUniqueId(),
                    this.dirtyRenderSections == null ? -1 : this.dirtyRenderSections.size());
        } catch (Throwable ignored) {
        }
    }

    @Inject(method = "compileSections", at = @At("TAIL"))
    private void simulated$logCompiledSections(final CallbackInfo ci) {
        final long now = System.currentTimeMillis();
        if (now - simulated$lastCompileLog < 5000L) {
            return;
        }
        simulated$lastCompileLog = now;
        try {
            final VanillaChunkedSubLevelRenderData self = (VanillaChunkedSubLevelRenderData) (Object) this;
            final Vector3i dimensions = this.size;
            final Vector3i origin = this.chunkOrigin;
            if (dimensions == null || origin == null) {
                return;
            }
            int total = 0;
            int compiled = 0;
            // isSectionCompiled() expects world section coordinates: it subtracts chunkOrigin internally.
            for (int x = origin.x; x < origin.x + dimensions.x; x++) {
                for (int y = origin.y; y < origin.y + dimensions.y; y++) {
                    for (int z = origin.z; z < origin.z + dimensions.z; z++) {
                        try {
                            if (self.isSectionCompiled(x, y, z)) {
                                compiled++;
                            }
                            total++;
                        } catch (Throwable ignored) {
                        }
                    }
                }
            }
            Simulated.LOGGER.info("[SableDraw] compile subLevel={} sections={} compiled={}",
                    self.getSubLevel() == null ? null : self.getSubLevel().getUniqueId(), total, compiled);
        } catch (Throwable ignored) {
        }
    }

    @Inject(method = "renderChunkedSubLevel", at = @At("RETURN"))
    private void simulated$countDrawnSections(final RenderType type, final ShaderInstance shader, final Matrix4f matrix,
                                              final double x, final double y, final double z,
                                              final CallbackInfoReturnable<Integer> cir) {
        try {
            final Integer rendered = cir.getReturnValue();
            final int count = rendered == null ? 0 : rendered;
            final VanillaChunkedSubLevelRenderData self = (VanillaChunkedSubLevelRenderData) (Object) this;
            if (self.getSubLevel() != null) {
                SIMULATED$DRAWN_THIS_WINDOW.add(self.getSubLevel().getUniqueId());
            }
            SIMULATED$DRAW_LAYERS.incrementAndGet();
            SIMULATED$DRAW_SECTIONS.addAndGet(count);
            if (count == 0) {
                SIMULATED$DRAW_ZERO.incrementAndGet();
            }
            final long now = System.currentTimeMillis();
            if (now - simulated$lastDrawLog >= 5000L) {
                simulated$lastDrawLog = now;
                final int subLevels = SIMULATED$DRAWN_THIS_WINDOW.size();
                SIMULATED$DRAWN_THIS_WINDOW.clear();
                Simulated.LOGGER.info("[SableDraw] draw layers={} sections={} zero={} subLevels={}",
                        SIMULATED$DRAW_LAYERS.getAndSet(0),
                        SIMULATED$DRAW_SECTIONS.getAndSet(0),
                        SIMULATED$DRAW_ZERO.getAndSet(0),
                        subLevels);
            }
        } catch (Throwable ignored) {
        }
    }
}
