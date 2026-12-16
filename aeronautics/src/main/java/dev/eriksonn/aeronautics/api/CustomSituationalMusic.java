package dev.eriksonn.aeronautics.api;

import dev.eriksonn.aeronautics.index.client.AeroClientRegistries;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.Music;

import java.util.Map;

public record CustomSituationalMusic(Music music, Condition condition) {

	/**
	 * Resolves the situational music for the given {@code Minecraft} instance.
	 *
	 * <p>NOTE: the parameter is typed {@link Object}. The mixin calling this is loaded while Mixin
	 * selects its configs; touching {@code Minecraft#player}/{@code #level} from the mixin (or naming
	 * {@code LocalPlayer} here) makes that early load resolve {@code AbstractClientPlayer}, which
	 * authlib-injector transforms eagerly — Flywheel's accessor mixin then fails with
	 * {@code MixinTargetAlreadyLoadedException}. The cast happens lazily, after mixin prepare.
	 */
	public static Music getSituationalMusic(final Object minecraft) {
		final net.minecraft.client.Minecraft client = (net.minecraft.client.Minecraft) minecraft;
		final ClientLevel clientLevel = client.level;
		final LocalPlayer localPlayer = client.player;
		if (clientLevel == null || localPlayer == null) {
			return null;
		}

		for (final Map.Entry<ResourceKey<CustomSituationalMusic>, CustomSituationalMusic> entry : customSituationalMusicEntries()) {
			final CustomSituationalMusic value = entry.getValue();
			if (value.condition().test(clientLevel, localPlayer)) {
				return value.music();
			}
		}

		return null;
	}

	/**
	 * Veil's registry wrapper returns a null registry on Forge 1.20.1 when the wrapped registry has not
	 * been created (NeoForge-only NewRegistryEvent path). Treat that as "no situational music" instead of
	 * throwing from the music selector, which runs on the client tick and would crash the game.
	 */
	private static java.util.Set<Map.Entry<ResourceKey<CustomSituationalMusic>, CustomSituationalMusic>> customSituationalMusicEntries() {
		try {
			final net.minecraft.core.Registry<CustomSituationalMusic> registry =
					AeroClientRegistries.CUSTOM_SITUATIONAL_MUSIC.asVanillaRegistry();
			return registry == null ? java.util.Set.of() : registry.entrySet();
		} catch (final RuntimeException e) {
			return java.util.Set.of();
		}
	}
	@FunctionalInterface
	public interface Condition {
		boolean test(ClientLevel level, LocalPlayer player);
	}
}


