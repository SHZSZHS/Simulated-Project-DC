package dev.simulated_team.simulated.forge.mixin.sable_fixes;

import dev.ryanhcode.sable.Sable;
import dev.simulated_team.simulated.util.SimReachHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Placement on a Sable sub-level.
 *
 * <p>Vanilla's {@code ServerGamePacketListenerImpl#handleUseItemOn} rejects a use-item-on packet
 * unless the packet's hit location is within one block of the hit block's centre. For a sub-level
 * the block position is in plot space (millions of blocks away) while the hit location is in world
 * space, so every placement on a physics structure is silently dropped with a
 * "Location ... too far away from hit block" warning and the client keeps its predicted ghost.
 *
 * <p>This mixin re-implements that handler for sub-level positions, skipping the world-space
 * proximity check while keeping the reach, height and interaction-permission checks.
 */
@Mixin(ServerGamePacketListenerImpl.class)
public class SubLevelUseItemOnFixMixin {

    @Shadow
    public ServerPlayer player;

    @Inject(method = "handleUseItemOn", at = @At("HEAD"), cancellable = true)
    private void simulated$handleSubLevelUseItemOn(final ServerboundUseItemOnPacket packet, final CallbackInfo ci) {
        if (this.player == null) {
            return;
        }

        // Vanilla handlers start with PacketUtils.ensureRunningOnSameThread(...), which re-dispatches
        // the packet onto the server thread. Our injection sits at HEAD (before that call), so without
        // this guard the interaction would run on the netty thread — where Level#getBlockEntity
        // deliberately returns null for every position (Thread.currentThread() != level.thread).
        // That is what made rope holders read as invalid, furnaces/enchanting tables fail to open and
        // most block-entity interactions silently do nothing on physics structures.
        if (!this.player.server.isSameThread()) {
            return;
        }

        final BlockHitResult hitResult = packet.getHitResult();
        final BlockPos pos = hitResult.getBlockPos();
        final ServerLevel level = this.player.serverLevel();
        if (Sable.HELPER.getContaining(level, pos) == null) {
            return;
        }

        this.player.connection.ackBlockChangesUpTo(packet.getSequence());

        final InteractionHand hand = packet.getHand();
        final ItemStack stack = this.player.getItemInHand(hand);
        if (!stack.isItemEnabled(level.enabledFeatures()) || !SimReachHelper.canInteractWith(this.player, pos, 1.5)) {
            ci.cancel();
            return;
        }

        final int maxBuildHeight = this.player.level().getMaxBuildHeight();
        if (pos.getY() < maxBuildHeight
                && this.player.containerMenu != null
                && level.mayInteract(this.player, pos)) {
            final InteractionResult result = this.player.gameMode.useItemOn(this.player, level, stack, hand, hitResult);

            if (result.shouldSwing()) {
                this.player.swing(hand, true);
            }

            // Mirror vanilla: only resync when the interaction failed. Sending an unconditional
            // ClientboundBlockUpdatePacket here made the client re-apply its prediction every tick,
            // which in turn re-sent the use packet: a per-tick feedback loop that spammed the log and
            // froze the client on physics structures.
            if (result == InteractionResult.FAIL) {
                this.player.connection.send(new ClientboundBlockUpdatePacket(level, pos));
            }
        }

        ci.cancel();
    }
}

