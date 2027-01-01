package com.embercraft.entity;

import com.embercraft.mechanics.CombatSafety;
import com.embercraft.mechanics.FireMechanics;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * Griefing-free circular ember zone spawned by the Ember Flask.
 * Ignites, slows, and burns enemies standing inside for 6 seconds without destroying or igniting blocks.
 */
public class EmberPoolEntity extends Entity {
	private int remainingTicks = FireMechanics.EMBER_FLASK_DURATION_TICKS;
	@Nullable
	private UUID ownerUuid;

	public EmberPoolEntity(EntityType<? extends EmberPoolEntity> entityType, Level level) {
		super(entityType, level);
		this.noPhysics = true;
	}

	public void setOwnerUuid(@Nullable UUID ownerUuid) {
		this.ownerUuid = ownerUuid;
	}

	public int getRemainingTicks() {
		return this.remainingTicks;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
	}

	@Override
	public void tick() {
		super.tick();
		double radius = FireMechanics.EMBER_FLASK_RADIUS;

		if (this.level() instanceof ServerLevel serverLevel) {
			if (this.isInWater()) {
				serverLevel.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.8F, 1.0F);
				serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE, this.getX(), this.getY() + 0.2, this.getZ(), 10, 0.6, 0.2, 0.6, 0.02);
				this.discard();
				return;
			}
			this.remainingTicks--;
			if (this.remainingTicks % 2 == 0) {
				for (int i = 0; i < 8; i++) {
					double angle = this.random.nextDouble() * Math.PI * 2.0;
					double r = Math.sqrt(this.random.nextDouble()) * radius;
					double px = this.getX() + Math.cos(angle) * r;
					double pz = this.getZ() + Math.sin(angle) * r;
					serverLevel.sendParticles(ParticleTypes.FLAME, px, this.getY() + 0.1, pz, 1, 0.0, 0.05, 0.0, 0.01);
				}
				if (this.remainingTicks % 6 == 0) {
					serverLevel.sendParticles(ParticleTypes.SMOKE, this.getX(), this.getY() + 0.2, this.getZ(), 3, radius * 0.4, 0.08, radius * 0.4, 0.02);
				}
			}

			if (this.remainingTicks % 10 == 0) {
				LivingEntity owner = null;
				if (this.ownerUuid != null) {
					owner = serverLevel.getServer().getPlayerList().getPlayer(this.ownerUuid);
					if (owner == null && serverLevel.getEntity(this.ownerUuid) instanceof LivingEntity livingOwner) {
						owner = livingOwner;
					}
				}
				LivingEntity resolvedOwner = owner;
				AABB box = new AABB(
					this.getX() - radius, this.getY() - 0.5, this.getZ() - radius,
					this.getX() + radius, this.getY() + 1.8, this.getZ() + radius
				);
				List<LivingEntity> entities = serverLevel.getEntitiesOfClass(
					LivingEntity.class,
					box,
					e -> CombatSafety.canHarmOwnedTarget(serverLevel, this.ownerUuid, resolvedOwner, e)
				);
				for (LivingEntity entity : entities) {
					double dx = entity.getX() - this.getX();
					double dz = entity.getZ() - this.getZ();
					if (dx * dx + dz * dz <= radius * radius) {
						entity.igniteForSeconds(3.0F);
						if (resolvedOwner instanceof net.minecraft.world.entity.player.Player p) {
							entity.setLastHurtByPlayer(p);
						}
						entity.hurt(serverLevel.damageSources().onFire(), FireMechanics.EMBER_FLASK_TICK_DAMAGE);
						entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 0));
					}
				}
			}

			if (this.remainingTicks <= 0) {
				this.discard();
			}
		}
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag tag) {
		if (tag.contains("RemainingTicks")) {
			this.remainingTicks = Math.max(0, Math.min(FireMechanics.EMBER_FLASK_DURATION_TICKS * 4, tag.getInt("RemainingTicks")));
		}
		if (tag.hasUUID("Owner")) {
			this.ownerUuid = tag.getUUID("Owner");
		} else {
			this.ownerUuid = null;
		}
	}

	@Override
	protected void addAdditionalSaveData(CompoundTag tag) {
		tag.putInt("RemainingTicks", this.remainingTicks);
		if (this.ownerUuid != null) {
			tag.putUUID("Owner", this.ownerUuid);
		}
	}
}
