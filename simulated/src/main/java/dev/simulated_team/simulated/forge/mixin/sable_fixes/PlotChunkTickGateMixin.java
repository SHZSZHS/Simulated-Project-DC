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

/** Leave scheduled ticks enabled. Sable runs random sections once in ServerLevelPlot;
 * keep vanilla weather and any second random pass out of plot storage. */
@Mixin(ServerLevel.class)
public abstract class PlotChunkTickGateMixin {

    @Inject(method = "shouldTickBlocksAt", at = @At("HEAD"), cancellable = true)
    private void simulated$plotChunkIsTicking(final long chunkPos, final CallbackInfoReturnable<Boolean> cir) {
        if (simulated$isPlotChunk((ServerLevel) (Object) this, chunkPos)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "tickChunk", at = @At("HEAD"), cancellable = true)
    private void simulated$skipVanillaPlotWeatherAndTicks(final LevelChunk chunk, final int randomTickSpeed, final CallbackInfo ci) {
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
