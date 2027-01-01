package com.embercraft.effect;

import com.embercraft.EmbercraftMod;
import com.embercraft.item.ModItems;
import net.fabricmc.fabric.api.registry.FabricBrewingRecipeRegistryBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.Potions;

public final class ModPotions {
	public static final Holder<Potion> FIREBORN_POTION = Registry.registerForHolder(
		BuiltInRegistries.POTION,
		EmbercraftMod.id("fireborn"),
		new Potion("fireborn", new MobEffectInstance(ModEffects.FIREBORN, 3600, 0))
	);

	public static final Holder<Potion> LONG_FIREBORN_POTION = Registry.registerForHolder(
		BuiltInRegistries.POTION,
		EmbercraftMod.id("long_fireborn"),
		new Potion("fireborn", new MobEffectInstance(ModEffects.FIREBORN, 9600, 0))
	);

	private ModPotions() {
	}

	public static void register() {
		FabricBrewingRecipeRegistryBuilder.BUILD.register(builder -> {
			builder.addMix(Potions.FIRE_RESISTANCE, ModItems.EMBER_CRYSTAL, FIREBORN_POTION);
			builder.addMix(Potions.LONG_FIRE_RESISTANCE, ModItems.EMBER_CRYSTAL, LONG_FIREBORN_POTION);
			builder.addMix(FIREBORN_POTION, Items.REDSTONE, LONG_FIREBORN_POTION);
		});
		EmbercraftMod.LOGGER.debug("Registering Embercraft potions");
	}
}
