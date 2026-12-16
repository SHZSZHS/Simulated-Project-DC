package dev.simulated_team.simulated.forge.mixin.veil_fixes;

import foundry.veil.impl.client.imgui.VeilImGuiImplGlfw;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/**
 * Last-resort guard for Veil's ImGui input callbacks.
 *
 * <p>Veil 把 ImGui 的 GLFW 键鼠回调常驻注册，但这些回调内部直接调 {@code ImGui.getIO()}。一旦 ImGui 的
 * 当前上下文变成 null（Veil 自己的帧配对出问题时会发生），任意按键都会命中原生断言
 * {@code GImGui != NULL && "No current context..."} 并使客户端直接崩掉（无 crash-report）。
 * 这里在回调入口检查上下文，没有上下文就直接忽略输入 —— ImGui 只是 Veil 的调试界面，丢几帧输入远好于
 * 整局崩溃。</p>
 *
 * <p>{@code imgui} 不在编译期 classpath 上（Veil 内部打包），所以用 MethodHandle 反射调用
 * {@code ImGui.getCurrentContext()}，只做 null 判断。</p>
 */
@Mixin(value = VeilImGuiImplGlfw.class)
public class VeilImGuiInputGuardMixin {

    @Unique
    private static MethodHandle simulated$getCurrentContext;

    @Unique
    private static boolean simulated$contextResolverFailed;

    @Unique
    private static boolean simulated$hasImGuiContext() {
        if (simulated$contextResolverFailed) {
            return false;
        }
        if (simulated$getCurrentContext == null) {
            try {
                final Class<?> imGui = Class.forName("imgui.ImGui");
                simulated$getCurrentContext = MethodHandles.publicLookup()
                        .findStatic(imGui, "getCurrentContext", MethodType.methodType(Class.forName("imgui.internal.ImGuiContext")));
            } catch (final Throwable throwable) {
                simulated$contextResolverFailed = true;
                return false;
            }
        }
        try {
            return simulated$getCurrentContext.invoke() != null;
        } catch (final Throwable throwable) {
            return false;
        }
    }

    @Inject(remap = false, method = {"keyCallback", "charCallback", "scrollCallback", "windowFocusCallback"}, at = @At("HEAD"), cancellable = true)
    private void simulated$guardMissingImGuiContext(final CallbackInfo ci) {
        if (!simulated$hasImGuiContext()) {
            ci.cancel();
        }
    }
}
