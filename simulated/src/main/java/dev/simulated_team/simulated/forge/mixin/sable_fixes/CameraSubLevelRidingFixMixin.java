package dev.simulated_team.simulated.forge.mixin.sable_fixes;

import dev.ryanhcode.sable.Sable;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fixes the inverted pitch while riding a seat that lives inside a sub-level.
 *
 * <p>Sable rotates the camera into the sub-level's frame by pre-multiplying the camera rotation with
 * the sub-level orientation, then converts the result back to the {@code xRot}/{@code yRot} fields.
 * The 1.20.1 figure it uses for that conversion negates pitch and adds 180 degrees to yaw
 * ({@code xRot = -deg(e.x)}, {@code yRot = -180 - deg(e.y)}). 1.20.1 has no roll argument in
 * {@code Camera#setRotation}, so those constants do not match the 2-argument field convention, and
 * the player's view ends up mirrored on the Y axis: mouse up looks down.
 *
 * <p>Only vehicles that stay inside plot space are affected - the ones listed in
 * {@code sable:retain_in_sub_level} such as {@code create:seat}. Furniture whose seat entity gets
 * kicked back into world coordinates never reaches that path, which is why only some chairs broke.
 *
 * <p>Correcting the fields from the already-composed rotation at {@code RETURN} keeps vanilla rides
 * untouched: without a sub-level orientation the recomputed values are identical to the originals.
 */
@Mixin(Camera.class)
public abstract class CameraSubLevelRidingFixMixin {

    @Shadow
    @Final
    private Quaternionf rotation;

    @Shadow
    private float xRot;

    @Shadow
    private float yRot;

    @Shadow
    private Entity entity;

    @Inject(method = "setRotation", at = @At("RETURN"))
    private void simulated$fixSubLevelVehicleAngles(final float yaw, final float pitch, final CallbackInfo ci) {
        final Entity cameraEntity = this.entity;
        final Entity vehicle = cameraEntity == null ? null : cameraEntity.getVehicle();
        if (vehicle == null || Sable.HELPER.getContaining(vehicle) == null) {
            return;
        }

        final Vector3f euler = this.rotation.getEulerAnglesYXZ(new Vector3f());
        this.yRot = -(float) Math.toDegrees(euler.y);
        this.xRot = (float) Math.toDegrees(euler.x);
    }
}
