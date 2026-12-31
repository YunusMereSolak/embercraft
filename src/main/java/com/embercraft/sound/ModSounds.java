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

	// Magma Vent & Ashen Sanctum
	public static final SoundEvent MAGMA_VENT_ERUPT = register("block.magma_vent.erupt");
	public static final SoundEvent MAGMA_VENT_HISS = register("block.magma_vent.hiss");
	public static final SoundEvent SANCTUM_UNLOCK = register("block.sanctum.unlock");

	// Ember Crucible
	public static final SoundEvent EMBER_CRUCIBLE_MELT = register("block.ember_crucible.melt");
	public static final SoundEvent EMBER_CRUCIBLE_POUR = register("block.ember_crucible.pour");
	public static final SoundEvent EMBER_CRUCIBLE_RECYCLE = register("block.ember_crucible.recycle");

	// Hearthstone Anchor
	public static final SoundEvent HEARTHSTONE_CHANNEL = register("block.hearthstone.channel");
	public static final SoundEvent HEARTHSTONE_TELEPORT = register("block.hearthstone.teleport");
	public static final SoundEvent HEARTHSTONE_LINK = register("block.hearthstone.link");

	// Phoenix Mantle
	public static final SoundEvent PHOENIX_MANTLE_UPDRAFT = register("item.phoenix_mantle.updraft");
	public static final SoundEvent PHOENIX_MANTLE_LAND = register("item.phoenix_mantle.land");

	// Aegis of Embers
	public static final SoundEvent AEGIS_PARRY = register("item.aegis.parry");
	public static final SoundEvent AEGIS_BURST = register("item.aegis.burst");

	// Soulfire Infusion
	public static final SoundEvent SOULFIRE_INFUSE = register("item.soulfire.infuse");
	public static final SoundEvent SOULFIRE_BURN = register("item.soulfire.burn");

	// Cinder Salamander
	public static final SoundEvent CINDER_SALAMANDER_AMBIENT = register("entity.cinder_salamander.ambient");
	public static final SoundEvent CINDER_SALAMANDER_HURT = register("entity.cinder_salamander.hurt");
	public static final SoundEvent CINDER_SALAMANDER_DEATH = register("entity.cinder_salamander.death");
	public static final SoundEvent CINDER_SALAMANDER_SNIFF = register("entity.cinder_salamander.sniff");

	// Ember Skiff
	public static final SoundEvent EMBER_SKIFF_PADDLE = register("entity.ember_skiff.paddle");
	public static final SoundEvent EMBER_SKIFF_BOOST = register("entity.ember_skiff.boost");

	// Pyrosmith Villager
	public static final SoundEvent PYROSMITH_WORK = register("entity.pyrosmith.work");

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
