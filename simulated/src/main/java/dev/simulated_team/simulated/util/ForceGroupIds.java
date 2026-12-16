package dev.simulated_team.simulated.util;

import dev.ryanhcode.sable.api.physics.force.ForceGroup;
import dev.ryanhcode.sable.api.physics.force.ForceGroups;
import dev.simulated_team.simulated.Simulated;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Resolves the registry id of a {@link ForceGroup}.
 * <p>
 * On 1.21.1 {@code Registry#getKey} resolves a value by content, so
 * {@code ForceGroups.REGISTRY.getKey(group)} is all that is needed. On 1.20.1 the registry behind
 * {@code ForceGroups.REGISTRY} is a Forge {@code ForgeRegistry}, whose {@code getKey} looks the value up in a
 * {@code BiMap} keyed by the registered instance and simply returns {@code null} (its missing default key) when the
 * instance is not the registered one. {@link ForceGroup} is a record holding a {@link Component}, and components do
 * not implement {@code equals}, so any equal-but-not-identical copy (for example one rebuilt while decoding physics
 * data) fails that lookup.
 * <p>
 * This helper keeps the 1.21.1 semantics: first the registry lookup, then an identity scan over the registered
 * entries, and finally a scan matching the translation key of the group name, which is the only stable identity a
 * {@code ForceGroup} has.
 */
public final class ForceGroupIds {

    private static final Set<String> MISSED = ConcurrentHashMap.newKeySet();
    private static final Set<String> MISSING_ID = ConcurrentHashMap.newKeySet();

    private ForceGroupIds() {
    }

    /**
     * @return the registry id of the given group, or {@code null} when it is not registered at all
     */
    public static @Nullable ResourceLocation idOf(final @Nullable ForceGroup group) {
        if (group == null) {
            return null;
        }

        final ResourceLocation direct = ForceGroups.REGISTRY.getKey(group);
        if (direct != null && ForceGroups.REGISTRY.get(direct) == group) {
            return direct;
        }

        ResourceLocation identityMatch = null;
        String nameKey = null;
        for (final ResourceLocation key : ForceGroups.REGISTRY.keySet()) {
            final ForceGroup candidate = ForceGroups.REGISTRY.get(key);
            if (candidate == null) {
                continue;
            }
            if (candidate == group) {
                return key;
            }
            if (identityMatch == null) {
                if (nameKey == null) {
                    nameKey = nameKey(group);
                }
                if (nameKey.equals(nameKey(candidate))) {
                    identityMatch = key;
                }
            }
        }

        if (identityMatch != null) {
            warnOnce(group, identityMatch);
        }
        return identityMatch;
    }

    public static String nameKey(final ForceGroup group) {
        final Component name = group.name();
        if (name.getContents() instanceof final TranslatableContents translatable) {
            return translatable.getKey();
        }
        return name.getString();
    }

    /**
     * Resolves a group by the translation key of its name. Used as the on-wire fallback when a group has no
     * registry id on the sending side (see {@code SimCodecUtil#writeForceGroup}).
     *
     * @return the registered group with that name key, or {@code null} when the registry has none
     */
    public static @Nullable ForceGroup byNameKey(final String key) {
        if (key == null || key.isEmpty()) {
            return null;
        }
        for (final ResourceLocation id : ForceGroups.REGISTRY.keySet()) {
            final ForceGroup candidate = ForceGroups.REGISTRY.get(id);
            if (candidate != null && key.equals(nameKey(candidate))) {
                return candidate;
            }
        }
        return null;
    }

    /**
     * Logs once that a group could not be resolved to a registry id, e.g. because the 1.20.1 side lost the
     * registry contents. The diagram packet degrades to sending the translation key instead of crashing.
     */
    public static void warnMissingId(final ForceGroup group) {
        final String nameKey = nameKey(group);
        if (!MISSING_ID.add(nameKey)) {
            return;
        }
        Simulated.LOGGER.warn(
                "Force group {} is not present in ForceGroups.REGISTRY (size {}); sending its translation key instead so clients can resolve it by name.",
                nameKey, ForceGroups.REGISTRY.size());
    }

    private static void warnOnce(final ForceGroup group, final ResourceLocation resolved) {
        final String nameKey = nameKey(group);
        if (!MISSED.add(nameKey)) {
            return;
        }
        Simulated.LOGGER.warn(
                "Force group {} was not found in the force group registry by instance (registry size {}); resolved to {} by name. " +
                        "1.20.1 resolves registry keys by instance, so equal-but-distinct group copies have to be resolved here.",
                nameKey, ForceGroups.REGISTRY.size(), resolved);
    }
}
