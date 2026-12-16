package dev.simulated_team.simulated.forge.mixin.sable_fixes;

import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.forge.plot.PlotBlockEntityTickerSweep;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.BooleanSupplier;

/**
 * Runs {@link PlotBlockEntityTickerSweep} at the very end of the server tick.
 *
 * <p>The sweep used to run from {@code TickEvent.ServerTickEvent}, but that means ticking
 * block entities while Forge is iterating the listener list of the event bus. Several
 * machines register listeners lazily while ticking (constraints, physics callbacks), which
 * made the bus throw {@code ConcurrentModificationException} in the middle of the tick.
 * Hooking the tail of {@code MinecraftServer#tickServer} keeps the sweep outside every
 * event dispatch while still running once per tick after the world has ticked.</p>
 */
@Mixin(MinecraftServer.class)
public abstract class ServerTickSweepMixin {
    @Inject(method = "tickServer", at = @At("RETURN"))
    private void simulated$sweepPlotBlockEntities(final BooleanSupplier hasTimeLeft, final CallbackInfo ci) {
        final MinecraftServer server = (MinecraftServer) (Object) this;

        for (final ServerLevel level : server.getAllLevels()) {
            try {
                PlotBlockEntityTickerSweep.tick(level);
            } catch (final Throwable throwable) {
                Simulated.LOGGER.error("Failed to tick the sub-level block entities of {}", level.dimension().location(), throwable);
            }
        }
    }
}

