package dev.simulated_team.simulated.forge.mixin.sable_fixes;

import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.plot.LevelPlot;
import dev.simulated_team.simulated.Simulated;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.chunk.EmptyLevelChunk;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.annotation.Nullable;

/**
 * Sable keeps its plot chunks in the plot container of the parent {@link ServerLevel}, but
 * {@code ServerChunkCache} only redirects a handful of lookups ({@code getChunkNow},
 * {@code getChunkFutureMainThread}, {@code hasChunk}, {@code getVisibleChunkIfPresent}, ...).
 * <p>
 * {@code ServerChunkCache.getChunk(int, int, ChunkStatus, boolean)} is <b>not</b> redirected, so any
 * caller that reads a block inside the reserved plot area (Sable's own
 * {@code CanFallAtleastHelper}, Refined Storage node discovery from MCT-RS-Mixin, ...) ends up in
 * the vanilla loading path. There {@code addRegionTicket} is cancelled for plot positions, no
 * {@code ChunkHolder} can ever appear, and the cache throws
 * {@code IllegalStateException: No chunk holder after ticket has been added}, killing the server
 * tick thread.
 * <p>
 * This guard answers such reads from the plot container directly: the real plot chunk when it
 * exists, an empty chunk otherwise (mirroring what Sable already does in
 * {@code getChunkFutureMainThread}). Only full-status requests inside the plot bounds are affected;
 * everything else keeps the vanilla path.
 * <p>
 * Load requests ({@code load == true}) for positions that do belong to a plot are <b>not</b> answered
 * with an empty chunk: Sable's own {@code ServerChunkCache} injection creates the real plot chunk for
 * them, and short-circuiting that call was what kept large plots down to the single chunk restored
 * from the save file on the server.
 */
@Mixin(ServerChunkCache.class)
public class PlotChunkAccessGuardMixin {

    @Shadow
    @Final
    ServerLevel level;

    @Unique
    private final it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap<EmptyLevelChunk> simulated$emptyPlotChunks =
            new it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap<>();

    @Unique
    private final it.unimi.dsi.fastutil.longs.LongOpenHashSet simulated$loggedMissingPlotChunks =
            new it.unimi.dsi.fastutil.longs.LongOpenHashSet();

    @Inject(method = "getChunk", at = @At("HEAD"), cancellable = true)
    private void simulated$getPlotChunk(final int x, final int z, final ChunkStatus status, final boolean load,
                                        final CallbackInfoReturnable<ChunkAccess> cir) {
        if (status != ChunkStatus.FULL) {
            return;
        }

        final SubLevelContainer container = SubLevelContainer.getContainer(this.level);
        if (container == null || !container.inBounds(x, z)) {
            return;
        }

        final ChunkPos chunkPos = new ChunkPos(x, z);
        final LevelChunk chunk = container.getChunk(chunkPos);
        if (chunk != null) {
            cir.setReturnValue(chunk);
            return;
        }

        // Do not swallow a load request: Sable's own ServerChunkCache mixin creates the plot chunk from the plot
        // template when this method is called with load=true. Returning an empty chunk here (as this guard used to do
        // unconditionally) skipped that creation, so the plot never grew past the chunks restored from the save and
        // the client was only ever sent those. The guard now only answers read-only probes and positions that do not
        // belong to any plot (nothing to create there).
        final LevelPlot plot = container.getPlot(chunkPos);
        if (load && plot != null) {
            return;
        }

        // NOTE: this must never be shared between chunk positions. A LevelChunk is bound to one
        // ChunkPos, so handing the same instance to two different positions aliases their sections:
        // a second placement into the very same section slot then compares equal, setBlockState
        // returns null, no block-update packet is broadcast and the placement silently vanishes.
        final EmptyLevelChunk emptyChunk = this.simulated$emptyPlotChunks.computeIfAbsent(chunkPos.toLong(),
                key -> {
                    return new EmptyLevelChunk(
                            this.level,
                            chunkPos,
                            this.level.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.PLAINS));
                });

        if (this.simulated$loggedMissingPlotChunks.add(chunkPos.toLong())) {
            Simulated.LOGGER.info("[SableChunksSrv] guard empty plot chunk={} load={} plot={}",
                    chunkPos, load, plot == null ? "null" : "present");
        }

        cir.setReturnValue(emptyChunk);
    }
}
