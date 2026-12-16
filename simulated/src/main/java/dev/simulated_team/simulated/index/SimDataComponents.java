package dev.simulated_team.simulated.index;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/**
 * NBT keys used as the 1.20.1 replacement for Minecraft 1.21 Data Components.
 *
 * <p>In the 1.20.1 port, item/block-entity component data is stored in
 * CompoundTag instead of DataComponentPatch/DataComponentType.</p>
 */
public final class SimDataComponents {

    private SimDataComponents() {
    }

    public static final String ROPE_FIRST_CONNECTION = "rope_first_connection";

    public static final String LODESTONE_COMPASS_SUBLEVEL_TRACKER =
            "lodestone_compass_tracker";

    public static final String COMPASS_PLACER_UUID =
            "compass_placer";

    public static final String LAST_PLAYER_DEATH_LOCATION =
            "last_player_death_location";

    public static final String TARGET =
            "target";

    public static final String BOUNCINESS =
            "bounciness";

    public static void register() {
    }
}