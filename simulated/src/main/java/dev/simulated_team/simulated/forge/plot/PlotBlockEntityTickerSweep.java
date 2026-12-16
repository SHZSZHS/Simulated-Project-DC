package dev.simulated_team.simulated.forge.plot;

import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.plot.LevelPlot;
import dev.ryanhcode.sable.sublevel.plot.PlotChunkHolder;
import dev.simulated_team.simulated.Simulated;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.TickingBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

import java.lang.reflect.Field;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

/**
 * Drives the block entities that live inside a Sable plot chunk.
 *
 * <p>1.20.1 ticks every entry of {@code Level#blockEntityTickers} through
 * {@link TickingBlockEntity#tick()}. Several performance mods redirect that call and
 * drop it when the block entity looks far away (for example "No Wheel" replaces the
 * call with a distance check, and Lithium parks block entities in a sleeping state).
 * Plot chunks sit at the far corners of the level coordinate space, so every one of
 * those heuristics classifies them as far away and the block entities never actually
 * run: smelting, kinetic networks, magnet pairing, docking release and the physics
 * assembler alignment all stall while plain block interaction keeps working.</p>
 *
 * <p>This sweep therefore owns the ticking of plot chunks: it ticks those block
 * entities itself and afterwards drops the vanilla ticker for the same position so the
 * vanilla path (and every optimisation wrapping it) cannot tick them a second time.</p>
 */
public final class PlotBlockEntityTickerSweep {
    private static final List<Field> TICKER_LISTS = new ArrayList<>();
    private static boolean reportedFailure;

    static {
        for (final Field field : Level.class.getDeclaredFields()) {
            if (!List.class.isAssignableFrom(field.getType())) {
                continue;
            }
            final Type generic = field.getGenericType();
            if (!(generic instanceof final ParameterizedType parameterized) || parameterized.getActualTypeArguments().length != 1) {
                continue;
            }
            if (!parameterized.getActualTypeArguments()[0].getTypeName().endsWith("TickingBlockEntity")) {
                continue;
            }
            try {
                field.setAccessible(true);
                TICKER_LISTS.add(field);
            } catch (final RuntimeException ignored) {
                // not critical, the sweep simply cannot drop the duplicate tickers
            }
        }
    }

    private PlotBlockEntityTickerSweep() {
    }

    public static void tick(final ServerLevel level) {
        final SubLevelContainer container = SubLevelContainer.getContainer(level);
        if (container == null) {
            return;
        }

        final LongOpenHashSet ticked = new LongOpenHashSet();
        int subLevelCount = 0;
        int chunkCount = 0;
        int blockEntityCount = 0;

        for (final SubLevel subLevel : container.getAllSubLevels()) {
            if (!(subLevel instanceof final ServerSubLevel serverSubLevel)) {
                continue;
            }

            // A removed sub-level can linger in the container's list for a while; its plot is being
            // torn down and ticking it would either resurrect or double-tick its block entities.
            if (serverSubLevel.isRemoved()) {
                continue;
            }

            final LevelPlot plot = subLevel.getPlot();
            if (plot == null) {
                continue;
            }

            subLevelCount++;

            for (final PlotChunkHolder holder : plot.getLoadedChunks()) {
                final LevelChunk chunk = holder.getChunk();
                if (chunk == null) {
                    continue;
                }
                chunkCount++;
                // Snapshot: ticking a block entity may add or remove block entities in the very same
                // chunk (Create moves kinetic ones around, contraption pieces get swapped), which must
                // not modify the map we are iterating.
                for (final BlockEntity blockEntity : new ArrayList<>(chunk.getBlockEntities().values())) {
                    if (blockEntity.isRemoved()) {
                        continue;
                    }
                    blockEntityCount++;
                    final BlockPos pos = blockEntity.getBlockPos();
                    if (tickBlockEntity(level, pos, blockEntity)) {
                        ticked.add(pos.asLong());
                    }
                }
            }
        }

        if (ticked.isEmpty()) {
            return;
        }

        dropVanillaTickers(level, ticked);
    }

    private static int dropVanillaTickers(final ServerLevel level, final LongOpenHashSet positions) {
        int dropped = 0;

        for (final Field field : TICKER_LISTS) {
            final List<?> tickers;
            try {
                tickers = (List<?>) field.get(level);
            } catch (final IllegalAccessException | RuntimeException exception) {
                if (!reportedFailure) {
                    reportedFailure = true;
                    Simulated.LOGGER.warn("Unable to read the vanilla block entity ticker list, sub-level block entities may tick twice", exception);
                }
                continue;
            }

            if (tickers == null) {
                continue;
            }

            try {
                @SuppressWarnings("unchecked")
                final List<TickingBlockEntity> mutable = (List<TickingBlockEntity>) tickers;
                final int before = mutable.size();
                mutable.removeIf(ticker -> ticker != null && positions.contains(ticker.getPos().asLong()));
                dropped += before - mutable.size();
            } catch (final RuntimeException exception) {
                if (!reportedFailure) {
                    reportedFailure = true;
                    Simulated.LOGGER.warn("Unable to prune the vanilla block entity ticker list, sub-level block entities may tick twice", exception);
                }
            }
        }

        return dropped;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static boolean tickBlockEntity(final ServerLevel level, final BlockPos pos, final BlockEntity blockEntity) {
        final BlockState state = level.getBlockState(pos);
        if (state.isAir() || !(state.getBlock() instanceof final EntityBlock entityBlock)) {
            return false;
        }

        final BlockEntityTicker ticker = entityBlock.getTicker(level, state, (BlockEntityType) blockEntity.getType());
        if (ticker == null) {
            return false;
        }

        ticker.tick(level, pos, state, blockEntity);
        return true;
    }
}



