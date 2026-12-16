package dev.eriksonn.aeronautics.content.items;

import dev.eriksonn.aeronautics.index.AeroSoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.RecordItem;

/**
 * 1.20.1 equivalent of the 1.21 {@code minecraft:jukebox_playable} data component that upstream attaches to
 * {@code aeronautics:music_disc_cloud_skipper} through {@code data/aeronautics/jukebox_song/cloud_skipper.json}.
 * <p>
 * 1.21 made jukebox playback data driven, so upstream ships the disc as a plain {@link Item} plus a jukebox song
 * resource. 1.20.1 has no {@code jukebox_song} registry at all - a jukebox only plays items that are a
 * {@link RecordItem}:
 * <ul>
 *     <li>{@code RecordItem#useOn} is the <em>only</em> code that inserts a disc into a jukebox by hand,</li>
 *     <li>{@code JukeboxBlockEntity} reads the song from {@code ((RecordItem) item).getSound()} and stops after
 *     {@code getLengthInTicks()},</li>
 *     <li>{@code JukeboxBlock#getAnalogOutputSignal} uses {@code RecordItem#getComparatorOutput()}.</li>
 * </ul>
 * A plain {@code Item} therefore cannot be put into a jukebox and would never make a sound, which is exactly the
 * behaviour 1.21 replaced with components. The values below mirror {@code jukebox_song/cloud_skipper.json}
 * ({@code comparator_output} 12, {@code length_in_seconds} 225, {@code sound_event} {@code aeronautics:music_disc.cloud_skipper}).
 */
public class CloudSkipperRecordItem extends RecordItem {

	private static final int COMPARATOR_OUTPUT = 12;
	private static final int LENGTH_IN_SECONDS = 225;

	public CloudSkipperRecordItem(final Item.Properties properties) {
		super(COMPARATOR_OUTPUT, AeroSoundEvents.MUSIC_DISC_CLOUD_SKIPPER.event(), properties, LENGTH_IN_SECONDS);
	}
}
