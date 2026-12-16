package dev.simulated_team.simulated.forge.mixin.sable_fixes;

import dev.ryanhcode.sable.api.sublevel.ClientSubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3dc;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.render.SubLevelRenderData;
import dev.simulated_team.simulated.Simulated;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.UUID;

/**
 * Diagnostic only (no behaviour change): every 30 s, reports each client sub-level's bounding box, distance to the
 * local player and the number of visible render sections.
 *
 * <p>This is the "hypothesis B" probe: when the client has the plot chunks (see {@link SablePlotChunkDiagnosticsMixin})
 * but the blocks are invisible, this line shows whether the sub-level is close to the camera and whether its render
 * data has compiled sections at all ({@code visibleSections=0} means the render data exists but nothing was built).
 *
 * <p>Every 30 s one {@code [SableRender] tick ...} summary line and one line per client sub-level are printed
 * unconditionally. An earlier version only printed a sub-level when {@code visibleSections} changed; that made the
 * log quiet but hid exactly the case this probe exists for (sections compiled empty once and never rebuilt), so the
 * filter was removed.
 *
 * <p>{@code remap = false} because Sable ships un-obfuscated; the target class and method names are runtime names.
 */
@Mixin(targets = "dev.ryanhcode.sable.api.sublevel.ClientSubLevelContainer", remap = false)
public abstract class SableRenderDiagnosticsMixin {

    private static long simulated$lastLog = 0L;

    @Inject(method = "tick", at = @At("HEAD"))
    private void simulated$logSubLevelState(final CallbackInfo ci) {
        final long now = System.currentTimeMillis();
        if (now - simulated$lastLog < 30000L) {
            return;
        }
        simulated$lastLog = now;

        final Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        final ClientSubLevelContainer self = (ClientSubLevelContainer) (Object) this;
        final List<ClientSubLevel> subLevels;
        try {
            subLevels = self.getAllSubLevels();
        } catch (Throwable ignored) {
            return;
        }
        int totalVisibleSections = 0;
        for (final ClientSubLevel subLevel : subLevels) {
            try {
                final SubLevelRenderData renderData = subLevel.getRenderData();
                if (renderData != null) {
                    totalVisibleSections += Math.max(0, renderData.getVisibleSectionCount());
                }
            } catch (Throwable ignored) {
            }
        }
        Simulated.LOGGER.info("[SableRender] tick subLevels={} player={} total visibleSections={}",
                subLevels.size(), minecraft.player.blockPosition(), totalVisibleSections);
        for (final ClientSubLevel subLevel : subLevels) {
            try {
                final SubLevelRenderData renderData = subLevel.getRenderData();
                final int visibleSections = renderData == null ? -1 : renderData.getVisibleSectionCount();
                final UUID id = subLevel.getUniqueId();
                final BoundingBox3dc bounds = subLevel.boundingBox();
                if (bounds == null) {
                    Simulated.LOGGER.info("[SableRender] subLevel={} bounds=null visibleSections={} plotChunks={}",
                            id, visibleSections, simulated$plotChunkCount(subLevel));
                    continue;
                }
                final double centerX = (bounds.minX() + bounds.maxX()) * 0.5D;
                final double centerY = (bounds.minY() + bounds.maxY()) * 0.5D;
                final double centerZ = (bounds.minZ() + bounds.maxZ()) * 0.5D;
                final double distance = Math.sqrt(minecraft.player.distanceToSqr(centerX, centerY, centerZ));
                Simulated.LOGGER.info("[SableRender] subLevel={} dist={} center=({}, {}, {}) visibleSections={} plotChunks={} nonAirSections={}",
                        id,
                        String.format("%.1f", distance),
                        String.format("%.1f", centerX),
                        String.format("%.1f", centerY),
                        String.format("%.1f", centerZ),
                        visibleSections,
                        simulated$plotChunkCount(subLevel),
                        simulated$clientNonAirSections(subLevel));
            } catch (Throwable ignored) {
            }
        }
    }

    private static int simulated$plotChunkCount(final ClientSubLevel subLevel) {
        try {
            return subLevel.getPlot() == null || subLevel.getPlot().getLoadedChunks() == null
                    ? -1 : subLevel.getPlot().getLoadedChunks().size();
        } catch (Throwable ignored) {
            return -1;
        }
    }

    private static int simulated$clientNonAirSections(final ClientSubLevel subLevel) {
        try {
            if (subLevel.getPlot() == null || subLevel.getPlot().getLoadedChunks() == null) {
                return -1;
            }
            int nonAir = 0;
            for (final var holder : subLevel.getPlot().getLoadedChunks()) {
                if (holder == null || holder.getChunk() == null) {
                    continue;
                }
                for (final net.minecraft.world.level.chunk.LevelChunkSection section : holder.getChunk().getSections()) {
                    if (section != null && !section.hasOnlyAir()) {
                        nonAir++;
                    }
                }
            }
            return nonAir;
        } catch (Throwable ignored) {
            return -1;
        }
    }
}
