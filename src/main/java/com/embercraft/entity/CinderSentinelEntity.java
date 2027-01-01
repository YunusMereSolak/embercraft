package com.embercraft.entity;

import com.embercraft.mechanics.FireMechanics;
import com.embercraft.sound.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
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

import java.util.EnumSet;

/**
 * Armored molten guardian with custom synthesized sounds, tactical strafing/spacing AI,
 * articulated shoot/melee animations, and a quenched elemental weakness (1.5x damage).
 */
public class CinderSentinelEntity extends Monster {
	public static final int ANIM_IDLE = 0;
	public static final int ANIM_MELEE = 1;
	public static final int ANIM_SHOOT = 2;

	private static final EntityDataAccessor<Boolean> QUENCHED = SynchedEntityData.defineId(
		CinderSentinelEntity.class, EntityDataSerializers.BOOLEAN
	);
	private static final EntityDataAccessor<Integer> ANIM_STATE = SynchedEntityData.defineId(
		CinderSentinelEntity.class, EntityDataSerializers.INT
	);
	private static final EntityDataAccessor<Integer> ANIM_TICKS = SynchedEntityData.defineId(
		CinderSentinelEntity.class, EntityDataSerializers.INT
	);

	private int quenchedTicks;
	private int rangedCooldown = 45;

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
		builder.define(ANIM_STATE, ANIM_IDLE);
		builder.define(ANIM_TICKS, 0);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(2, new SentinelCombatGoal(this));
		this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.15, false));
		this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.9));
		this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12.0F));
		this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

		this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
		this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
	}

	public boolean isQuenched() {
		return this.entityData.get(QUENCHED);
	}

	public int getAnimState() {
		return this.entityData.get(ANIM_STATE);
	}

	public int getAnimTicks() {
		return this.entityData.get(ANIM_TICKS);
	}

	private void startAnim(int state, int duration) {
		this.entityData.set(ANIM_STATE, state);
		this.entityData.set(ANIM_TICKS, duration);
	}

	public void setQuenched(boolean quenched) {
		this.entityData.set(QUENCHED, quenched);
		this.quenchedTicks = quenched ? 100 : 0;
	}

	@Override
	public boolean isAlliedTo(Entity other) {
		if (other instanceof CinderSentinelEntity || other instanceof EmberSovereignEntity) {
			return true;
		}
		return super.isAlliedTo(other);
	}

	@Override
	public boolean doHurtTarget(Entity target) {
		this.startAnim(ANIM_MELEE, 14);
		boolean hit = super.doHurtTarget(target);
		if (hit && !this.isQuenched()) {
			target.igniteForSeconds(3.0F);
		}
		return hit;
	}

	@Override
	public boolean isSensitiveToWater() {
		return true;
	}

	@Override
	public boolean hurt(DamageSource source, float amount) {
		if (!this.level().isClientSide && this.isAlive() && source.getDirectEntity() instanceof Snowball) {
			this.setQuenched(true);
			this.playSound(ModSounds.CINDER_SENTINEL_QUENCH, 1.0F, 1.05F);
		}
		float finalAmount = this.isQuenched() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
			? amount * FireMechanics.SENTINEL_QUENCHED_DAMAGE_MULTIPLIER
			: amount;
		return super.hurt(source, finalAmount);
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (!this.level().isClientSide && this.level() instanceof ServerLevel serverLevel) {
			if (!this.isAlive()) {
				return;
			}
			int animT = this.getAnimTicks();
			if (animT > 0) {
				this.entityData.set(ANIM_TICKS, animT - 1);
				if (animT - 1 == 0) {
					this.entityData.set(ANIM_STATE, ANIM_IDLE);
				}
			}

			if (this.isInWaterRainOrBubble()) {
				if (!this.isQuenched()) {
					this.playSound(ModSounds.CINDER_SENTINEL_QUENCH, 0.9F, 0.95F);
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

			if (this.rangedCooldown > 0) {
				this.rangedCooldown--;
			}
		}
	}

	private void shootCinderBolt(ServerLevel level, LivingEntity target) {
		this.startAnim(ANIM_SHOOT, 16);
		Vec3 start = this.getEyePosition().add(0.0, -0.2, 0.0);
		Vec3 diff = target.getBoundingBox().getCenter().subtract(start);
		Vec3 dir = diff.lengthSqr() < 1.0E-4 ? this.getLookAngle() : diff.normalize();
		SmallFireball bolt = new SmallFireball(level, this, dir);
		bolt.setPos(start.x, start.y, start.z);
		level.addFreshEntity(bolt);
		this.playSound(ModSounds.CINDER_SENTINEL_SHOOT, 0.95F, 0.95F + this.random.nextFloat() * 0.15F);
	}

	@Override
	public void addAdditionalSaveData(CompoundTag tag) {
		super.addAdditionalSaveData(tag);
		tag.putInt("QuenchedTicks", this.quenchedTicks);
	}

	@Override
	public void readAdditionalSaveData(CompoundTag tag) {
		super.readAdditionalSaveData(tag);
		this.quenchedTicks = Math.max(0, Math.min(600, tag.getInt("QuenchedTicks")));
		this.entityData.set(QUENCHED, this.quenchedTicks > 0);
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return ModSounds.CINDER_SENTINEL_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return ModSounds.CINDER_SENTINEL_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return ModSounds.CINDER_SENTINEL_DEATH;
	}

	/**
	 * Tactical mid-range strafing & spacing AI: maintains orbit when firing cinder bolts,
	 * then lets MeleeAttackGoal close in when quenched or on bolt cooldown.
	 */
	private static final class SentinelCombatGoal extends Goal {
		private final CinderSentinelEntity mob;
		private int strafeDir = 1;
		private int strafeTimer;

		SentinelCombatGoal(CinderSentinelEntity mob) {
			this.mob = mob;
			this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			LivingEntity target = this.mob.getTarget();
			if (target == null || !target.isAlive() || this.mob.isQuenched()) {
				return false;
			}
			double distSq = this.mob.distanceToSqr(target);
			return distSq >= 36.0 && distSq <= 324.0;
		}

		@Override
		public void stop() {
			this.mob.getMoveControl().strafe(0.0F, 0.0F);
		}

		@Override
		public void tick() {
			LivingEntity target = this.mob.getTarget();
			if (target == null) {
				return;
			}
			double distSq = this.mob.distanceToSqr(target);
			boolean los = this.mob.hasLineOfSight(target);
			this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);

			this.strafeTimer--;
			if (this.strafeTimer <= 0) {
				this.strafeDir = this.mob.random.nextBoolean() ? 1 : -1;
				this.strafeTimer = 30 + this.mob.random.nextInt(30);
			}

			if (distSq > 169.0 || !los) {
				this.mob.getNavigation().moveTo(target, 1.05);
			} else {
				this.mob.getNavigation().stop();
				this.mob.getMoveControl().strafe(distSq < 64.0 ? -0.35F : 0.05F, 0.45F * this.strafeDir);
			}

			if (los && this.mob.rangedCooldown <= 0 && this.mob.level() instanceof ServerLevel serverLevel) {
				this.mob.shootCinderBolt(serverLevel, target);
				this.mob.rangedCooldown = 58;
			}
		}
	}
}
