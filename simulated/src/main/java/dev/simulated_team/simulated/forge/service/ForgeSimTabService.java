package dev.simulated_team.simulated.forge.service;

import dev.simulated_team.simulated.forge.SimulatedForge;
import dev.simulated_team.simulated.service.SimTabService;
import net.minecraft.world.item.CreativeModeTab;

public class ForgeSimTabService implements SimTabService {

	@Override
	public CreativeModeTab getCreativeTab() {
		return SimulatedForge.TAB;
	}
}
