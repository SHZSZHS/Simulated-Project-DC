package dev.simulated_team.simulated.network.packets.physics_staff;

import dev.ryanhcode.sable.util.SableBufferUtils;
import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.content.physics_staff.PhysicsStaffServerHandler;
import dev.simulated_team.simulated.network.codec.StreamCodec;
import foundry.veil.api.network.handler.ServerPacketContext;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.joml.Quaterniond;
import org.joml.Quaterniondc;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import io.netty.buffer.ByteBuf;

import java.util.UUID;

public record PhysicsStaffDragPacket(
        UUID subLevel,
        Vector3dc playerRelativeGoal,
        Vector3dc localAnchor,
        Quaterniondc orientation) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<PhysicsStaffDragPacket> TYPE =
            new CustomPacketPayload.Type<>(Simulated.path("physics_staff_drag"));

    public static final StreamCodec<FriendlyByteBuf, PhysicsStaffDragPacket> CODEC =
            StreamCodec.ofMember(PhysicsStaffDragPacket::encode, PhysicsStaffDragPacket::decode);

    public static void encode(final PhysicsStaffDragPacket packet, final FriendlyByteBuf buf) {
        buf.writeUUID(packet.subLevel());
        SableBufferUtils.write((ByteBuf) buf, packet.playerRelativeGoal());
        SableBufferUtils.write((ByteBuf) buf, packet.localAnchor());
        SableBufferUtils.write((ByteBuf) buf, packet.orientation());
    }

    public static PhysicsStaffDragPacket decode(final FriendlyByteBuf buf) {
        return new PhysicsStaffDragPacket(
                buf.readUUID(),
                SableBufferUtils.read((ByteBuf) buf, new Vector3d()),
                SableBufferUtils.read((ByteBuf) buf, new Vector3d()),
                SableBufferUtils.read((ByteBuf) buf, new Quaterniond())
        );
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void handle(final ServerPacketContext context) {
        final ServerPlayer player = context.player();
        if (player == null || !PhysicsStaffActionPacket.validateWorthyness(player)) {
            return;
        }

        final ServerLevel level = (ServerLevel) context.level();
        PhysicsStaffServerHandler.get(level).drag(
                player.getGameProfile().getId(),
                this.subLevel(),
                this.playerRelativeGoal(),
                this.localAnchor(),
                this.orientation()
        );
    }
}
