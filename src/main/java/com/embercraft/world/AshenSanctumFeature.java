package com.embercraft.world;

import com.embercraft.block.EmberBrazierBlock;
import com.embercraft.block.ModBlocks;
import com.embercraft.entity.CinderSentinelEntity;
import com.embercraft.entity.ModEntities;
import com.embercraft.mechanics.FireMechanics;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * Deterministic Ashen Sanctum structure feature generated once per 24x24 chunk region
 * in Overworld deep caves (Y = -36..-12) and Nether Basalt Deltas.
 * Features a 4-brazier puzzle ring sealing a treasure vault with a loot chest & Cinder Sentinels.
 */
public class AshenSanctumFeature extends Feature<NoneFeatureConfiguration> {
	public static final ResourceKey<LootTable> SANCTUM_CHEST_LOOT = ResourceKey.create(
		Registries.LOOT_TABLE,
		ResourceLocation.fromNamespaceAndPath("embercraft", "chests/ashen_sanctum")
	);

	public AshenSanctumFeature(Codec<NoneFeatureConfiguration> codec) {
		super(codec);
	}

	@Override
	public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
		WorldGenLevel level = context.level();
		BlockPos origin = context.origin();
		int chunkX = origin.getX() >> 4;
		int chunkZ = origin.getZ() >> 4;
		if (!FireMechanics.isAshenSanctumTargetChunk(level.getSeed(), chunkX, chunkZ)) {
			return false;
		}
		int centerX = (chunkX << 4) + 8;
		int centerZ = (chunkZ << 4) + 8;
		int floorY = level.getLevel().dimension() == net.minecraft.world.level.Level.NETHER
			? 42
			: -24;
		BlockPos center = new BlockPos(centerX, floorY, centerZ);
		buildSanctum(level, center);
		return true;
	}

	public static void buildSanctum(WorldGenLevel level, BlockPos center) {
		BlockState bricks = ModBlocks.SANCTUM_BRICKS.defaultBlockState();
		BlockState chiseled = ModBlocks.CHISELED_SANCTUM_BRICKS.defaultBlockState();
		BlockState vent = ModBlocks.MAGMA_VENT.defaultBlockState();
		BlockState unlitBrazier = ModBlocks.EMBER_BRAZIER.defaultBlockState().setValue(EmberBrazierBlock.LIT, false);

		// Hollow volcanic chamber 9x6x9
		for (int dx = -4; dx <= 4; dx++) {
			for (int dz = -4; dz <= 4; dz++) {
				for (int dy = 0; dy <= 5; dy++) {
					BlockPos p = center.offset(dx, dy, dz);
					boolean wall = Math.abs(dx) == 4 || Math.abs(dz) == 4;
					if (dy == 0 || dy == 5 || wall) {
						level.setBlock(p, (Math.abs(dx) == 4 && Math.abs(dz) == 4) ? chiseled : bricks, 2);
					} else {
						level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
					}
				}
			}
		}

		// Central sealed treasure vault (chiseled seal sits on top of chest until all 4 braziers are lit)
		level.setBlock(center.above(1), Blocks.CHEST.defaultBlockState(), 2);
		if (level.getBlockEntity(center.above(1)) instanceof ChestBlockEntity chest) {
			chest.setLootTable(SANCTUM_CHEST_LOOT, level.getRandom().nextLong());
		}
		level.setBlock(center.above(2), chiseled, 2);
		level.setBlock(center.above(1).north(), chiseled, 2);
		level.setBlock(center.above(1).south(), chiseled, 2);
		level.setBlock(center.above(1).east(), chiseled, 2);
		level.setBlock(center.above(1).west(), chiseled, 2);

		// 4 unlit Ember Brazier pillars at (+-2, 1, +-2)
		int[][] corners = {{-2, -2}, {2, -2}, {-2, 2}, {2, 2}};
		for (int[] c : corners) {
			level.setBlock(center.offset(c[0], 1, c[1]), unlitBrazier, 2);
		}

		// 2 Magma Vent traps under contained lava pads (encased so lava never leaks into caves below)
		for (int zOff : new int[]{-3, 3}) {
			BlockPos lavaPos = center.offset(0, -1, zOff);
			BlockPos ventPos = center.offset(0, 0, zOff);
			level.setBlock(lavaPos.below(), bricks, 2);
			level.setBlock(lavaPos.north(), bricks, 2);
			level.setBlock(lavaPos.south(), bricks, 2);
			level.setBlock(lavaPos.east(), bricks, 2);
			level.setBlock(lavaPos.west(), bricks, 2);
			level.setBlock(lavaPos, Blocks.LAVA.defaultBlockState(), 2);
			level.setBlock(ventPos, vent, 2);
			level.scheduleTick(ventPos, ModBlocks.MAGMA_VENT, 40);
		}

		// Guarding Cinder Sentinel
		CinderSentinelEntity sentinel = ModEntities.CINDER_SENTINEL.create(level.getLevel());
		if (sentinel != null) {
			sentinel.moveTo(center.getX() + 2.5, center.getY() + 1.0, center.getZ() + 0.5, 0.0F, 0.0F);
			sentinel.setPersistenceRequired();
			level.addFreshEntity(sentinel);
		}
	}
}
