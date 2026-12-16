package dev.simulated_team.simulated.multiloader.tanks;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

public record CFluidType(Fluid fluid, CompoundTag data) {
    public boolean isBlank() { return this.equals(BLANK); }
    public static final CFluidType BLANK = new CFluidType(Fluids.EMPTY, null);

    public CompoundTag write() {
        final CompoundTag tag = new CompoundTag();
        final ResourceLocation id = BuiltInRegistries.FLUID.getKey(this.fluid);
        if (id != null) tag.putString("Fluid", id.toString());
        if (this.data != null && !this.data.isEmpty()) tag.put("data", this.data.copy());
        return tag;
    }

    public static CFluidType read(final CompoundTag tag) {
        final ResourceLocation id = ResourceLocation.tryParse(tag.getString("Fluid"));
        final Fluid fluid = id == null ? Fluids.EMPTY : BuiltInRegistries.FLUID.get(id);
        final CompoundTag data = tag.contains("data") ? tag.getCompound("data").copy() : null;
        return new CFluidType(fluid, data);
    }

    @Override
    public boolean equals(final Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof CFluidType other)) return false;
        return this.fluid.isSame(other.fluid)
            && (this.data == null ? other.data == null : this.data.equals(other.data));
    }

    @Override
    public int hashCode() {
        int result = System.identityHashCode(this.fluid);
        result = 31 * result + (this.data == null ? 0 : this.data.hashCode());
        return result;
    }
}
