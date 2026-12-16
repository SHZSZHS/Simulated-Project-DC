package dev.simulated_team.simulated.network.packets.linked_typewriter;

import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.content.blocks.redstone.linked_typewriter.LinkedTypewriterBlockEntity;
import dev.simulated_team.simulated.index.SimStats;
import dev.simulated_team.simulated.network.codec.StreamCodec;
import foundry.veil.api.network.handler.ServerPacketContext;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.lwjgl.glfw.GLFW;

public record TypewriterKeyInteractionPacket(BlockPos interactionPos, int key, int scanCode, int action /*If it's being pressed etc*/) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<TypewriterKeyInteractionPacket> TYPE =
            new CustomPacketPayload.Type<>(Simulated.path("key_interaction"));

    public static final StreamCodec<FriendlyByteBuf, TypewriterKeyInteractionPacket> CODEC =
            StreamCodec.ofMember(TypewriterKeyInteractionPacket::encode, TypewriterKeyInteractionPacket::decode);

    public static void encode(final TypewriterKeyInteractionPacket packet, final FriendlyByteBuf buf) {
        buf.writeBlockPos(packet.interactionPos());
        buf.writeVarInt(packet.key());
        buf.writeVarInt(packet.scanCode());
        buf.writeVarInt(packet.action());
    }

    public static TypewriterKeyInteractionPacket decode(final FriendlyByteBuf buf) {
        return new TypewriterKeyInteractionPacket(buf.readBlockPos(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
    }

    public void handle(final ServerPacketContext context) {
        final Level level = context.level();

        if (!level.isLoaded(this.interactionPos)) {
            return;
        }

        final BlockEntity be = level.getBlockEntity(this.interactionPos);

        if (be instanceof final LinkedTypewriterBlockEntity typeWriter) {
            final boolean pressed = this.action == GLFW.GLFW_PRESS;
            if (pressed) {
                SimStats.TYPEWRITER_KEY_PRESSES.awardTo(context.player());
            }
            typeWriter.onKeyInteraction(context.player().getUUID(), null, this.key, pressed);
        }
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
