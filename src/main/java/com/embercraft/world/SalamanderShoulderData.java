package com.embercraft.world;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Persistent Overworld SavedData storing full serialized NBT of Cinder Salamanders
 * perched on players' shoulders so custom names, health, age, and ownership survive
 * logouts, dimension changes, and server restarts.
 */
public class SalamanderShoulderData extends SavedData {
	private static final String DATA_NAME = "embercraft_salamander_shoulders";
	private final Map<UUID, CompoundTag> perched = new HashMap<>();

	public static SavedData.Factory<SalamanderShoulderData> factory() {
		return new SavedData.Factory<>(SalamanderShoulderData::new, SalamanderShoulderData::load, null);
	}

	public static SalamanderShoulderData get(MinecraftServer server) {
		return server.overworld().getDataStorage().computeIfAbsent(factory(), DATA_NAME);
	}

	public boolean hasPerched(UUID playerUuid) {
		return this.perched.containsKey(playerUuid);
	}

	@Nullable
	public CompoundTag getPerched(UUID playerUuid) {
		CompoundTag tag = this.perched.get(playerUuid);
		return tag != null ? tag.copy() : null;
	}

	public void putPerched(UUID playerUuid, CompoundTag salamanderNbt) {
		this.perched.put(playerUuid, salamanderNbt.copy());
		this.setDirty();
	}

	@Nullable
	public CompoundTag removePerched(UUID playerUuid) {
		CompoundTag removed = this.perched.remove(playerUuid);
		if (removed != null) {
			this.setDirty();
		}
		return removed;
	}

	public Map<UUID, CompoundTag> snapshot() {
		return Map.copyOf(this.perched);
	}

	@Override
	public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
		CompoundTag mapTag = new CompoundTag();
		for (var entry : this.perched.entrySet()) {
			mapTag.put(entry.getKey().toString(), entry.getValue().copy());
		}
		tag.put("Perched", mapTag);
		return tag;
	}

	public static SalamanderShoulderData load(CompoundTag tag, HolderLookup.Provider registries) {
		SalamanderShoulderData data = new SalamanderShoulderData();
		CompoundTag mapTag = tag.getCompound("Perched");
		for (String key : mapTag.getAllKeys()) {
			try {
				data.perched.put(UUID.fromString(key), mapTag.getCompound(key).copy());
			} catch (IllegalArgumentException ignored) {
			}
		}
		return data;
	}
}
