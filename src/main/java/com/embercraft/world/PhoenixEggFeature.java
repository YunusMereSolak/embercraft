package com.embercraft.world;

import com.embercraft.block.PhoenixEggBlock;
import com.embercraft.mechanics.FireMechanics;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Ultra-rare natural 2x2x2 Phoenix Egg generator.
 * Deterministic region grid guarantees at most ONE target chunk per 62x62-chunk (~1000x1000 block) area.
 */
public class PhoenixEggFeature extends Feature<NoneFeatureConfiguration> {
	private static final int[][] CANDIDATE_OFFSETS = {
		{0, 0}, {3, 0}, {-3, 0}, {0, 3}, {0, -3},
		{4, 4}, {-4, 4}, {4, -4}, {-4, -4}
	};

	public PhoenixEggFeature(Codec<NoneFeatureConfiguration> codec) {
		super(codec);
	}

	@Override
	public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
		WorldGenLevel level = context.level();
		BlockPos origin = context.origin();
		int chunkX = origin.getX() >> 4;
		int chunkZ = origin.getZ() >> 4;

		// O(1) deterministic filter: only 1 chosen chunk per ~1000x1000 block region!
		if (!FireMechanics.isPhoenixEggTargetChunk(level.getSeed(), chunkX, chunkZ)) {
			return false;
		}

		int seaLevel = level.getLevel().getSeaLevel();
		int baseChunkX = chunkX << 4;
		int baseChunkZ = chunkZ << 4;

		for (int[] off : CANDIDATE_OFFSETS) {
			int x = Math.max(baseChunkX + 1, Math.min(baseChunkX + 13, origin.getX() + off[0]));
			int z = Math.max(baseChunkZ + 1, Math.min(baseChunkZ + 13, origin.getZ() + off[1]));
			int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
			BlockPos candidate = new BlockPos(x, y, z);

			if (candidate.getY() <= seaLevel - 4) {
				continue;
			}
			if (!hasValidGroundFootprint(level, candidate)) {
				continue;
			}
			if (!PhoenixEggBlock.canPlaceFullEgg(level, candidate)) {
				continue;
			}

			PhoenixEggBlock.placeFullEgg(level, candidate);
			return true;
		}
		return false;
	}

	private static boolean hasValidGroundFootprint(WorldGenLevel level, BlockPos origin) {
		for (int dx = 0; dx <= 1; dx++) {
			for (int dz = 0; dz <= 1; dz++) {
				BlockState ground = level.getBlockState(origin.offset(dx, -1, dz));
				if (!isValidGround(ground)) {
					return false;
				}
			}
		}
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
