package dev.eriksonn.aeronautics.content.blocks.mounted_potato_cannon;

import com.simibubi.create.api.equipment.potatoCannon.PotatoCannonProjectileType;
import com.simibubi.create.api.registry.CreateRegistries;
import com.simibubi.create.content.equipment.potatoCannon.PotatoCannonItem;
import dev.simulated_team.simulated.multiloader.inventory.ContainerSlot;
import dev.simulated_team.simulated.multiloader.inventory.ItemInfoWrapper;
import dev.simulated_team.simulated.multiloader.inventory.SingleSlotContainer;
import dev.simulated_team.simulated.util.RegistryResolvers;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public class MountedPotatoCannonInventory extends SingleSlotContainer {

	private final MountedPotatoCannonBlockEntity be;

	private PotatoCannonProjectileType cachedProjectileType;

	public MountedPotatoCannonInventory(final MountedPotatoCannonBlockEntity be) {
		super(16);

		this.be = be;
	}

	@Override
	public void setChanged() {
		this.be.notifyUpdate();
	}

	@Override
	public void onStackItemChange(final ContainerSlot slot, final ItemStack oldSlotStack, final ItemStack newSlotStack) {
		super.onStackItemChange(slot, oldSlotStack, newSlotStack);

		//if the item type changes, we want to update our cached projectile type
		if (oldSlotStack.getItem() != newSlotStack.getItem()) {
			this.updateCachedType(RegistryResolvers.registryAccessOrNull(this.be.getLevel()), newSlotStack);
			this.be.resetAndUpdate();
		}
	}

	public void updateCachedType(@Nullable final HolderLookup.Provider registries, final ItemStack itemStack) {
		// why does PotatoCannonProjectileType.getTypeForItem() requires RegistryAccess specifically
		// 1.20.1: the provider can be absent while a block entity is deserialized without a level (ponder snapshot,
		// Sable plot load), in which case the cached type is resolved lazily by getAmmo()/canInsertItem() instead.
		if (registries == null) {
			this.cachedProjectileType = null;
			return;
		}

		this.cachedProjectileType = registries.lookup(CreateRegistries.POTATO_PROJECTILE_TYPE)
				.flatMap(registry -> registry.listElements()
						.filter(ref -> ref.value().items().contains(itemStack.getItem().builtInRegistryHolder()))
						.findFirst().map(Holder.Reference::value))
				.orElse(null);
	}

	@Nullable
	public PotatoCannonItem.Ammo getAmmo() {
		final ItemStack currentStack = this.getItem(0);
		if (this.cachedProjectileType == null && !currentStack.isEmpty()) {
			this.updateCachedType(RegistryResolvers.registryAccessOrNull(this.be.getLevel()), currentStack);
		}

		if (this.cachedProjectileType != null) {
			return new PotatoCannonItem.Ammo(currentStack, this.cachedProjectileType);
		}

		return null;
	}

	@Override
	public boolean canInsertItem(final ItemInfoWrapper info) {
				final RegistryAccess registries = RegistryResolvers.registryAccessOrNull(this.be.getLevel());
		return registries != null && PotatoCannonProjectileType.getTypeForItem(registries, info.type()).isPresent();
	}
}


