package dev.simulated_team.simulated.forge.mixin.sable_fixes;

import dev.simulated_team.simulated.Simulated;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.lighting.LevelLightEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Consumer;

/**
 * Diagnostic only (no behaviour change): logs every plot chunk the server actually hands to a player connection.
 *
 * <p>{@code SubLevelPlayerChunkSender#sendChunk} is the single funnel through which Sable sends a plot chunk to one
 * player: it is used both by {@code LevelPlot#addChunkHolder} (chunk loaded later) and by
 * {@code SubLevelTrackingSystem#sendFullSync} (chunks sent when tracking starts). Counting these calls on the server
 * and comparing them with the client's {@code [SableChunks] newChunk}/{@code afterStartTracking} lines tells apart
 * "the server never sent the chunk" from "the client dropped it".
 *
 * <p>{@code remap = false} because Sable ships un-obfuscated; the method name and descriptor are runtime names.
 */
@Mixin(targets = "dev.ryanhcode.sable.sublevel.plot.SubLevelPlayerChunkSender", remap = false)
public class SableSendDiagnosticsMixin {

    @Inject(method = "sendChunk", at = @At("HEAD"))
    private static void simulated$logSendChunk(final Consumer<?> consumer,
                                               final LevelLightEngine lightEngine,
                                               final LevelChunk chunk,
                                               final CallbackInfo ci) {
        Simulated.LOGGER.info("[SableChunksSrv] send chunk={} target={}",
                chunk == null ? "null" : chunk.getPos(),
                consumer == null ? "null" : consumer.getClass().getSimpleName());
    }
}
