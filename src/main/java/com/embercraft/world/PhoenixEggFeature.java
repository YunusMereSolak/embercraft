package com.embercraft.world;

import com.embercraft.block.PhoenixEggBlock;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

public class PhoenixEggFeature extends Feature<NoneFeatureConfiguration> {
	public PhoenixEggFeature(Codec<NoneFeatureConfiguration> codec) {
		super(codec);
	}

	@Override
	public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
		WorldGenLevel level = context.level();
		BlockPos origin = context.origin();

		if (origin.getY() <= level.getLevel().getSeaLevel() - 4) {
			return false;
		}

		// Ensure solid ground footprint for all 4 base tiles of the 2x2 egg
		for (int dx = 0; dx <= 1; dx++) {
			for (int dz = 0; dz <= 1; dz++) {
				BlockPos groundPos = origin.offset(dx, -1, dz);
				BlockState ground = level.getBlockState(groundPos);
				if (!isValidGround(ground)) {
					return false;
				}
			}
		}

		if (!PhoenixEggBlock.canPlaceFullEgg(level, origin)) {
			return false;
		}

		PhoenixEggBlock.placeFullEgg(level, origin);
		return true;
	}

	private static boolean isValidGround(BlockState state) {
		return state.is(BlockTags.DIRT)
			|| state.is(Blocks.GRASS_BLOCK)
			|| state.is(Blocks.PODZOL)
			|| state.is(Blocks.MYCELIUM)
			|| state.is(Blocks.STONE)
			|| state.is(Blocks.GRAVEL)
			|| state.is(Blocks.SNOW_BLOCK)
			|| state.is(Blocks.SAND)
			|| state.is(Blocks.RED_SAND)
			|| state.is(Blocks.TERRACOTTA)
			|| state.is(BlockTags.TERRACOTTA);
	}
}
