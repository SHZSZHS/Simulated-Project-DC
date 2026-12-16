package dev.ryanhcode.offroad.index;

import dev.ryanhcode.offroad.content.components.TireLike;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * 1.20.1 replacement for the 1.21 tire data component.
 *
 * <p>1.20.1 has no data component system. Values that 1.21 registered as *item defaults* (the
 * Create flywheel / water wheel / roller, and the offroad tire items) are kept in a per-item table;
 * per-stack overrides are stored in the stack's NBT under {@code offroad:tire}.
 */
public final class OffroadDataComponents {

    private static final String TIRE_KEY = "offroad:tire";
    private static final Map<Item, TireLike> TIRE_DEFAULTS = new IdentityHashMap<>();

    private OffroadDataComponents() {
    }

    public static void setTireDefault(final Item item, final TireLike tire) {
        TIRE_DEFAULTS.put(item, tire);
    }

    @Nullable
    public static TireLike get(final ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }

        final CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains(TIRE_KEY, Tag.TAG_COMPOUND)) {
            return readTire(tag.getCompound(TIRE_KEY));
        }

        return TIRE_DEFAULTS.get(stack.getItem());
    }

    @Nullable
    public static TireLike get(final Item item) {
        return TIRE_DEFAULTS.get(item);
    }

    public static boolean has(final ItemStack stack) {
        return get(stack) != null;
    }

    public static void set(final ItemStack stack, final TireLike tire) {
        stack.getOrCreateTag().put(TIRE_KEY, writeTire(tire));
    }

    private static CompoundTag writeTire(final TireLike tire) {
        final CompoundTag tag = new CompoundTag();
        tag.putFloat("radius", tire.radius());
        tag.putDouble("rotation_x", tire.rotation().x);
        tag.putDouble("rotation_y", tire.rotation().y);
        tag.putDouble("rotation_z", tire.rotation().z);
        tag.putDouble("offset_x", tire.offset().x);
        tag.putDouble("offset_y", tire.offset().y);
        tag.putDouble("offset_z", tire.offset().z);
        tire.model().ifPresent(model -> tag.putString("model", model.toString()));
        tag.putFloat("minimum_friction", tire.minimumFriction());
        return tag;
    }

    @Nullable
    private static TireLike readTire(final CompoundTag tag) {
        try {
            final Optional<ResourceLocation> model = tag.contains("model", Tag.TAG_STRING)
                    ? Optional.of(new ResourceLocation(tag.getString("model")))
                    : Optional.empty();
            return new TireLike(tag.getFloat("radius"),
                    new Vec3(tag.getDouble("rotation_x"), tag.getDouble("rotation_y"), tag.getDouble("rotation_z")),
                    new Vec3(tag.getDouble("offset_x"), tag.getDouble("offset_y"), tag.getDouble("offset_z")),
                    model, tag.getFloat("minimum_friction"));
        } catch (final IllegalArgumentException e) {
            return null;
        }
    }

    public static void init() {
    }
}
