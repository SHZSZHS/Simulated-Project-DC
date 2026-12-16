package dev.simulated_team.simulated.network.packets;

import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.content.blocks.steering_wheel.SteeringWheelBlockEntity;
import dev.simulated_team.simulated.data.advancements.SimAdvancements;
import dev.simulated_team.simulated.index.SimStats;
import dev.simulated_team.simulated.network.codec.StreamCodec;
import dev.simulated_team.simulated.util.SimReachHelper;
import foundry.veil.api.network.handler.ServerPacketContext;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;

public record SteeringWheelPacket(boolean shouldStop, float targetAngle, BlockPos pos) implements CustomPacketPayload {
    public static final String ID = Simulated.MOD_ID + ":steering_wheel_update";

    public static final CustomPacketPayload.Type<SteeringWheelPacket> TYPE =
            new CustomPacketPayload.Type<>(Simulated.path("steering_wheel"));

    public static final StreamCodec<FriendlyByteBuf, SteeringWheelPacket> CODEC =
            StreamCodec.ofMember(SteeringWheelPacket::encode, SteeringWheelPacket::decode);

    public static void encode(final SteeringWheelPacket packet, final FriendlyByteBuf buf) {
        buf.writeBoolean(packet.shouldStop());
        buf.writeFloat(packet.targetAngle());
        buf.writeBlockPos(packet.pos());
    }

    public static SteeringWheelPacket decode(final FriendlyByteBuf buf) {
        return new SteeringWheelPacket(buf.readBoolean(), buf.readFloat(), buf.readBlockPos());
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void handle(final ServerPacketContext context) {
        final ServerPlayer player = context.player();
        if (player == null) {
            return;
        }

        if (SimReachHelper.canInteractWith(player, this.pos(), 4)
                && player.level().getBlockEntity(this.pos()) instanceof SteeringWheelBlockEntity be) {
            be.targetAngleToUpdate = Mth.clamp(this.targetAngle(), -be.angleInput.getValue(), be.angleInput.getValue());

            if (this.shouldStop()) {
                be.stopHolding();
            } else {
                be.startHolding();
                SimStats.INTERACT_WITH_STEERING_WHEEL.awardTo(player);
                SimAdvancements.UNPOWERED_STEERING.awardTo(player);
            }
        }
    }
}
