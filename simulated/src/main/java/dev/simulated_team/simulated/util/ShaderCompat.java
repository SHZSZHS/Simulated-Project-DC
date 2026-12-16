package dev.simulated_team.simulated.util;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/**
 * 1.21.1 asks {@code Veil.IRIS && Iris.isPackInUseQuick()} whenever a renderer has to behave differently
 * under a shader pack. Veil 1.0.0.296 for 1.20.1 has no {@code IRIS} flag, and on 1.20.1 Iris is only
 * available as the Oculus fork, so both questions are answered here through reflection instead of a
 * compile-time dependency.
 *
 * <p>Resolution is deferred until the first call (which happens during rendering, long after all mods
 * have loaded) so that probing the Oculus classes can never force an early class load.
 */
public final class ShaderCompat {

    private static final String IRIS_CLASS = "net.irisshaders.iris.Iris";

    private static boolean resolved;
    private static boolean irisLoaded;
    private static MethodHandle isPackInUseQuick;

    private ShaderCompat() {
    }

    /**
     * @return whether an Iris-compatible shader mod (Iris itself or the 1.20.1 Oculus fork) is loaded
     */
    public static boolean isIrisLoaded() {
        resolve();
        return irisLoaded;
    }

    /**
     * @return whether a shader pack is currently being used by the shader mod
     */
    public static boolean isShaderPackActive() {
        resolve();

        if (isPackInUseQuick == null) {
            return false;
        }

        try {
            return (boolean) isPackInUseQuick.invokeExact();
        } catch (final Throwable ignored) {
            return false;
        }
    }

    /**
     * Flerovium (a 1.20.1 Embeddium-side renderer mod) replaces the shader pipeline the same way a shader
     * pack does, so Veil's custom core shaders stop producing pixels while the world itself still renders.
     * The symptom is identical to an active pack (laser beam / spring / staff glow vanish), so the same
     * vanilla-shader fallbacks apply.
     *
     * @return whether a mod is installed that replaces custom core shaders
     */
    public static boolean isCustomCoreShaderUnsafe() {
        return net.minecraftforge.fml.ModList.get().isLoaded("flerovium");
    }

    /**
     * @return whether renderers have to swap their custom core shaders for vanilla ones to stay visible
     */
    public static boolean requiresVanillaShaderFallback() {
        return isShaderPackActive() || isCustomCoreShaderUnsafe();
    }
    private static void resolve() {
        if (resolved) {
            return;
        }

        resolved = true;

        try {
            final Class<?> iris = Class.forName(IRIS_CLASS);
            irisLoaded = true;
            isPackInUseQuick = MethodHandles.publicLookup()
                    .findStatic(iris, "isPackInUseQuick", MethodType.methodType(boolean.class));
        } catch (final Throwable ignored) {
            irisLoaded = false;
            isPackInUseQuick = null;
        }
    }
}
