package com.embercraft.block;

import com.embercraft.EmbercraftMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

public final class ModBlocks {
	public static final Block EMBER_ORE = registerBlock(
		"ember_ore",
		new DropExperienceBlock(
			UniformInt.of(3, 6),
			BlockBehaviour.Properties.of()
				.mapColor(MapColor.STONE)
				.requiresCorrectToolForDrops()
				.strength(3.0F, 3.0F)
				.lightLevel(state -> 7)
				.sound(SoundType.STONE)
		)
	);

	public static final Block DEEPSLATE_EMBER_ORE = registerBlock(
		"deepslate_ember_ore",
		new DropExperienceBlock(
			UniformInt.of(3, 6),
			BlockBehaviour.Properties.of()
				.mapColor(MapColor.DEEPSLATE)
				.requiresCorrectToolForDrops()
				.strength(4.5F, 3.0F)
				.lightLevel(state -> 7)
				.sound(SoundType.DEEPSLATE)
		)
	);

	public static final Block BLAZING_BLOCK = registerBlock(
		"blazing_block",
		new BlazingBlock(
			BlockBehaviour.Properties.of()
				.mapColor(MapColor.COLOR_ORANGE)
				.requiresCorrectToolForDrops()
				.strength(5.0F, 6.0F)
				.lightLevel(state -> 15)
				.sound(SoundType.METAL)
		)
	);

	public static final Block EMBER_BRAZIER = registerBlock(
		"ember_brazier",
		new EmberBrazierBlock(
			BlockBehaviour.Properties.of()
				.mapColor(MapColor.COLOR_BLACK)
				.requiresCorrectToolForDrops()
				.strength(3.5F, 6.0F)
				.lightLevel(EmberBrazierBlock::getLightLevel)
				.sound(SoundType.NETHER_BRICKS)
		)
	);

	public static final Block PHOENIX_EGG = registerBlockWithRarity(
		"phoenix_egg",
		new PhoenixEggBlock(
			BlockBehaviour.Properties.of()
				.mapColor(MapColor.GOLD)
				.strength(3.0F, 1200.0F)
				.lightLevel(state -> 11)
				.noOcclusion()
				.sound(SoundType.AMETHYST)
				.pushReaction(PushReaction.BLOCK)
		),
		Rarity.EPIC,
		1
	);

	// Internal dynamic light block (no BlockItem)
	public static final Block PHOENIX_LIGHT = Registry.register(
		BuiltInRegistries.BLOCK,
		EmbercraftMod.id("phoenix_light"),
		new PhoenixLightBlock(
			BlockBehaviour.Properties.of()
				.replaceable()
				.noCollission()
				.noLootTable()
				.air()
				.instabreak()
				.lightLevel(state -> 15)
		)
	);

	private ModBlocks() {
	}

	private static Block registerBlock(String name, Block block) {
		var id = EmbercraftMod.id(name);
		Block registered = Registry.register(BuiltInRegistries.BLOCK, id, block);
		Registry.register(BuiltInRegistries.ITEM, id, new BlockItem(registered, new Item.Properties().fireResistant()));
		return registered;
	}

	private static Block registerBlockWithRarity(String name, Block block, Rarity rarity, int stacksTo) {
		var id = EmbercraftMod.id(name);
		Block registered = Registry.register(BuiltInRegistries.BLOCK, id, block);
		Registry.register(
			BuiltInRegistries.ITEM,
			id,
			new BlockItem(registered, new Item.Properties().fireResistant().rarity(rarity).stacksTo(stacksTo))
		);
		return registered;
	}

	public static void register() {
		EmbercraftMod.LOGGER.debug("Registering Embercraft blocks");
	}
}
