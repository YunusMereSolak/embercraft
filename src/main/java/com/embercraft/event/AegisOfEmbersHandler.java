package com.embercraft.event;

import com.embercraft.advancement.ModCriteria;
import com.embercraft.entity.EmberArrowEntity;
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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Handles Aegis of Embers directional timed parries (<= 5 ticks), proper projectile reflection,
 * durability wear, axe shield-disable cooldown, normal block ignition, and 3-charge blazing cone discharge.
 */
public final class AegisOfEmbersHandler {
	private AegisOfEmbersHandler() {
	}

	public static boolean canAegisBlock(Player player, DamageSource source, float amount) {
		if (amount <= 0.0F || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.is(DamageTypeTags.BYPASSES_SHIELD)) {
			return false;
		}
		Entity direct = source.getDirectEntity();
		if (direct instanceof AbstractArrow arrow && arrow.getPierceLevel() > 0) {
			return false;
		}
		Vec3 sourcePos = source.getSourcePosition();
		if (sourcePos == null) {
			return false;
		}
		Vec3 view = player.calculateViewVector(0.0F, player.getYHeadRot());
		Vec3 toPlayer = sourcePos.vectorTo(player.position());
		toPlayer = new Vec3(toPlayer.x, 0.0, toPlayer.z).normalize();
		return toPlayer.dot(view) < 0.0;
	}

	public static void register() {
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
			if (!(entity instanceof ServerPlayer player)) {
				return true;
			}
			ItemStack useItem = player.getUseItem();
			if (!player.isUsingItem() || !useItem.is(ModItems.AEGIS_OF_EMBERS)) {
				return true;
			}
			if (!canAegisBlock(player, source, amount)) {
				return true;
			}
			int blockingTicks = useItem.getUseDuration(player) - player.getUseItemRemainingTicks();
			if (!FireMechanics.isPerfectParryWindow(blockingTicks)) {
				return true;
			}

			ServerLevel level = player.serverLevel();
			int nextHeat = Math.min(AegisOfEmbersItem.MAX_HEAT, AegisOfEmbersItem.getHeat(useItem) + 1);
			AegisOfEmbersItem.setHeat(useItem, nextHeat);
			level.playSound(null, player.blockPosition(), ModSounds.AEGIS_PARRY, SoundSource.PLAYERS, 1.1F, 0.95F + nextHeat * 0.1F);
			level.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 1.1, player.getZ(), 14, 0.35, 0.35, 0.35, 0.08);
			ModNetworking.sendAegisParry(player, nextHeat);
			ModCriteria.trigger(player, ModCriteria.EVENT_PARRY_AEGIS);

			// Apply minimal durability wear on perfect parry
			if (!player.getAbilities().instabuild && amount >= 3.0F) {
				useItem.hurtAndBreak(1, player, LivingEntity.getSlotForHand(player.getUsedItemHand()));
			}

			Vec3 look = player.getLookAngle().normalize();
			Entity direct = source.getDirectEntity();
			if (direct instanceof AbstractArrow incoming) {
				double speed = Math.max(1.8, incoming.getDeltaMovement().length() * 1.4);
				EmberArrowEntity reflected = new EmberArrowEntity(level, player, new ItemStack(Items.ARROW), useItem);
				Vec3 spawn = player.getEyePosition().add(look.scale(0.8));
				reflected.setPos(spawn.x, spawn.y, spawn.z);
				reflected.shoot(look.x, look.y, look.z, (float) speed, 0.5F);
				reflected.igniteForSeconds(4.0F);
				reflected.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
				level.addFreshEntity(reflected);
				incoming.discard();
			} else if (direct instanceof Projectile proj) {
				Vec3 spawn = player.getEyePosition().add(look.scale(0.8));
				SmallFireball reflected = new SmallFireball(level, player, look) {
					@Override
					protected void onHitBlock(net.minecraft.world.phys.BlockHitResult hitResult) {
						if (!this.level().isClientSide) {
							this.discard();
						}
					}

					@Override
					protected void onHitEntity(net.minecraft.world.phys.EntityHitResult hitResult) {
						if (!this.level().isClientSide) {
							if (hitResult.getEntity() instanceof LivingEntity living && CombatSafety.canHarmTarget(player, living)) {
								living.igniteForSeconds(4.0F);
								living.hurt(this.damageSources().fireball(this, player), 5.0F);
							}
							this.discard();
						}
					}
				};
				reflected.setPos(spawn.x, spawn.y, spawn.z);
				level.addFreshEntity(reflected);
				proj.discard();
			} else if (source.getEntity() instanceof LivingEntity attacker && CombatSafety.canHarmTarget(player, attacker)) {
				attacker.igniteForSeconds(4.0F);
				Vec3 knock = FireMechanics.computeRadialKnockback(player.position(), attacker.position(), 0.9);
				attacker.push(knock.x, 0.3, knock.z);
				attacker.hurtMarked = true;
			}
			return false;
		});

		// Handle Aegis durability loss, axe disable cooldown, and normal melee block ignition
		// (Vanilla Player.hurtCurrentlyUsedShield and disableShield hardcode Items.SHIELD)
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamageTaken, damageTaken, blocked) -> {
			if (!blocked || !(entity instanceof ServerPlayer player)) {
				return;
			}
			ItemStack useItem = player.getUseItem();
			if (!player.isUsingItem() || !useItem.is(ModItems.AEGIS_OF_EMBERS)) {
				return;
			}
			if (!player.getAbilities().instabuild && baseDamageTaken >= 3.0F) {
				int durLoss = 1 + Mth.floor(baseDamageTaken);
				useItem.hurtAndBreak(durLoss, player, LivingEntity.getSlotForHand(player.getUsedItemHand()));
			}
			Entity direct = source.getDirectEntity();
			if (direct instanceof LivingEntity attacker && attacker.canDisableShield()) {
				player.getCooldowns().addCooldown(ModItems.AEGIS_OF_EMBERS, 100);
				player.stopUsingItem();
				player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.SHIELD_BREAK, SoundSource.PLAYERS, 0.8F, 0.9F);
			}
			if (direct == source.getEntity()
				&& source.getEntity() instanceof LivingEntity meleeAttacker
				&& CombatSafety.canHarmTarget(player, meleeAttacker)) {
				meleeAttacker.igniteForSeconds(2.0F);
			}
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
