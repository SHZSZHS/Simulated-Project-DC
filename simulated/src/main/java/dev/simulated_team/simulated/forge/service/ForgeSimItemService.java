package dev.simulated_team.simulated.forge.service;

import com.simibubi.create.AllTags;
import dev.simulated_team.simulated.service.SimItemService;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;

public class ForgeSimItemService implements SimItemService {

    public int getBurnTime(final ItemStack stack) {
        // 1.21 (NeoForge) resolves vanilla fuels inside ItemStack#getBurnTime; Forge 1.20.1 only
        // returns the item's own override there (-1 for coal/wood) and exposes the vanilla fuel
        // table through ForgeHooks instead. Without this, no item is ever accepted as fuel.
        return Math.max(net.minecraftforge.common.ForgeHooks.getBurnTime(stack, RecipeType.SMELTING), 0);
    }

    @Override
    public int getSuperheatedBurnTime(final ItemStack stack) {
        return AllTags.AllItemTags.BLAZE_BURNER_FUEL_SPECIAL.matches(stack) ? 3200 : 0;
    }
}