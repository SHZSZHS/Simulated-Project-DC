package dev.eriksonn.aeronautics.neoforge;

import dev.eriksonn.aeronautics.Aeronautics;
import dev.eriksonn.aeronautics.AeronauticsClient;
import dev.eriksonn.aeronautics.index.client.AeroRenderTypes;
import dev.eriksonn.aeronautics.neoforge.events.AeroNeoForgeClientEvents;
import net.createmod.catnip.config.ui.BaseConfigScreen;
import net.minecraftforge.client.ConfigScreenHandler.ConfigScreenFactory;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/**
 * Client-only half of the Forge entry point.
 *
 * <p>1.21 NeoForge used a second {@code @Mod(dist = Dist.CLIENT)} class; Forge 1.20.1 only allows
 * one mod class per mod, so this is invoked from {@link AeronauticsNeoForge} through
 * {@code DistExecutor}.
 */
public final class AeronauticsNeoForgeClient {

	private AeronauticsNeoForgeClient() {
	}

	public static void register(final IEventBus modBus, final ModContainer container) {
		// RegisterParticleProvidersEvent is client-only; installing it from the common constructor
		// pulls ParticleEngine into the dedicated server (RuntimeDistCleaner rejects it). This method
		// already runs only on the client, so it is the right place to install it.
		dev.eriksonn.aeronautics.neoforge.index.AeroParticleTypesNeoForge.registerClientProviders(modBus);

		// Anything listening for FMLClientSetupEvent has to be registered before that event fires.
		// Registering it from inside an FMLClientSetupEvent listener (the earlier port) meant the
		// event had already been dispatched, so the handler never ran.
		MinecraftForge.EVENT_BUS.register(AeroNeoForgeClientEvents.class);

		// Veil 1.0.0.296 ships a proper Forge mod-bus event for block layers. Going through
		// VeilEventPlatform instead throws IllegalArgumentException, because its internal listener is
		// typed as the event *interface* rather than the Forge event class.
		//
		// 1.21 sets the block's ChunkRenderTypeSet to {solid, levitite, levititeGhosts}; Forge 1.20.1
		// only has a single render layer per block, so the extra passes are added through this event
		// instead (registering all three with ItemBlockRenderTypes would just keep the last one).
		modBus.addListener((foundry.veil.forge.event.ForgeVeilRegisterBlockLayerEvent event) -> {
			event.registerBlockLayer(AeroRenderTypes.levitite());
			event.registerBlockLayer(AeroRenderTypes.levititeGhosts());
		});

		// Partial models have to exist before ModelEvent.RegisterAdditional: Flywheel only registers the
		// partials that are already in its registry when that event fires, and a partial created later
		// keeps a null baked model (PartialModelEventHandler), which crashes
		// CachedBuffers.partial(...). This class only touches Flywheel's PartialModel + ResourceLocation,
		// so it is safe to initialise from the constructor (unlike AeronauticsClient, see below).
		dev.eriksonn.aeronautics.index.AeroPartialModels.init();

		// Deferred on purpose: this part reaches into client classes that must not be loaded from the
		// mod constructor (loading AbstractClientPlayer there ran before Flywheel's mixin config was
		// prepared and broke startup).
		modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() -> init(container)));
	}

	public static void init(final ModContainer container) {
		// NeoForge used IConfigScreenFactory; Forge 1.20.1 exposes the same thing through
		// ConfigScreenHandler.ConfigScreenFactory as a ModContainer extension point.
		container.registerExtensionPoint(ConfigScreenFactory.class,
				() -> new ConfigScreenFactory((mc, parent) -> new BaseConfigScreen(parent, Aeronautics.MOD_ID)));

		AeronauticsClient.init();
	}
}
