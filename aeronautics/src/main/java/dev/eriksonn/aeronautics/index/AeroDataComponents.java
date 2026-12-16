package dev.eriksonn.aeronautics.index;

import dev.eriksonn.aeronautics.content.components.Converter;
import dev.eriksonn.aeronautics.content.components.Levitating;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * 1.20.1 replacement for the 1.21 data components.
 *
 * <p>1.21 stores {@code Levitating} / {@code Converter} as item data components. 1.20.1 has no
 * component system, so the same information lives in the stack's NBT. Values that were registered as
 * *defaults* on the item/block (the levitite blocks, the cloud skipper disc, end stone powder) are
 * kept in a per-item table instead of being copied onto every stack.
 */
public final class AeroDataComponents {

    private static final String LEVITATING_KEY = "aeronautics:levitating";
    private static final String CONVERTER_KEY = "aeronautics:converter";

    private static final Map<Item, Levitating> LEVITATING_DEFAULTS = new IdentityHashMap<>();

    private AeroDataComponents() {
    }

    /** Registers the value that used to be the item's default data component. */
    public static void setLevitatingDefault(final Item item, final Levitating levitating) {
        LEVITATING_DEFAULTS.put(item, levitating);
    }

    @Nullable
    public static Levitating getLevitating(final ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }

        final CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains(LEVITATING_KEY, Tag.TAG_COMPOUND)) {
            return readLevitating(tag.getCompound(LEVITATING_KEY));
        }

        return LEVITATING_DEFAULTS.get(stack.getItem());
    }

    public static void setLevitating(final ItemStack stack, final Levitating levitating) {
        stack.getOrCreateTag().put(LEVITATING_KEY, writeLevitating(levitating));
    }

    public static void clearLevitating(final ItemStack stack) {
        if (stack.getTag() != null) {
            stack.getTag().remove(LEVITATING_KEY);
        }
    }

    @Nullable
    public static Converter getConverter(final ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }

        final CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains(CONVERTER_KEY, Tag.TAG_COMPOUND)) {
            return readConverter(tag.getCompound(CONVERTER_KEY));
        }

        return null;
    }

    public static void setConverter(final ItemStack stack, final Converter converter) {
        stack.getOrCreateTag().put(CONVERTER_KEY, writeConverter(converter));
    }

    public static void clearConverter(final ItemStack stack) {
        if (stack.getTag() != null) {
            stack.getTag().remove(CONVERTER_KEY);
        }
    }

    private static CompoundTag writeLevitating(final Levitating levitating) {
        final CompoundTag tag = new CompoundTag();
        tag.putFloat("drag_fraction", levitating.dragFraction());
        // 1.21 serialises the whole ParticleOptions through the registry codec; keep the same shape
        // so the particle type (green vs pearlescent pink) survives a save/load round trip.
        levitating.particle().ifPresent(particle -> ParticleTypes.CODEC
                .encodeStart(NbtOps.INSTANCE, particle)
                .result()
                .ifPresent(encoded -> tag.put("particle", encoded)));
        return tag;
    }

    private static Levitating readLevitating(final CompoundTag tag) {
        final float drag = tag.contains("drag_fraction", Tag.TAG_FLOAT) ? tag.getFloat("drag_fraction") : 0.93f;

        if (tag.contains("particle", Tag.TAG_COMPOUND)) {
            return new Levitating(drag, ParticleTypes.CODEC.parse(NbtOps.INSTANCE, tag.get("particle")).result());
        }

        // Legacy shape written by an earlier build of this port: only the presence of the entry was
        // stored, so the colour falls back to the green sparkle.
        return new Levitating(drag, tag.contains("particle", Tag.TAG_STRING)
                ? java.util.Optional.of(new dev.eriksonn.aeronautics.content.particle.LevititeSparkleParticleData(
                dev.eriksonn.aeronautics.content.particle.LevititeSparkleParticleData.LEVITITE_GREEN))
                : java.util.Optional.empty());
    }

    private static CompoundTag writeConverter(final Converter converter) {
        final CompoundTag tag = new CompoundTag();
        tag.put("item", converter.item().save(new CompoundTag()));
        tag.putInt("ticks", converter.ticks());
        converter.sound().ifPresent(id -> tag.putString("sound", id.toString()));
        converter.particle().ifPresent(id -> tag.putString("particle", id.toString()));
        return tag;
    }

    private static Converter readConverter(final CompoundTag tag) {
        final ItemStack item = tag.contains("item", Tag.TAG_COMPOUND)
                ? ItemStack.of(tag.getCompound("item"))
                : ItemStack.EMPTY;
        final int ticks = tag.getInt("ticks");
        final java.util.Optional<ResourceLocation> sound = tag.contains("sound", Tag.TAG_STRING)
                ? java.util.Optional.of(new ResourceLocation(tag.getString("sound")))
                : java.util.Optional.empty();
        final java.util.Optional<ResourceLocation> particle = tag.contains("particle", Tag.TAG_STRING)
                ? java.util.Optional.of(new ResourceLocation(tag.getString("particle")))
                : java.util.Optional.empty();
        return new Converter(item, ticks, sound, particle);
    }

    public static void init() {
    }
}
