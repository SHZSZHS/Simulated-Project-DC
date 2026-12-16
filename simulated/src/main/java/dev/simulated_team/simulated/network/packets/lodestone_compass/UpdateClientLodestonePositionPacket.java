package dev.simulated_team.simulated.network.packets.lodestone_compass;

import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.network.codec.StreamCodec;
import foundry.veil.api.network.handler.ClientPacketContext;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.joml.Vector3d;

import java.util.UUID;

/**
 * Server -> client synchronization packet for a lodestone's projected position.
 *
 * <p>1.20.1 Forge uses SimpleChannel/FriendlyByteBuf here rather than the
 * 1.21.x CustomPacketPayload/StreamCodec API used by the upstream source.</p>
 */
public record UpdateClientLodestonePositionPacket(UUID id, Vector3d sentPosition) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<UpdateClientLodestonePositionPacket> TYPE =
            new CustomPacketPayload.Type<>(Simulated.path("update_client_lodestone_position"));

    public static final StreamCodec<FriendlyByteBuf, UpdateClientLodestonePositionPacket> CODEC =
            StreamCodec.ofMember(UpdateClientLodestonePositionPacket::encode, UpdateClientLodestonePositionPacket::decode);

    public static UpdateClientLodestonePositionPacket decode(final FriendlyByteBuf buf) {
        final UUID id = buf.readUUID();
        final Vector3d position = new Vector3d(
                buf.readDouble(),
                buf.readDouble(),
                buf.readDouble()
        );
        return new UpdateClientLodestonePositionPacket(id, position);
    }

    public static void encode(
            final UpdateClientLodestonePositionPacket packet,
            final FriendlyByteBuf buf) {
        buf.writeUUID(packet.id());
        buf.writeDouble(packet.sentPosition().x);
        buf.writeDouble(packet.sentPosition().y);
        buf.writeDouble(packet.sentPosition().z);
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void handle(final ClientPacketContext context) {
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist.isClient()) {
            dev.simulated_team.simulated.client.network.SimClientPacketDispatcher.handleLodestonePosition(this);
        }
    }
}
