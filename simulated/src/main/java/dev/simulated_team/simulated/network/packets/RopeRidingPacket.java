package dev.simulated_team.simulated.network.packets;

import com.simibubi.create.content.kinetics.chainConveyor.ServerChainConveyorHandler;
import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.network.codec.StreamCodec;
import foundry.veil.api.network.handler.ServerPacketContext;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

public record RopeRidingPacket(UUID uuid, boolean stop) implements CustomPacketPayload {
    public static final Type<RopeRidingPacket> TYPE = new Type<>(Simulated.path("ride_rope"));

    public static final StreamCodec<FriendlyByteBuf, RopeRidingPacket> CODEC =
            StreamCodec.ofMember(RopeRidingPacket::encode, RopeRidingPacket::decode);

    public static void encode(final RopeRidingPacket packet, final FriendlyByteBuf buf) {
        buf.writeUUID(packet.uuid());
        buf.writeBoolean(packet.stop());
    }

    public static RopeRidingPacket decode(final FriendlyByteBuf buf) {
        return new RopeRidingPacket(buf.readUUID(), buf.readBoolean());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void handle(final ServerPacketContext ctx) {
        final ServerPlayer player = ctx.player();

        // TODO(1.20.1 port): aboveGroundTickCount/aboveGroundVehicleTickCount are private in 1.20.1 (no AT);
        // reset the position guards and fall distance instead so rope riding does not trip the movement checks
        player.connection.resetPosition();
        player.resetFallDistance();

        if (this.stop)
            ServerChainConveyorHandler.handleStopRidingPacket(player);
        else
            ServerChainConveyorHandler.handleTTLPacket(player);

    }
}
