package com.embercraft.item;

import com.embercraft.EmbercraftMod;
import com.embercraft.block.ModBlocks;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

public final class ModItemGroups {
	public static final CreativeModeTab EMBERCRAFT_TAB = Registry.register(
		BuiltInRegistries.CREATIVE_MODE_TAB,
		EmbercraftMod.id("embercraft_tab"),
		FabricItemGroup.builder()
			.icon(() -> new ItemStack(ModItems.PHOENIX_HEART))
			.title(Component.translatable("itemGroup.embercraft"))
			.displayItems((params, output) -> {
				output.accept(ModItems.EMBER_CODEX);
				output.accept(ModBlocks.EMBER_ORE);
				output.accept(ModBlocks.DEEPSLATE_EMBER_ORE);
				output.accept(ModBlocks.BLAZING_BLOCK);
				output.accept(ModBlocks.EMBER_BRAZIER);
				output.accept(ModBlocks.PHOENIX_EGG);

				output.accept(ModItems.EMBER_CRYSTAL);
				output.accept(ModItems.BLAZING_INGOT);
				output.accept(ModItems.EMBER_CORE);
				output.accept(ModItems.UNDYING_EMBER_HEART);
				output.accept(ModItems.PHOENIX_HEART);

				output.accept(ModItems.INFERNO_BLADE);
				output.accept(ModItems.EMBER_PICKAXE);
				output.accept(ModItems.CINDER_HAMMER);
				output.accept(ModItems.EMBER_BOW);
				output.accept(ModItems.EMBER_STAFF);
				output.accept(ModItems.EMBER_GAUNTLET);

				output.accept(ModItems.EMBER_HELMET);
				output.accept(ModItems.EMBER_CHESTPLATE);
				output.accept(ModItems.EMBER_LEGGINGS);
				output.accept(ModItems.EMBER_BOOTS);

				output.accept(ModItems.CINDER_APPLE);
				output.accept(ModItems.EMBER_FLASK);
				output.accept(ModItems.FLAME_CHARM);
				output.accept(ModItems.ETERNAL_FLAME_CHARM);

				output.accept(ModItems.CINDER_SENTINEL_SPAWN_EGG);
				output.accept(ModItems.EMBER_SOVEREIGN_SPAWN_EGG);
				output.accept(ModItems.PHOENIX_SPAWN_EGG);
			})
			.build()
	);

	private ModItemGroups() {
	}

	public static void register() {
		EmbercraftMod.LOGGER.debug("Registering Embercraft creative mode tab");
	}
}
