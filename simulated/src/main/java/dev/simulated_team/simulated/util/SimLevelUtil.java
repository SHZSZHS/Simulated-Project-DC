package dev.simulated_team.simulated.util;

import dev.ryanhcode.sable.Sable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

public class SimLevelUtil {
    public static boolean isAreaActuallyLoaded(final Level level, final BlockPos center, final int range) {
        if (Sable.HELPER.getContaining(level, center) != null) {
            return true;
        }
        if (center.getY() + range < level.getMinBuildHeight() || center.getY() - range >= level.getMaxBuildHeight()) {
            return false;
        }
        return level.hasChunksAt(center.offset(-range, -range, -range), center.offset(range, range, range));
    }
}
