package dev.simulated_team.simulated.forge.mixin.sable_fixes;

import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import dev.ryanhcode.sable.Sable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Rebuilds kinetic connections for transmission blocks after Sable moves them into a sub-level.
 *
 * <p>Sable only revives {@code GeneratingKineticBlockEntity} instances after a bulk move
 * ({@code kinetic_refresh.KineticBlockMixin}). Clutches, gearboxes, split shafts and shafts keep
 * {@code speed == 0} with no source, so an assembled contraption shows a stopped (or dead) kinetic
 * network until something forces a re-initialisation.
 *
 * <p>This runs on the same hook ({@code updateIndirectNeighbourShapes}, called for the moved blocks)
 * and re-initialises every kinetic block that still has no source and no speed.
 */
@Mixin(KineticBlock.class)
public abstract class SubLevelKineticRefreshMixin {

    @Inject(method = {"updateIndirectNeighbourShapes", "m_7742_"}, at = @At("TAIL"))
    private void simulated$reactivateMovedKinetics(final BlockState state, final LevelAccessor levelAccessor,
                                                   final BlockPos pos, final int flags, final int recursionLeft,
                                                   final CallbackInfo ci) {
        if (!(levelAccessor instanceof final Level level) || level.isClientSide()) {
            return;
        }
        if (Sable.HELPER.getContaining(level, pos) == null) {
            return;
        }

        final BlockEntity blockEntity = level.getBlockEntity(pos);
        if (!(blockEntity instanceof final KineticBlockEntity kinetic) || kinetic instanceof GeneratingKineticBlockEntity) {
            return;
        }
        if (kinetic.hasSource() || kinetic.getSpeed() != 0.0f) {
            return;
        }

        kinetic.detachKinetics();
        kinetic.removeSource();
        kinetic.initialize();
    }
}
