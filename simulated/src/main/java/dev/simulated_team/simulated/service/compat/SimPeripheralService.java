package dev.simulated_team.simulated.service.compat;

import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.function.Supplier;

/**
 * Optional peripheral abstraction kept free of ComputerCraft classes in the
 * core 1.20.1 Forge compile. A ComputerCraft-specific implementation can be
 * supplied by an optional compatibility source set later.
 */
public interface SimPeripheralService {
    <T extends BlockEntity> void addPeripheral(Supplier<BlockEntityType<T>> typeSupplier, CapabilityGetter<T, ?> getter);

    <T extends BlockEntity> void addWired(Supplier<BlockEntityType<T>> typeSupplier, CapabilityGetter<T, ?> getter);

    @FunctionalInterface
    interface CapabilityGetter<T extends BlockEntity, V> {
        V get(T blockEntity, net.minecraft.core.Direction direction);
    }

    @FunctionalInterface
    interface SimpleCapabilityGetter<T extends BlockEntity, V> extends CapabilityGetter<T, V> {
        V get(T blockEntity);

        @Override
        default V get(T blockEntity, net.minecraft.core.Direction direction) {
            return this.get(blockEntity);
        }
    }
}
