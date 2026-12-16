package dev.simulated_team.simulated.forge.mixin.sable_fixes;

import dev.ryanhcode.sable.sublevel.plot.LevelPlot;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.simulated_team.simulated.Simulated;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Diagnostic only (no behaviour change): counts the plot chunks the client actually receives for a sub-level.
 *
 * <p>{@code LevelPlot#newChunk} is Sable's single entry point for "a chunk of this plot now exists" on both sides;
 * on the client it fires when a plot chunk payload is inserted. Logging it answers whether the client has the
 * sub-level's chunk data at all (hypothesis A) or whether the data is present but never rendered (hypothesis B).
 * {@code getLoadedChunks} is sampled with a 5 s per-sub-level throttle so the log stays readable.
 *
 * <p>{@code remap = false} because Sable ships un-obfuscated; the target class and method names are runtime names.
 */
@Mixin(targets = "dev.ryanhcode.sable.sublevel.plot.LevelPlot", remap = false)
public abstract class SablePlotChunkDiagnosticsMixin {

    private static final Map<UUID, Integer> SIMULATED$LAST_LOADED_COUNT = new ConcurrentHashMap<>();

    @Inject(method = "newChunk", at = @At("HEAD"))
    private void simulated$logNewChunk(final ChunkPos localPos, final LevelChunk chunk, final boolean bl,
                                       final CallbackInfo ci) {
        final LevelPlot self = (LevelPlot) (Object) this;
        final SubLevel subLevel = self.getSubLevel();
        Simulated.LOGGER.info("[SableChunks] newChunk subLevel={} local={} global={}",
                subLevel == null ? "null" : subLevel.getUniqueId(),
                localPos,
                chunk == null ? "null" : chunk.getPos());
    }

    /**
     * Decisive content probe: a chunk can arrive at the client yet still render nothing if it was created empty (all
     * air). This line counts the non-empty sections of the freshly created chunk, so {@code nonAirSections=0} on the
     * server proves the plot chunk exists but carries no block data.
     */
    @Inject(method = "newChunk", at = @At("RETURN"))
    private void simulated$logCreatedChunk(final ChunkPos localPos, final LevelChunk chunk, final boolean bl,
                                           final CallbackInfo ci) {
        final LevelPlot self = (LevelPlot) (Object) this;
        final SubLevel subLevel = self.getSubLevel();
        final int loaded = self.getLoadedChunks() == null ? -1 : self.getLoadedChunks().size();
        Simulated.LOGGER.info("[SableChunksSrv] created chunk pos={} subLevel={} nonAirSections={} plotChunks={}",
                chunk == null ? localPos : chunk.getPos(),
                subLevel == null ? "null" : subLevel.getUniqueId(),
                simulated$nonAirSections(chunk),
                loaded);
    }

    private static int simulated$nonAirSections(final LevelChunk chunk) {
        if (chunk == null) {
            return -1;
        }
        int nonAir = 0;
        for (final net.minecraft.world.level.chunk.LevelChunkSection section : chunk.getSections()) {
            if (section != null && !section.hasOnlyAir()) {
                nonAir++;
            }
        }
        return nonAir;
    }

    @Inject(method = "getLoadedChunks", at = @At("RETURN"))
    private void simulated$logLoadedChunks(final CallbackInfoReturnable<Collection<?>> cir) {
        final LevelPlot self = (LevelPlot) (Object) this;
        final SubLevel subLevel = self.getSubLevel();
        if (subLevel == null) {
            return;
        }
        final UUID id = subLevel.getUniqueId();
        final int count = cir.getReturnValue() == null ? -1 : cir.getReturnValue().size();
        final Integer last = SIMULATED$LAST_LOADED_COUNT.put(id, count);
        if (last != null && last == count) {
            return; // only log a sub-level again when its loaded chunk count actually changed
        }
        Simulated.LOGGER.info("[SableChunks] loadedChunks subLevel={} count={}", id, count);
    }
}
