package dev.simulated_team.simulated.network.packets.rope;

import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.client.network.SimulatedClientNetworkHandler;
import dev.simulated_team.simulated.network.codec.StreamCodec;
import foundry.veil.api.network.handler.ClientPacketContext;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record ClientboundRopeStoppedPacket(BlockPos ownerPos) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<ClientboundRopeStoppedPacket> TYPE =
            new CustomPacketPayload.Type<>(Simulated.path("clientbound_rope_stopped"));

    public static final StreamCodec<FriendlyByteBuf, ClientboundRopeStoppedPacket> CODEC =
            StreamCodec.ofMember(ClientboundRopeStoppedPacket::encode, ClientboundRopeStoppedPacket::decode);

    public static void encode(
            final ClientboundRopeStoppedPacket packet,
            final FriendlyByteBuf buf) {
        buf.writeBlockPos(packet.ownerPos());
    }

    public static ClientboundRopeStoppedPacket decode(
            final FriendlyByteBuf buf) {
        return new ClientboundRopeStoppedPacket(buf.readBlockPos());
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void handle(final ClientPacketContext context) {
        SimulatedClientNetworkHandler.handleRopeStopped(this);
    }
}
