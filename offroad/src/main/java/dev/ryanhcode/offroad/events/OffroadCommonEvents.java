package dev.ryanhcode.offroad.events;

import com.simibubi.create.AllBlocks;
import dev.ryanhcode.offroad.content.blocks.wheel_mount.WheelMountBlockEntity;
import dev.ryanhcode.offroad.content.components.TireLike;
import dev.ryanhcode.offroad.handlers.client.MultiMiningClientHandler;
import dev.ryanhcode.offroad.handlers.server.MultiMiningServerManager;
import dev.ryanhcode.offroad.index.OffroadDataComponents;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;


public class OffroadCommonEvents {

    // TODO(1.20.1 port): 1.21 used ModifyDefaultComponentsEvent; 1.20.1 registers the defaults directly.
    public static void modifyDefaultComponents() {
        OffroadDataComponents.setTireDefault(AllBlocks.FLYWHEEL.get().asItem(), TireLike.FLYWHEEL);
        OffroadDataComponents.setTireDefault(AllBlocks.LARGE_WATER_WHEEL.get().asItem(), TireLike.LARGE_WATER_WHEEL);
        OffroadDataComponents.setTireDefault(AllBlocks.CRUSHING_WHEEL.get().asItem(), TireLike.CRUSHING_WHEEL);
        OffroadDataComponents.setTireDefault(AllBlocks.WATER_WHEEL.get().asItem(), TireLike.WATER_WHEEL);
        OffroadDataComponents.setTireDefault(AllBlocks.MECHANICAL_ROLLER.get().asItem(), TireLike.MECHANICAL_ROLLER);
    }

    public static void physicsTick(final SubLevelPhysicsSystem physicsSystem, final double timeStep) {
        final ServerLevel level = physicsSystem.getLevel();
        WheelMountBlockEntity.applyAllBatchedForces(level, timeStep);
    }

    public static void tickLevelEvent(final Level level) {
        if (!level.isClientSide) {
            MultiMiningServerManager.tick(level);
        } else {
            MultiMiningClientHandler.tick(level);
        }
    }
}

