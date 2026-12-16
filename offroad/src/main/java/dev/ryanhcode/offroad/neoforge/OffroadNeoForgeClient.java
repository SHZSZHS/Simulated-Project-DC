package dev.ryanhcode.offroad.neoforge;

import dev.ryanhcode.offroad.Offroad;
import dev.ryanhcode.offroad.OffroadClient;
import net.createmod.catnip.config.ui.BaseConfigScreen;
import net.minecraftforge.client.ConfigScreenHandler.ConfigScreenFactory;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModContainer;

/**
 * Client-only half of the Forge entry point (1.21 used a second {@code @Mod(dist = CLIENT)} class).
 */
public final class OffroadNeoForgeClient {

	private OffroadNeoForgeClient() {
	}

	public static void register(final IEventBus modBus, final ModContainer container) {
		// Runs at mod construction time, exactly like 1.21's client-only @Mod constructor. This has to
		// happen before ModelEvent.RegisterAdditional: Flywheel only registers additional models that
		// already exist at that point, and a partial created afterwards keeps a null baked model
		// (see PartialModelEventHandler), which used to crash the rock cutting wheel renderer.
		init(modBus, container);
	}

	public static void init(final IEventBus modBus, final ModContainer container) {
		listenClientEvents(modBus);
		container.registerExtensionPoint(ConfigScreenFactory.class,
				() -> new ConfigScreenFactory((mc, parent) -> new BaseConfigScreen(parent, Offroad.MOD_ID)));

		OffroadClient.init();
	}

	private static void listenClientEvents(final IEventBus modBus) {
	}
}


