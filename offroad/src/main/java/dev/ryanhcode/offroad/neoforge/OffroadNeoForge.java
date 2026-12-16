package dev.ryanhcode.offroad.neoforge;

import dev.ryanhcode.offroad.Offroad;
import dev.ryanhcode.offroad.data.OffroadTags;
import dev.ryanhcode.offroad.events.OffroadCommonEvents;
import dev.ryanhcode.offroad.neoforge.data.OffroadDatagen;
import dev.ryanhcode.offroad.neoforge.service.NeoForgeOffroadConfigService;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.data.event.GatherDataEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(Offroad.MOD_ID)
public class OffroadNeoForge {
    // Forge 1.20.1 supports only () or (FMLJavaModLoadingContext) @Mod constructors.
    public OffroadNeoForge(final FMLJavaModLoadingContext context) {
        final IEventBus modBus = context.getModEventBus();
        final ModContainer modContainer = context.getContainer();

        this.modBusRegistry(modBus);
        this.listenCommonEvents(MinecraftForge.EVENT_BUS);

        Offroad.init();

        NeoForgeOffroadConfigService.register(modContainer);
        net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                () -> () -> OffroadNeoForgeClient.register(modBus, modContainer));
    }

    private void listenCommonEvents(final IEventBus eventBus) {
        // TODO(1.20.1 port): NeoForge's LevelTickEvent.Post -> phased TickEvent.LevelTickEvent.
        eventBus.addListener((TickEvent.LevelTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END) {
                OffroadCommonEvents.tickLevelEvent(event.level);
            }
        });
    }

    private void modBusRegistry(final IEventBus modBus) {
        modBus.register(NeoForgeOffroadConfigService.class);

        modBus.addListener(EventPriority.HIGHEST, OffroadNeoForge::init);
        modBus.addListener(EventPriority.HIGHEST, OffroadDatagen::gatherDataHighPriority);
        modBus.addListener(EventPriority.LOWEST, OffroadDatagen::gatherData);
        modBus.addListener(OffroadDatagen::registerEvent);

        modBus.addListener((final GatherDataEvent event) -> {
            if (event.includeServer()) {
                OffroadTags.addGenerators();
            }
        });

        Offroad.getRegistrate().registerEventListeners(modBus);
    }

    private static void init(final FMLCommonSetupEvent event) {
        // 1.20.1 has no ModifyDefaultComponentsEvent, so the tire defaults are installed here.
        OffroadCommonEvents.modifyDefaultComponents();
        // TODO(1.20.1 port): advancement triggers must run after the item registry is populated.
        dev.ryanhcode.offroad.index.OffroadAdvancements.init();
        dev.ryanhcode.offroad.data.OffroadAdvancementTriggers.register();
    }
}


