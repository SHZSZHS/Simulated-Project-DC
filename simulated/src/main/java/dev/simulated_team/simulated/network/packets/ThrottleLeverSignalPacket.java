package dev.simulated_team.simulated.network.packets;

import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.content.blocks.throttle_lever.ThrottleLeverBlockEntity;
import dev.simulated_team.simulated.network.codec.StreamCodec;
import dev.simulated_team.simulated.util.hold_interaction.BlockHoldInteraction;
import foundry.veil.api.network.handler.ServerPacketContext;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;

public record ThrottleLeverSignalPacket(BlockPos pos, int signal) implements CustomPacketPayload {
    public static final String ID = Simulated.MOD_ID + ":throttle_lever_signal";

    public static final CustomPacketPayload.Type<ThrottleLeverSignalPacket> TYPE =
            new CustomPacketPayload.Type<>(Simulated.path("throttle_lever_signal"));

    public static final StreamCodec<FriendlyByteBuf, ThrottleLeverSignalPacket> CODEC =
            StreamCodec.ofMember(ThrottleLeverSignalPacket::encode, ThrottleLeverSignalPacket::decode);

    public static void encode(final ThrottleLeverSignalPacket packet, final FriendlyByteBuf buf) {
        buf.writeBlockPos(packet.pos());
        buf.writeVarInt(packet.signal());
    }

    public static ThrottleLeverSignalPacket decode(final FriendlyByteBuf buf) {
        return new ThrottleLeverSignalPacket(buf.readBlockPos(), buf.readVarInt());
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

        final ServerLevel level = player.serverLevel();
        if (BlockHoldInteraction.inInteractionRange(player, this.pos().getCenter(), 4)
                && level.getBlockEntity(this.pos()) instanceof ThrottleLeverBlockEntity throttleLever) {
            throttleLever.setSignal(Mth.clamp(this.signal(), 0, 15));
        }
    }
}
