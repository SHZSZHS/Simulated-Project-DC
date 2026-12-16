package dev.eriksonn.aeronautics.neoforge.data.recipe;

import dev.eriksonn.aeronautics.Aeronautics;
import dev.eriksonn.aeronautics.index.AeroItems;
import dev.eriksonn.aeronautics.neoforge.index.AeroFluidsNeoForge;
import com.simibubi.create.AllItems;
import com.simibubi.create.api.data.recipe.MixingRecipeGen;
import com.simibubi.create.content.processing.recipe.HeatCondition;
import net.minecraft.data.PackOutput;
import net.minecraftforge.common.Tags;

public class AeroMixingRecipes extends MixingRecipeGen {
	public AeroMixingRecipes(PackOutput output) {
		super(output, Aeronautics.MOD_ID);
	}

	GeneratedRecipe LEVITITE_BLEND = create("levitite_blend", b -> b
			.require(AeroItems.ENDSTONE_POWDER)
			.require(AeroItems.ENDSTONE_POWDER)
			.require(AeroItems.ENDSTONE_POWDER)
			.require(AeroItems.ENDSTONE_POWDER)
			.require(AllItems.ZINC_NUGGET)
			.require(AllItems.ZINC_NUGGET)
			.require(net.minecraft.tags.FluidTags.WATER, 500)
			.output(AeroFluidsNeoForge.LEVITITE_BLEND.get(), 500)
			.requiresHeat(HeatCondition.HEATED)
	);
}




