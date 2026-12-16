package foundry.veil.api.network.handler;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.Level;

/** Compatibility context for legacy Veil client packet handlers. */
public record ClientPacketContext(LocalPlayer player, Level level) {
}
