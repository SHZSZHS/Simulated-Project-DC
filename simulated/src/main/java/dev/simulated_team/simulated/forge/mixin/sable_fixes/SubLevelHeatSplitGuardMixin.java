package dev.simulated_team.simulated.forge.mixin.sable_fixes;

import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.plot.heat.SubLevelHeatMapManager;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.20.1 Sable port fix: a sub-level that has already been removed can still sit in the
 * {@code SubLevelContainer} tick list for a while. Its heat map keeps running flood-fill steps and,
 * when a split is triggered, {@code SubLevelAssemblyHelper#assembleBlocks} anchors the new sub-level
 * at a block position that belongs to the removed sub-level's plot, which throws:
 * <pre>
 * java.lang.RuntimeException: Sub-level assembly attempted inside plot of already removed sub-level
 *   at dev.ryanhcode.sable.api.SubLevelAssemblyHelper.assembleBlocks(SubLevelAssemblyHelper.java:86)
 *   at dev.ryanhcode.sable.sublevel.plot.heat.SubLevelHeatMapManager.split(SubLevelHeatMapManager.java:242)
 * </pre>
 * That exception is thrown on the server tick thread ({@code ServerLevel#tick -> SubLevelContainer#tick})
 * and kills the world tick, so instead of letting a dead sub-level split we simply stop ticking its
 * heat map once it is removed.
 */
@Mixin(value = SubLevelHeatMapManager.class)
public class SubLevelHeatSplitGuardMixin {

    @Shadow
    @Final
    @NotNull
    private ServerSubLevel subLevel;

    @Inject(remap = false, method = "tick", at = @At("HEAD"), cancellable = true)
    private void simulated$skipRemovedSubLevel(final CallbackInfo ci) {
        final ServerSubLevel subLevel = this.subLevel;
        if (subLevel == null || subLevel.isRemoved()) {
            ci.cancel();
        }
    }
}
