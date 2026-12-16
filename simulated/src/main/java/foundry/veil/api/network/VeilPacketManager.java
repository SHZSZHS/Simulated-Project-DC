package foundry.veil.api.network;

import dev.simulated_team.simulated.network.SimNetwork;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Minimal 1.20.1 Forge compatibility layer for the Veil packet API used by Simulated.
 *
 * <p>Every payload now travels on the upstream-style {@link SimNetwork} registries (one channel per
 * mod: {@code simulated:payloads}, {@code aeronautics:payloads}, {@code offroad:payloads}), the same
 * way NeoForge's payload registrar works on 1.21. Sending something that was never registered is a
 * programming error, so it is reported once instead of being silently pushed onto another channel.</p>
 */
public final class VeilPacketManager {
    private static final Logger LOGGER = LoggerFactory.getLogger("Simulated/VeilPacketManager");
    private static final Set<Class<?>> REPORTED = ConcurrentHashMap.newKeySet();

    private VeilPacketManager() {
    }

    public static PacketSink server() {
        return packet -> {
            if (isPayload(packet)) {
                SimNetwork.sendToServer((CustomPacketPayload) packet);
            } else {
                report(packet);
            }
        };
    }

    public static PacketSink player(final ServerPlayer player) {
        return packet -> {
            if (isPayload(packet)) {
                SimNetwork.sendToPlayer(player, (CustomPacketPayload) packet);
            } else {
                report(packet);
            }
        };
    }

    public static PacketSink tracking(final Entity entity) {
        return packet -> {
            if (isPayload(packet)) {
                SimNetwork.sendToTrackingEntityAndSelf(entity, (CustomPacketPayload) packet);
            } else {
                report(packet);
            }
        };
    }

    public static PacketSink tracking(final BlockEntity blockEntity) {
        return packet -> {
            if (isPayload(packet)) {
                SimNetwork.sendToTrackingBlockEntity(blockEntity, (CustomPacketPayload) packet);
            } else {
                report(packet);
            }
        };
    }

    public static PacketSink all(final MinecraftServer server) {
        return packet -> {
            if (isPayload(packet)) {
                SimNetwork.sendToAll(server, (CustomPacketPayload) packet);
            } else {
                report(packet);
            }
        };
    }

    private static boolean isPayload(final Object packet) {
        return packet instanceof final CustomPacketPayload payload && SimNetwork.isRegistered(payload);
    }

    private static void report(final Object packet) {
        if (packet != null && REPORTED.add(packet.getClass())) {
            LOGGER.warn("Dropping unregistered payload {} — it must be registered on a SimNetwork before it can be sent.",
                    packet.getClass().getName());
        }
    }

    @FunctionalInterface
    public interface PacketSink {
        void sendPacket(Object packet);
    }
}
