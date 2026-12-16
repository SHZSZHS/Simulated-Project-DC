package dev.simulated_team.simulated.network.packets.rope;

import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import dev.ryanhcode.sable.util.SableBufferUtils;
import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.content.blocks.rope.RopeStrandHolderBehavior;
import dev.simulated_team.simulated.network.codec.StreamCodec;
import io.netty.buffer.ByteBuf;
import dev.simulated_team.simulated.client.network.SimulatedClientNetworkHandler;
import foundry.veil.api.network.handler.ClientPacketContext;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;
import org.joml.Vector3dc;

import java.util.List;
import java.util.UUID;

public record ClientboundRopeDataPacket(
        int interpolationTick,
        BlockPos ownerPos,
        UUID uuid,
        List<Vector3d> points,
        @Nullable BlockPos startAttachmentPos,
        @Nullable BlockPos endAttachmentPos) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<ClientboundRopeDataPacket> TYPE =
            new CustomPacketPayload.Type<>(Simulated.path("clientbound_rope_data"));

    public static final StreamCodec<FriendlyByteBuf, ClientboundRopeDataPacket> CODEC =
            StreamCodec.ofMember(ClientboundRopeDataPacket::encode, ClientboundRopeDataPacket::decode);

    public static void encode(
            final ClientboundRopeDataPacket packet,
            final FriendlyByteBuf buf) {

        buf.writeInt(packet.interpolationTick());
        buf.writeBlockPos(packet.ownerPos());
        buf.writeUUID(packet.uuid());

        buf.writeInt(packet.points().size());

        for (final Vector3dc point : packet.points()) {
            SableBufferUtils.write((ByteBuf) buf, point);
        }

        buf.writeBoolean(packet.startAttachmentPos() != null);

        if (packet.startAttachmentPos() != null) {
            buf.writeBlockPos(packet.startAttachmentPos());
        }

        buf.writeBoolean(packet.endAttachmentPos() != null);

        if (packet.endAttachmentPos() != null) {
            buf.writeBlockPos(packet.endAttachmentPos());
        }
    }

    public static ClientboundRopeDataPacket decode(
            final FriendlyByteBuf buf) {

        final int interpolationTick = buf.readInt();
        final BlockPos ownerPos = buf.readBlockPos();
        final UUID uuid = buf.readUUID();

        final int size = buf.readInt();

        final List<Vector3d> points = new java.util.ArrayList<>(size);

        for (int i = 0; i < size; i++) {
            points.add(SableBufferUtils.read((ByteBuf) buf, new Vector3d()));
        }

        final BlockPos startAttachment =
                buf.readBoolean() ? buf.readBlockPos() : null;

        final BlockPos endAttachment =
                buf.readBoolean() ? buf.readBlockPos() : null;

        return new ClientboundRopeDataPacket(
                interpolationTick,
                ownerPos,
                uuid,
                points,
                startAttachment,
                endAttachment
        );
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void handle(final ClientPacketContext context) {
        SimulatedClientNetworkHandler.handleRopeData(this);
    }
}
