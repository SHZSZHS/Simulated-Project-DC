package dev.simulated_team.simulated.forge.mixin.sable_fixes;

import dev.ryanhcode.sable.Sable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lets scheduled block/fluid ticks run inside Sable sub-levels.
 *
 * <p>1.20.1 Sable keeps plot chunks in the same {@link ServerLevel} at far-away coordinates, but the
 * distance manager only reports chunks near players as ticking. Everything that goes through
 * {@code LevelTicks} (repeaters, torches, pistons, hoppers, observers, ...) is therefore skipped on
 * contraptions: a clutch toggled by redstone never receives the delayed update, which is why
 * "redstone activates but nothing happens" on physics structures.
 *
 * <p>Widening {@code shouldTickBlocksAt(long)} was deliberately left out: on 1.20.1 that method also
 * admits the chunk into {@code ServerChunkCache#tickChunks()}, which runs random/weather ticks over
 * deliberately unallocated neighbour plot chunks and crashed the server. Sable already widens the
 * block-entity gate itself ({@code plot.LevelBlockEntityTickPolicyMixin}).
 */
@Mixin(ServerLevel.class)
public abstract class SubLevelScheduledTickFixMixin {

    @Inject(method = "isPositionTickingWithEntitiesLoaded", at = @At("HEAD"), cancellable = true)
    private void simulated$entitiesLoadedInPlot(final long chunkPos, final CallbackInfoReturnable<Boolean> cir) {
        if (simulated$isPlotChunkScheduled((ServerLevel) (Object) this, chunkPos)) {
            cir.setReturnValue(true);
        }
    }

    private static boolean simulated$isPlotChunkScheduled(final ServerLevel level, final long chunkPos) {
        return Sable.HELPER.getContaining(level, new ChunkPos(chunkPos)) != null;
    }

    /** Kept for readability at the call sites above. */
    private static boolean simulated$isPlotBlock(final ServerLevel level, final BlockPos pos) {
        return Sable.HELPER.getContaining(level, pos) != null;
    }
}


