package dev.eriksonn.aeronautics.index;

import com.simibubi.create.AllItems;
import dev.simulated_team.simulated.registrate.SimulatedRegistrate;
import com.tterrag.registrate.providers.RegistrateRecipeProvider;
import com.tterrag.registrate.util.entry.ItemEntry;
import com.tterrag.registrate.util.nullness.NonNullUnaryOperator;
import dev.eriksonn.aeronautics.Aeronautics;
import dev.eriksonn.aeronautics.content.components.Levitating;
import dev.eriksonn.aeronautics.content.items.AviatorsGogglesItem;
import dev.eriksonn.aeronautics.content.items.CloudSkipperRecordItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

public class AeroItems {
	private static final SimulatedRegistrate REGISTRATE = Aeronautics.getRegistrate();

	public static final ItemEntry<AviatorsGogglesItem> AVIATORS_GOGGLES = REGISTRATE
					.item("aviators_goggles", AviatorsGogglesItem::new)
					.lang("Aviator's Goggles")
					.recipe((c, p) -> ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, c.get(), 1)
							.requires(AeroTags.ItemTags.LEATHERS)
							.requires(AllItems.GOGGLES)
							.unlockedBy("has_ingredient", RegistrateRecipeProvider.has(AllItems.GOGGLES))
							.save(p))
					.tag(AeroTags.ItemTags.ARMORS)
					.tag(AeroTags.ItemTags.HEAD_ARMOR)
					.tag(ItemTags.FREEZE_IMMUNE_WEARABLES)
					.register();

	// 1.20.1 has no jukebox_song registry: the disc must be a RecordItem or the jukebox can neither accept it
	// (RecordItem#useOn) nor play it (JukeboxBlockEntity reads the song from RecordItem#getSound).
	public static ItemEntry<CloudSkipperRecordItem> MUSIC_DISC_CLOUD_SKIPPER =
			REGISTRATE.item("music_disc_cloud_skipper", CloudSkipperRecordItem::new)
					.properties(p -> p
							.stacksTo(1)
							.rarity(Rarity.RARE)
					)
					.tag(AeroTags.ItemTags.MUSIC_DISCS)
					.lang("Music Disc")
					.register();

	public static ItemEntry<Item> ENDSTONE_POWDER = ingredient("end_stone_powder", p -> p);

	private static ItemEntry<Item> ingredient(final String name, NonNullUnaryOperator<Item.Properties> poperator) {
		return REGISTRATE.item(name, Item::new)
				.properties(poperator)
				.register();
	}


	public static void init() {
	}

	// TODO(1.20.1 port): 1.21 attached these as default data components. Registrate entries are only
	// resolvable after the registry events, so the defaults are installed from commonSetup.
	public static void registerDefaults() {
		AeroDataComponents.setLevitatingDefault(MUSIC_DISC_CLOUD_SKIPPER.get(), Levitating.DEFAULT);
		AeroDataComponents.setLevitatingDefault(ENDSTONE_POWDER.get(), Levitating.END_STONE);
	}
}
