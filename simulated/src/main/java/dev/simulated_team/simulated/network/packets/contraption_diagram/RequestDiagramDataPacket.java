package dev.simulated_team.simulated.network.packets.contraption_diagram;

import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.content.entities.diagram.DiagramEntity;
import dev.simulated_team.simulated.network.codec.StreamCodec;
import foundry.veil.api.network.handler.ServerPacketContext;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

import java.util.UUID;

public record RequestDiagramDataPacket(UUID subLevel) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<RequestDiagramDataPacket> TYPE =
            new CustomPacketPayload.Type<>(Simulated.path("request_diagram_data"));

    public static final StreamCodec<FriendlyByteBuf, RequestDiagramDataPacket> CODEC =
            StreamCodec.ofMember(RequestDiagramDataPacket::encode, RequestDiagramDataPacket::decode);

    public static RequestDiagramDataPacket decode(final FriendlyByteBuf buf) {
        return new RequestDiagramDataPacket(buf.readUUID());
    }

    public static void encode(final RequestDiagramDataPacket packet, final FriendlyByteBuf buf) {
        buf.writeUUID(packet.subLevel);
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void handle(final ServerPacketContext context) {
        final ServerPlayer player = context.player();
        if (player == null) return;
        final Level level = context.level();
        final SubLevelContainer container = SubLevelContainer.getContainer(level);
        if (container == null) return;
        final SubLevel subLevel = container.getSubLevel(this.subLevel);
        if (subLevel instanceof ServerSubLevel serverSubLevel) {
            DiagramEntity.queueDiagramDataFor(serverSubLevel, player);
        }
    }
}
