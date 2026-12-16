package dev.simulated_team.simulated.client.network;

import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import dev.simulated_team.simulated.content.blocks.rope.RopeStrandHolderBehavior;
import dev.simulated_team.simulated.network.packets.rope.ClientboundRopeDataPacket;
import dev.simulated_team.simulated.network.packets.rope.ClientboundRopeStoppedPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

public final class SimulatedClientNetworkHandler {

    private SimulatedClientNetworkHandler() {
    }

    public static void handleRopeData(
            final ClientboundRopeDataPacket packet) {

        final LocalPlayer player = Minecraft.getInstance().player;

        if (player == null) {
            return;
        }

        final Level level = player.level();

        final BlockEntity blockEntity =
                level.getBlockEntity(packet.ownerPos());

        if (!(blockEntity instanceof SmartBlockEntity smartBlockEntity)) {
            return;
        }

        final RopeStrandHolderBehavior ropeHolder =
                smartBlockEntity.getBehaviour(
                        RopeStrandHolderBehavior.TYPE
                );

        if (ropeHolder == null) {
            return;
        }

        ropeHolder.receiveClientStrand(
                packet.interpolationTick(),
                packet.points(),
                packet.uuid(),
                packet.startAttachmentPos(),
                packet.endAttachmentPos()
        );
    }

    public static void handleRopeStopped(
            final ClientboundRopeStoppedPacket packet) {

        final LocalPlayer player = Minecraft.getInstance().player;

        if (player == null) {
            return;
        }

        final Level level = player.level();

        final BlockEntity blockEntity =
                level.getBlockEntity(packet.ownerPos());

        if (!(blockEntity instanceof SmartBlockEntity smartBlockEntity)) {
            return;
        }

        final RopeStrandHolderBehavior ropeHolder =
                smartBlockEntity.getBehaviour(
                        RopeStrandHolderBehavior.TYPE
                );

        if (ropeHolder == null) {
            return;
        }

        ropeHolder.receiveClientStrandStopped();
    }
}