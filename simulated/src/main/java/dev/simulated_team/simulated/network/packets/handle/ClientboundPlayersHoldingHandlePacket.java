package dev.simulated_team.simulated.network.packets.handle;

import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.content.blocks.handle.PlayerHoldingHandleRenderer;
import dev.simulated_team.simulated.network.codec.StreamCodec;
import foundry.veil.api.network.handler.ClientPacketContext;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public record ClientboundPlayersHoldingHandlePacket(Collection<UUID> uuids) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<ClientboundPlayersHoldingHandlePacket> TYPE =
            new CustomPacketPayload.Type<>(Simulated.path("clientbound_players_holding_handle"));

    public static final StreamCodec<FriendlyByteBuf, ClientboundPlayersHoldingHandlePacket> CODEC =
            StreamCodec.ofMember(ClientboundPlayersHoldingHandlePacket::encode, ClientboundPlayersHoldingHandlePacket::decode);

    public ClientboundPlayersHoldingHandlePacket {
        uuids = Set.copyOf(uuids);
    }

    public static void encode(final ClientboundPlayersHoldingHandlePacket packet, final FriendlyByteBuf buffer) {
        buffer.writeVarInt(packet.uuids.size());
        for (final UUID uuid : packet.uuids) {
            buffer.writeUUID(uuid);
        }
    }

    public static ClientboundPlayersHoldingHandlePacket decode(final FriendlyByteBuf buffer) {
        final int size = buffer.readVarInt();
        final Set<UUID> uuids = new HashSet<>();
        for (int i = 0; i < size; i++) {
            uuids.add(buffer.readUUID());
        }
        return new ClientboundPlayersHoldingHandlePacket(uuids);
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void handle(final ClientPacketContext context) {
        PlayerHoldingHandleRenderer.updatePlayerList(this.uuids);
    }
}
