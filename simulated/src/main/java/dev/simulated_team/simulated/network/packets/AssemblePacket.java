package dev.simulated_team.simulated.network.packets;

import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.content.blocks.physics_assembler.PhysicsAssemblerBlockEntity;
import dev.simulated_team.simulated.index.SimStats;
import dev.simulated_team.simulated.network.codec.StreamCodec;
import dev.simulated_team.simulated.util.SimReachHelper;
import foundry.veil.api.network.handler.ServerPacketContext;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

public record AssemblePacket(BlockPos pos) implements CustomPacketPayload {
    public static final String ID = Simulated.MOD_ID + ":assemble";

    public static final CustomPacketPayload.Type<AssemblePacket> TYPE =
            new CustomPacketPayload.Type<>(Simulated.path("assemble"));

    public static final StreamCodec<FriendlyByteBuf, AssemblePacket> CODEC =
            StreamCodec.ofMember(AssemblePacket::encode, AssemblePacket::decode);

    public static void encode(final AssemblePacket packet, final FriendlyByteBuf buf) {
        buf.writeBlockPos(packet.pos());
    }

    public static AssemblePacket decode(final FriendlyByteBuf buf) {
        return new AssemblePacket(buf.readBlockPos());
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
                && player.level().getBlockEntity(this.pos()) instanceof PhysicsAssemblerBlockEntity assembler) {
            assembler.assembleOrDisassemble();
            SimStats.INTERACT_WITH_ASSEMBLER.awardTo(player);
        }
    }
}
