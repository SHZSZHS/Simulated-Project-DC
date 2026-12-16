package dev.simulated_team.simulated.util;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Utilities for client behavior using common classes
 */
public class SimDistUtil {

    /**
     * @return the client player instance if it exists
     */
    @Nullable
    public static Player getClientPlayer() {
        return Minecraft.getInstance().player;
    }

    public static float getPartialTick() {
        // TODO(1.20.1 port): 1.21 的 getTimer().getGameTimeDeltaPartialTick(true) 在 1.20.1 对应 getFrameTime()
        return Minecraft.getInstance().getFrameTime();
    }

    public static HitResult getHitResult() {
        return Minecraft.getInstance().hitResult;
    }
}
