package dev.ryanhcode.offroad.network;

import dev.ryanhcode.offroad.network.borehead_bearing.ClientboundMultiMiningSync;
import dev.ryanhcode.offroad.handlers.client.MultiMiningClientHandler;
import dev.ryanhcode.offroad.handlers.client.MultiMiningClientHandler.ClientBlockBreakingData;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

import java.util.Map;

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

        final Map<BlockPos, ClientBlockBreakingData> clientInData = new Object2ObjectOpenHashMap<>();
        for (final Map.Entry<BlockPos, ClientboundMultiMiningSync.InboundBlockBreakingData> entry : packet.clientInData().entrySet()) {
            final ClientBlockBreakingData clientData = new ClientBlockBreakingData();
            clientData.invalid = entry.getValue().invalid();
            clientData.destroyProgress = entry.getValue().destroyProgress();
            clientInData.put(entry.getKey(), clientData);
        }

        MultiMiningClientHandler.handleInboundClientUpdate(minecraft.level, clientInData, packet.breakingID());
    }
}
