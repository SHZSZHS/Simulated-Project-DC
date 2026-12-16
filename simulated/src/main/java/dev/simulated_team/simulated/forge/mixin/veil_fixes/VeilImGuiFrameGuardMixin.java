package dev.simulated_team.simulated.forge.mixin.veil_fixes;

import foundry.veil.impl.client.imgui.VeilImGuiImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Keeps Veil's ImGui context from being torn down by an unbalanced frame.
 *
 * <p>{@code VeilImGuiImpl#endFrame()} 在 {@code active == false}（本帧没有走过 {@code beginFrame}）时会打
 * "ImGui state de-synced" 并照常调用 {@code end()}；{@code end()} 会把当前 ImGui 上下文还原为
 * {@code oldImGuiContext}（通常是 null），于是之后每个键鼠回调里的 {@code ImGui.getIO()} 都命中原生断言
 * {@code GImGui != NULL}，客户端直接崩掉（无 crash-report）。这里在该分支前取消，保住上下文，等下一帧
 * {@code beginFrame()} 重新进入正常流程即可。</p>
 */
@Mixin(value = VeilImGuiImpl.class)
public class VeilImGuiFrameGuardMixin {

    @Shadow
    private boolean active;

    @Inject(remap = false, method = "endFrame", at = @At("HEAD"), cancellable = true)
    private void simulated$skipUnbalancedEndFrame(final CallbackInfo ci) {
        if (!this.active) {
            ci.cancel();
        }
    }
}
