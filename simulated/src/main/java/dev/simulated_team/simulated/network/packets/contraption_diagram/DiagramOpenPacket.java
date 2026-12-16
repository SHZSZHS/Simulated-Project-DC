package dev.simulated_team.simulated.network.packets.contraption_diagram;

import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.content.entities.diagram.DiagramConfig;
import dev.simulated_team.simulated.network.codec.StreamCodec;
import foundry.veil.api.network.handler.ClientPacketContext;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record DiagramOpenPacket(int entityID, DiagramConfig config) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<DiagramOpenPacket> TYPE =
            new CustomPacketPayload.Type<>(Simulated.path("diagram_open"));

    public static final StreamCodec<FriendlyByteBuf, DiagramOpenPacket> CODEC =
            StreamCodec.ofMember(DiagramOpenPacket::encode, DiagramOpenPacket::decode);

    public static DiagramOpenPacket decode(final FriendlyByteBuf buf) {
        return new DiagramOpenPacket(buf.readVarInt(), DiagramConfig.read(buf));
    }

    public static void encode(final DiagramOpenPacket packet, final FriendlyByteBuf buf) {
        buf.writeVarInt(packet.entityID);
        packet.config.write(buf);
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void handle(final ClientPacketContext context) {
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist.isClient()) {
            dev.simulated_team.simulated.client.network.SimClientPacketDispatcher.handleDiagramOpen(this);
        }
    }
}
