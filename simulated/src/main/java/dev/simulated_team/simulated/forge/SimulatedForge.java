package dev.simulated_team.simulated.forge;

import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.index.SimBlocks;
import dev.simulated_team.simulated.index.forge.ForgeSimStats;
import dev.simulated_team.simulated.index.forge.SimForgeRecipeTypes;
import dev.simulated_team.simulated.index.forge.SimParticleTypesImpl;
import dev.simulated_team.simulated.forge.events.SimForgeCommonEvents;
import dev.simulated_team.simulated.forge.service.ForgeSimConfigService;
import dev.simulated_team.simulated.forge.service.ForgeSimEntityDataSerialization;
import dev.simulated_team.simulated.forge.service.compat.ForgeSimPeripheralService;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.registries.DeferredRegister;

@Mod(Simulated.MOD_ID)
public final class SimulatedForge {
    public static final CreativeModeTab TAB = CreativeModeTab.builder()
            .title(Component.translatable("itemGroup." + Simulated.MOD_ID + ".group"))
            .icon(() -> new ItemStack(SimBlocks.PHYSICS_ASSEMBLER.get()))
            .build();

    // Forge 1.20.1 supports exactly two @Mod constructor shapes: () or (FMLJavaModLoadingContext).
    // The context also exposes the mod event bus and this mod's container.
    public SimulatedForge(final FMLJavaModLoadingContext context) {
        final IEventBus modEventBus = context.getModEventBus();
        final ModContainer modContainer = context.getContainer();

        // deferred register tab
        final DeferredRegister<CreativeModeTab> tabRegister = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Simulated.MOD_ID);
        tabRegister.register("main_tab", () -> TAB);
        tabRegister.register(modEventBus);

        MinecraftForge.EVENT_BUS.register(SimForgeCommonEvents.class);
        modEventBus.register(SimForgeCommonEvents.ModBusEvents.class);

        SimParticleTypesImpl.register(modEventBus);
        SimForgeRecipeTypes.register(modEventBus);

        ForgeSimEntityDataSerialization.register(modEventBus);
        Simulated.getRegistrate().registerEventListeners(modEventBus);

        ForgeSimStats.register(modEventBus);

        if (ModList.get().isLoaded("computercraft")) {
            modEventBus.register(ForgeSimPeripheralService.class);
        }

        Simulated.init(); // registers every payload through SimPacketManager -> SimNetwork
        ForgeSimConfigService.register(ModLoadingContext.get(), modContainer);

        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> SimulatedForgeClient.init(modEventBus, modContainer));
    }
}


