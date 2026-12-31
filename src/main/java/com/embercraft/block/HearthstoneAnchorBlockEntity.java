package com.embercraft.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class HearthstoneAnchorBlockEntity extends BlockEntity {
	@Nullable
	private String channel;

	public HearthstoneAnchorBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.HEARTHSTONE_ANCHOR, pos, state);
	}

	@Nullable
	public String getChannel() {
		return this.channel;
	}

	public void setChannel(@Nullable String channel) {
		this.channel = channel;
		this.setChanged();
	}

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.saveAdditional(tag, registries);
		if (this.channel != null) {
			tag.putString("Channel", this.channel);
		}
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);
		this.channel = tag.contains("Channel") ? tag.getString("Channel") : null;
	}
}
