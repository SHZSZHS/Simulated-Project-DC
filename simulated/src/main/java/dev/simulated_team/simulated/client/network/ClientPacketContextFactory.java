package dev.simulated_team.simulated.client.network;

import foundry.veil.api.network.handler.ClientPacketContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.Level;

/**
 * Builds the legacy Veil client context on the client thread only.
 *
 * <p>Kept out of {@code SimNetwork} on purpose: a common class must not resolve client-only
 * types until a clientbound packet actually arrives.</p>
 */
public final class ClientPacketContextFactory {
    private ClientPacketContextFactory() {
    }

    public static ClientPacketContext create() {
        final Minecraft minecraft = Minecraft.getInstance();
        final LocalPlayer player = minecraft.player;
        final Level level = minecraft.level;
        return new ClientPacketContext(player, level);
    }
}
