package dev.eriksonn.aeronautics.mixin.levitite;

import dev.eriksonn.aeronautics.content.components.Levitating;
import dev.eriksonn.aeronautics.index.AeroDataComponents;
import net.createmod.catnip.math.VecHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntity.class)
public abstract class ItemEntityMixin extends Entity {
    public ItemEntityMixin(final EntityType<?> entityType, final Level level) {
        super(entityType, level);
    }

    @Shadow public abstract ItemStack getItem();

    // 1.21 overrides ItemEntity#getDefaultGravity() and returns 0 for levitating stacks. 1.20.1 has no such hook:
    // ItemEntity#tick hard-codes the gravity as `setDeltaMovement(delta.add(0, -0.04, 0))` inside
    // `else if (!this.isNoGravity())`. That is the only Vec3#add(DDD) call in tick(), so redirecting it to a no-op
    // for levitating items is the exact 1.20.1 equivalent (zero gravity, drag still applied before move()).
    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;add(DDD)Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 aeronautics$levitatingGravity(final Vec3 delta, final double x, final double y, final double z) {
        if (AeroDataComponents.getLevitating(this.getItem()) != null) {
            return delta;
        }
        return delta.add(x, y, z);
    }

    @Inject(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/item/ItemEntity;move(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V"))
    private void aeronautics$levitatingDragAndSparkles(final CallbackInfo ci) {
        final Levitating component = AeroDataComponents.getLevitating(this.getItem());
        if (component != null) {
            final float dragFraction = Mth.clamp(component.dragFraction(), 0, 1);
            this.setDeltaMovement(this.getDeltaMovement().scale(dragFraction));

            if (this.level().isClientSide && component.particle().isPresent()) {
                if (this.level().random.nextFloat() < Mth.clamp(this.getItem().getCount() - 10, 5, 100) / 64f) {
                    final Vec3 ppos = VecHelper.offsetRandomly(this.getPosition(0), this.level().random, 0.4f).add(0, 0.3, 0);
                    this.level().addParticle(component.particle().get(), ppos.x, ppos.y, ppos.z, 0, 0, 0);
                }
            }
        }
    }
}
