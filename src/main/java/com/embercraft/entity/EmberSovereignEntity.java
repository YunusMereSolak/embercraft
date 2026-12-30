package com.embercraft.entity;

import com.embercraft.advancement.ModCriteria;
import com.embercraft.mechanics.FireMechanics;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Ritual Mini-Boss summoned from a lit Ember Brazier using an Ember Core.
 * Phase 1 unleashes Flame Waves; Phase 2 (<50% HP) enrages with Ring of Fire slams and Cinder Sentinel summons.
 */
public class EmberSovereignEntity extends Monster {
	private static final EntityDataAccessor<Boolean> ENRAGED = SynchedEntityData.defineId(
		EmberSovereignEntity.class, EntityDataSerializers.BOOLEAN
	);
	private static final EntityDataAccessor<Integer> ATTACK_ANIM_TICKS = SynchedEntityData.defineId(
		EmberSovereignEntity.class, EntityDataSerializers.INT
	);

	private final ServerBossEvent bossEvent = new ServerBossEvent(
		this.getDisplayName(),
		BossEvent.BossBarColor.RED,
		BossEvent.BossBarOverlay.NOTCHED_6
	);

	private int flameWaveCooldown = 70;
	private int ringSlamCooldown = 100;
	private int summonCooldown = 160;

	public EmberSovereignEntity(EntityType<? extends EmberSovereignEntity> entityType, Level level) {
		super(entityType, level);
		this.xpReward = 120;
		this.setPersistenceRequired();
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
			.add(Attributes.MAX_HEALTH, FireMechanics.SOVEREIGN_MAX_HEALTH)
			.add(Attributes.ARMOR, 10.0)
			.add(Attributes.ATTACK_DAMAGE, 9.0)
			.add(Attributes.MOVEMENT_SPEED, 0.27)
			.add(Attributes.KNOCKBACK_RESISTANCE, 0.7)
			.add(Attributes.FOLLOW_RANGE, 36.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(ENRAGED, false);
		builder.define(ATTACK_ANIM_TICKS, 0);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2, false));
		this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.85));
		this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 20.0F));
		this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

		this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
		this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
	}

	public boolean isEnraged() {
		return this.entityData.get(ENRAGED);
	}

	public int getAttackAnimTicks() {
		return this.entityData.get(ATTACK_ANIM_TICKS);
	}

	@Override
	public void setCustomName(Component name) {
		super.setCustomName(name);
		this.bossEvent.setName(this.getDisplayName());
	}

	@Override
	public void startSeenByPlayer(ServerPlayer player) {
		super.startSeenByPlayer(player);
		this.bossEvent.addPlayer(player);
	}

	@Override
	public void stopSeenByPlayer(ServerPlayer player) {
		super.stopSeenByPlayer(player);
		this.bossEvent.removePlayer(player);
	}

	@Override
	public void aiStep() {
		super.aiStep();
		int anim = this.getAttackAnimTicks();
		if (anim > 0 && !this.level().isClientSide) {
			this.entityData.set(ATTACK_ANIM_TICKS, anim - 1);
		}

		if (!this.level().isClientSide && this.level() instanceof ServerLevel serverLevel) {
			this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());

			// Enter Phase 2 below 50% health
			if (!this.isEnraged() && this.getHealth() <= this.getMaxHealth() * 0.5F) {
				this.entityData.set(ENRAGED, true);
				this.bossEvent.setColor(BossEvent.BossBarColor.YELLOW);
				var speed = this.getAttribute(Attributes.MOVEMENT_SPEED);
				if (speed != null) {
					speed.setBaseValue(0.32);
				}
				this.playSound(SoundEvents.ENDER_DRAGON_GROWL, 1.1F, 0.75F);
				serverLevel.sendParticles(ParticleTypes.FLAME, this.getX(), this.getY() + 1.4, this.getZ(), 40, 0.9, 1.0, 0.9, 0.12);
			}

			if (this.tickCount % 4 == 0) {
				serverLevel.sendParticles(
					this.isEnraged() ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME,
					this.getX(), this.getY() + 1.3, this.getZ(),
					this.isEnraged() ? 4 : 2, 0.5, 0.8, 0.5, 0.03
				);
			}

			LivingEntity target = this.getTarget();
			if (target != null && target.isAlive()) {
				this.flameWaveCooldown--;
				if (this.flameWaveCooldown <= 0 && this.distanceToSqr(target) <= 81.0) {
					castFlameWave(serverLevel, target);
					this.flameWaveCooldown = this.isEnraged() ? 70 : 90;
				}

				if (this.isEnraged()) {
					this.ringSlamCooldown--;
					if (this.ringSlamCooldown <= 0) {
						castRingSlam(serverLevel);
						this.ringSlamCooldown = 110;
					}

					this.summonCooldown--;
					if (this.summonCooldown <= 0) {
						trySummonMinion(serverLevel);
						this.summonCooldown = 400;
					}
				}
			}
		}
	}

	@Override
	public boolean doHurtTarget(Entity target) {
		boolean hit = super.doHurtTarget(target);
		if (hit) {
			target.igniteForSeconds(4.0F);
		}
		return hit;
	}

	private void castFlameWave(ServerLevel level, LivingEntity target) {
		this.entityData.set(ATTACK_ANIM_TICKS, 16);
		Vec3 origin = this.getEyePosition();
		Vec3 look = target.getBoundingBox().getCenter().subtract(origin).normalize();
		double range = 8.0;

		List<LivingEntity> candidates = level.getEntitiesOfClass(
			LivingEntity.class,
			this.getBoundingBox().inflate(range),
			e -> e != this && !(e instanceof CinderSentinelEntity) && !(e instanceof ArmorStand) && e.isAlive()
		);
		for (LivingEntity e : candidates) {
			if (FireMechanics.isWithinFlameCone(origin, look, e.getBoundingBox().getCenter(), range, 0.6)) {
				e.igniteForSeconds(5.0F);
				e.hurt(level.damageSources().mobAttack(this), this.isEnraged() ? 8.0F : 6.0F);
			}
		}

		this.playSound(SoundEvents.BLAZE_SHOOT, 1.3F, 0.75F);
		for (int i = 1; i <= 10; i++) {
			Vec3 pt = origin.add(look.scale(range * i / 10.0));
			level.sendParticles(ParticleTypes.FLAME, pt.x, pt.y - 0.3, pt.z, 6, 0.35, 0.25, 0.35, 0.05);
		}
	}

	private void castRingSlam(ServerLevel level) {
		this.entityData.set(ATTACK_ANIM_TICKS, 20);
		Vec3 origin = this.position();
		double radius = 6.5;
		AABB box = this.getBoundingBox().inflate(radius, 2.5, radius);

		List<LivingEntity> candidates = level.getEntitiesOfClass(
			LivingEntity.class, box,
			e -> e != this && !(e instanceof CinderSentinelEntity) && !(e instanceof ArmorStand) && e.isAlive()
		);
		for (LivingEntity e : candidates) {
			if (e.position().distanceToSqr(origin) <= radius * radius) {
				e.igniteForSeconds(6.0F);
				e.hurt(level.damageSources().mobAttack(this), 7.5F);
				Vec3 push = FireMechanics.computeRadialKnockback(origin, e.position(), 1.1);
				e.push(push.x, 0.45, push.z);
				e.hurtMarked = true;
			}
		}

		this.playSound(SoundEvents.GENERIC_EXPLODE.value(), 1.0F, 0.75F);
		for (int i = 0; i < 36; i++) {
			double angle = Math.PI * 2.0 * i / 36.0;
			level.sendParticles(ParticleTypes.FLAME, origin.x + Math.cos(angle) * 3.0, origin.y + 0.4, origin.z + Math.sin(angle) * 3.0, 2, 0.1, 0.1, 0.1, 0.12);
		}
	}

	private void trySummonMinion(ServerLevel level) {
		int existing = level.getEntitiesOfClass(CinderSentinelEntity.class, this.getBoundingBox().inflate(18.0)).size();
		if (existing >= 2) {
			return;
		}
		CinderSentinelEntity sentinel = ModEntities.CINDER_SENTINEL.create(level);
		if (sentinel != null) {
			double angle = this.random.nextDouble() * Math.PI * 2.0;
			sentinel.moveTo(this.getX() + Math.cos(angle) * 3.0, this.getY(), this.getZ() + Math.sin(angle) * 3.0, this.getYRot(), 0.0F);
			level.addFreshEntity(sentinel);
			level.sendParticles(ParticleTypes.LAVA, sentinel.getX(), sentinel.getY() + 1.0, sentinel.getZ(), 14, 0.4, 0.5, 0.4, 0.05);
			this.playSound(SoundEvents.BLAZE_AMBIENT, 1.0F, 0.6F);
		}
	}

	@Override
	public void addAdditionalSaveData(CompoundTag tag) {
		super.addAdditionalSaveData(tag);
		tag.putBoolean("Enraged", this.isEnraged());
	}

	@Override
	public void readAdditionalSaveData(CompoundTag tag) {
		super.readAdditionalSaveData(tag);
		if (tag.getBoolean("Enraged")) {
			this.entityData.set(ENRAGED, true);
			this.bossEvent.setColor(BossEvent.BossBarColor.YELLOW);
			var speed = this.getAttribute(Attributes.MOVEMENT_SPEED);
			if (speed != null) {
				speed.setBaseValue(0.32);
			}
		}
	}

	@Override
	public void die(DamageSource damageSource) {
		super.die(damageSource);
		this.bossEvent.setProgress(0.0F);
		if (!this.level().isClientSide && this.level() instanceof ServerLevel serverLevel) {
			List<ServerPlayer> nearby = serverLevel.getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox().inflate(48.0));
			for (ServerPlayer player : nearby) {
				ModCriteria.trigger(player, ModCriteria.EVENT_SLAY_SOVEREIGN);
			}
		}
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return SoundEvents.WITHER_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.BLAZE_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.WITHER_DEATH;
	}
}
