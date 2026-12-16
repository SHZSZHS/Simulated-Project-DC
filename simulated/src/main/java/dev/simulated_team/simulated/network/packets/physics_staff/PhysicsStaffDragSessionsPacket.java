package dev.simulated_team.simulated.network.packets.physics_staff;

import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.SimulatedClient;
import dev.simulated_team.simulated.network.codec.StreamCodec;
import foundry.veil.api.network.handler.ClientPacketContext;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import org.joml.Vector3d;
import net.createmod.catnip.data.Pair;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public record PhysicsStaffDragSessionsPacket(
        ResourceKey<Level> dimension,
        List<Pair<UUID, Vector3d>> sessions) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<PhysicsStaffDragSessionsPacket> TYPE =
            new CustomPacketPayload.Type<>(Simulated.path("physics_staff_drag_sessions"));

    public static final StreamCodec<FriendlyByteBuf, PhysicsStaffDragSessionsPacket> CODEC =
            StreamCodec.ofMember(PhysicsStaffDragSessionsPacket::encode, PhysicsStaffDragSessionsPacket::decode);

    public static void encode(final PhysicsStaffDragSessionsPacket packet, final FriendlyByteBuf buf) {
        buf.writeResourceLocation(packet.dimension().location());
        buf.writeVarInt(packet.sessions().size());
        for (final Pair<UUID, Vector3d> session : packet.sessions()) {
            buf.writeUUID(session.getFirst());
            final Vector3d point = session.getSecond();
            buf.writeDouble(point.x());
            buf.writeDouble(point.y());
            buf.writeDouble(point.z());
        }
    }

    public static PhysicsStaffDragSessionsPacket decode(final FriendlyByteBuf buf) {
        final ResourceKey<Level> dimension = ResourceKey.create(
                Registries.DIMENSION,
                buf.readResourceLocation()
        );
        final int size = buf.readVarInt();
        if (size < 0 || size > 65536) {
            throw new IllegalArgumentException("Invalid PhysicsStaffDragSessionsPacket size: " + size);
        }

        final List<Pair<UUID, Vector3d>> sessions = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            final UUID uuid = buf.readUUID();
            final Vector3d point = new Vector3d(
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readDouble()
            );
            sessions.add(Pair.of(uuid, point));
        }
        return new PhysicsStaffDragSessionsPacket(dimension, sessions);
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void handle(final ClientPacketContext context) {
        SimulatedClient.PHYSICS_STAFF_CLIENT_HANDLER.setServerDragSessions(
                this.dimension(), this.sessions()
        );
    }
}
