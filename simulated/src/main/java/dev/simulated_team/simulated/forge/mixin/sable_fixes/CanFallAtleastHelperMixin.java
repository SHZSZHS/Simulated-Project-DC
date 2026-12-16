package dev.simulated_team.simulated.forge.mixin.sable_fixes;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Keeps Sable's "can the entity fall here" probe from tearing down the server.
 *
 * <p>{@code CanFallAtleastHelper.canFallAtleastWithSubLevels} walks the colliding sub-level's local
 * (plot) block range and calls {@code Level#getBlockState} for every position, without checking that
 * the chunk is actually there. On 1.20.1 Sable keeps plot chunks in the parent {@code ServerLevel} at
 * far-away coordinates, so any position that falls outside the plot footprint of a loaded sub-level
 * (padded bounds, a plot whose chunks have not been created yet, a sub-level from another dimension)
 * reaches {@code ServerChunkCache#getChunkBlocking}, which adds a ticket for a chunk the distance
 * manager will never schedule and then throws:
 *
 * <pre>java.lang.IllegalStateException: No chunk holder after ticket has been added</pre>
 *
 * <p>That exception is fatal - it is thrown on the integrated server thread from
 * {@code ServerPlayer#tick -> Entity#move} the first time a player stands next to a physics
 * structure, which is why the world crashed as soon as a contraption was rendered/ticked.
 *
 * <p>Fix: skip the read when no chunk holder exists and degrade a throw to air. Sub-level blocks that
 * do have a holder (the normal case) are still read exactly as before.
 */
@Mixin(targets = "dev.ryanhcode.sable.mixinhelpers.CanFallAtleastHelper")
public class CanFallAtleastHelperMixin {

    /**
     * {@code level.getBlockState(block)} at the probe's inner loop because the target
     * class is a Sable (mod) class whose vanilla call site is already stored as SRG.
     */
    @WrapOperation(remap = false, 
            method = "canFallAtleastWithSubLevels",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;m_8055_(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"
            )
    )
    private static BlockState simulated$safeGetBlockState(final Level level, final BlockPos pos, final Operation<BlockState> original) {
        if (!level.hasChunkAt(pos)) {
            return Blocks.AIR.defaultBlockState();
        }

        try {
            return original.call(level, pos);
        } catch (final RuntimeException exception) {
            // A chunk that disappeared between the check and the read must not kill the world.
            return Blocks.AIR.defaultBlockState();
        }
    }
}
