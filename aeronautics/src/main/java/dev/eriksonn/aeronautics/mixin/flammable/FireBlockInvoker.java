package dev.eriksonn.aeronautics.mixin.flammable;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FireBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Exposes {@link FireBlock#setFlammable(Block, int, int)}.
 *
 * <p>1.20.1 keeps that method private and Forge exposes no replacement, so 1.21's
 * {@code FireBlock#setFlammable} was previously dropped entirely — which made balloon envelopes and
 * wooden aeronautics parts non-flammable.
 */
@Mixin(FireBlock.class)
public interface FireBlockInvoker {

    @Invoker("setFlammable")
    void aeronautics$setFlammable(Block block, int encouragement, int flammability);
}
