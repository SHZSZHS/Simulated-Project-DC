package foundry.veil.api.network.handler;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Compatibility context for legacy Veil packet handlers. */
public record PacketContext(Player player, Level level) {
}
