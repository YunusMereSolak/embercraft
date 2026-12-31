package com.embercraft.world;

import com.embercraft.EmbercraftMod;
import com.embercraft.entity.ModEntities;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

public final class ModWorldGeneration {
	public static final ResourceKey<PlacedFeature> EMBER_ORE_PLACED_KEY = ResourceKey.create(
		Registries.PLACED_FEATURE,
		EmbercraftMod.id("ember_ore_placed")
	);

	public static final Feature<NoneFeatureConfiguration> PHOENIX_EGG_FEATURE = Registry.register(
		BuiltInRegistries.FEATURE,
		EmbercraftMod.id("phoenix_egg"),
		new PhoenixEggFeature(NoneFeatureConfiguration.CODEC)
	);

	public static final ResourceKey<PlacedFeature> PHOENIX_EGG_PLACED_KEY = ResourceKey.create(
		Registries.PLACED_FEATURE,
		EmbercraftMod.id("phoenix_egg_placed")
	);

	public static final Feature<NoneFeatureConfiguration> ASHEN_SANCTUM_FEATURE = Registry.register(
		BuiltInRegistries.FEATURE,
		EmbercraftMod.id("ashen_sanctum"),
		new AshenSanctumFeature(NoneFeatureConfiguration.CODEC)
	);

	public static final ResourceKey<PlacedFeature> ASHEN_SANCTUM_PLACED_KEY = ResourceKey.create(
		Registries.PLACED_FEATURE,
		EmbercraftMod.id("ashen_sanctum_placed")
	);

	private ModWorldGeneration() {
	}

	public static void register() {
		BiomeModifications.addFeature(
			BiomeSelectors.foundInOverworld(),
			GenerationStep.Decoration.UNDERGROUND_ORES,
			EMBER_ORE_PLACED_KEY
		);

		BiomeModifications.addFeature(
			BiomeSelectors.foundInOverworld(),
			GenerationStep.Decoration.SURFACE_STRUCTURES,
			PHOENIX_EGG_PLACED_KEY
		);

		BiomeModifications.addFeature(
			BiomeSelectors.foundInOverworld(),
			GenerationStep.Decoration.UNDERGROUND_STRUCTURES,
			ASHEN_SANCTUM_PLACED_KEY
		);

		BiomeModifications.addFeature(
			BiomeSelectors.includeByKey(Biomes.BASALT_DELTAS),
			GenerationStep.Decoration.UNDERGROUND_STRUCTURES,
			ASHEN_SANCTUM_PLACED_KEY
		);

		BiomeModifications.addSpawn(
			BiomeSelectors.includeByKey(Biomes.NETHER_WASTES, Biomes.BASALT_DELTAS),
			MobCategory.MONSTER,
			ModEntities.CINDER_SENTINEL,
			12,
			1,
			2
		);

		BiomeModifications.addSpawn(
			BiomeSelectors.includeByKey(Biomes.NETHER_WASTES, Biomes.BASALT_DELTAS),
			MobCategory.CREATURE,
			ModEntities.CINDER_SALAMANDER,
			10,
			1,
			2
		);
	}
}
