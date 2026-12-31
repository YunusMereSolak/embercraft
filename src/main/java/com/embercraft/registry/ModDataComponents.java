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

	public static final DataComponentType<Boolean> SOULFIRE_INFUSED = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE,
		EmbercraftMod.id("soulfire_infused"),
		DataComponentType.<Boolean>builder()
			.persistent(Codec.BOOL)
			.networkSynchronized(ByteBufCodecs.BOOL)
			.build()
	);

	public static final DataComponentType<Integer> AEGIS_HEAT = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE,
		EmbercraftMod.id("aegis_heat"),
		DataComponentType.<Integer>builder()
			.persistent(Codec.INT)
			.networkSynchronized(ByteBufCodecs.VAR_INT)
			.build()
	);

	public static final DataComponentType<String> HEARTHSTONE_LINK = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE,
		EmbercraftMod.id("hearthstone_link"),
		DataComponentType.<String>builder()
			.persistent(Codec.STRING)
			.networkSynchronized(ByteBufCodecs.STRING_UTF8)
			.build()
	);

	private ModDataComponents() {
	}

	public static void register() {
		EmbercraftMod.LOGGER.debug("Registering Embercraft data components");
	}
}
