package dev.eriksonn.aeronautics.plugin;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/**
 * 1.20.1 Forge variant of the mixin plugin.
 *
 * <p>The 1.21 build asks Veil's {@code SodiumCompat}/{@code IrisCompat} which renderer mods are
 * installed. Veil 1.0.0.296 (1.20.1) has no such compat API, so the Embeddium class presence is
 * probed directly instead. The sodium/iris mixin folders are excluded from the 1.20.1 sources, so
 * only the vanilla renderer path can be selected here.
 */
public class AeroMixinPlugin implements IMixinConfigPlugin {
    private boolean sodiumPresent;

    @Override
    public void onLoad(final String mixinPackage) {
        // NOTE: Class.forName on an embeddium class loads its hierarchy (including
        // AbstractClientPlayer) while mixin configs are still being prepared, which makes
        // Flywheel's own accessor mixin fail with MixinTargetAlreadyLoadedException.
        this.sodiumPresent = net.minecraftforge.fml.ModList.get().isLoaded("embeddium");
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(final String targetClassName, final String mixinClassName) {
        if (mixinClassName.startsWith("dev.eriksonn.aeronautics.mixin.render.vanilla")) {
            return !this.sodiumPresent;
        }

        if (mixinClassName.startsWith("dev.eriksonn.aeronautics.mixin.render.sodium")) {
            return this.sodiumPresent;
        }

        if (mixinClassName.startsWith("dev.eriksonn.aeronautics.mixin.render.iris")) {
            return false;
        }

        return true;
    }

    @Override
    public void acceptTargets(final Set<String> myTargets, final Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(final String targetClassName, final ClassNode targetClass, final String mixinClassName, final IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(final String targetClassName, final ClassNode targetClass, final String mixinClassName, final IMixinInfo mixinInfo) {
    }
}

