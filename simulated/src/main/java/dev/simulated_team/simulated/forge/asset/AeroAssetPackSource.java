package dev.simulated_team.simulated.forge.asset;

import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.repository.RepositorySource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;
import java.util.function.Consumer;

/**
 * Offers the player-provided asset cache to Minecraft as a required built-in resource pack.
 * This mirrors the Fabric port's always-enabled, top-of-stack "original assets" pack.
 */
public final class AeroAssetPackSource implements RepositorySource {
    private static final Logger LOGGER = LoggerFactory.getLogger("Simulated/AeroAssets");

    private final Path gameDirectory;

    public AeroAssetPackSource(Path gameDirectory) {
        this.gameDirectory = gameDirectory;
    }

    @Override
    public void loadPacks(Consumer<Pack> onLoad) {
        if (!AeroAssetPackService.prepare(gameDirectory)) {
            return;
        }

        final Path packRoot = gameDirectory.resolve(AeroAssetPackService.CACHE_PATH);
        try {
            final Pack pack = Pack.readMetaAndCreate(
                    AeroAssetPackService.PACK_ID,
                    Component.literal(AeroAssetPackService.PACK_NAME),
                    true,
                    id -> new PathPackResources(id, packRoot, true),
                    PackType.CLIENT_RESOURCES,
                    Pack.Position.TOP,
                    PackSource.BUILT_IN
            );

            if (pack == null) {
                LOGGER.warn("[Aeronautics] The extracted original assets at {} could not be registered "
                        + "as a resource pack. Check pack.mcmeta in that directory.", packRoot);
                return;
            }

            onLoad.accept(pack);
        } catch (RuntimeException exception) {
            LOGGER.error("[Aeronautics] Failed to register the player-provided original asset pack at {}",
                    packRoot, exception);
        }
    }
}
