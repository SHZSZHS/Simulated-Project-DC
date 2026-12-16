package dev.simulated_team.simulated.forge.mixin.sable_fixes;

import dev.simulated_team.simulated.forge.plot.PlotBlockSync;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Block writes inside a Sable plot are never broadcast to clients.
 *
 * <p>Sable stores a sub-level's blocks in a {@code PlotChunkHolder} that is not part of
 * {@code ChunkMap#visibleChunkMap}, so vanilla's {@code blockChanged -> broadcastChanges} path never
 * runs for plot positions. The client only ever receives the full chunk sent once by
 * {@code SubLevelPlayerChunkSender#sendChunk} when it starts tracking the sub-level; every later
 * placement or break stays server-side only, which shows up in game as "the placed block is a ghost"
 * and "the broken block reappears".
 *
 * <p>This mixin mirrors the change to every player tracking the sub-level, which is the same thing
 * Sable's unused {@code LevelPlot#sable$syncBlockChangeToTrackingPlayers} helper was written to do.
 *
 * <p>It hooks {@code LevelChunk#setBlockState} instead of {@code ServerLevel#sendBlockUpdated}
 * because {@code Level#markAndNotifyBlock} only calls {@code sendBlockUpdated} when the chunk reports
 * a full status of at least {@code BLOCK_TICKING}; plot chunks live outside the chunk map and do not
 * always carry one, so that hook can be skipped even though the block really changed.
 */
@Mixin(LevelChunk.class)
public class PlotBlockUpdateSyncMixin {

    @Inject(method = "setBlockState", at = @At("RETURN"))
    private void simulated$broadcastPlotBlockUpdate(final BlockPos pos, final BlockState state,
                                                    final boolean isMoving,
                                                    final CallbackInfoReturnable<BlockState> cir) {
        final BlockState oldState = cir.getReturnValue();
        if (oldState == null || oldState == state) {
            return;
        }

        final Level level = ((LevelChunk) (Object) this).getLevel();
        if (!(level instanceof final ServerLevel serverLevel)) {
            return;
        }

        // The block state alone is not enough for machine blocks: nothing else will ever send their
        // ClientboundBlockEntityDataPacket for a plot chunk, so a freshly placed crank or motor would
        // stay a dumb client-side block that cannot turn or open its value panel.
        PlotBlockSync.sendBlockChange(serverLevel, pos, true, true);
    }
}
