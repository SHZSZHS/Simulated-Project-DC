package dev.simulated_team.simulated.mixin.accessor;

import com.simibubi.create.foundation.data.CreateBlockEntityBuilder;
import com.tterrag.registrate.util.nullness.NonNullSupplier;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.util.NonNullPredicate;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(CreateBlockEntityBuilder.class)
public interface CreateBlockEntityBuilderAccessor<T extends BlockEntity, P> {

    @Accessor
    NonNullSupplier<SimpleBlockEntityVisualizer.Factory<T>> getVisualFactory();

    // Create 6.0.8 (1.20.1) stores this as a Forge NonNullPredicate instead of java.util.function.Predicate.
    @Accessor
    NonNullPredicate<@NotNull T> getRenderNormally();

}
