package dev.simulated_team.simulated.forge.service;

import dev.simulated_team.simulated.service.SimAssemblyService;
import net.minecraft.world.level.block.state.BlockState;

public class ForgeSimAssemblyService implements SimAssemblyService {

	@Override
	public boolean canStickTo(final BlockState stateA, final BlockState stateB) {
		return stateA.canStickTo(stateB);
	}

}
