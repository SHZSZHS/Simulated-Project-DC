package dev.simulated_team.simulated.mixin.diagram;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ryanhcode.sable.sublevel.render.dispatcher.VanillaSubLevelRenderDispatcher;
import dev.simulated_team.simulated.util.SimpleSubLevelGroupRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import org.joml.Matrix4fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(VanillaSubLevelRenderDispatcher.class)
public class VanillaSubLevelRenderDispatcherMixin {

    // Sable 1.20.1.2 passes the projection matrix as an extra argument to setupDynamicEffects,
    // so the call descriptor must include Lorg/joml/Matrix4fc;.
    @WrapOperation(remap = false, method = "renderSectionLayer(Ljava/lang/Iterable;Lnet/minecraft/client/renderer/RenderType;Lnet/minecraft/client/renderer/ShaderInstance;DDDLorg/joml/Matrix4f;Lorg/joml/Matrix4f;F)V", at = @At(value = "INVOKE", target = "Ldev/ryanhcode/sable/sublevel/render/dispatcher/VanillaSubLevelRenderDispatcher;setupDynamicEffects(Lnet/minecraft/client/renderer/ShaderInstance;ZZLorg/joml/Matrix4fc;)V", ordinal = 0))
    private void simulated$overrideNormalLighting(final ShaderInstance shader, final boolean onSubLevel, final boolean upload,
                                                  final Matrix4fc projectionMatrix, final Operation<Void> original) {
        if (SimpleSubLevelGroupRenderer.RENDERING_SIMPLE) {
            original.call(shader, false, upload, projectionMatrix);
            return;
        }
        original.call(shader, onSubLevel, upload, projectionMatrix);
    }

}





