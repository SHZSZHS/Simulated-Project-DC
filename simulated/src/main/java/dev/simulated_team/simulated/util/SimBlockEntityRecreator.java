package dev.simulated_team.simulated.util;

import dev.simulated_team.simulated.Simulated;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Resolves block entities that a Sable sub-level may have lost.
 *
 * <p>When a structure is assembled into a sub-level the plot chunk can end up holding the block
 * state without its block entity (the assembly path copies the state with {@code isMoving = true}
 * and only re-creates the entity when the source had one). Anything that then calls
 * {@code level.getBlockEntity(pos)} gets {@code null}, which used to crash the server thread on the
 * first right click (and disconnects the player).
 */
public final class SimBlockEntityRecreator {

    private SimBlockEntityRecreator() {
    }

    /**
     * Returns the block entity at {@code pos}, creating and registering it when it is missing and
     * the block supports one. Returns {@code null} when no block entity exists or can be created.
     */
    @Nullable
    public static BlockEntity getOrCreate(final Level level, final BlockPos pos, final Class<? extends BlockEntity> type) {
        final BlockEntity existing = level.getBlockEntity(pos);
        if (type.isInstance(existing)) {
            return existing;
        }

        final BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof final EntityBlock entityBlock)) {
            return null;
        }

        final BlockEntity created = entityBlock.newBlockEntity(pos, state);
        if (created == null || !type.isInstance(created)) {
            return null;
        }

        if (!level.isClientSide) {
            level.setBlockEntity(created);
            Simulated.LOGGER.debug("[SIM-BE] recreated {} at {}", type.getSimpleName(), pos);
        }

        return created;
    }
}
