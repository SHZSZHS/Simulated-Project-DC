package foundry.veil.api.network.handler;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

/** Compatibility context for legacy Veil packet handlers. */
public record ServerPacketContext(ServerPlayer player, Level level) {
}
