package dev.simulated_team.simulated.network.packets.physics_staff;

import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.network.codec.StreamCodec;
import foundry.veil.api.network.handler.ClientPacketContext;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.UUID;

import org.joml.Vector3d;

public class PhysicsStaffBeamPacket implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<PhysicsStaffBeamPacket> TYPE =
            new CustomPacketPayload.Type<>(Simulated.path("physics_staff_beam"));

    public static final StreamCodec<FriendlyByteBuf, PhysicsStaffBeamPacket> CODEC =
            StreamCodec.ofMember(PhysicsStaffBeamPacket::encode, PhysicsStaffBeamPacket::decode);

    private final UUID uuid;
    private final Vector3d start;
    private final Vector3d end;

    public PhysicsStaffBeamPacket(final UUID uuid, final Vector3d start, final Vector3d end) {
        this.uuid = uuid;
        this.start = new Vector3d(start);
        this.end = new Vector3d(end);
    }

    public UUID uuid() {
        return this.uuid;
    }

    public Vector3d start() {
        return this.start;
    }

    public Vector3d end() {
        return this.end;
    }

    public static void encode(final PhysicsStaffBeamPacket packet, final FriendlyByteBuf buf) {
        buf.writeUUID(packet.uuid);
        buf.writeDouble(packet.start.x());
        buf.writeDouble(packet.start.y());
        buf.writeDouble(packet.start.z());
        buf.writeDouble(packet.end.x());
        buf.writeDouble(packet.end.y());
        buf.writeDouble(packet.end.z());
    }

    public static PhysicsStaffBeamPacket decode(final FriendlyByteBuf buf) {
        return new PhysicsStaffBeamPacket(
                buf.readUUID(),
                new Vector3d(buf.readDouble(), buf.readDouble(), buf.readDouble()),
                new Vector3d(buf.readDouble(), buf.readDouble(), buf.readDouble())
        );
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void handle(final ClientPacketContext context) {
        dev.simulated_team.simulated.client.network.SimClientPacketDispatcher.handlePhysicsStaffBeam(this);
    }
}
