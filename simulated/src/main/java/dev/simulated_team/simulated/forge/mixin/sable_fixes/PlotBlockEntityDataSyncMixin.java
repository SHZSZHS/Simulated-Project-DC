package dev.simulated_team.simulated.forge.mixin.sable_fixes;

import dev.simulated_team.simulated.forge.plot.PlotBlockSync;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.20.1 port: a plot chunk is never a member of {@code ChunkMap#visibleChunkMap}, so
 * {@code ChunkHolder#broadcastChanges} never runs for it and the {@code ClientboundBlockEntityDataPacket} that
 * {@link net.minecraft.world.level.block.entity.BlockEntity#getUpdatePacket()} produces is dropped. Machines inside a
 * sub-level (hand cranks, motors, furnaces, ...) therefore kept their state on the server while the client showed a
 * frozen block entity. Send the block entity data ourselves, to the players tracking that sub-level.
 */
@Mixin(ServerChunkCache.class)
public abstract class PlotBlockEntityDataSyncMixin {

    @Shadow
    @Final
    private ServerLevel level;

    @Inject(method = "blockChanged", at = @At("HEAD"))
    private void simulated$syncPlotBlockEntityData(final BlockPos pos, final CallbackInfo ci) {
        PlotBlockSync.sendBlockChange(this.level, pos, false, true);
    }
}
