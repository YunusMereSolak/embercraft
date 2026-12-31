package com.embercraft.event;

import com.embercraft.advancement.ModCriteria;
import com.embercraft.item.AegisOfEmbersItem;
import com.embercraft.item.ModItems;
import com.embercraft.mechanics.CombatSafety;
import com.embercraft.mechanics.FireMechanics;
import com.embercraft.network.ModNetworking;
import com.embercraft.sound.ModSounds;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Handles Aegis of Embers timed parries (<= 5 ticks), projectile reflection, normal block ignition,
 * and 3-charge blazing cone discharge with strict CombatSafety multiplayer protection.
 */
public final class AegisOfEmbersHandler {
	private AegisOfEmbersHandler() {
	}

	public static void register() {
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
			if (!(entity instanceof ServerPlayer player)) {
				return true;
			}
			if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.is(DamageTypeTags.BYPASSES_SHIELD)) {
				return true;
			}
			ItemStack useItem = player.getUseItem();
			if (!player.isUsingItem() || !useItem.is(ModItems.AEGIS_OF_EMBERS)) {
				return true;
			}
			int blockingTicks = useItem.getUseDuration(player) - player.getUseItemRemainingTicks();
			ServerLevel level = player.serverLevel();

			if (FireMechanics.isPerfectParryWindow(blockingTicks)) {
				// Perfect parry! Negate hit, reflect projectile or push attacker, add heat charge
				int nextHeat = Math.min(AegisOfEmbersItem.MAX_HEAT, AegisOfEmbersItem.getHeat(useItem) + 1);
				AegisOfEmbersItem.setHeat(useItem, nextHeat);
				level.playSound(null, player.blockPosition(), ModSounds.AEGIS_PARRY, SoundSource.PLAYERS, 1.1F, 0.95F + nextHeat * 0.1F);
				level.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 1.1, player.getZ(), 14, 0.35, 0.35, 0.35, 0.08);
				ModNetworking.sendAegisParry(player, nextHeat);
				ModCriteria.trigger(player, ModCriteria.EVENT_PARRY_AEGIS);

				Entity direct = source.getDirectEntity();
				if (direct instanceof Projectile proj) {
					Vec3 reflect = player.getLookAngle().normalize().scale(Math.max(1.2, proj.getDeltaMovement().length() * 1.4));
					proj.setDeltaMovement(reflect);
					proj.setOwner(player);
					proj.igniteForSeconds(4.0F);
					proj.hurtMarked = true;
				} else if (source.getEntity() instanceof LivingEntity attacker && CombatSafety.canHarmTarget(player, attacker)) {
					attacker.igniteForSeconds(4.0F);
					Vec3 knock = FireMechanics.computeRadialKnockback(player.position(), attacker.position(), 0.9);
					attacker.push(knock.x, 0.3, knock.z);
					attacker.hurtMarked = true;
				}
				return false;
			}

			// Normal block: ignite melee attacker lightly
			if (source.getEntity() instanceof LivingEntity attacker && CombatSafety.canHarmTarget(player, attacker)) {
				attacker.igniteForSeconds(2.0F);
			}
			return true;
		});
	}

	public static int dischargeHeatBurst(ServerLevel level, ServerPlayer player, ItemStack shield) {
		AegisOfEmbersItem.setHeat(shield, 0);
		Vec3 origin = player.getEyePosition();
		Vec3 look = player.getLookAngle();
		level.playSound(null, player.blockPosition(), ModSounds.AEGIS_BURST, SoundSource.PLAYERS, 1.25F, 1.0F);

		for (int i = 1; i <= 6; i++) {
			Vec3 pt = origin.add(look.scale(i * 0.9));
			level.sendParticles(ParticleTypes.FLAME, pt.x, pt.y - 0.2, pt.z, 6, 0.35 + i * 0.1, 0.25, 0.35 + i * 0.1, 0.05);
		}
		AABB area = player.getBoundingBox().inflate(6.0);
		List<LivingEntity> victims = level.getEntitiesOfClass(LivingEntity.class, area, e -> CombatSafety.canHarmTarget(player, e));
		int hit = 0;
		for (LivingEntity e : victims) {
			if (FireMechanics.isWithinFlameCone(origin, look, e.getBoundingBox().getCenter(), 6.0, 0.55)) {
				e.igniteForSeconds(5.0F);
				e.hurt(level.damageSources().playerAttack(player), 7.0F);
				Vec3 push = FireMechanics.computeRadialKnockback(player.position(), e.position(), 1.1);
				e.push(push.x, 0.35, push.z);
				e.hurtMarked = true;
				hit++;
			}
		}
		player.getCooldowns().addCooldown(shield.getItem(), 40);
		return hit;
	}
}
