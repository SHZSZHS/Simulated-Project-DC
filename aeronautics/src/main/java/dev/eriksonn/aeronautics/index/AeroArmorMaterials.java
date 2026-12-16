package dev.eriksonn.aeronautics.index;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * 1.20.1 replacement for the 1.21 armour material registration.
 *
 * <p>1.21 turns {@code ArmorMaterial} into a data-driven record; on 1.20.1 it is a closed enum, so
 * a modded material cannot be created at runtime. The aviators goggles therefore reuse the vanilla
 * leather material (same protection, sound and repair item as the 1.21 definition) while keeping
 * their own texture through {@code BaseArmorItem}.
 */
public final class AeroArmorMaterials {

	// TODO(1.20.1 port): a dedicated armour material would need a mixin/EnumHelper entry.
	public static final ArmorMaterial AVIATORS_GOGGLES = ArmorMaterials.LEATHER;

	private AeroArmorMaterials() {
	}

	public static void init() {
	}
}
