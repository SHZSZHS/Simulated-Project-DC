package dev.simulated_team.simulated.forge.events;


import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.command.SimCommand;
import dev.simulated_team.simulated.content.end_sea.EndSeaPhysicsData;
import foundry.veil.api.network.VeilPacketManager;
import dev.simulated_team.simulated.data.advancements.SimAdvancementTriggers;
import dev.simulated_team.simulated.data.advancements.SimAdvancements;
import dev.simulated_team.simulated.data.forge.SimProcessingRecipeGen;
import dev.simulated_team.simulated.events.SimulatedCommonClientEvents;
import dev.simulated_team.simulated.events.SimulatedCommonEvents;
import dev.simulated_team.simulated.index.SimArmInteractions;
import dev.simulated_team.simulated.index.SimSoundEvents;
import dev.simulated_team.simulated.index.SimTags;
import dev.simulated_team.simulated.index.forge.ForgeSimStats;
import dev.simulated_team.simulated.multiloader.energy.SingleBattery;
import dev.simulated_team.simulated.multiloader.energy.SingleBatteryWrapper;
import dev.simulated_team.simulated.multiloader.inventory.AbstractContainer;
import dev.simulated_team.simulated.multiloader.inventory.forge.ContainerWrapper;
import dev.simulated_team.simulated.multiloader.tanks.SingleTank;
import dev.simulated_team.simulated.multiloader.tanks.forge.SingleTankWrapper;
import dev.simulated_team.simulated.forge.service.ForgeSimConfigService;
import dev.simulated_team.simulated.forge.service.ForgeSimInventoryService;
import com.simibubi.create.AllItems;
import dev.ryanhcode.sable.index.SableAttributes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.createmod.catnip.config.ConfigBase;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.data.event.GatherDataEvent;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;

import java.util.concurrent.CompletableFuture;

@Mod.EventBusSubscriber(modid = Simulated.MOD_ID)
public class SimForgeCommonEvents {

	@SubscribeEvent
	public static void loadChunk(final ChunkEvent.Load event) {
		SimulatedCommonEvents.onChunkLoad(event.getLevel(), event.getChunk(), event.isNewChunk());
	}

	@SubscribeEvent
	public static void playerLoggedIn(final PlayerEvent.PlayerLoggedInEvent event) {
		final Player player = event.getEntity();
		SimulatedCommonEvents.onPlayerLoggedIn(player);
	}

	@SubscribeEvent
	public static void registerCommands(final RegisterCommandsEvent event) {
		SimCommand.register(event.getDispatcher(), event.getBuildContext());
	}

	@SubscribeEvent
	public static void serverStopped(final ServerStoppedEvent event) {
		SimulatedCommonEvents.onServerStopped(event.getServer());
	}

	@SubscribeEvent
	public static void postServerTick(final TickEvent.ServerTickEvent event) {
		if (event.phase != TickEvent.Phase.END) {
			return;
		}
		final MinecraftServer server = event.getServer();
		for (final ServerLevel level : server.getAllLevels()) {
			SimulatedCommonEvents.onServerTickEnd(level);
		}
	}

	@SubscribeEvent
	public static void syncDataPack(final OnDatapackSyncEvent event) {
		EndSeaPhysicsData.syncDataPacket(packet -> event.getPlayers().forEach(player -> VeilPacketManager.player(player).sendPacket(packet)));
	}

	@SubscribeEvent
	public static void addReloadListeners(final AddReloadListenerEvent event) {
		event.addListener(EndSeaPhysicsData.ReloadListener.INSTANCE);
	}


	@SubscribeEvent
	public static void modifyItemAttributes(final ItemAttributeModifierEvent event) {
		if (event.getSlotType() != EquipmentSlot.MAINHAND) {
			return;
		}

		final ItemStack stack = event.getItemStack();
		final ResourceLocation basePunchStrengthId = Simulated.path("base_punch_strength");
		final ResourceLocation basePunchCooldownId = Simulated.path("base_punch_cooldown");

		if (stack.is(AllItems.EXTENDO_GRIP.get())) {
			event.addModifier(SableAttributes.PUNCH_STRENGTH,
				new AttributeModifier(basePunchStrengthId.toString(), 10.0D, AttributeModifier.Operation.MULTIPLY_TOTAL));
			event.addModifier(SableAttributes.PUNCH_COOLDOWN,
				new AttributeModifier(basePunchCooldownId.toString(), 0.5D, AttributeModifier.Operation.ADDITION));
		} else if (stack.is(AllItems.CARDBOARD_SWORD.get())) {
			event.addModifier(SableAttributes.PUNCH_STRENGTH,
				new AttributeModifier(basePunchStrengthId.toString(), 2.0D, AttributeModifier.Operation.MULTIPLY_TOTAL));
		}
	}

	@SubscribeEvent
	public static void rightClickBlock(final PlayerInteractEvent.RightClickBlock event) {
		final InteractionResult result = SimulatedCommonEvents.rightClickBlock(event.getLevel(), event.getPos(), event.getEntity(), event.getItemStack());
		if (result != null) {
			event.setCancellationResult(result);
			event.setCanceled(true);
		}
	}

	@SubscribeEvent
	public static void onLivingEntityUseItem(final PlayerInteractEvent.RightClickItem event) {
		final LivingEntity entity = event.getEntity();
		if (entity instanceof final Player player && player.isLocalPlayer()) {
			SimulatedCommonClientEvents.useItemOnAirEvent(entity.level(), player, event.getItemStack(), event.getHand());
		}
	}


	/**
	 * 1.20.1: block entity capabilities are attached through {@link AttachCapabilitiesEvent} instead of the
	 * 1.21 {@code RegisterCapabilitiesEvent#registerBlockEntity(capability, type, provider)} API.
	 */
	@SubscribeEvent
	public static void attachBlockEntityCapabilities(final AttachCapabilitiesEvent<BlockEntity> event) {
		final BlockEntity be = event.getObject();

		for (final ForgeSimInventoryService.InventoryGetterHolder<? extends BlockEntity> getter : ForgeSimInventoryService.inventoryGetters) {
			if (!getter.type().equals(be.getType())) {
				continue;
			}

			final ResourceLocation key = Simulated.path("inventory");
			if (event.getCapabilities().containsKey(key)) {
				break;
			}

			event.addCapability(key, new ICapabilityProvider() {
				@Override
				public <T> LazyOptional<T> getCapability(final Capability<T> capability, final Direction side) {
					if (capability != ForgeCapabilities.ITEM_HANDLER) {
						return LazyOptional.empty();
					}

					final AbstractContainer container = getter.castBlockEntityAndGetInv(be, side);
					if (container == null) {
						return LazyOptional.empty();
					}

					return LazyOptional.of(() -> new ContainerWrapper<>(container)).cast();
				}
			});
			break;
		}

		for (final ForgeSimInventoryService.TankGetterHolder<? extends BlockEntity> getter : ForgeSimInventoryService.fluidTankGetters) {
			if (!getter.type().equals(be.getType())) {
				continue;
			}

			final ResourceLocation key = Simulated.path("fluid_tank");
			if (event.getCapabilities().containsKey(key)) {
				break;
			}

			event.addCapability(key, new ICapabilityProvider() {
				@Override
				public <T> LazyOptional<T> getCapability(final Capability<T> capability, final Direction side) {
					if (capability != ForgeCapabilities.FLUID_HANDLER) {
						return LazyOptional.empty();
					}

					final SingleTank container = getter.castBlockEntityAndGetInv(be, side);
					if (container == null) {
						return LazyOptional.empty();
					}

					return LazyOptional.of(() -> new SingleTankWrapper(container)).cast();
				}
			});
			break;
		}

		for (final ForgeSimInventoryService.EnergyGetterHolder<? extends BlockEntity> getter : ForgeSimInventoryService.energyGetters) {
			if (!getter.type().equals(be.getType())) {
				continue;
			}

			final ResourceLocation key = Simulated.path("energy");
			if (event.getCapabilities().containsKey(key)) {
				break;
			}

			event.addCapability(key, new ICapabilityProvider() {
				@Override
				public <T> LazyOptional<T> getCapability(final Capability<T> capability, final Direction side) {
					if (capability != ForgeCapabilities.ENERGY) {
						return LazyOptional.empty();
					}

					final SingleBattery battery = getter.castBlockEntityAndGetInv(be, side);
					if (battery == null) {
						return LazyOptional.empty();
					}

					return LazyOptional.of(() -> new SingleBatteryWrapper(battery)).cast();
				}
			});
			break;
		}
	}

	@Mod.EventBusSubscriber(modid = Simulated.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
	public static class ModBusEvents {


		@SubscribeEvent
		public static void commonSetup(final FMLCommonSetupEvent event) {
			SimArmInteractions.init();

			// 1.20.1: criterion triggers are not a forge registry, they are registered directly on CriteriaTriggers
			SimAdvancements.register();
			SimAdvancementTriggers.register();
		}

		@SubscribeEvent(priority = EventPriority.HIGHEST)
		public static void gatherDataHighPriority(final GatherDataEvent event) {
			if (event.getModContainer().getModId().equals(Simulated.MOD_ID))
				SimTags.addGenerators();
		}

		@SubscribeEvent
		public static void gatherData(final GatherDataEvent event) {
			final DataGenerator generator = event.getGenerator();

			final PackOutput output = generator.getPackOutput();
			final CompletableFuture<HolderLookup.Provider> lookupProvider = event.getLookupProvider();

			if (event.includeClient()) {
				generator.addProvider(true, SimSoundEvents.REGISTRY.getProvider(output));
			}

			generator.addProvider(event.includeServer(), new SimAdvancements(output, lookupProvider));
			generator.addProvider(event.includeServer(), SimProcessingRecipeGen.registerAll(output, lookupProvider));
		}

		@SubscribeEvent
		public static void loadConfig(final ModConfigEvent.Loading event) {
			for (final ConfigBase config : ForgeSimConfigService.CONFIGS.values()) {
				if (config.specification == event.getConfig().getSpec()) {
					config.onLoad();
				}
			}

		}

		@SubscribeEvent
		public static void reloadConfig(final ModConfigEvent.Reloading event) {
			for (final ConfigBase config : ForgeSimConfigService.CONFIGS.values()) {
				if (config.specification == event.getConfig().getSpec()) {
					config.onReload();
				}
			}

		}

		@SubscribeEvent
		public static void postRegister(final FMLLoadCompleteEvent event) {
			ForgeSimStats.bootstrap();
		}
	}

}




