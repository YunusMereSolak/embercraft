package com.embercraft.enchantment;

import com.embercraft.EmbercraftMod;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import java.util.Optional;

public final class ModEnchantments {
	public static final ResourceKey<Enchantment> CINDER_BURST = ResourceKey.create(
		Registries.ENCHANTMENT,
		EmbercraftMod.id("cinder_burst")
	);

	public static final ResourceKey<Enchantment> HEAT_SIPHON = ResourceKey.create(
		Registries.ENCHANTMENT,
		EmbercraftMod.id("heat_siphon")
	);

	public static final ResourceKey<Enchantment> MOLTEN_VEIN = ResourceKey.create(
		Registries.ENCHANTMENT,
		EmbercraftMod.id("molten_vein")
	);

	private ModEnchantments() {
	}

	public static int getLevel(ServerLevel level, ItemStack stack, ResourceKey<Enchantment> key) {
		if (stack.isEmpty()) {
			return 0;
		}
		var registry = level.registryAccess().registryOrThrow(Registries.ENCHANTMENT);
		Optional<Holder.Reference<Enchantment>> holder = registry.getHolder(key);
		return holder.map(h -> EnchantmentHelper.getItemEnchantmentLevel(h, stack)).orElse(0);
	}
}
