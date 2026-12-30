package com.embercraft.registry;

import com.embercraft.EmbercraftMod;
import com.mojang.serialization.Codec;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;

public final class ModDataComponents {
	public static final DataComponentType<Integer> EMBER_CHARGE = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE,
		EmbercraftMod.id("ember_charge"),
		DataComponentType.<Integer>builder()
			.persistent(Codec.INT)
			.networkSynchronized(ByteBufCodecs.VAR_INT)
			.build()
	);

	private ModDataComponents() {
	}

	public static void register() {
		EmbercraftMod.LOGGER.debug("Registering Embercraft data components");
	}
}
