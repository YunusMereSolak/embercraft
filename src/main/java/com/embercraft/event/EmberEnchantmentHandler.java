package com.embercraft.event;

import com.embercraft.enchantment.ModEnchantments;
import com.embercraft.mechanics.CombatSafety;
import com.embercraft.mechanics.FireMechanics;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * Handles custom data-driven Embercraft enchantments:
 * - Cinder Burst: burning foes explode into a non-griefing ember burst on death.
 * - Heat Siphon: hitting burning foes has a chance to mend durability and restore small HP.
 */
public final class EmberEnchantmentHandler {
	private static final ThreadLocal<Boolean> BURSTING = ThreadLocal.withInitial(() -> false);

	private EmberEnchantmentHandler() {
	}

	public static void register() {
		ServerLivingEntityEvents.AFTER_DEATH.register(EmberEnchantmentHandler::onAfterDeath);
		ServerLivingEntityEvents.AFTER_DAMAGE.register(EmberEnchantmentHandler::onAfterDamage);
	}

	private static void onAfterDeath(LivingEntity victim, DamageSource source) {
		if (BURSTING.get() || !(victim.level() instanceof ServerLevel serverLevel) || !victim.isOnFire()) {
			return;
		}
		if (!(source.getEntity() instanceof LivingEntity attacker)) {
			return;
		}
		ItemStack weapon = attacker.getMainHandItem();
		int level = ModEnchantments.getLevel(serverLevel, weapon, ModEnchantments.CINDER_BURST);
		if (level <= 0) {
			return;
		}

		double radius = FireMechanics.computeCinderBurstRadius(level);
		float damage = FireMechanics.computeCinderBurstDamage(level);
		AABB area = victim.getBoundingBox().inflate(radius);
		List<LivingEntity> nearby = serverLevel.getEntitiesOfClass(
			LivingEntity.class, area,
			e -> e != victim && CombatSafety.canHarmTarget(attacker, e)
		);
		BURSTING.set(true);
		try {
			for (LivingEntity target : nearby) {
				if (target.position().distanceToSqr(victim.position()) <= radius * radius) {
					target.igniteForSeconds(3.0F + level);
					target.hurt(serverLevel.damageSources().onFire(), damage);
				}
			}
		} finally {
			BURSTING.set(false);
		}

		serverLevel.playSound(null, victim.getX(), victim.getY(), victim.getZ(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.0F, 1.1F);
		serverLevel.sendParticles(ParticleTypes.FLAME, victim.getX(), victim.getY() + 0.8, victim.getZ(), 24, radius * 0.3, 0.5, radius * 0.3, 0.08);
		serverLevel.sendParticles(ParticleTypes.LAVA, victim.getX(), victim.getY() + 0.8, victim.getZ(), 8, 0.4, 0.3, 0.4, 0.05);
	}

	private static void onAfterDamage(LivingEntity victim, DamageSource source, float baseDamageTaken, float damageTaken, boolean blocked) {
		if (blocked || damageTaken <= 0.0F || !(victim.level() instanceof ServerLevel serverLevel)) {
			return;
		}
		if (!victim.isOnFire() || !CombatSafety.isValidMobTarget(victim)
			|| !(source.getEntity() instanceof LivingEntity attacker)
			|| source.getDirectEntity() != attacker || attacker == victim) {
			return;
		}
		ItemStack weapon = attacker.getMainHandItem();
		int level = ModEnchantments.getLevel(serverLevel, weapon, ModEnchantments.HEAT_SIPHON);
		if (level <= 0) {
			return;
		}

		float chance = FireMechanics.computeHeatSiphonChance(level);
		if (serverLevel.random.nextFloat() < chance) {
			if (weapon.isDamaged()) {
				weapon.setDamageValue(Math.max(0, weapon.getDamageValue() - level));
			}
			attacker.heal(0.5F * level);
			serverLevel.sendParticles(ParticleTypes.FLAME, attacker.getX(), attacker.getY() + 1.1, attacker.getZ(), 6, 0.3, 0.3, 0.3, 0.03);
			serverLevel.sendParticles(ParticleTypes.HEART, attacker.getX(), attacker.getY() + 1.8, attacker.getZ(), 2, 0.2, 0.2, 0.2, 0.02);
		}
	}
}
