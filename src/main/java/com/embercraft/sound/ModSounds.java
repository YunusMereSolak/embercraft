package com.embercraft.sound;

import com.embercraft.EmbercraftMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;

public final class ModSounds {
	// Cinder Sentinel
	public static final SoundEvent CINDER_SENTINEL_AMBIENT = register("entity.cinder_sentinel.ambient");
	public static final SoundEvent CINDER_SENTINEL_HURT = register("entity.cinder_sentinel.hurt");
	public static final SoundEvent CINDER_SENTINEL_DEATH = register("entity.cinder_sentinel.death");
	public static final SoundEvent CINDER_SENTINEL_QUENCH = register("entity.cinder_sentinel.quench");
	public static final SoundEvent CINDER_SENTINEL_SHOOT = register("entity.cinder_sentinel.shoot");

	// Ember Sovereign
	public static final SoundEvent EMBER_SOVEREIGN_AMBIENT = register("entity.ember_sovereign.ambient");
	public static final SoundEvent EMBER_SOVEREIGN_HURT = register("entity.ember_sovereign.hurt");
	public static final SoundEvent EMBER_SOVEREIGN_DEATH = register("entity.ember_sovereign.death");
	public static final SoundEvent EMBER_SOVEREIGN_ROAR = register("entity.ember_sovereign.roar");
	public static final SoundEvent EMBER_SOVEREIGN_SLAM = register("entity.ember_sovereign.slam");

	// Phoenix Final Boss
	public static final SoundEvent PHOENIX_AMBIENT = register("entity.phoenix.ambient");
	public static final SoundEvent PHOENIX_HURT = register("entity.phoenix.hurt");
	public static final SoundEvent PHOENIX_DEATH = register("entity.phoenix.death");
	public static final SoundEvent PHOENIX_FLAP = register("entity.phoenix.flap");
	public static final SoundEvent PHOENIX_SCREECH = register("entity.phoenix.screech");
	public static final SoundEvent PHOENIX_REBIRTH_COLLAPSE = register("entity.phoenix.rebirth_collapse");
	public static final SoundEvent PHOENIX_REBIRTH_CHARGE = register("entity.phoenix.rebirth_charge");
	public static final SoundEvent PHOENIX_REBIRTH_BURST = register("entity.phoenix.rebirth_burst");

	private ModSounds() {
	}

	private static SoundEvent register(String name) {
		var id = EmbercraftMod.id(name);
		return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
	}

	public static void register() {
		EmbercraftMod.LOGGER.debug("Registering custom Embercraft synthesized sound events");
	}
}
