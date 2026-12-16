package dev.simulated_team.simulated.mixin.hold_interaction;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.simulated_team.simulated.events.SimulatedCommonClientEvents;
import dev.simulated_team.simulated.util.SimDistUtil;
import dev.simulated_team.simulated.util.click_interactions.InteractCallback;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public class MouseHandlerMixin {

    // 1.20.1: MouseHandler#turnPlayer() takes no arguments (1.21 added a partial-tick double) and the
    // local variable table differs, so intercept the LocalPlayer#turn call and use its arguments.
    @WrapOperation(method = "turnPlayer",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
    private void simulated$turnPlayer(final LocalPlayer player, final double xo, final double yo,
                                      final Operation<Void> original) {
        if (player != null && !player.isSpectator()) {
            final InteractCallback.Result status = SimulatedCommonClientEvents.onMouseMove(xo, yo);
            if (status.cancelled()) {
                return;
            }
        }
        original.call(player, xo, yo);
    }

    // 1.20.1 onPress(long windowPointer, int button, int action, int modifiers) matches upstream,
    // and the unused @Local injections of the 1.21 source are dropped.
    @Inject(method = "onPress",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;getOverlay()Lnet/minecraft/client/gui/screens/Overlay;", ordinal = 0),
            cancellable = true)
    private void simulated$preOnPress(final long windowPointer, final int button, final int action,
                                      final int modifiers, final CallbackInfo ci) {
        if (SimDistUtil.getClientPlayer() != null && !SimDistUtil.getClientPlayer().isSpectator()) {
            final InteractCallback.Result status = SimulatedCommonClientEvents.onBeforeMouseInput(
                    InteractCallback.Input.mouse(button), modifiers, action);
            if (status.cancelled()) {
                ci.cancel();
            }
        }
    }

    // 1.20.1 onScroll(long, double, double) has no per-axis scaled locals at the injection point,
    // so the raw scroll arguments are used instead of the 1.21 @Local(ordinal = 3/4) values.
    @Inject(method = "onScroll",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;getOverlay()Lnet/minecraft/client/gui/screens/Overlay;", ordinal = 0),
            cancellable = true)
    private void simulated$preOnScroll(final long windowPointer, final double scrollX, final double scrollY,
                                       final CallbackInfo ci) {
        if (SimDistUtil.getClientPlayer() != null && !SimDistUtil.getClientPlayer().isSpectator()) {
            final InteractCallback.Result status = SimulatedCommonClientEvents.onMouseScroll(scrollX, scrollY);
            if (status.cancelled()) {
                ci.cancel();
            }
        }
    }
}
