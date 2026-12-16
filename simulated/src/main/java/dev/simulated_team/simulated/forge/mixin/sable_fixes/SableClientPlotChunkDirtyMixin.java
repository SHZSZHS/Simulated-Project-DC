package dev.simulated_team.simulated.forge.mixin.sable_fixes;

import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.plot.LevelPlot;
import dev.ryanhcode.sable.sublevel.render.SubLevelRenderData;
import dev.simulated_team.simulated.Simulated;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Client-side fix: mark a sub-level's render sections dirty when one of its plot chunks arrives.
 *
 * <p><b>Why this is needed.</b> In Sable 2.0.5-port.1 the chain is:
 *
 * <pre>
 *   ClientChunkCacheMixin.sable$replaceWithPacketData   (client, plot chunk packet)
 *     -&gt; SubLevelContainer.newPopulatedChunk(pos, chunk)
 *          -&gt; LevelPlot.addChunkHolder(localPos, holder, false)
 * </pre>
 *
 * <p>{@code addChunkHolder} puts the {@link LevelPlot}'s chunk holder into the plot's chunk map. Nothing on this path
 * calls {@code SubLevelRenderData#setDirty} / {@code SubLevelRenderData#rebuild}; the section renderer is only woken
 * by block updates ({@code RenderSectionExtension$DirtyListener}) or by an explicit rebuild. But the client creates
 * the sub-level's {@code ClientSubLevel} (and with it {@code VanillaChunkedSubLevelRenderData}, whose section array is
 * derived from the plot bounding box) when the {@code ClientboundStartTrackingSubLevelPacket} is handled, which can
 * happen <em>before</em> the plot chunk packets arrive - the two are sent in the same bundle, and the game logs show
 * the chunk arriving ~100 ms after the tracking packet.
 *
 * <p>The sections that get compiled in that window read the empty placeholder chunk that has just been
 * {@code LevelPlot#newEmptyChunk}'d. Their compiled (empty) {@code CompiledChunk} is then cached, and when the real
 * chunk data lands a moment later nothing marks the section dirty, so it is never rebuilt: the sub-level keeps
 * rendering nothing, its blocks are invisible and client-side ray casts miss them (while server-side collision still
 * works because the physics body exists).
 *
 * <p>Marking all of the sub-level's render sections dirty relies exclusively on Sable's own
 * {@code SubLevelRenderData#rebuild()}, i.e. no custom packet or renderer is introduced; the next
 * {@code compileSections} pass rebuilds them from the now-populated plot chunks.
 *
 * <p>Only the client container is touched ({@code this.level instanceof ClientLevel}); on the integrated server the
 * same method exists, but render data is client-only, so the early return keeps the server path untouched.
 *
 * <p>{@code remap = false} because Sable is shipped un-obfuscated and the target class/method are runtime names.
 */
@Mixin(targets = "dev.ryanhcode.sable.api.sublevel.SubLevelContainer", remap = false)
public abstract class SableClientPlotChunkDirtyMixin {

    @Shadow
    private Level level;

    @Inject(method = "newPopulatedChunk", at = @At("TAIL"))
    private void simulated$dirtyRenderSectionsAfterPlotChunk(final ChunkPos pos, final LevelChunk chunk, final CallbackInfo ci) {
        try {
            if (!(this.level instanceof ClientLevel)) {
                return;
            }
            final SubLevelContainer self = (SubLevelContainer) (Object) this;
            final LevelPlot plot = self.getPlot(pos);
            if (plot == null) {
                return;
            }
            final SubLevel subLevel = plot.getSubLevel();
            if (!(subLevel instanceof ClientSubLevel clientSubLevel)) {
                return;
            }
            final SubLevelRenderData renderData = clientSubLevel.getRenderData();
            if (renderData == null) {
                // Tracking packet has not been handled yet: the render data will be built from the already populated
                // plot when it is created, so nothing to wake up here.
                return;
            }
            renderData.rebuild();
            Simulated.LOGGER.info("[SableRender] plot chunk dirties subLevel={} pos={} data={} bbox={} sections={}",
                    clientSubLevel.getUniqueId(), pos, renderData.getClass().getSimpleName(),
                    plot.getBoundingBox().toString(), renderData.getVisibleSectionCount());
        } catch (Throwable ignored) {
        }
    }
}
