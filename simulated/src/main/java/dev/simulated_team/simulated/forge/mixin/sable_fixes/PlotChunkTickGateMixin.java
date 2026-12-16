package dev.simulated_team.simulated.forge.mixin.sable_fixes;

import dev.ryanhcode.sable.Sable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Gives Sable sub-level plot chunks the same block-tick context a normal chunk has.
 *
 * <p>On 1.20.1 Sable stores sub-level block data in "plot chunks" that live inside the parent
 * {@link ServerLevel} at far-away coordinates, but it keeps them out of the {@code DistanceManager}
 * ticket table (its own {@code addRegionTicket} mixin cancels every ticket inside the plot bounds).
 * Every vanilla gate that decides whether a chunk ticks reads that table through
 * {@code ServerLevel#shouldTickBlocksAt(long)}, which is therefore permanently false for plot chunks:
 * scheduled ticks ({@code LevelTicks}) never enter the queue, block events are skipped, and
 * {@code ServerChunkCache#tickChunks} never calls {@code tickChunk}. That single boolean is what made
 * furnaces stop smelting, cranks not turn, kinetic networks not form and redstone delays do nothing on
 * a physics structure.
 *
 * <p>Widening it unconditionally is not safe, because the same boolean also admits the chunk into the
 * random-tick / weather-tick loop of {@code tickChunk}, which would run over the deliberately
 * unallocated neighbour plot chunks (that is what crashed the server before). So the gate is restored
 * here and {@code tickChunk} is cancelled for plot chunks in the same mixin: scheduled ticks, block
 * events and the {@code broadcastChanges} pass all come back, while random ticks, ice/snow and thunder
 * stay out of plot space exactly as Sable intends.
 */
@Mixin(ServerLevel.class)
public abstract class PlotChunkTickGateMixin {

    @Inject(method = "shouldTickBlocksAt", at = @At("HEAD"), cancellable = true)
    private void simulated$plotChunkIsTicking(final long chunkPos, final CallbackInfoReturnable<Boolean> cir) {
        if (simulated$isPlotChunk((ServerLevel) (Object) this, chunkPos)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "tickChunk", at = @At("HEAD"), cancellable = true)
    private void simulated$skipPlotRandomTicks(final LevelChunk chunk, final int randomTickSpeed, final CallbackInfo ci) {
        if (simulated$isPlotChunk((ServerLevel) (Object) this, chunk.getPos().toLong())) {
            ci.cancel();
        }
    }

    private static boolean simulated$isPlotChunk(final ServerLevel level, final long chunkPos) {
        try {
            return Sable.HELPER.getContaining(level, new ChunkPos(chunkPos)) != null;
        } catch (final RuntimeException e) {
            // plot data can be transient during load/unload; never let a probe break the tick loop
            return false;
        }
    }
}
