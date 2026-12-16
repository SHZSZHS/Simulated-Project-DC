package dev.simulated_team.simulated.forge.mixin.sable_fixes;

import dev.ryanhcode.sable.network.tcp.SableTCPPacket;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.simulated_team.simulated.Simulated;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Diagnostic only (no behaviour change): proves whether the server ever starts tracking a sub-level for a player.
 *
 * <p>If the client shows physics sub-levels whose blocks are invisible and not interactable, the first question is
 * whether the client was ever sent {@code ClientboundStartTrackingSubLevelPacket} at all. Sable only sends it from
 * {@code SubLevelTrackingSystem#sendFullSync}, which runs when a player starts tracking the sub-level. Logging every
 * call (to which player, which sub-level, which packet class) answers that without touching Sable's behaviour.
 *
 * <p>{@code remap = false} because Sable ships un-obfuscated; the target class and method names are runtime names.
 */
@Mixin(targets = "dev.ryanhcode.sable.sublevel.system.SubLevelTrackingSystem", remap = false)
public abstract class SableTrackingSendMixin {

    @Inject(method = "sendFullSync", at = @At("HEAD"))
    private void simulated$logSendFullSync(final ServerPlayer player,
                                           final ServerSubLevel subLevel,
                                           final SableTCPPacket packet,
                                           final CallbackInfo ci) {
        int loaded;
        try {
            loaded = subLevel == null || subLevel.getPlot() == null ? -1 : subLevel.getPlot().getLoadedChunks().size();
        } catch (final Throwable ignored) {
            // diagnostic only - never let a probe break tracking
            loaded = -1;
        }
        Simulated.LOGGER.info("[SableTracking] server sendFullSync to={} subLevel={} loadedChunks={} packet={}",
                player.getName().getString(),
                subLevel == null ? "null" : subLevel.getUniqueId(),
                loaded,
                packet == null ? "null" : packet.getClass().getSimpleName());
    }
}
