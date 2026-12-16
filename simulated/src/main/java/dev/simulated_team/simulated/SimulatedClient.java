package dev.simulated_team.simulated;

import dev.simulated_team.simulated.client.BlockPropertiesTooltip;
import dev.simulated_team.simulated.content.blocks.steering_wheel.SteeringWheelRenderer;
import dev.simulated_team.simulated.content.items.merging_glue.MergingGlueItemHandler;
import dev.simulated_team.simulated.content.items.plunger_launcher.PlungerLauncherItemRenderer;
import dev.simulated_team.simulated.content.physics_staff.PhysicsStaffClientHandler;
import dev.simulated_team.simulated.events.SimulatedCommonClientEvents;
import dev.simulated_team.simulated.index.SimPartialModels;
import dev.simulated_team.simulated.index.SimRenderTypes;
import dev.simulated_team.simulated.index.SimResourceManagers;
import dev.simulated_team.simulated.index.ponder.SimPonderPlugin;
import foundry.veil.api.event.VeilRenderLevelStageEvent;
import foundry.veil.platform.VeilEventPlatform;
import net.createmod.catnip.render.SuperByteBufferCache;
import net.createmod.ponder.foundation.PonderIndex;

public class SimulatedClient {

    public static final PhysicsStaffClientHandler PHYSICS_STAFF_CLIENT_HANDLER = new PhysicsStaffClientHandler();
    public static PlungerLauncherItemRenderer.RenderHandler PLUNGER_LAUNCHER_RENDER_HANDLER = new PlungerLauncherItemRenderer.RenderHandler();
	public static final MergingGlueItemHandler MERGING_GLUE_ITEM_HANDLER = new MergingGlueItemHandler();

    public static void init() {
        // Client-only Create wrench menu blacklist (moved out of SimBlocks.register for dist safety).
        com.simibubi.create.content.contraptions.wrench.RadialWrenchMenu.registerBlacklistedBlock(
                dev.simulated_team.simulated.index.SimBlocks.SWIVEL_BEARING.getId());
        com.simibubi.create.content.contraptions.wrench.RadialWrenchMenu.registerBlacklistedBlock(
                dev.simulated_team.simulated.index.SimBlocks.SWIVEL_BEARING_LINK_BLOCK.getId());
        com.simibubi.create.content.contraptions.wrench.RadialWrenchMenu.registerBlacklistedBlock(
                dev.simulated_team.simulated.index.SimBlocks.PAIRED_DOCKING_CONNECTOR.getId());

        SimPartialModels.init();
        BlockPropertiesTooltip.init();
        SimResourceManagers.init();

        PonderIndex.addPlugin(new SimPonderPlugin());
        VeilEventPlatform.INSTANCE.onVeilRegisterFixedBuffers(registry -> {
            registry.registerFixedBuffer(VeilRenderLevelStageEvent.Stage.AFTER_PARTICLES, SimRenderTypes.laser());
            registry.registerFixedBuffer(VeilRenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS, SimRenderTypes.lens());
            // Laser beams are now drawn from the world stage pass (SimulatedCommonClientEvents), which
            // runs at AFTER_TRANSLUCENT_BLOCKS; both laser variants must be batched there or the geometry
            // would fall into the un-batched immediate buffer and never be flushed.
            registry.registerFixedBuffer(VeilRenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS, SimRenderTypes.laser());
            registry.registerFixedBuffer(VeilRenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS, SimRenderTypes.laser(true));
            registry.registerFixedBuffer(VeilRenderLevelStageEvent.Stage.AFTER_LEVEL, SimRenderTypes.staffOverlay());
        });

        VeilEventPlatform.INSTANCE.onVeilRenderTypeStageRender(SimulatedCommonClientEvents::onRenderLevelStage);

        SuperByteBufferCache.getInstance().registerCompartment(SteeringWheelRenderer.STEERING_WHEEL);
    }
}
