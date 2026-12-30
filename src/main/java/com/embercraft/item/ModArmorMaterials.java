package com.embercraft.item;

import com.embercraft.EmbercraftMod;
import net.minecraft.Util;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.EnumMap;
import java.util.List;

public final class ModArmorMaterials {
	public static final Holder<ArmorMaterial> EMBER = Registry.registerForHolder(
		BuiltInRegistries.ARMOR_MATERIAL,
		EmbercraftMod.id("ember"),
		new ArmorMaterial(
			Util.make(new EnumMap<>(ArmorItem.Type.class), map -> {
				map.put(ArmorItem.Type.BOOTS, 3);
				map.put(ArmorItem.Type.LEGGINGS, 6);
				map.put(ArmorItem.Type.CHESTPLATE, 8);
				map.put(ArmorItem.Type.HELMET, 3);
				map.put(ArmorItem.Type.BODY, 8);
			}),
			18,
			SoundEvents.ARMOR_EQUIP_NETHERITE,
			() -> Ingredient.of(ModItems.BLAZING_INGOT),
			List.of(new ArmorMaterial.Layer(EmbercraftMod.id("ember"))),
			2.5F,
			0.05F
		)
	);

	private ModArmorMaterials() {
	}

	public static void register() {
		EmbercraftMod.LOGGER.debug("Registering Embercraft armor materials");
	}
}
