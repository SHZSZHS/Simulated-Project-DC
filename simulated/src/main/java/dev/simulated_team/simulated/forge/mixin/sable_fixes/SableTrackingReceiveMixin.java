package dev.simulated_team.simulated.forge.mixin.sable_fixes;

import dev.ryanhcode.sable.api.sublevel.ClientSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.network.packets.tcp.ClientboundStartTrackingSubLevelPacket;
import dev.ryanhcode.sable.network.tcp.PacketContext;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.simulated_team.simulated.Simulated;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Diagnostic only (no behaviour change): proves whether the client receives and allocates a tracked sub-level.
 *
 * <p>One line for every {@code ClientboundStartTrackingSubLevelPacket} that reaches the client handler, plus the
 * container state at that moment ({@code none}/{@code null}/{@code ClientSubLevelContainer}). Paired with
 * {@link SableTrackingSendMixin} this separates "the server never sent tracking" from "the client received it but
 * dropped it" (for example because no client-level container existed yet during login).
 *
 * <p>{@code remap = false} because Sable ships un-obfuscated; the target class and method names are runtime names.
 */
@Mixin(targets = "dev.ryanhcode.sable.network.packets.tcp.ClientboundStartTrackingSubLevelPacket", remap = false)
public abstract class SableTrackingReceiveMixin {

    @Inject(method = "handle", at = @At("HEAD"))
    private void simulated$logStartTrackingHead(final PacketContext context, final CallbackInfo ci) {
        final ClientboundStartTrackingSubLevelPacket self = (ClientboundStartTrackingSubLevelPacket) (Object) this;
        String container = "no-client-level";
        try {
            if (context.level() instanceof ClientLevel clientLevel) {
                final SubLevelContainer c = SubLevelContainer.getContainer(clientLevel);
                container = c == null ? "null" : c.getClass().getSimpleName();
            }
        } catch (Throwable ignored) {
            container = "error";
        }
        Simulated.LOGGER.info("[SableTracking] client received StartTracking id={} plot={} container={}",
                self.subLevelID(), self.plotCoordinate(), container);
    }

    @Inject(method = "handle", at = @At("RETURN"))
    private void simulated$logStartTrackingReturn(final PacketContext context, final CallbackInfo ci) {
        final ClientboundStartTrackingSubLevelPacket self = (ClientboundStartTrackingSubLevelPacket) (Object) this;
        Simulated.LOGGER.info("[SableTracking] client handled StartTracking id={}", self.subLevelID());
        try {
            if (context.level() instanceof ClientLevel clientLevel) {
                final SubLevelContainer container = SubLevelContainer.getContainer(clientLevel);
                if (container instanceof ClientSubLevelContainer clientContainer) {
                    for (final ClientSubLevel subLevel : clientContainer.getAllSubLevels()) {
                        if (subLevel.getUniqueId().equals(self.subLevelID())) {
                            final var plot = subLevel.getPlot();
                            Simulated.LOGGER.info("[SableChunks] afterStartTracking id={} chunks={}",
                                    self.subLevelID(), plot == null ? -1 : plot.getLoadedChunks().size());
                            break;
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }
    }
}
