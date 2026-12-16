package dev.simulated_team.simulated.forge.mixin.sable_fixes;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Compatibility guard for DCSharp's Protection Pixel armor-hanger picking on Sable sub-levels.
 *
 * <p><b>Why this is needed.</b> DCSharp installs a {@code @ModifyReturnValue} on
 * {@code Entity#pick} that delegates to
 * {@code com.bawnorton.dcsharp.compat.protection_pixel.hanger.HangerCollisionHandler#pick}.
 * That handler starts a {@code BlockGetter#traverseBlocks} ray at the entity's eye position
 * (world space) but ends it at {@code hitResult.getLocation()}. For a Sable sub-level hit,
 * Sable returns the hit in plot space - roughly 20,000,000 blocks away from the player - so
 * the vanilla block walker is asked to step across that distance every single frame. The
 * result is a multi-million-iteration loop on the render thread whenever the crosshair is
 * aimed at a physics structure, which is the severe aiming-dependent stutter.
 *
 * <p>No vanilla interaction or armor-hanger use case has a pick ray longer than a few blocks
 * (vanilla block reach is 4.5, creative 5). A ray longer than 64 blocks can only come from a
 * coordinate-frame mismatch such as the Sable one above, so returning the original hit result
 * in that case is safe and avoids the pathological traversal.
 *
 * <p>DCSharp is an optional third-party mod; {@link Pseudo} plus {@code require = 0} makes this
 * mixin a no-op when the target class or method is absent.
 */
@Pseudo
@Mixin(targets = "com.bawnorton.dcsharp.compat.protection_pixel.hanger.HangerCollisionHandler", remap = false)
public abstract class DcsharpHangerPickFixMixin {

    @Unique
    private static final double SIMULATED$MAX_PICK_DISTANCE_SQR = 64.0D * 64.0D;

    @Inject(method = "pick", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void simulated$skipCoordinateMismatchTraversal(
            final Entity entity,
            final float partialTick,
            final HitResult hitResult,
            final CallbackInfoReturnable<HitResult> cir
    ) {
        if (hitResult == null) {
            return;
        }

        final Vec3 from = entity.getEyePosition(partialTick);
        final Vec3 to = hitResult.getLocation();
        if (from.distanceToSqr(to) > SIMULATED$MAX_PICK_DISTANCE_SQR) {
            cir.setReturnValue(hitResult);
        }
    }
}
