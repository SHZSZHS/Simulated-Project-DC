package dev.simulated_team.simulated.network.packets.contraption_diagram;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.content.entities.diagram.DiagramConfig;
import dev.simulated_team.simulated.content.entities.diagram.DiagramEntity;
import dev.simulated_team.simulated.network.codec.StreamCodec;
import foundry.veil.api.network.handler.ServerPacketContext;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

public record DiagramSaveConfigPacket(int entityID, DiagramConfig config) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<DiagramSaveConfigPacket> TYPE =
            new CustomPacketPayload.Type<>(Simulated.path("diagram_save_config"));

    public static final StreamCodec<FriendlyByteBuf, DiagramSaveConfigPacket> CODEC =
            StreamCodec.ofMember(DiagramSaveConfigPacket::encode, DiagramSaveConfigPacket::decode);

    public static DiagramSaveConfigPacket decode(final FriendlyByteBuf buf) {
        return new DiagramSaveConfigPacket(buf.readVarInt(), DiagramConfig.read(buf));
    }

    public static void encode(final DiagramSaveConfigPacket packet, final FriendlyByteBuf buf) {
        buf.writeVarInt(packet.entityID);
        packet.config.write(buf);
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void handle(final ServerPacketContext context) {
        final ServerPlayer player = context.player();
        if (player == null) return;
        final Level level = context.level();
        final Entity entity = level.getEntity(this.entityID);
        if (entity instanceof DiagramEntity diagram && entity.distanceToSqr(player) < 64.0 * 64.0) {
            final SubLevel subLevel = Sable.HELPER.getContaining(diagram);
            if (subLevel != null) {
                diagram.setConfig(this.config);
            }
        }
    }
}
