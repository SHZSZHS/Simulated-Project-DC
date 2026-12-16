package dev.ryanhcode.offroad.network;

import dev.ryanhcode.offroad.network.borehead_bearing.ClientboundMultiMiningSync;
import foundry.veil.api.network.handler.PacketContext;
import net.minecraft.client.Minecraft;

/**
 * Client-only packet handlers.
 *
 * <p>The packet classes themselves stay free of client types so they can be registered on a
 * dedicated server; this dispatcher resolves the client level/player at execution time.
 */
public final class OffroadClientPacketDispatcher {

    private OffroadClientPacketDispatcher() {
    }

    public static void handleMultiMining(final ClientboundMultiMiningSync packet) {
        final Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            return;
        }

        packet.handle(new PacketContext(minecraft.player, minecraft.level));
    }
}
