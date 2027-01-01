package com.embercraft.world;

import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Persistent Overworld SavedData storing named Hearthstone Anchor pairs across dimensions.
 */
public class HearthstoneNetworkData extends SavedData {
	private static final String DATA_NAME = "embercraft_hearthstone_network";
	private final Map<String, List<GlobalPos>> channels = new HashMap<>();

	public static SavedData.Factory<HearthstoneNetworkData> factory() {
		return new SavedData.Factory<>(HearthstoneNetworkData::new, HearthstoneNetworkData::load, null);
	}

	public static HearthstoneNetworkData get(MinecraftServer server) {
		ServerLevel overworld = server.overworld();
		return overworld.getDataStorage().computeIfAbsent(factory(), DATA_NAME);
	}

	public void registerAnchor(String channel, GlobalPos pos) {
		if (channel == null || channel.isBlank()) {
			return;
		}
		this.removeAnchor(pos);
		List<GlobalPos> list = this.channels.computeIfAbsent(channel, k -> new ArrayList<>());
		list.add(pos);
		// Keep at most the 2 most recently linked anchors per channel name for clean pairing
		while (list.size() > 2) {
			list.remove(0);
		}
		this.setDirty();
	}

	public void removeAnchor(GlobalPos pos) {
		boolean changed = false;
		var it = this.channels.entrySet().iterator();
		while (it.hasNext()) {
			var entry = it.next();
			if (entry.getValue().remove(pos)) {
				changed = true;
			}
			if (entry.getValue().isEmpty()) {
				it.remove();
				changed = true;
			}
		}
		if (changed) {
			this.setDirty();
		}
	}

	@Nullable
	public GlobalPos findPairedAnchor(String channel, GlobalPos origin) {
		List<GlobalPos> list = this.channels.get(channel);
		if (list == null || list.size() < 2 || !list.contains(origin)) {
			return null;
		}
		for (GlobalPos gp : list) {
			if (!gp.equals(origin)) {
				return gp;
			}
		}
		return null;
	}

	public List<GlobalPos> getAnchors(String channel) {
		return List.copyOf(this.channels.getOrDefault(channel, List.of()));
	}

	@Override
	public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
		CompoundTag mapTag = new CompoundTag();
		for (var entry : this.channels.entrySet()) {
			ListTag listTag = new ListTag();
			for (GlobalPos gp : entry.getValue()) {
				CompoundTag pt = new CompoundTag();
				pt.putString("dim", gp.dimension().location().toString());
				pt.putLong("pos", gp.pos().asLong());
				listTag.add(pt);
			}
			mapTag.put(entry.getKey(), listTag);
		}
		tag.put("Channels", mapTag);
		return tag;
	}

	public static HearthstoneNetworkData load(CompoundTag tag, HolderLookup.Provider registries) {
		HearthstoneNetworkData data = new HearthstoneNetworkData();
		CompoundTag mapTag = tag.getCompound("Channels");
		for (String key : mapTag.getAllKeys()) {
			ListTag listTag = mapTag.getList(key, Tag.TAG_COMPOUND);
			List<GlobalPos> anchors = new ArrayList<>();
			for (int i = 0; i < listTag.size(); i++) {
				CompoundTag pt = listTag.getCompound(i);
				ResourceLocation dimId = ResourceLocation.tryParse(pt.getString("dim"));
				if (dimId == null) continue;
				ResourceKey<Level> dimKey = ResourceKey.create(Registries.DIMENSION, dimId);
				anchors.add(GlobalPos.of(dimKey, net.minecraft.core.BlockPos.of(pt.getLong("pos"))));
			}
			if (!anchors.isEmpty()) {
				data.channels.put(key, anchors);
			}
		}
		return data;
	}
}
