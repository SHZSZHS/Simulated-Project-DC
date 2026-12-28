package dev.simulated_team.simulated.forge.mixin.veil_fixes;

import foundry.veil.impl.resource.VeilResourceManagerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.ArrayList;
import java.util.List;

/** Adapted from AV150 dc-veil-compat (CC0-1.0). KubeJS may reorder the pack list in place. */
@Mixin(value = VeilResourceManagerImpl.class, remap = false)
public abstract class VeilMutablePacksMixin {
    @ModifyArg(
            method = "lambda$reloadServer$7",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/packs/resources/MultiPackResourceManager;<init>(Lnet/minecraft/server/packs/PackType;Ljava/util/List;)V", remap = false),
            index = 1, require = 0, allow = 1, remap = false
    )
    private List<?> simulated$mutablePacks(final List<?> packs) {
        return new ArrayList<>(packs);
    }
}
