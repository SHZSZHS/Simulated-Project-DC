package dev.simulated_team.simulated.forge.mixin.sable_fixes;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Makes {@code ChunkMap#getPlayers(ChunkPos, boolean)} return the players tracking a sub-level for
 * plot chunks.
 *
 * <p>This is the second half of the "plot chunk is not a real chunk" problem. {@code ChunkHolder}
 * uses the {@code ChunkMap} as its {@code PlayerProvider}, and plot chunks never go through
 * {@code ChunkMap#updateChunkTracking}, so {@code getPlayers} always answers with an empty list for
 * them. {@code ChunkHolder#broadcastChanges} then drops the light update, the block update and - the
 * one that matters here - the {@code ClientboundBlockEntityDataPacket}, and clears the dirty flags
 * anyway, so the change is lost for good instead of being retried next tick. That is why a creative
 * motor's speed slider, a furnace's burn progress or a crank's rotation never reached the client after
 * a structure was assembled, while vanilla redstone still looked fine (it does not need a block entity
 * packet).
 *
 * <p>Sable already tracks exactly the players that can see a sub-level, so those are the recipients.
 */
@Mixin(ChunkMap.class)
public abstract class PlotChunkPlayerListMixin {

    @Shadow
    @Final
    ServerLevel level;

    @Inject(method = "getPlayers", at = @At("HEAD"), cancellable = true)
    private void simulated$plotChunkPlayers(final ChunkPos pos, final boolean boundary,
                                            final CallbackInfoReturnable<List<ServerPlayer>> cir) {
        final ServerLevel serverLevel = this.level;
        if (serverLevel == null || serverLevel.getServer() == null) {
            return;
        }

        final SubLevel containing;
        try {
            containing = Sable.HELPER.getContaining(serverLevel, pos);
        } catch (final RuntimeException e) {
            return;
        }

        if (!(containing instanceof final ServerSubLevel subLevel)) {
            return;
        }

        final List<ServerPlayer> players = new ArrayList<>();
        for (final UUID uuid : subLevel.getTrackingPlayers()) {
            final ServerPlayer player = serverLevel.getServer().getPlayerList().getPlayer(uuid);
            if (player != null) {
                players.add(player);
            }
        }

        cir.setReturnValue(players);
    }
}
