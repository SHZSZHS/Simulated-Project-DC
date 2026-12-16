package dev.eriksonn.aeronautics.neoforge.data.recipe;

import com.simibubi.create.api.data.recipe.BaseRecipeProvider;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class AeroProcessingRecipeGen {
	protected static List<BaseRecipeProvider> GENERATORS = new ArrayList<>();

	// TODO(1.20.1 port): 1.21 recipe generators take a HolderLookup.Provider; the 1.20.1 Create
	// generators only need the PackOutput (registry lookups happen inside the provider).
	public static DataProvider registerAll(final PackOutput output) {
		GENERATORS.add(new AeroMixingRecipes(output));
		GENERATORS.add(new AeroCrushingRecipes(output));
		GENERATORS.add(new AeroMechanicalCraftingRecipes(output));
		GENERATORS.add(new AeroWashingRecipes(output));
		GENERATORS.add(new AeroDeployingRecipes(output));

		return new DataProvider() {
			@Override
			public CompletableFuture<?> run(final CachedOutput cachedOutput) {
				return CompletableFuture.allOf(GENERATORS.stream().map(gen -> gen.run(cachedOutput)).toArray(CompletableFuture[]::new));
			}

			@Override
			public String getName() {
				return "Aero's Perfect Processing Recipes";
			}
		};
	}
}

