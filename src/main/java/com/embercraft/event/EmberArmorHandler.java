package com.embercraft.event;

import com.embercraft.item.ModItems;
import com.embercraft.mechanics.CombatSafety;
import com.embercraft.mechanics.FireMechanics;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class EmberArmorHandler {
	private static final EquipmentSlot[] ARMOR_SLOTS = {
		EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
	};
	private static final ThreadLocal<Boolean> REDUCING_FIRE_DAMAGE = ThreadLocal.withInitial(() -> false);

	private EmberArmorHandler() {
	}

	public static void register() {
		ServerLivingEntityEvents.ALLOW_DAMAGE.register(EmberArmorHandler::onAllowDamage);
		ServerLivingEntityEvents.AFTER_DAMAGE.register(EmberArmorHandler::onAfterDamage);
		ServerTickEvents.END_SERVER_TICK.register(EmberArmorHandler::onServerTick);
	}

	public static int countEmberArmorPieces(Entity entity) {
		if (!(entity instanceof LivingEntity living)) {
			return 0;
		}
		int count = 0;
		for (EquipmentSlot slot : ARMOR_SLOTS) {
			var stack = living.getItemBySlot(slot);
			if (stack.is(ModItems.EMBER_HELMET)
				|| stack.is(ModItems.EMBER_CHESTPLATE)
				|| stack.is(ModItems.EMBER_LEGGINGS)
				|| stack.is(ModItems.EMBER_BOOTS)) {
				count++;
			}
		}
		return count;
	}

	public static boolean hasAnyEmberArmor(Entity entity) {
		return countEmberArmorPieces(entity) > 0;
	}

	public static boolean hasFullEmberArmor(Entity entity) {
		return countEmberArmorPieces(entity) == 4;
	}

	/**
	 * True pre-damage reduction: prevents lethal fire hits that would survive after reduction
	 * and avoids healing Absorption hearts back as real HP.
	 */
	private static boolean onAllowDamage(LivingEntity victim, DamageSource source, float amount) {
		if (REDUCING_FIRE_DAMAGE.get() || amount <= 0.0F
			|| !source.is(DamageTypeTags.IS_FIRE)
			|| source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
			|| !victim.isAlive() || victim.fireImmune()
			|| victim.hasEffect(MobEffects.FIRE_RESISTANCE) || victim.isInvulnerableTo(source)) {
			return true;
		}
		int pieces = countEmberArmorPieces(victim);
		if (pieces <= 0) {
			return true;
		}
		float reduced = amount * FireMechanics.computeEmberArmorDamageMultiplier(pieces);
		REDUCING_FIRE_DAMAGE.set(true);
		try {
			victim.hurt(source, reduced);
		} finally {
			REDUCING_FIRE_DAMAGE.set(false);
		}
		return false;
	}

	private static void onAfterDamage(LivingEntity victim, DamageSource source, float baseDamageTaken, float damageTaken, boolean blocked) {
		if (blocked || damageTaken <= 0.0F || !victim.isAlive()) {
			return;
		}
		if (hasFullEmberArmor(victim)
			&& !source.is(DamageTypeTags.IS_PROJECTILE)
			&& source.getEntity() instanceof LivingEntity attacker
			&& CombatSafety.canHarmTarget(victim, attacker)) {
			attacker.igniteForSeconds(3.0F);
			if (victim.level() instanceof ServerLevel serverLevel) {
				serverLevel.sendParticles(
					ParticleTypes.FLAME,
					attacker.getX(),
					attacker.getY() + attacker.getBbHeight() * 0.5,
					attacker.getZ(),
					10,
					0.3,
					0.4,
					0.3,
					0.06
				);
			}
		}
	}

	private static void onServerTick(MinecraftServer server) {
		if (server.getTickCount() % 10 != 0) {
			return;
		}
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (!player.isSpectator() && !player.getAbilities().flying && hasFullEmberArmor(player) && player.isInLava()) {
				player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 30, 0, true, false, true));
				Vec3 motion = player.getDeltaMovement();
				if (motion.horizontalDistanceSqr() > 0.001 && motion.horizontalDistanceSqr() < 0.16) {
					player.setDeltaMovement(motion.x * 1.25, motion.y, motion.z * 1.25);
					player.hurtMarked = true;
				}
			}
		}
	}
}
