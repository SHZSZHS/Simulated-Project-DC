package dev.simulated_team.simulated.forge.service.compat;

import dev.simulated_team.simulated.service.compat.SimPeripheralService;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.function.Supplier;

/**
 * Optional ComputerCraft capability bridge.
 * This Forge port deliberately keeps it a no-op when ComputerCraft is not on
 * the compile classpath; the dedicated CC implementation is optional.
 */
public class ForgeSimPeripheralService implements SimPeripheralService {
    @Override
    public <T extends BlockEntity> void addPeripheral(final Supplier<BlockEntityType<T>> typeSupplier, final SimPeripheralService.CapabilityGetter<T, ?> getter) {
    }

    @Override
    public <T extends BlockEntity> void addWired(final Supplier<BlockEntityType<T>> typeSupplier, final SimPeripheralService.CapabilityGetter<T, ?> getter) {
    }
}
