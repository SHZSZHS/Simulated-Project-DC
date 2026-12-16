package dev.simulated_team.simulated.forge.plot;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.simulated_team.simulated.Simulated;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Collection;
import java.util.UUID;

/**
 * Client synchronisation for blocks that live in a Sable plot.
 *
 * <p>Sable keeps a sub-level's blocks in {@code PlotChunkHolder}s that are not part of
 * {@code ChunkMap#visibleChunkMap}. Vanilla therefore never runs its broadcast pipeline for them:
 * {@code ServerLevel#sendBlockUpdated} / {@code ServerChunkCache#blockChanged} collect the change on
 * a {@code ChunkHolder} that nobody ever flushes, so neither the new block state nor
 * {@code ClientboundBlockEntityDataPacket}s reach the client. In game that shows up as ghost blocks,
 * reappearing broken blocks, a hand crank that will not visibly turn and a creative motor whose value
 * panel cannot be adjusted — the server side works, the client just never learns about it.
 *
 * <p>This helper mirrors a single change to every player tracking the sub-level.
 */
public final class PlotBlockSync {

    private PlotBlockSync() {
    }

    /**
     * @param sendState       also send {@link ClientboundBlockUpdatePacket} (the block state itself)
     * @param sendBlockEntity also send {@link ClientboundBlockEntityDataPacket} when the block owns a
     *                        block entity
     * @return true when the position belonged to a sub-level and at least one player was notified
     */
    public static boolean sendBlockChange(final ServerLevel level, final BlockPos pos, final boolean sendState,
                                          final boolean sendBlockEntity) {
        // Plot chunks always live far outside the playable world; skip everything else cheaply.
        if (Math.abs(pos.getX()) <= 20_000_000 && Math.abs(pos.getZ()) <= 20_000_000) {
            return false;
        }

        if (Sable.HELPER == null || level.getServer() == null) {
            return false;
        }

        final SubLevel subLevel;
        try {
            subLevel = Sable.HELPER.getContaining(level, pos);
        } catch (final RuntimeException exception) {
            // A plot chunk can be written while Sable is still building its container (chunk
            // deserialisation, plot allocation); never let a bookkeeping failure break world loading.
            Simulated.LOGGER.debug("Failed to look up the sub-level holding {}: {}", pos, exception.toString());
            return false;
        }

        if (!(subLevel instanceof final ServerSubLevel serverSubLevel)) {
            return false;
        }

        final Collection<UUID> trackingPlayers = serverSubLevel.getTrackingPlayers();
        if (trackingPlayers.isEmpty()) {
            return false;
        }

        ClientboundBlockUpdatePacket statePacket = null;
        if (sendState) {
            statePacket = new ClientboundBlockUpdatePacket(pos, level.getBlockState(pos));
        }

        ClientboundBlockEntityDataPacket dataPacket = null;
        if (sendBlockEntity) {
            final BlockEntity blockEntity = level.getBlockEntity(pos);
            if (blockEntity != null) {
                dataPacket = ClientboundBlockEntityDataPacket.create(blockEntity);
            }
        }

        if (statePacket == null && dataPacket == null) {
            return false;
        }

        for (final UUID uuid : trackingPlayers) {
            final ServerPlayer player = level.getServer().getPlayerList().getPlayer(uuid);
            if (player == null) {
                continue;
            }
            if (statePacket != null) {
                player.connection.send(statePacket);
            }
            if (dataPacket != null) {
                player.connection.send(dataPacket);
            }
        }

        return true;
    }

    /**
     * Convenience overload used by the chunk write hook, which already knows the new state.
     */
    public static void sendStateAndBlockEntity(final ServerLevel level, final BlockPos pos, final BlockState state) {
        sendBlockChange(level, pos, true, true);
    }
}

