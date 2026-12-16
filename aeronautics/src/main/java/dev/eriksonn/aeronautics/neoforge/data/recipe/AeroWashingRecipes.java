package dev.eriksonn.aeronautics.neoforge.data.recipe;

import com.simibubi.create.api.data.recipe.WashingRecipeGen;
import dev.eriksonn.aeronautics.Aeronautics;
import dev.eriksonn.aeronautics.index.AeroBlocks;
import dev.eriksonn.aeronautics.index.AeroTags;
import net.minecraft.data.PackOutput;

public class AeroWashingRecipes extends WashingRecipeGen {
    public AeroWashingRecipes(final PackOutput output) {
        super(output, Aeronautics.MOD_ID);
    }

    GeneratedRecipe ENVELOPE_WASHING = this.create("envelope_washing", b -> b
            .require(AeroTags.ItemTags.SHAFTLESS_ENVELOPE)
            .output(AeroBlocks.WHITE_ENVELOPE_BLOCK.asItem())
    );
}



