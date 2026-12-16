package dev.eriksonn.aeronautics.mixin.shears_break_envelopes;

import dev.eriksonn.aeronautics.index.AeroTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Shears break envelope blocks five times faster.
 *
 * <p>1.21 expresses this as a {@code Tool.Rule.overrideSpeed} entry in the item's tool component; 1.20.1
 * has no tool components, so the same modifier is applied to the digging speed directly.
 */
@Mixin(ShearsItem.class)
public class ShearsItemMixin {

    @Inject(method = "getDestroySpeed", at = @At("RETURN"), cancellable = true)
    private void aeronautics$envelopeSpeed(final ItemStack stack, final BlockState state,
                                           final CallbackInfoReturnable<Float> cir) {
        if (state.is(AeroTags.BlockTags.ENVELOPE)) {
            cir.setReturnValue(cir.getReturnValueF() * 5.0f);
        }
    }
}
