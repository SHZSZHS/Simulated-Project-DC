package dev.simulated_team.simulated.network.packets.linked_typewriter;

import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.content.blocks.redstone.linked_typewriter.LinkedTypewriterBlockEntity;
import dev.simulated_team.simulated.network.codec.StreamCodec;
import foundry.veil.api.network.handler.ServerPacketContext;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record TypewriterDisconnectUser(BlockPos pos) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<TypewriterDisconnectUser> TYPE =
            new CustomPacketPayload.Type<>(Simulated.path("typewriter_disconnect_user"));

    public static final StreamCodec<FriendlyByteBuf, TypewriterDisconnectUser> CODEC =
            StreamCodec.ofMember(TypewriterDisconnectUser::encode, TypewriterDisconnectUser::decode);

    public static void encode(final TypewriterDisconnectUser packet, final FriendlyByteBuf buf) {
        buf.writeBlockPos(packet.pos());
    }

    public static TypewriterDisconnectUser decode(final FriendlyByteBuf buf) {
        return new TypewriterDisconnectUser(buf.readBlockPos());
    }

    public void handle(final ServerPacketContext context) {
        if (context.level().isLoaded(this.pos) &&
                context.level().getBlockEntity(this.pos) instanceof final LinkedTypewriterBlockEntity lbe) {
            if (lbe.checkUser(context.player().getUUID())) {
                lbe.disconnectUser();
            }
        }
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
