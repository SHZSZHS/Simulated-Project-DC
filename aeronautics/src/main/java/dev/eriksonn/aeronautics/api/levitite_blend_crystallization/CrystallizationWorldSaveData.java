package dev.eriksonn.aeronautics.api.levitite_blend_crystallization;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;

public class CrystallizationWorldSaveData extends SavedData {
	public static final String ID = "aeronautics_levitite_data";

	Level level;

	@Override
	public @NotNull CompoundTag save(final @NotNull CompoundTag tag) {
		final ListTag list = new ListTag();
		LevititeCrystallizerManager.saveData(list, this.level);
		tag.put("Levitite Manager Data", list);

		return tag;
	}

	public static CrystallizationWorldSaveData load(final ServerLevel level, final CompoundTag tag) {
		final CrystallizationWorldSaveData data = new CrystallizationWorldSaveData();
		data.level = level;

		LevititeCrystallizerManager.loadData(tag, level);

		return data;
	}

	public static CrystallizationWorldSaveData get(final ServerLevel level) {
		// TODO(1.20.1 port): 1.21 passes a SavedData.Factory and a HolderLookup.Provider; 1.20.1
		// takes a loader/supplier pair and has no registry lookup parameter.
		final CrystallizationWorldSaveData data = level.getChunkSource().getDataStorage().computeIfAbsent(
				nbt -> load(level, nbt), CrystallizationWorldSaveData::new, CrystallizationWorldSaveData.ID);

		data.level = level;
		return data;
	}
}
