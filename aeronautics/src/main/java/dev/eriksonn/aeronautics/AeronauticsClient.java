package dev.eriksonn.aeronautics;

import dev.eriksonn.aeronautics.content.blocks.hot_air.balloon.effect.ClientBalloonEffectRenderer;
import dev.eriksonn.aeronautics.content.ponder.AeroPonderPlugin;
import dev.eriksonn.aeronautics.index.AeroClickInteractions;
import dev.eriksonn.aeronautics.index.AeroPartialModels;
import dev.eriksonn.aeronautics.index.client.AeroClientRegistries;
import dev.eriksonn.aeronautics.index.client.AeroRenderTypes;
import dev.eriksonn.aeronautics.index.client.AeroSituationalMusic;
import foundry.veil.api.event.VeilRenderLevelStageEvent;
import foundry.veil.platform.VeilEventPlatform;
import net.createmod.ponder.foundation.PonderIndex;

public class AeronauticsClient {
    public static void init() {
        PonderIndex.addPlugin(new AeroPonderPlugin());

        AeroClientRegistries.init();
        AeroPartialModels.init();
        AeroSituationalMusic.init();
        AeroClickInteractions.init();

        registerEvents();
    }

    private static void registerEvents() {
        // TODO(1.20.1 port): Veil 1.0.0.296 exposes onVeilRenderTypeStageRender (Veil 4 renamed it to
        // onVeilRenderLevelStage and added a projection matrix argument).
        // Veil 1.0.0.296 hands over the projection matrix in the last-but-two argument; the model-view
        // matrix has to come from the pose stack (1.21 passed both explicitly).
        VeilEventPlatform.INSTANCE.onVeilRenderTypeStageRender((stage, levelRenderer, bufferSource, poseStack,
                                                                projectionMatrix, renderTick, deltaTracker, camera,
                                                                frustum) -> {
            ClientBalloonEffectRenderer.onRenderLevelStage(stage, poseStack.last().pose(), projectionMatrix, renderTick);
        });

        VeilEventPlatform.INSTANCE.onVeilRegisterFixedBuffers(registry -> {
            registry.registerFixedBuffer(VeilRenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES, AeroRenderTypes.levitite());
            registry.registerFixedBuffer(VeilRenderLevelStageEvent.Stage.AFTER_WEATHER, AeroRenderTypes.levititeGhosts());
        });
    }
}



