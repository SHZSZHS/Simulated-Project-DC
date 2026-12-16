package dev.ryanhcode.offroad;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import dev.ryanhcode.offroad.content.ponder.OffroadPonderPlugin;
import dev.ryanhcode.offroad.index.OffroadPartialModels;
import net.createmod.ponder.foundation.PonderIndex;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class OffroadClient {

	private static final Logger LOGGER = LoggerFactory.getLogger("Create Offroad/Partials");
	private static final Set<ResourceLocation> REPORTED = ConcurrentHashMap.newKeySet();

	public static void init() {
		PonderIndex.addPlugin(new OffroadPonderPlugin());

		OffroadPartialModels.init();
	}

	/**
	 * Guards a render pass against a partial model that never got baked.
	 *
	 * <p>Flywheel only fills {@link PartialModel#get()} for partials that existed when
	 * {@code ModelEvent.RegisterAdditional} fired (see {@code PartialModelEventHandler}); a partial created
	 * later reads back {@code null} instead of throwing, which surface as a confusing NPE inside
	 * {@code BakedModelBuffererImpl}. Guarding here keeps a missing model from taking the block entity
	 * renderer, and with it the game, down.
	 *
	 * @return {@code true} when the partial has a baked model and is safe to render
	 */
	public static boolean ensurePartial(final PartialModel partial) {
		if (partial.get() != null) {
			return true;
		}

		final ResourceLocation location = partial.modelLocation();
		if (REPORTED.add(location)) {
			LOGGER.warn("Partial model {} has no baked model; skipping its render pass", location);
		}

		return false;
	}
}
