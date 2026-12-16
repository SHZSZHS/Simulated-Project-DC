package dev.simulated_team.simulated.forge.service;

import dev.simulated_team.simulated.service.SimPlatformService;
import net.minecraftforge.fml.ModList;

public class ForgeSimPlatformService implements SimPlatformService {

	@Override
	public boolean isLoaded(final String modId) {
		return ModList.get().isLoaded(modId);
	}
}
