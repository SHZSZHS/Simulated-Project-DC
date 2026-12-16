package dev.simulated_team.simulated.multiloader.inventory;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * An info wrapper that holds an item type, and its associated NBT data.
 * Primarily used for Simulated's multiloader inventory structure.
 *
 * <p>In the 1.20.1 Forge port, Minecraft's DataComponentPatch is replaced
 * by the vanilla ItemStack CompoundTag.</p>
 *
 * @param type the item type of this wrapper
 * @param tag  the NBT data of this wrapper
 */
public record ItemInfoWrapper(Item type, CompoundTag tag) {

    /**
     * Generates a new wrapper from the given item.
     *
     * @param stack the item stack to gather information from
     * @return a new ItemInfoWrapper containing the item's NBT data
     */
    public static ItemInfoWrapper generateFromStack(final ItemStack stack) {
        final CompoundTag tag = stack.getTag();

        return new ItemInfoWrapper(
                stack.getItem(),
                tag == null ? new CompoundTag() : tag.copy()
        );
    }

    /**
     * Generates a new ItemStack from the given wrapper.
     *
     * @param info the ItemInfoWrapper to use
     * @return a new ItemStack containing the wrapper's NBT data
     */
    public static @NotNull ItemStack generateFromInfo(final ItemInfoWrapper info) {
        final ItemStack newStack = info.type().getDefaultInstance();

        if (!info.tag().isEmpty()) {
            newStack.setTag(info.tag().copy());
        }

        return newStack;
    }
}