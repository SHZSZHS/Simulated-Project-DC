package dev.simulated_team.simulated.forge.reload;

import java.util.Locale;
import java.util.Set;

/**
 * Core resource listeners that the per-listener barrier fallback must never release early.
 * <p>
 * The fallback exists for one failure mode: a listener whose prepare chain can never finish, so it never calls
 * {@code PreparationBarrier#wait(...)} and pins the loading screen forever. Releasing such a listener skips its
 * apply step. For a mod listener whose scan already produced nothing that is acceptable; for a vanilla listener
 * it is not. In the 5.11.21 retest {@code ModelManager} was still baking models after 30 s in a 434-mod pack,
 * the fallback released it, its apply step was skipped, and the world rendered with invisible, non-interactive
 * blocks. That is a self-inflicted wound: a slow vanilla listener is not a broken one.
 * <p>
 * So every vanilla listener - recognised either by its name, by its known display names, or by its class living
 * under {@code net.minecraft.} - is exempt: the guard diagnoses it (never-waited warning) but never enters the
 * barrier for it and never completes its future, so its apply step always runs.
 * <p>
 * Veil's composite listener stays eligible: {@code CompositeReloadListener[VeilResourceManager Client,
 * VeilResourceManager Server]} is the one listener that genuinely never enters the barrier in this pack.
 */
public final class ReloadGuardExemptions {

    /** Display names of vanilla listeners that must keep their apply step. */
    private static final Set<String> CORE_NAMES = Set.of(
            "ModelManager",
            "TextureManager",
            "FontManager",
            "LanguageManager",
            "SoundEngine",
            "SoundManager",
            "BlockRenderDispatcher",
            "BlockEntityRenderDispatcher",
            "EntityRenderDispatcher",
            "EntityModelSet",
            "ItemRenderer",
            "LevelRenderer",
            "ParticleEngine",
            "ShaderManager",
            "PostProcessingManager",
            "FramebufferManager");

    /** Prefixes of vanilla display names that are exempt even when the exact name differs. */
    private static final String[] CORE_PREFIXES = {"ShaderManager"};

    /** Names that stay compensatable even though they look like they could be core listeners. */
    private static final String[] COMPENSATABLE_NAMES = {"VeilResourceManager", "CompositeReloadListener"};

    private ReloadGuardExemptions() {
    }

    /**
     * @param name         the listener's {@code getName()} (already resolved by the wrapper)
     * @param delegateType the delegate listener's class name
     * @return {@code true} if the listener is a vanilla core listener that must not be released early
     */
    public static boolean isExempt(final String name, final String delegateType) {
        if (name == null || name.isBlank()) {
            return false;
        }
        if (isCompensatable(name)) {
            return false;
        }
        for (final String compensatable : COMPENSATABLE_NAMES) {
            if (name.contains(compensatable)) {
                return false;
            }
        }
        if (CORE_NAMES.contains(name)) {
            return true;
        }
        for (final String prefix : CORE_PREFIXES) {
            if (name.startsWith(prefix)) {
                return true;
            }
        }
        if (name.startsWith("net.minecraft.")) {
            return true;
        }
        return delegateType != null && delegateType.startsWith("net.minecraft.");
    }

    /** Veil's composite listener (and Veil's own client/server managers) remain compensatable. */
    static boolean isCompensatable(final String name) {
        if (name == null) {
            return false;
        }
        final String lower = name.toLowerCase(Locale.ROOT);
        return lower.contains("veilresourcemanager") || lower.contains("compositereloadlistener")
                || name.contains("VeilResourceManager") || name.contains("CompositeReloadListener");
    }
}
