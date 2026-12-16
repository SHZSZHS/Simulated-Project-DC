package dev.simulated_team.simulated.multiloader.tanks.forge;

import dev.simulated_team.simulated.multiloader.tanks.CFluidType;
import dev.simulated_team.simulated.multiloader.tanks.SingleTank;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import org.jetbrains.annotations.NotNull;

public class SingleTankWrapper extends FluidTank {
    private final SingleTank tank;

    public SingleTankWrapper(final SingleTank tank) {
        super((int) tank.capacity);
        this.tank = tank;
    }

    public static FluidStack fromCType(final CFluidType type, final int amount) {
        if (type.isBlank()) return FluidStack.EMPTY;
        return type.data() == null
            ? new FluidStack(type.fluid(), amount)
            : new FluidStack(type.fluid(), amount, type.data().copy());
    }

    public static CFluidType toCType(final FluidStack stack) {
        final CompoundTag tag = stack.getTag();
        return new CFluidType(stack.getFluid(), tag == null ? null : tag.copy());
    }

    @Override
    public int fill(final FluidStack resource, final FluidAction action) {
        return (int) this.tank.insert(toCType(resource), resource.getAmount(), action.simulate());
    }

    @Override
    public @NotNull FluidStack drain(final int maxDrain, final FluidAction action) {
        return fromCType(this.tank.type, (int) this.tank.extract(this.tank.type, maxDrain, action.simulate()));
    }

    @Override
    public @NotNull FluidStack getFluid() {
        return fromCType(this.tank.type, (int) this.tank.amount);
    }
}
