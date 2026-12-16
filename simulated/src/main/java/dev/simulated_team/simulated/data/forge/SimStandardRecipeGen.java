package dev.simulated_team.simulated.data.forge;

import com.simibubi.create.api.data.recipe.BaseRecipeProvider;
import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.index.forge.SimForgeRecipeTypes;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.SpecialRecipeBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;

public class SimStandardRecipeGen extends BaseRecipeProvider {

    // 1.20.1: SpecialRecipeBuilder.special takes the (registered) serializer, not a category -> recipe factory
    GeneratedRecipe PORTABLE_ENGINE_DYEING = this.createSpecial(
            SimForgeRecipeTypes.PORTABLE_ENGINE_DYEING.getSerializer(), "crafting", "portable_engine_dyeing");

    public SimStandardRecipeGen(final PackOutput output) {
        super(output, Simulated.MOD_ID);
    }

    // 1.20.1: RecipeProvider#getName is final and returns "Recipes"

    private GeneratedRecipe createSpecial(final RecipeSerializer<? extends CraftingRecipe> serializer, final String recipeType, final String path) {
        final ResourceLocation location = Simulated.path(recipeType + "/" + path);

        return this.register(consumer -> {
            final SpecialRecipeBuilder b = SpecialRecipeBuilder.special(serializer);
            b.save(consumer, location.toString());
        });
    }
}
