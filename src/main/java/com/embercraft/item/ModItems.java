package com.embercraft.item;

import com.embercraft.EmbercraftMod;
import com.embercraft.entity.ModEntities;
import com.embercraft.mechanics.FireMechanics;
import com.embercraft.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

public final class ModItems {
	public static final FoodProperties CINDER_APPLE_FOOD = new FoodProperties.Builder()
		.nutrition(6)
		.saturationModifier(0.8F)
		.alwaysEdible()
		.effect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 1200, 0), 1.0F)
		.effect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400, 0), 1.0F)
		.build();

	public static final Item EMBER_CODEX = register(
		"ember_codex",
		new EmberCodexItem(
			new Item.Properties()
				.fireResistant()
				.stacksTo(1)
				.rarity(Rarity.UNCOMMON)
		)
	);

	public static final Item EMBER_CRYSTAL = register(
		"ember_crystal",
		new TooltipItem(
			new Item.Properties().fireResistant(),
			"tooltip.embercraft.ember_crystal",
			ChatFormatting.GOLD
		)
	);

	public static final Item BLAZING_INGOT = register(
		"blazing_ingot",
		new TooltipItem(
			new Item.Properties().fireResistant(),
			"tooltip.embercraft.blazing_ingot",
			ChatFormatting.GOLD
		)
	);

	public static final Item EMBER_CORE = register(
		"ember_core",
		new TooltipItem(
			new Item.Properties().fireResistant().rarity(Rarity.RARE),
			"tooltip.embercraft.ember_core",
			ChatFormatting.RED
		)
	);

	public static final Item UNDYING_EMBER_HEART = register(
		"undying_ember_heart",
		new TooltipItem(
			new Item.Properties().fireResistant().rarity(Rarity.EPIC).stacksTo(16),
			"tooltip.embercraft.undying_ember_heart",
			ChatFormatting.LIGHT_PURPLE
		)
	);

	public static final Item INFERNO_BLADE = register(
		"inferno_blade",
		new InfernoBladeItem(
			ModToolTiers.EMBER,
			new Item.Properties()
				.fireResistant()
				.attributes(SwordItem.createAttributes(ModToolTiers.EMBER, 4, -2.4F))
		)
	);

	public static final Item EMBER_PICKAXE = register(
		"ember_pickaxe",
		new EmberPickaxeItem(
			ModToolTiers.EMBER,
			new Item.Properties()
				.fireResistant()
				.attributes(PickaxeItem.createAttributes(ModToolTiers.EMBER, 1.0F, -2.8F))
		)
	);

	public static final Item CINDER_HAMMER = register(
		"cinder_hammer",
		new CinderHammerItem(
			ModToolTiers.EMBER,
			new Item.Properties()
				.fireResistant()
				.attributes(PickaxeItem.createAttributes(ModToolTiers.EMBER, 7.0F, -3.1F))
		)
	);

	public static final Item EMBER_BOW = register(
		"ember_bow",
		new EmberBowItem(
			new Item.Properties()
				.fireResistant()
				.durability(650)
		)
	);

	public static final Item EMBER_STAFF = register(
		"ember_staff",
		new EmberStaffItem(
			new Item.Properties()
				.fireResistant()
				.durability(384)
		)
	);

	public static final Item EMBER_GAUNTLET = register(
		"ember_gauntlet",
		new EmberGauntletItem(
			new Item.Properties()
				.fireResistant()
				.stacksTo(1)
				.component(ModDataComponents.EMBER_CHARGE, FireMechanics.GAUNTLET_MAX_CHARGE)
		)
	);

	public static final Item CINDER_APPLE = register(
		"cinder_apple",
		new CinderAppleItem(
			new Item.Properties()
				.fireResistant()
				.food(CINDER_APPLE_FOOD)
		)
	);

	public static final Item EMBER_FLASK = register(
		"ember_flask",
		new EmberFlaskItem(
			new Item.Properties()
				.fireResistant()
				.stacksTo(16)
		)
	);

	public static final Item FLAME_CHARM = register(
		"flame_charm",
		new FlameCharmItem(
			new Item.Properties()
				.fireResistant()
				.stacksTo(1)
				.durability(64)
		)
	);

	public static final Item ETERNAL_FLAME_CHARM = register(
		"eternal_flame_charm",
		new EternalFlameCharmItem(
			new Item.Properties()
				.fireResistant()
				.stacksTo(1)
				.rarity(Rarity.EPIC)
		)
	);

	public static final Item PHOENIX_HEART = register(
		"phoenix_heart",
		new PhoenixHeartItem(
			new Item.Properties()
				.fireResistant()
				.stacksTo(1)
				.rarity(Rarity.EPIC)
		)
	);

	// Ember Armor Set
	public static final Item EMBER_HELMET = register(
		"ember_helmet",
		new EmberArmorItem(
			ModArmorMaterials.EMBER,
			ArmorItem.Type.HELMET,
			new Item.Properties().fireResistant().durability(ArmorItem.Type.HELMET.getDurability(33))
		)
	);

	public static final Item EMBER_CHESTPLATE = register(
		"ember_chestplate",
		new EmberArmorItem(
			ModArmorMaterials.EMBER,
			ArmorItem.Type.CHESTPLATE,
			new Item.Properties().fireResistant().durability(ArmorItem.Type.CHESTPLATE.getDurability(33))
		)
	);

	public static final Item EMBER_LEGGINGS = register(
		"ember_leggings",
		new EmberArmorItem(
			ModArmorMaterials.EMBER,
			ArmorItem.Type.LEGGINGS,
			new Item.Properties().fireResistant().durability(ArmorItem.Type.LEGGINGS.getDurability(33))
		)
	);

	public static final Item EMBER_BOOTS = register(
		"ember_boots",
		new EmberArmorItem(
			ModArmorMaterials.EMBER,
			ArmorItem.Type.BOOTS,
			new Item.Properties().fireResistant().durability(ArmorItem.Type.BOOTS.getDurability(33))
		)
	);

	// Spawn Eggs
	public static final Item CINDER_SENTINEL_SPAWN_EGG = register(
		"cinder_sentinel_spawn_egg",
		new SpawnEggItem(ModEntities.CINDER_SENTINEL, 0x3B2320, 0xFF7711, new Item.Properties())
	);

	public static final Item EMBER_SOVEREIGN_SPAWN_EGG = register(
		"ember_sovereign_spawn_egg",
		new SpawnEggItem(ModEntities.EMBER_SOVEREIGN, 0x260A08, 0xFFAA00, new Item.Properties())
	);

	public static final Item PHOENIX_SPAWN_EGG = register(
		"phoenix_spawn_egg",
		new SpawnEggItem(ModEntities.PHOENIX, 0xCC2200, 0xFFEE55, new Item.Properties())
	);

	// Feature #1: Ember Armor Trim Template
	public static final Item EMBER_ARMOR_TRIM_SMITHING_TEMPLATE = register(
		"ember_armor_trim_smithing_template",
		net.minecraft.world.item.SmithingTemplateItem.createArmorTrimTemplate(EmbercraftMod.id("ember"))
	);

	// Feature #2: Phoenix Feather & Phoenix Mantle
	public static final Item PHOENIX_FEATHER = register(
		"phoenix_feather",
		new TooltipItem(
			new Item.Properties().fireResistant().rarity(Rarity.RARE),
			"tooltip.embercraft.phoenix_feather",
			ChatFormatting.GOLD
		)
	);

	public static final Item PHOENIX_MANTLE = register(
		"phoenix_mantle",
		new PhoenixMantleItem(
			new Item.Properties().fireResistant().durability(648).rarity(Rarity.EPIC)
		)
	);

	// Feature #3: Cinder Salamander Spawn Egg
	public static final Item CINDER_SALAMANDER_SPAWN_EGG = register(
		"cinder_salamander_spawn_egg",
		new SpawnEggItem(ModEntities.CINDER_SALAMANDER, 0x3C221E, 0xFF7722, new Item.Properties())
	);

	// Feature #4: Aegis of Embers
	public static final Item AEGIS_OF_EMBERS = register(
		"aegis_of_embers",
		new AegisOfEmbersItem(
			new Item.Properties()
				.fireResistant()
				.durability(512)
				.rarity(Rarity.RARE)
				.component(ModDataComponents.AEGIS_HEAT, 0)
		)
	);

	// Feature #6: Soul Ember
	public static final Item SOUL_EMBER = register(
		"soul_ember",
		new TooltipItem(
			new Item.Properties().fireResistant().rarity(Rarity.RARE),
			"tooltip.embercraft.soul_ember",
			ChatFormatting.AQUA
		)
	);

	// Feature #7: Ashberry & Blazebloom Pollen
	public static final FoodProperties ASHBERRY_FOOD = new FoodProperties.Builder()
		.nutrition(3)
		.saturationModifier(0.4F)
		.fast()
		.effect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 100, 0), 1.0F)
		.build();

	public static final Item ASHBERRY = register(
		"ashberry",
		new net.minecraft.world.item.ItemNameBlockItem(
			com.embercraft.block.ModBlocks.ASHBERRY_BUSH,
			new Item.Properties().fireResistant().food(ASHBERRY_FOOD)
		)
	);

	public static final Item BLAZEBLOOM_POLLEN = register(
		"blazebloom_pollen",
		new TooltipItem(
			new Item.Properties().fireResistant(),
			"tooltip.embercraft.blazebloom_pollen",
			ChatFormatting.YELLOW
		)
	);

	// Feature #8: Ember Seal
	public static final Item EMBER_SEAL = register(
		"ember_seal",
		new TooltipItem(
			new Item.Properties().fireResistant().stacksTo(16).rarity(Rarity.UNCOMMON),
			"tooltip.embercraft.ember_seal",
			ChatFormatting.GOLD
		)
	);

	// Feature #10: Ember Skiff & Chest Ember Skiff
	public static final Item EMBER_SKIFF = register(
		"ember_skiff",
		new EmberSkiffItem(false, new Item.Properties().fireResistant().stacksTo(1))
	);

	public static final Item CHEST_EMBER_SKIFF = register(
		"chest_ember_skiff",
		new EmberSkiffItem(true, new Item.Properties().fireResistant().stacksTo(1))
	);

	private ModItems() {
	}

	private static Item register(String name, Item item) {
		return Registry.register(BuiltInRegistries.ITEM, EmbercraftMod.id(name), item);
	}

	public static void register() {
		EmbercraftMod.LOGGER.debug("Registering Embercraft items");
	}

	private static final class TooltipItem extends Item {
		private final String tooltipKey;
		private final ChatFormatting color;

		TooltipItem(Properties properties, String tooltipKey, ChatFormatting color) {
			super(properties);
			this.tooltipKey = tooltipKey;
			this.color = color;
		}

		@Override
		public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
			tooltipComponents.add(Component.translatable(this.tooltipKey).withStyle(this.color));
		}
	}
}
