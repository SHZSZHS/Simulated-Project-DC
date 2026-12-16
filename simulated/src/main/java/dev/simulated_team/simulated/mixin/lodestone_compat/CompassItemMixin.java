package dev.simulated_team.simulated.mixin.lodestone_compat;

import dev.simulated_team.simulated.content.navigation_targets.lodestone_compass_compatability.LodestoneTrackingMap;
import dev.simulated_team.simulated.index.SimDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.CompassItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.world.InteractionResult;

import java.util.UUID;

@Mixin(CompassItem.class)
public abstract class CompassItemMixin extends Item {
    protected CompassItemMixin(final Properties properties) {
        super(properties);
    }

    @Inject(method = "inventoryTick", at = @At("HEAD"))
    private void simulated$checkID(final ItemStack stack, final Level level, final Entity entity, final int itemSlot, final boolean isSelected, final CallbackInfo ci) {
        if (!level.isClientSide && stack.hasTag() && stack.getTag().hasUUID(SimDataComponents.LODESTONE_COMPASS_SUBLEVEL_TRACKER)
                && entity instanceof final ServerPlayer sp) {
            final UUID trackerID = stack.getTag().getUUID(SimDataComponents.LODESTONE_COMPASS_SUBLEVEL_TRACKER);
            final LodestoneTrackingMap map = LodestoneTrackingMap.getOrLoad(level);
            if (map != null) {
                map.sendUpdateForPlayer(trackerID, sp);
            }
        }
    }

    @Inject(method = "useOn", at = @At("TAIL"))
    private void simulated$setLodestoneData(final UseOnContext context, final CallbackInfoReturnable<InteractionResult> ci) {
        final BlockPos pos = context.getClickedPos();
        final LodestoneTrackingMap map = LodestoneTrackingMap.getOrLoad(context.getLevel());
        if (map != null) {
            final UUID uuid = map.addOrGetLodestoneTrackingPoint(pos);
            if (uuid != null) {
                context.getItemInHand().getOrCreateTag().putUUID(SimDataComponents.LODESTONE_COMPASS_SUBLEVEL_TRACKER, uuid);
            }
        }
    }
}
