package dev.simulated_team.simulated.network.packets.contraption_diagram;

import dev.ryanhcode.sable.api.physics.force.ForceGroup;
import dev.ryanhcode.sable.api.physics.force.QueuedForceGroup;
import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.network.codec.StreamCodec;
import dev.simulated_team.simulated.util.SimCodecUtil;
import foundry.veil.api.network.handler.ClientPacketContext;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.List;
import java.util.Map;

public record DiagramDataPacket(Map<ForceGroup, List<QueuedForceGroup.PointForce>> forces, double mass) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<DiagramDataPacket> TYPE =
            new CustomPacketPayload.Type<>(Simulated.path("diagram_data"));

    public static final StreamCodec<FriendlyByteBuf, DiagramDataPacket> CODEC =
            StreamCodec.ofMember(DiagramDataPacket::encode, DiagramDataPacket::decode);

    public static DiagramDataPacket decode(final FriendlyByteBuf buf) {
        final int mapSize = buf.readVarInt();
        if (mapSize < 0 || mapSize > 4096) {
            throw new IllegalArgumentException("Invalid diagram force-group count: " + mapSize);
        }

        final Map<ForceGroup, List<QueuedForceGroup.PointForce>> forces = new java.util.HashMap<>();
        for (int i = 0; i < mapSize; i++) {
            final ForceGroup group = SimCodecUtil.readForceGroup(buf);
            final int forceCount = buf.readVarInt();
            if (forceCount < 0 || forceCount > 65536) {
                throw new IllegalArgumentException("Invalid diagram point-force count: " + forceCount);
            }
            final List<QueuedForceGroup.PointForce> points = new java.util.ArrayList<>(forceCount);
            for (int j = 0; j < forceCount; j++) {
                points.add(SimCodecUtil.readPointForce(buf));
            }
            // 客户端不认识的分组（例如本端注册表里没有）直接跳过，而不是整个包崩掉
            if (group != null) {
                forces.put(group, points);
            }
        }

        return new DiagramDataPacket(forces, buf.readDouble());
    }

    public static void encode(final DiagramDataPacket packet, final FriendlyByteBuf buf) {
        buf.writeVarInt(packet.forces.size());
        for (final Map.Entry<ForceGroup, List<QueuedForceGroup.PointForce>> entry : packet.forces.entrySet()) {
            SimCodecUtil.writeForceGroup(buf, entry.getKey());
            buf.writeVarInt(entry.getValue().size());
            for (final QueuedForceGroup.PointForce pointForce : entry.getValue()) {
                SimCodecUtil.writePointForce(buf, pointForce);
            }
        }
        buf.writeDouble(packet.mass);
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void handle(final ClientPacketContext context) {
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist.isClient()) {
            dev.simulated_team.simulated.client.network.SimClientPacketDispatcher.handleDiagramData(this);
        }
    }
}
