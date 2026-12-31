package com.embercraft.block;

import com.embercraft.EmbercraftMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class ModBlockEntities {
	public static final BlockEntityType<EmberBrazierBlockEntity> EMBER_BRAZIER = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE,
		EmbercraftMod.id("ember_brazier"),
		BlockEntityType.Builder.of(EmberBrazierBlockEntity::new, ModBlocks.EMBER_BRAZIER).build(null)
	);

	public static final BlockEntityType<EmberCrucibleBlockEntity> EMBER_CRUCIBLE = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE,
		EmbercraftMod.id("ember_crucible"),
		BlockEntityType.Builder.of(EmberCrucibleBlockEntity::new, ModBlocks.EMBER_CRUCIBLE).build(null)
	);

	public static final BlockEntityType<HearthstoneAnchorBlockEntity> HEARTHSTONE_ANCHOR = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE,
		EmbercraftMod.id("hearthstone_anchor"),
		BlockEntityType.Builder.of(HearthstoneAnchorBlockEntity::new, ModBlocks.HEARTHSTONE_ANCHOR).build(null)
	);

	private ModBlockEntities() {
	}

	public static void register() {
		EmbercraftMod.LOGGER.debug("Registering Embercraft block entities");
	}
}
