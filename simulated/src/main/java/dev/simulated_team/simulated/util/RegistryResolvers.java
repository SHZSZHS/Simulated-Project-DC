package dev.simulated_team.simulated.util;

import net.minecraft.client.Minecraft;
import net.minecraft.core.RegistryAccess;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.Nullable;

/**
 * 1.21.1 hands {@code HolderLookup.Provider} down to {@code BlockEntity#write}/{@code #read} explicitly, so block
 * entities never have to look at their level while (de)serializing. On 1.20.1 that parameter does not exist, and the
 * port originally replaced it with {@code this.getLevel().registryAccess()} - which blows up whenever a block entity
 * is loaded statically, before it has been attached to a level (Create's ponder scenes call {@code BlockEntity.loadStatic}
 * for their world snapshots, and Sable's plot deserialization does the same for block entities inside a sub-level).
 * <p>
 * This resolves the closest equivalent provider for those cases, mirroring what the 1.21.1 callers pass in.
 */
public final class RegistryResolvers {

    private RegistryResolvers() {
    }

    /**
     * @param level the block entity level, may be {@code null} when the block entity is not attached yet
     * @return a provider suitable for item/registry lookups, or {@code null} if none is available (very early startup)
     */
    public static @Nullable RegistryAccess registryAccessOrNull(final @Nullable Level level) {
        if (level != null) {
            return level.registryAccess();
        }

        final MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            return server.registryAccess();
        }

        if (FMLEnvironment.dist.isClient()) {
            return ClientProvider.get();
        }

        return null;
    }

    /** Kept in a separate class so dedicated servers never touch client-only types. */
    private static final class ClientProvider {
        private static @Nullable RegistryAccess get() {
            final Level level = Minecraft.getInstance().level;
            return level == null ? null : level.registryAccess();
        }
    }
}

