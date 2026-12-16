package dev.simulated_team.simulated.network.packets.physics_staff;

import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.SimulatedClient;
import dev.simulated_team.simulated.network.codec.StreamCodec;
import foundry.veil.api.network.handler.ClientPacketContext;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public class PhysicsStaffLocksPacket implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<PhysicsStaffLocksPacket> TYPE =
            new CustomPacketPayload.Type<>(Simulated.path("physics_staff_locks"));

    public static final StreamCodec<FriendlyByteBuf, PhysicsStaffLocksPacket> CODEC =
            StreamCodec.ofMember(PhysicsStaffLocksPacket::encode, PhysicsStaffLocksPacket::decode);

    protected final List<UUID> locks;
    private final ResourceKey<Level> dimension;

    public PhysicsStaffLocksPacket(final ResourceKey<Level> dimension, final Collection<UUID> locks) {
        this.dimension = dimension;
        this.locks = new ObjectArrayList<>(locks);
    }

    public static void encode(final PhysicsStaffLocksPacket packet, final FriendlyByteBuf buf) {
        buf.writeResourceLocation(packet.dimension.location());
        buf.writeVarInt(packet.locks.size());
        for (final UUID lock : packet.locks) {
            buf.writeUUID(lock);
        }
    }

    public static PhysicsStaffLocksPacket decode(final FriendlyByteBuf buf) {
        final ResourceKey<Level> dimension = ResourceKey.create(
                Registries.DIMENSION,
                buf.readResourceLocation()
        );
        final int size = buf.readVarInt();
        if (size < 0 || size > 65536) {
            throw new IllegalArgumentException("Invalid PhysicsStaffLocksPacket size: " + size);
        }

        final List<UUID> locks = new ObjectArrayList<>(size);
        for (int i = 0; i < size; i++) {
            locks.add(buf.readUUID());
        }
        return new PhysicsStaffLocksPacket(dimension, locks);
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void handle(final ClientPacketContext context) {
        SimulatedClient.PHYSICS_STAFF_CLIENT_HANDLER.setLocks(
                this.dimension, this.locks
        );
    }
}
