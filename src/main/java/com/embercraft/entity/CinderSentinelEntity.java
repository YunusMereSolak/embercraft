package com.embercraft.entity;

import com.embercraft.mechanics.FireMechanics;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Armored molten guardian that launches cinder fireballs.
 * Weakened ("Quenched") when exposed to water, rain, or snowballs, taking 1.5x damage.
 */
public class CinderSentinelEntity extends Monster {
	private static final EntityDataAccessor<Boolean> QUENCHED = SynchedEntityData.defineId(
		CinderSentinelEntity.class, EntityDataSerializers.BOOLEAN
	);

	private int quenchedTicks;
	private int rangedCooldown = 50;

	public CinderSentinelEntity(EntityType<? extends CinderSentinelEntity> entityType, Level level) {
		super(entityType, level);
		this.xpReward = 15;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
			.add(Attributes.MAX_HEALTH, FireMechanics.SENTINEL_MAX_HEALTH)
			.add(Attributes.ARMOR, 6.0)
			.add(Attributes.ATTACK_DAMAGE, 6.0)
			.add(Attributes.MOVEMENT_SPEED, 0.25)
			.add(Attributes.FOLLOW_RANGE, 28.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(QUENCHED, false);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, false));
		this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.9));
		this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12.0F));
		this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

		this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
		this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
	}

	public boolean isQuenched() {
		return this.entityData.get(QUENCHED);
	}

	public void setQuenched(boolean quenched) {
		this.entityData.set(QUENCHED, quenched);
		if (quenched) {
			this.quenchedTicks = 100;
		} else {
			this.quenchedTicks = 0;
		}
	}

	@Override
	public boolean doHurtTarget(Entity target) {
		boolean hit = super.doHurtTarget(target);
		if (hit && !this.isQuenched()) {
			target.igniteForSeconds(3.0F);
		}
		return hit;
	}

	@Override
	public boolean hurt(DamageSource source, float amount) {
		if (source.getDirectEntity() instanceof Snowball) {
			this.setQuenched(true);
			this.playSound(SoundEvents.FIRE_EXTINGUISH, 1.0F, 1.1F);
		}
		float finalAmount = this.isQuenched() ? amount * FireMechanics.SENTINEL_QUENCHED_DAMAGE_MULTIPLIER : amount;
		return super.hurt(source, finalAmount);
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (!this.level().isClientSide && this.level() instanceof ServerLevel serverLevel) {
			if (this.isInWaterRainOrBubble()) {
				if (!this.isQuenched()) {
					this.playSound(SoundEvents.FIRE_EXTINGUISH, 0.8F, 1.0F);
				}
				this.setQuenched(true);
			} else if (this.quenchedTicks > 0) {
				this.quenchedTicks--;
				if (this.quenchedTicks == 0) {
					this.entityData.set(QUENCHED, false);
				}
			}

			if (this.isQuenched() && this.tickCount % 5 == 0) {
				serverLevel.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 1.1, this.getZ(), 2, 0.3, 0.4, 0.3, 0.02);
			} else if (!this.isQuenched() && this.tickCount % 8 == 0) {
				serverLevel.sendParticles(ParticleTypes.FLAME, this.getX(), this.getY() + 1.2, this.getZ(), 2, 0.3, 0.4, 0.3, 0.01);
			}

			// Periodic cinder fireball shot when target is at mid-range
			LivingEntity target = this.getTarget();
			if (target != null && target.isAlive() && !this.isQuenched()) {
				double distSq = this.distanceToSqr(target);
				if (distSq >= 20.0 && distSq <= 324.0 && this.hasLineOfSight(target)) {
					this.rangedCooldown--;
					if (this.rangedCooldown <= 0) {
						shootCinderBolt(serverLevel, target);
						this.rangedCooldown = 60;
					}
				}
			}
		}
	}

	private void shootCinderBolt(ServerLevel level, LivingEntity target) {
		Vec3 start = this.getEyePosition().add(0.0, -0.2, 0.0);
		Vec3 dir = target.getBoundingBox().getCenter().subtract(start).normalize();
		SmallFireball bolt = new SmallFireball(level, this, dir);
		bolt.setPos(start.x, start.y, start.z);
		level.addFreshEntity(bolt);
		this.playSound(SoundEvents.BLAZE_SHOOT, 0.9F, 1.1F);
	}

	@Override
	public void addAdditionalSaveData(CompoundTag tag) {
		super.addAdditionalSaveData(tag);
		tag.putInt("QuenchedTicks", this.quenchedTicks);
	}

	@Override
	public void readAdditionalSaveData(CompoundTag tag) {
		super.readAdditionalSaveData(tag);
		this.quenchedTicks = tag.getInt("QuenchedTicks");
		this.entityData.set(QUENCHED, this.quenchedTicks > 0);
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return SoundEvents.BLAZE_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.IRON_GOLEM_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.BLAZE_DEATH;
	}
}
