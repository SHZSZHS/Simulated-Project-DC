package dev.simulated_team.simulated.forge.mixin.sable_fixes;

import dev.ryanhcode.sable.Sable;
import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.util.SimReachHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ClientboundBlockChangedAckPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import it.unimi.dsi.fastutil.objects.Object2LongMap;
import it.unimi.dsi.fastutil.objects.Object2LongOpenHashMap;

/**
 * Player-initiated block breaking on a Sable sub-level.
 *
 * <p>Vanilla's {@link ServerPlayerGameMode#handleBlockBreakAction} keeps a single
 * {@code destroyProgressStart} for the block currently being mined and resets it whenever a new
 * {@code START_DESTROY_BLOCK} arrives. While mining a block that belongs to a sub-level, the client
 * re-sends {@code START_DESTROY_BLOCK} (and {@code ABORT_DESTROY_BLOCK}) far more often than it
 * does for a world block, so the server-side timer never accumulates enough progress and the break
 * is silently dropped - the client predicted the block gone, the server never removed it and the
 * next chunk update puts it back.
 *
 * <p>This mixin takes over the break bookkeeping for sub-level positions only: it keeps the first
 * start tick per position, ignores the abort churn, and destroys the block once the accumulated
 * progress is complete.
 */
@Mixin(ServerPlayerGameMode.class)
public class SubLevelBreakFixMixin {

    @Shadow
    protected ServerPlayer player;

    @Shadow
    private int gameTicks;

    @Unique
    private final Object2LongMap<BlockPos> simulated$breakStart = new Object2LongOpenHashMap<>();

    @Inject(method = "handleBlockBreakAction", at = @At("HEAD"), cancellable = true)
    private void simulated$handleSubLevelBreak(final BlockPos pos,
                                               final ServerboundPlayerActionPacket.Action action,
                                               final Direction direction,
                                               final int maxBuildHeight,
                                               final int sequence,
                                               final CallbackInfo ci) {
        if (this.player == null) {
            return;
        }

        // Same thread requirement as the use handler: Level#getBlockEntity returns null off the
        // server thread, and handleBlockBreakAction normally hops there via
        // PacketUtils.ensureRunningOnSameThread before this injection point.
        if (!this.player.server.isSameThread()) {
            return;
        }

        final Level level = this.player.level();
        if (Sable.HELPER.getContaining(level, pos) == null) {
            return;
        }

        if (this.player.getY() > maxBuildHeight || !SimReachHelper.canInteractWith(this.player, pos, 1.5)) {
            this.simulated$breakStart.removeLong(pos);
            return;
        }

        if (!level.mayInteract(this.player, pos)
                || this.player.blockActionRestricted(level, pos, this.player.gameMode.getGameModeForPlayer())) {
            this.simulated$breakStart.removeLong(pos);
            return;
        }

        final BlockState state = level.getBlockState(pos);
        if (state.isAir()) {
            this.simulated$breakStart.removeLong(pos);
            ci.cancel();
            return;
        }

        // Instant mining has no STOP packet. Leave START to Forge so it runs the
        // left-click / break hooks, tool logic and normal server acknowledgement.
        if (action == ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK
                && !this.player.isCreative() && state.getDestroyProgress(this.player, level, pos) >= 1.0F) {
            this.simulated$breakStart.removeLong(pos);
            return;
        }

        switch (action) {
            case START_DESTROY_BLOCK -> {
                if (!this.simulated$breakStart.containsKey(pos)) {
                    this.simulated$breakStart.put(pos.immutable(), this.gameTicks);
                }
                if (this.player.isCreative()) {
                    this.simulated$destroy(pos, false);
                }
            }
            case ABORT_DESTROY_BLOCK -> {
                // The client aborts and restarts constantly on sub-levels; keep the accumulated
                // start tick instead of resetting the whole progress.
            }
            case STOP_DESTROY_BLOCK -> {
                final long start = this.simulated$breakStart.getOrDefault(pos, (long) this.gameTicks);
                final int ticks = Math.max(0, this.gameTicks - (int) start);
                final float progress = state.getDestroyProgress(this.player, level, pos) * (ticks + 1);
                Simulated.LOGGER.debug("[SIM-BREAK] sub-level break pos={} ticks={} progress={}", pos, ticks, progress);

                if (this.player.isCreative() || progress >= 1.0f) {
                    this.simulated$destroy(pos, !this.player.isCreative());
                }
                this.simulated$breakStart.removeLong(pos);
            }
            default -> {
                return;
            }
        }

        ci.cancel();
    }

    @Unique
    private void simulated$destroy(final BlockPos pos, final boolean dropItems) {
        final Level level = this.player.level();
        if (level.destroyBlock(pos, dropItems, this.player)) {
            this.player.connection.send(new ClientboundBlockChangedAckPacket(0));
        } else {
            // Nothing changed (protection, etc.) - resync the client so the prediction is undone.
            this.player.connection.send(new net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket(pos, level.getBlockState(pos)));
        }
    }
}


