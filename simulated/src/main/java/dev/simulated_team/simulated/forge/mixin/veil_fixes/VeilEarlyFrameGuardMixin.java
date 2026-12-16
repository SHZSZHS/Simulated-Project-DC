package dev.simulated_team.simulated.forge.mixin.veil_fixes;

import foundry.veil.api.client.render.VeilRenderSystem;
import foundry.veil.impl.client.imgui.VeilImGuiImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Guards Veil's per-frame hooks against running before Veil finished initialising.
 *
 * <p>{@code VeilRenderSystem#beginFrame()} and {@code #endFrame()} dereference the ImGui instance
 * returned by {@code VeilImGuiImpl.get()} without a null check. On 1.20.1 Veil's renderer is created
 * asynchronously during mod loading, so on packs that reach their first {@code Minecraft#runTick}
 * before that finishes the client dies with
 * {@code NullPointerException: ... VeilImGuiImpl.get() is null}. Skipping those hooks while the ImGui
 * instance is absent only affects the frames rendered before Veil is ready.</p>
 *
 * <p>两个钩子必须成对跳过：Veil 的 {@code VeilImGuiImpl} 用 {@code active}/{@code beginLayer} 判断帧是否
 * 配对，如果 beginFrame 因 ImGui 尚未就绪被跳过、而同一帧里 ImGui 刚好初始化完成导致 endFrame 照常执
 * 行，就会走它的 "ImGui state de-synced" 分支 —— 那个分支会调用 {@code end()} 把当前 ImGui 上下文还原
 * 成旧值（通常为 null），之后任何一次按键回调里的 {@code ImGui.getIO()} 都会触发原生断言
 * {@code GImGui != NULL} 并使客户端直接崩溃。因此这里记录「本帧的 begin 是否被我们跳过」，end 按同一
 * 状态跳过。</p>
 */
@Mixin(value = VeilRenderSystem.class)
public class VeilEarlyFrameGuardMixin {

    @Unique
    private static boolean simulated$skippedBeginFrame;

    @Inject(remap = false, method = "beginFrame", at = @At("HEAD"), cancellable = true)
    private static void simulated$skipBeginFrameBeforeVeilInit(final CallbackInfo ci) {
        simulated$skippedBeginFrame = VeilImGuiImpl.get() == null;
        if (simulated$skippedBeginFrame) {
            ci.cancel();
        }
    }

    @Inject(remap = false, method = "endFrame", at = @At("HEAD"), cancellable = true)
    private static void simulated$skipEndFrameBeforeVeilInit(final CallbackInfo ci) {
        final boolean skip = simulated$skippedBeginFrame || VeilImGuiImpl.get() == null;
        simulated$skippedBeginFrame = false;
        if (skip) {
            ci.cancel();
        }
    }
}
