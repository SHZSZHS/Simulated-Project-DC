package dev.simulated_team.simulated.network.packets.end_sea;

import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.content.end_sea.EndSeaPhysics;
import dev.simulated_team.simulated.network.codec.StreamCodec;
import foundry.veil.api.network.handler.ClientPacketContext;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.ArrayList;
import java.util.List;

public record ClientboundEndSeaPacket(List<EndSeaPhysics> physics) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<ClientboundEndSeaPacket> TYPE =
            new CustomPacketPayload.Type<>(Simulated.path("clientbound_end_sea"));

    public static final StreamCodec<FriendlyByteBuf, ClientboundEndSeaPacket> CODEC =
            StreamCodec.ofMember(ClientboundEndSeaPacket::encode, ClientboundEndSeaPacket::decode);

    public static ClientboundEndSeaPacket decode(final FriendlyByteBuf buf) {
        final int entries = buf.readVarInt();
        if (entries < 0 || entries > 4096) {
            throw new IllegalArgumentException("Invalid EndSea physics entry count: " + entries);
        }

        final ArrayList<EndSeaPhysics> physics = new ArrayList<>(entries);
        for (int i = 0; i < entries; i++) {
            physics.add(EndSeaPhysics.read(buf));
        }
        return new ClientboundEndSeaPacket(physics);
    }

    public static void encode(final ClientboundEndSeaPacket packet, final FriendlyByteBuf buf) {
        buf.writeVarInt(packet.physics.size());
        for (final EndSeaPhysics physics : packet.physics) {
            physics.write(buf);
        }
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void handle(final ClientPacketContext context) {
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist.isClient()) {
            dev.simulated_team.simulated.client.network.SimClientPacketDispatcher.handleEndSea(this);
        }
    }
}
