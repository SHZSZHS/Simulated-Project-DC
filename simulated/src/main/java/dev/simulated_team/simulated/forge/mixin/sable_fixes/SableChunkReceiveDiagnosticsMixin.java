package dev.simulated_team.simulated.forge.mixin.sable_fixes;

import dev.simulated_team.simulated.Simulated;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Diagnostic only (no behaviour change): logs every plot chunk payload that actually reaches the client.
 *
 * <p>{@code SubLevelContainer#newPopulatedChunk} is the client-side insert point used by
 * {@code ClientChunkCache#replaceWithPacketData} when Sable receives a chunk for a plot position, so this line is the
 * client's "I received a plot chunk" counter. Compared with {@code [SableChunksSrv] send chunk=…} it shows whether a
 * missing chunk was never sent by the server or was dropped on the client.
 *
 * <p>{@code remap = false} because Sable ships un-obfuscated; the method name and descriptor are runtime names.
 */
@Mixin(targets = "dev.ryanhcode.sable.api.sublevel.SubLevelContainer", remap = false)
public class SableChunkReceiveDiagnosticsMixin {

    @Inject(method = "newPopulatedChunk", at = @At("TAIL"))
    private void simulated$logNewPopulatedChunk(final ChunkPos pos, final LevelChunk chunk, final CallbackInfo ci) {
        int nonAir = -1;
        if (chunk != null) {
            nonAir = 0;
            for (final net.minecraft.world.level.chunk.LevelChunkSection section : chunk.getSections()) {
                if (section != null && !section.hasOnlyAir()) {
                    nonAir++;
                }
            }
        }
        Simulated.LOGGER.info("[SableChunks] client chunk arrived pos={} chunk={} nonAirSections={}",
                pos,
                chunk == null ? "null" : chunk.getPos(),
                nonAir);
    }
}
