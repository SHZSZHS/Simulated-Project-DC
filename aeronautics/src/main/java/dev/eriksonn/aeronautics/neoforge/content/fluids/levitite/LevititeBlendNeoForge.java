package dev.eriksonn.aeronautics.neoforge.content.fluids.levitite;

import dev.eriksonn.aeronautics.api.levitite_blend_crystallization.LevititeBlendDummyInterface;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraftforge.fluids.ForgeFlowingFluid;

/**
 * Source fluid for the levitite blend.
 *
 * <p>1.21 NeoForge renamed Forge's {@code ForgeFlowingFluid} to {@code BaseFlowingFluid}; on
 * 1.20.1 the Forge class still carries the source/flowing wiring, so this only overrides the
 * source state behaviour.
 */
public class LevititeBlendNeoForge extends ForgeFlowingFluid implements LevititeBlendDummyInterface {
	public LevititeBlendNeoForge(final Properties properties) {
		super(properties);
	}

	@Override
	public void tick(final Level level, final BlockPos pos, final FluidState state) {
		super.tick(level, pos, state);
		LevititeBlendDummyInterface.super.levititeBlendTick(level, pos, state);
	}

	@Override
	public boolean isSource(final FluidState fluidState) {
		return true;
	}

	@Override
	public int getAmount(final FluidState fluidState) {
		return 8;
	}
}
