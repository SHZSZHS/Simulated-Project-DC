package dev.simulated_team.simulated.content.item_attributes;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.logistics.item.filter.attribute.ItemAttribute;
import com.simibubi.create.content.logistics.item.filter.attribute.ItemAttributeType;
import dev.ryanhcode.sable.mixinterface.block_properties.BlockStateExtension;
import dev.ryanhcode.sable.physics.config.block_properties.PhysicsBlockPropertyTypes;
import dev.simulated_team.simulated.index.SimItemAttributeTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.List;

// TODO(1.20.1 port): 1.20.1 Create's ItemAttribute is NBT based (save/load(CompoundTag)) instead of codec based,
//  so this is a mutable class instead of a record.
public class BlockFrictionItemAttribute implements ItemAttribute {
	public static final MapCodec<BlockFrictionItemAttribute> CODEC = Codec.DOUBLE
			.xmap(BlockFrictionItemAttribute::new, BlockFrictionItemAttribute::friction)
			.fieldOf("value");

	private double friction;

	public BlockFrictionItemAttribute(final double friction) {
		this.friction = friction;
	}

	public double friction() {
		return this.friction;
	}

	@Override
	public boolean appliesTo(final ItemStack stack, final Level world) {
		if(stack.getItem() instanceof final BlockItem item) {
			final BlockStateExtension extension = (BlockStateExtension) item.getBlock().defaultBlockState();
			return extension.sable$getProperty(PhysicsBlockPropertyTypes.FRICTION.get()) == this.friction();
		}
		return false;
	}

	@Override
	public ItemAttributeType getType() {
		return SimItemAttributeTypes.BLOCK_FRICTION.get();
	}

	@Override
	public String getTranslationKey() {
		return "block_friction";
	}

	@Override
	public Object[] getTranslationParameters() {
		return new Object[]{ this.friction() };
	}

	@Override
	public void save(final CompoundTag tag) {
		tag.putDouble("value", this.friction);
	}

	@Override
	public void load(final CompoundTag tag) {
		this.friction = tag.getDouble("value");
	}

	@Override
	public boolean equals(final Object obj) {
		return obj instanceof final BlockFrictionItemAttribute other && other.friction == this.friction;
	}

	@Override
	public int hashCode() {
		return Double.hashCode(this.friction);
	}

	public static class Type implements ItemAttributeType {

		@Override
		public @NotNull ItemAttribute createAttribute() {
			return new BlockFrictionItemAttribute(1.0);
		}

		@Override
		public List<ItemAttribute> getAllAttributes(final ItemStack stack, final Level level) {
			if(stack.getItem() instanceof final BlockItem item) {
				final BlockStateExtension extension = (BlockStateExtension) item.getBlock().defaultBlockState();
				final double mass = extension.sable$getProperty(PhysicsBlockPropertyTypes.FRICTION.get());
				return List.of(new BlockFrictionItemAttribute(mass));
			}
			return List.of();
		}
	}
}
