package dev.simulated_team.simulated.forge;

import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.SimulatedClient;
import dev.simulated_team.simulated.forge.events.SimForgeClientEvents;
import net.createmod.catnip.config.ui.BaseConfigScreen;
import net.minecraftforge.client.ConfigScreenHandler.ConfigScreenFactory;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModContainer;

public final class SimulatedForgeClient {
    private SimulatedForgeClient() {
    }

    public static void init(final IEventBus modEventBus, final ModContainer container) {
        container.registerExtensionPoint(ConfigScreenFactory.class,
                () -> new ConfigScreenFactory((mc, parent) -> new BaseConfigScreen(parent, Simulated.MOD_ID)));

        dev.simulated_team.simulated.index.forge.SimParticleTypesImpl.registerClientProviders(modEventBus);
        MinecraftForge.EVENT_BUS.register(SimForgeClientEvents.class);
        modEventBus.register(SimForgeClientEvents.ModBusEvents.class);
        SimulatedClient.PLUNGER_LAUNCHER_RENDER_HANDLER.registerListeners(MinecraftForge.EVENT_BUS);
        SimulatedClient.init();
    }
}

