package com.embercraft.entity;

import com.embercraft.EmbercraftMod;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.levelgen.Heightmap;

public final class ModEntities {
	public static final EntityType<CinderSentinelEntity> CINDER_SENTINEL = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		EmbercraftMod.id("cinder_sentinel"),
		EntityType.Builder.of(CinderSentinelEntity::new, MobCategory.MONSTER)
			.sized(0.85F, 2.1F)
			.fireImmune()
			.clientTrackingRange(10)
			.build("cinder_sentinel")
	);

	public static final EntityType<EmberSovereignEntity> EMBER_SOVEREIGN = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		EmbercraftMod.id("ember_sovereign"),
		EntityType.Builder.of(EmberSovereignEntity::new, MobCategory.MONSTER)
			.sized(1.1F, 2.7F)
			.fireImmune()
			.clientTrackingRange(12)
			.build("ember_sovereign")
	);

	public static final EntityType<PhoenixEntity> PHOENIX = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		EmbercraftMod.id("phoenix"),
		EntityType.Builder.of(PhoenixEntity::new, MobCategory.MONSTER)
			.sized(1.8F, 1.8F)
			.fireImmune()
			.clientTrackingRange(16)
			.build("phoenix")
	);

	public static final EntityType<EmberArrowEntity> EMBER_ARROW = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		EmbercraftMod.id("ember_arrow"),
		EntityType.Builder.<EmberArrowEntity>of(EmberArrowEntity::new, MobCategory.MISC)
			.sized(0.5F, 0.5F)
			.clientTrackingRange(4)
			.updateInterval(20)
			.build("ember_arrow")
	);

	public static final EntityType<EmberFlaskEntity> EMBER_FLASK = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		EmbercraftMod.id("ember_flask"),
		EntityType.Builder.<EmberFlaskEntity>of(EmberFlaskEntity::new, MobCategory.MISC)
			.sized(0.25F, 0.25F)
			.clientTrackingRange(4)
			.updateInterval(10)
			.build("ember_flask")
	);

	public static final EntityType<EmberPoolEntity> EMBER_POOL = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		EmbercraftMod.id("ember_pool"),
		EntityType.Builder.<EmberPoolEntity>of(EmberPoolEntity::new, MobCategory.MISC)
			.sized(0.5F, 0.2F)
			.fireImmune()
			.clientTrackingRange(10)
			.updateInterval(5)
			.build("ember_pool")
	);

	private ModEntities() {
	}

	public static void register() {
		FabricDefaultAttributeRegistry.register(CINDER_SENTINEL, CinderSentinelEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(EMBER_SOVEREIGN, EmberSovereignEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(PHOENIX, PhoenixEntity.createAttributes());
		SpawnPlacements.register(
			CINDER_SENTINEL,
			SpawnPlacementTypes.ON_GROUND,
			Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
			Monster::checkAnyLightMonsterSpawnRules
		);
		EmbercraftMod.LOGGER.debug("Registering Embercraft entities");
	}
}
