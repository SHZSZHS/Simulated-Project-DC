package dev.ryanhcode.offroad.index;

import com.tterrag.registrate.util.entry.RegistryEntry;
import dev.ryanhcode.offroad.content.ponder.scenes.BoreheadBearingScenes;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.minecraft.resources.ResourceLocation;

public class OffroadPonderScenes {

    public static void register(final PonderSceneRegistrationHelper<ResourceLocation> registry) {
        // TODO(1.20.1 port): 1.21 keyed the helper on DeferredHolder; Registrate's RegistryEntry is
        // the 1.20.1 equivalent.
        final PonderSceneRegistrationHelper<RegistryEntry<?>> helper =
                registry.<RegistryEntry<?>>withKeyFunction(entry -> entry.getId());

        helper.forComponents(OffroadBlocks.BOREHEAD_BEARING_BLOCK, OffroadBlocks.ROCK_CUTTER_BLOCK)
                .addStoryBoard("borehead_bearing/intro", BoreheadBearingScenes::boreheadIntro)
                .addStoryBoard("borehead_bearing/excavating", BoreheadBearingScenes::boreheadExcavating)
                .addStoryBoard("borehead_bearing/efficiency", BoreheadBearingScenes::boreheadEfficiency);
    }
}
