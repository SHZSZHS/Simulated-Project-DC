package dev.simulated_team.simulated.network.packets;

import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.network.codec.StreamCodec;
import dev.simulated_team.simulated.util.Observable;
import dev.simulated_team.simulated.util.SimReachHelper;
import foundry.veil.api.network.handler.ServerPacketContext;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

public record BlockEntityObservedPacket(BlockPos pos) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<BlockEntityObservedPacket> TYPE =
            new CustomPacketPayload.Type<>(Simulated.path("block_entity_observed"));

    public static final StreamCodec<FriendlyByteBuf, BlockEntityObservedPacket> CODEC =
            StreamCodec.ofMember(BlockEntityObservedPacket::encode, BlockEntityObservedPacket::decode);

    public static void encode(
            final BlockEntityObservedPacket packet,
            final FriendlyByteBuf buf) {
        buf.writeBlockPos(packet.pos());
    }

    public static BlockEntityObservedPacket decode(
            final FriendlyByteBuf buf) {
        return new BlockEntityObservedPacket(buf.readBlockPos());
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

        final Level level = player.level();

        // More than 4 blocks + interaction range is way too far to observe a block
        if (!SimReachHelper.canInteractWith(player, this.pos(), 4.0)) {
            return;
        }

        if (level.getBlockEntity(this.pos()) instanceof final Observable observable) {
            observable.onObserved(player);
        }
    }
}
