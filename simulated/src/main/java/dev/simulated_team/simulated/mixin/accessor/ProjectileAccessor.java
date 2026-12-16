package dev.simulated_team.simulated.mixin.accessor;

import net.minecraft.world.entity.projectile.Projectile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.UUID;

/**
 * 1.21 clears {@code Projectile#ownerUUID} on load so that a reloaded plunger without a pair is dropped.
 * 1.20.1 keeps that field private and {@code setOwner(null)} does not touch it, so the field is exposed here
 * instead of through an access transformer (the published jar would depend on that transformer being applied).
 */
@Mixin(Projectile.class)
public interface ProjectileAccessor {

    @Accessor("ownerUUID")
    void simulated$setOwnerUUID(final UUID ownerUUID);
}
