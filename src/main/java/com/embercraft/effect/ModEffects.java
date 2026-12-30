package com.embercraft.effect;

import com.embercraft.EmbercraftMod;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

public final class ModEffects {
	public static final Holder<MobEffect> FIREBORN = Registry.registerForHolder(
		BuiltInRegistries.MOB_EFFECT,
		EmbercraftMod.id("fireborn"),
		new FirebornMobEffect(MobEffectCategory.BENEFICIAL, 0xFF5511)
	);

	private ModEffects() {
	}

	public static void register() {
		EmbercraftMod.LOGGER.debug("Registering Embercraft mob effects");
	}
}
