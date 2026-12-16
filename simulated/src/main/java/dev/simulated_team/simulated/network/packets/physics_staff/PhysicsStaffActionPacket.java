package dev.simulated_team.simulated.network.packets.physics_staff;

import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.content.physics_staff.PhysicsStaffAction;
import dev.simulated_team.simulated.content.physics_staff.PhysicsStaffServerHandler;
import dev.simulated_team.simulated.index.SimItems;
import dev.simulated_team.simulated.network.SimNetwork;
import dev.simulated_team.simulated.network.codec.StreamCodec;
import foundry.veil.api.network.handler.ServerPacketContext;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.joml.Vector3d;
import org.joml.Vector3dc;

import java.util.UUID;

public class PhysicsStaffActionPacket implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<PhysicsStaffActionPacket> TYPE =
            new CustomPacketPayload.Type<>(Simulated.path("physics_staff_action"));

    public static final StreamCodec<FriendlyByteBuf, PhysicsStaffActionPacket> CODEC =
            StreamCodec.ofMember(PhysicsStaffActionPacket::encode, PhysicsStaffActionPacket::decode);

    protected final PhysicsStaffAction action;
    protected final UUID subLevel;
    protected final Vector3d location;

    public PhysicsStaffActionPacket(final PhysicsStaffAction action, final UUID subLevel, final Vector3dc location) {
        this.action = action;
        this.subLevel = subLevel;
        this.location = new Vector3d(location);
    }

    public static void encode(final PhysicsStaffActionPacket packet, final FriendlyByteBuf buf) {
        buf.writeVarInt(packet.action.ordinal());
        buf.writeUUID(packet.subLevel);
        buf.writeDouble(packet.location.x());
        buf.writeDouble(packet.location.y());
        buf.writeDouble(packet.location.z());
    }

    public static PhysicsStaffActionPacket decode(final FriendlyByteBuf buf) {
        final int actionId = buf.readVarInt();
        final PhysicsStaffAction[] actions = PhysicsStaffAction.values();
        if (actionId < 0 || actionId >= actions.length) {
            throw new IllegalArgumentException("Invalid PhysicsStaffAction id: " + actionId);
        }
        return new PhysicsStaffActionPacket(
                actions[actionId],
                buf.readUUID(),
                new Vector3d(buf.readDouble(), buf.readDouble(), buf.readDouble())
        );
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void handle(final ServerPacketContext context) {
        final ServerPlayer player = context.player();
        if (player == null || !validateWorthyness(player)) {
            return;
        }

        final ServerLevel level = (ServerLevel) context.level();

        if (this.action == PhysicsStaffAction.LOCK) {
            PhysicsStaffServerHandler.get(level).toggleLock(this.subLevel);
        }

        if (this.action == PhysicsStaffAction.STOP_DRAG) {
            PhysicsStaffServerHandler.get(level).stopDragging(player.getUUID());
        }

        if (this.action == PhysicsStaffAction.LOCK) {
            final Vector3d beamStart = JOMLConversion.toJOML(player.getEyePosition());
            final Vector3d beamEnd = new Vector3d(this.location);
            final var chunk = new net.minecraft.world.level.ChunkPos(
                    BlockPos.containing(this.location.x(), this.location.y(), this.location.z())
            );

            for (final ServerPlayer otherPlayer : level.getChunkSource().chunkMap.getPlayers(chunk, false)) {
                if (otherPlayer == player) {
                    continue;
                }
                SimNetwork.sendToPlayer(otherPlayer, new PhysicsStaffBeamPacket(player.getUUID(), beamStart, beamEnd));
            }
        }
    }

    public static boolean validateWorthyness(final ServerPlayer player) {
        if (!player.getMainHandItem().is(SimItems.PHYSICS_STAFF.get())
                && !player.getOffhandItem().is(SimItems.PHYSICS_STAFF.get())) {
            player.connection.disconnect(Component.literal("Invalid packet"));
            return false;
        }
        return true;
    }
}
