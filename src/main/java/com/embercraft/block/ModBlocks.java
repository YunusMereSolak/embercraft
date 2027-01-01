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

	// Feature #1: Ashen Sanctum & Magma Vent
	public static final Block SANCTUM_BRICKS = registerBlock(
		"sanctum_bricks",
		new Block(
			BlockBehaviour.Properties.of()
				.mapColor(MapColor.DEEPSLATE)
				.requiresCorrectToolForDrops()
				.strength(3.5F, 12.0F)
				.sound(SoundType.NETHER_BRICKS)
		)
	);

	public static final Block CHISELED_SANCTUM_BRICKS = registerBlock(
		"chiseled_sanctum_bricks",
		new Block(
			BlockBehaviour.Properties.of()
				.mapColor(MapColor.DEEPSLATE)
				.requiresCorrectToolForDrops()
				.strength(4.0F, 18.0F)
				.lightLevel(state -> 6)
				.sound(SoundType.NETHER_BRICKS)
		)
	);

	public static final Block MAGMA_VENT = registerBlock(
		"magma_vent",
		new MagmaVentBlock(
			BlockBehaviour.Properties.of()
				.mapColor(MapColor.COLOR_BLACK)
				.requiresCorrectToolForDrops()
				.strength(3.5F, 8.0F)
				.randomTicks()
				.lightLevel(state -> state.getValue(MagmaVentBlock.ACTIVE) ? 12 : 4)
				.sound(SoundType.BASALT)
		)
	);

	// Feature #5: Ember Crucible
	public static final Block EMBER_CRUCIBLE = registerBlock(
		"ember_crucible",
		new EmberCrucibleBlock(
			BlockBehaviour.Properties.of()
				.mapColor(MapColor.COLOR_BLACK)
				.requiresCorrectToolForDrops()
				.strength(4.0F, 10.0F)
				.lightLevel(state -> state.getValue(EmberCrucibleBlock.HEATED) ? 10 : 0)
				.noOcclusion()
				.sound(SoundType.NETHERITE_BLOCK)
		)
	);

	// Feature #7: Volcanic Farming & Ash Flora
	public static final Block SCORCHED_FARMLAND = registerBlock(
		"scorched_farmland",
		new ScorchedFarmlandBlock(
			BlockBehaviour.Properties.of()
				.mapColor(MapColor.NETHER)
				.strength(0.8F, 2.0F)
				.lightLevel(state -> state.getValue(ScorchedFarmlandBlock.HEAT) >= 4 ? 5 : 0)
				.sound(SoundType.NETHERRACK)
		)
	);

	public static final Block ASHBERRY_BUSH = Registry.register(
		BuiltInRegistries.BLOCK,
		EmbercraftMod.id("ashberry_bush"),
		new AshberryBushBlock(
			BlockBehaviour.Properties.of()
				.mapColor(MapColor.TERRACOTTA_ORANGE)
				.noCollission()
				.randomTicks()
				.strength(0.2F)
				.pushReaction(PushReaction.DESTROY)
				.lightLevel(state -> state.getValue(AshberryBushBlock.AGE) >= 2 ? 5 : 0)
				.sound(SoundType.SWEET_BERRY_BUSH)
		)
	);

	public static final Block BLAZEBLOOM = registerBlock(
		"blazebloom",
		new BlazebloomBlock(
			BlockBehaviour.Properties.of()
				.mapColor(MapColor.COLOR_ORANGE)
				.noCollission()
				.instabreak()
				.randomTicks()
				.pushReaction(PushReaction.DESTROY)
				.lightLevel(BlazebloomBlock::getLightLevel)
				.sound(SoundType.GRASS)
		)
	);

	public static final Block ASHEN_GLASS = registerBlock(
		"ashen_glass",
		new net.minecraft.world.level.block.TransparentBlock(
			BlockBehaviour.Properties.of()
				.mapColor(MapColor.COLOR_BLACK)
				.strength(2.0F, 60.0F)
				.noOcclusion()
				.isValidSpawn(net.minecraft.world.level.block.Blocks::never)
				.isRedstoneConductor(net.minecraft.world.level.block.Blocks::never)
				.isSuffocating(net.minecraft.world.level.block.Blocks::never)
				.isViewBlocking(net.minecraft.world.level.block.Blocks::never)
				.sound(SoundType.GLASS)
		)
	);

	public static final Block EMBER_LANTERN = registerBlock(
		"ember_lantern",
		new EmberLanternBlock(
			BlockBehaviour.Properties.of()
				.mapColor(MapColor.GOLD)
				.strength(3.0F, 12.0F)
				.lightLevel(state -> 15)
				.noOcclusion()
				.sound(SoundType.LANTERN)
		)
	);

	// Feature #8: Hearthstone Anchor
	public static final Block HEARTHSTONE_ANCHOR = registerBlockWithRarity(
		"hearthstone_anchor",
		new HearthstoneAnchorBlock(
			BlockBehaviour.Properties.of()
				.mapColor(MapColor.COLOR_BLACK)
				.requiresCorrectToolForDrops()
				.strength(5.0F, 1200.0F)
				.lightLevel(state -> 12)
				.sound(SoundType.LODESTONE)
		),
		Rarity.RARE,
		64
	);

	private ModBlocks() {
	}

	private static Block registerBlock(String name, Block block) {
		return registerBlockWithRarity(name, block, Rarity.COMMON, 64);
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
