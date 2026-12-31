package com.embercraft.advancement;

import com.embercraft.EmbercraftMod;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;

import java.util.Optional;

public final class ModCriteria {
	public static final String EVENT_AUTO_SMELT = "auto_smelt";
	public static final String EVENT_SOLAR_FLARE = "solar_flare";
	public static final String EVENT_CHARM_RESCUE = "charm_rescue";
	public static final String EVENT_PHOENIX_REBIRTH = "phoenix_rebirth";
	public static final String EVENT_SLAY_SOVEREIGN = "slay_sovereign";
	public static final String EVENT_SLAY_PHOENIX = "slay_phoenix";
	public static final String EVENT_ASHEN_SANCTUM = "ashen_sanctum";
	public static final String EVENT_PARRY_AEGIS = "parry_aegis";
	public static final String EVENT_SOULFIRE_INFUSE = "soulfire_infuse";
	public static final String EVENT_HEARTHSTONE_TP = "hearthstone_tp";

	public static final EmberEventTrigger EMBER_EVENT = Registry.register(
		BuiltInRegistries.TRIGGER_TYPES,
		EmbercraftMod.id("ember_event"),
		new EmberEventTrigger()
	);

	private ModCriteria() {
	}

	public static void trigger(ServerPlayer player, String event) {
		if (player != null) {
			EMBER_EVENT.trigger(player, event);
		}
	}

	public static void register() {
		EmbercraftMod.LOGGER.debug("Registering Embercraft advancement criteria");
	}

	public static final class EmberEventTrigger extends SimpleCriterionTrigger<EmberEventTrigger.TriggerInstance> {
		@Override
		public Codec<TriggerInstance> codec() {
			return TriggerInstance.CODEC;
		}

		public void trigger(ServerPlayer player, String event) {
			this.trigger(player, instance -> instance.matches(event));
		}

		public record TriggerInstance(Optional<ContextAwarePredicate> player, String event)
			implements SimpleCriterionTrigger.SimpleInstance {
			public static final Codec<TriggerInstance> CODEC = RecordCodecBuilder.create(instance ->
				instance.group(
					EntityPredicate.ADVANCEMENT_CODEC.optionalFieldOf("player").forGetter(TriggerInstance::player),
					Codec.STRING.fieldOf("event").forGetter(TriggerInstance::event)
				).apply(instance, TriggerInstance::new)
			);

			public boolean matches(String triggeredEvent) {
				return this.event.equals(triggeredEvent);
			}
		}
	}
}
