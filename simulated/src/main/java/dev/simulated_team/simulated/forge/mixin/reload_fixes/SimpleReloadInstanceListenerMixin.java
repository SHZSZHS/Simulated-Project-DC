package dev.simulated_team.simulated.forge.mixin.reload_fixes;

import dev.simulated_team.simulated.forge.reload.ReloadGuardRegistry;
import java.util.List;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.SimpleReloadInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Feeds every listener of a vanilla reload through {@link ReloadGuardRegistry} so a single listener whose
 * prepare or apply step never returns cannot pin the whole game on the loading screen.
 * <p>
 * The injection point is the listener list argument of the {@code SimpleReloadInstance} constructor, which is
 * the single choke point used by both factory methods ({@code SimpleReloadInstance#create} and
 * {@code ProfiledReloadInstance}, the latter being what {@code ReloadableResourceManager#createReload} uses on
 * the client).
 * <p>
 * Target signature, verified with javap against
 * {@code libraries/net/minecraft/client/1.20.1-20230612.114412/client-1.20.1-20230612.114412-srg.jar}:
 * <pre>
 * protected SimpleReloadInstance(java.util.concurrent.Executor, java.util.concurrent.Executor,
 *     net.minecraft.server.packs.resources.ResourceManager,
 *     java.util.List&lt;net.minecraft.server.packs.resources.PreparableReloadListener&gt;,
 *     SimpleReloadInstance$StateFactory&lt;S&gt;,
 *     java.util.concurrent.CompletableFuture&lt;net.minecraft.util.Unit&gt;)
 * </pre>
 * The list is the only {@code java.util.List} argument, so the type-only match is unambiguous.
 * <p>
 * {@code require = 0} on purpose: a failed injection must never turn a compatibility guard into a startup
 * crash. When the guard is active it prints {@code [ReloadGuard] resource reload #...} to the log, so the log
 * alone tells whether this mixin was applied.
 */
@Mixin(SimpleReloadInstance.class)
public class SimpleReloadInstanceListenerMixin {

    @ModifyVariable(method = "<init>", at = @At("HEAD"), argsOnly = true, require = 0)
    private static List<PreparableReloadListener> simulated$guardReloadListeners(
            final List<PreparableReloadListener> listeners) {
        return ReloadGuardRegistry.INSTANCE.guardListeners(listeners);
    }
}
