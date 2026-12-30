package com.embercraft.entity;

import com.embercraft.advancement.ModCriteria;
import com.embercraft.mechanics.FireMechanics;
import com.embercraft.network.ModNetworking;
import com.embercraft.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;

/**
 * Embercraft Final Boss: The Phoenix (Zümrüdü Anka).
 * - Uses 100% custom synthesized Ogg Vorbis audio.
 * - Continuously flies while fighting exposed players (never walks on the ground).
 * - If no exposed player is nearby (all players enclosed indoors/underground or absent),
 *   seeks an unreachable elevated perch/roost and waits regally until provoked or a player emerges.
 * - Performs a one-time 80-tick Rebirth from the Ashes animation; second death guarantees Phoenix Heart.
 */
public class PhoenixEntity extends Monster {
	public static final int PHASE_FIRST_LIFE = 0;
	public static final int PHASE_REBIRTHING = 1;
	public static final int PHASE_REBORN = 2;

	public static final int ATTACK_SOARING = 0;
	public static final int ATTACK_FEATHER_BARRAGE = 1;
	public static final int ATTACK_DIVE_BOMB = 2;
	public static final int ATTACK_CYCLONE = 3;
	public static final int ATTACK_SEEKING_PERCH = 4;
	public static final int ATTACK_PERCHED = 5;

	private static final EntityDataAccessor<Integer> PHASE_STATE = SynchedEntityData.defineId(
		PhoenixEntity.class, EntityDataSerializers.INT
	);
	private static final EntityDataAccessor<Integer> REBIRTH_TICKS = SynchedEntityData.defineId(
		PhoenixEntity.class, EntityDataSerializers.INT
	);
	private static final EntityDataAccessor<Integer> ATTACK_STATE = SynchedEntityData.defineId(
		PhoenixEntity.class, EntityDataSerializers.INT
	);
	private static final EntityDataAccessor<Float> BANK_ANGLE = SynchedEntityData.defineId(
		PhoenixEntity.class, EntityDataSerializers.FLOAT
	);

	private final ServerBossEvent bossEvent = new ServerBossEvent(
		Component.translatable("entity.embercraft.phoenix"),
		BossEvent.BossBarColor.YELLOW,
		BossEvent.BossBarOverlay.NOTCHED_10
	);

	private boolean hasReborn;
	private int attackCooldown = 55;
	private int activeAttackTicks;
	private int flapSoundCooldown = 16;
	private double orbitAngle;
	@Nullable
	private Vec3 perchTarget;

	public PhoenixEntity(EntityType<? extends PhoenixEntity> entityType, Level level) {
		super(entityType, level);
		this.moveControl = new FlyingMoveControl(this, 20, true);
		this.setNoGravity(true);
		this.setPersistenceRequired();
		this.xpReward = 500;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
			.add(Attributes.MAX_HEALTH, FireMechanics.PHOENIX_MAX_HEALTH)
			.add(Attributes.ARMOR, 14.0)
			.add(Attributes.ARMOR_TOUGHNESS, 6.0)
			.add(Attributes.ATTACK_DAMAGE, 12.0)
			.add(Attributes.FLYING_SPEED, 0.55)
			.add(Attributes.MOVEMENT_SPEED, 0.36)
			.add(Attributes.KNOCKBACK_RESISTANCE, 0.95)
			.add(Attributes.FOLLOW_RANGE, 48.0);
	}

	@Override
	protected PathNavigation createNavigation(Level level) {
		FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
		nav.setCanOpenDoors(false);
		nav.setCanFloat(true);
		nav.setCanPassDoors(true);
		return nav;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(PHASE_STATE, PHASE_FIRST_LIFE);
		builder.define(REBIRTH_TICKS, 0);
		builder.define(ATTACK_STATE, ATTACK_SOARING);
		builder.define(BANK_ANGLE, 0.0F);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 32.0F));
		this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
		this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
	}

	public int getPhaseState() {
		return this.entityData.get(PHASE_STATE);
	}

	public int getRebirthTicks() {
		return this.entityData.get(REBIRTH_TICKS);
	}

	public int getAttackState() {
		return this.entityData.get(ATTACK_STATE);
	}

	public float getBankAngle() {
		return this.entityData.get(BANK_ANGLE);
	}

	public boolean isReborn() {
		return this.hasReborn || this.getPhaseState() == PHASE_REBORN;
	}

	public boolean isRebirthing() {
		return this.getPhaseState() == PHASE_REBIRTHING;
	}

	public boolean isSeekingPerch() {
		return this.getAttackState() == ATTACK_SEEKING_PERCH;
	}

	public boolean isPerched() {
		return this.getAttackState() == ATTACK_PERCHED;
	}

	@Nullable
	public Vec3 getPerchTarget() {
		return this.perchTarget;
	}

	@Override
	public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
		return false;
	}

	@Override
	protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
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
	public boolean hurt(DamageSource source, float amount) {
		if (this.isRebirthing() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			return false;
		}
		boolean result = super.hurt(source, amount);
		// Wake up immediately if struck while perched!
		if (result && (this.isPerched() || this.isSeekingPerch()) && !this.isRebirthing()) {
			this.takeOffFromPerch();
		}
		return result;
	}

	@Override
	public void die(DamageSource source) {
		if (this.getPhaseState() == PHASE_FIRST_LIFE && !this.hasReborn && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			startRebirth();
			return;
		}
		super.die(source);
		this.bossEvent.setProgress(0.0F);
		if (!this.level().isClientSide && this.level() instanceof ServerLevel serverLevel) {
			List<ServerPlayer> nearby = serverLevel.getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox().inflate(64.0));
			for (ServerPlayer player : nearby) {
				ModCriteria.trigger(player, ModCriteria.EVENT_SLAY_PHOENIX);
			}
		}
	}

	@Override
	public boolean shouldDropLoot() {
		return this.hasReborn && this.getPhaseState() == PHASE_REBORN;
	}

	@Override
	public int getBaseExperienceReward() {
		return this.hasReborn ? 500 : 0;
	}

	public void takeOffFromPerch() {
		this.perchTarget = null;
		this.entityData.set(ATTACK_STATE, ATTACK_SOARING);
		this.setDeltaMovement(0.0, 0.45, 0.0);
		if (!this.level().isClientSide && this.level() instanceof ServerLevel serverLevel) {
			this.playSound(ModSounds.PHOENIX_SCREECH, 1.3F, this.isReborn() ? 0.9F : 1.05F);
			serverLevel.sendParticles(ParticleTypes.FLAME, this.getX(), this.getY() + 0.6, this.getZ(), 18, 0.9, 0.5, 0.9, 0.08);
		}
	}

	public void startRebirth() {
		this.dead = false;
		this.deathTime = 0;
		this.perchTarget = null;
		this.setHealth(1.0F);
		this.entityData.set(PHASE_STATE, PHASE_REBIRTHING);
		this.entityData.set(REBIRTH_TICKS, 0);
		this.entityData.set(ATTACK_STATE, ATTACK_SOARING);
		this.entityData.set(BANK_ANGLE, 0.0F);
		this.setInvulnerable(true);
		this.setDeltaMovement(Vec3.ZERO);
		this.bossEvent.setColor(BossEvent.BossBarColor.WHITE);
		this.bossEvent.setProgress(0.0F);

		if (!this.level().isClientSide && this.level() instanceof ServerLevel serverLevel) {
			this.playSound(ModSounds.PHOENIX_REBIRTH_COLLAPSE, 1.5F, 1.0F);
			serverLevel.sendParticles(ParticleTypes.ASH, this.getX(), this.getY() + 1.0, this.getZ(), 50, 1.2, 1.0, 1.2, 0.04);
			serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE, this.getX(), this.getY() + 1.0, this.getZ(), 30, 1.0, 0.9, 1.0, 0.04);
			ModNetworking.sendPhoenixRebirthNearby(serverLevel, this.getX(), this.getY() + 1.0, this.getZ(), 0, 64.0);
		}
	}

	public void completeRebirth() {
		this.hasReborn = true;
		this.entityData.set(PHASE_STATE, PHASE_REBORN);
		this.entityData.set(REBIRTH_TICKS, FireMechanics.PHOENIX_REBIRTH_DURATION_TICKS);
		this.setHealth(this.getMaxHealth());
		this.setInvulnerable(false);
		this.bossEvent.setColor(BossEvent.BossBarColor.PURPLE);
		this.bossEvent.setName(Component.translatable("entity.embercraft.phoenix.reborn"));
		this.bossEvent.setProgress(1.0F);

		var damageAttr = this.getAttribute(Attributes.ATTACK_DAMAGE);
		if (damageAttr != null) {
			damageAttr.setBaseValue(16.0);
		}
		var speedAttr = this.getAttribute(Attributes.FLYING_SPEED);
		if (speedAttr != null) {
			speedAttr.setBaseValue(0.68);
		}
		this.attackCooldown = 35;

		if (!this.level().isClientSide && this.level() instanceof ServerLevel serverLevel) {
			List<ServerPlayer> nearby = serverLevel.getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox().inflate(64.0));
			for (ServerPlayer player : nearby) {
				ModCriteria.trigger(player, ModCriteria.EVENT_PHOENIX_REBIRTH);
			}
		}
	}

	public static boolean isPlayerEnclosed(ServerLevel level, Player player) {
		BlockPos eyePos = BlockPos.containing(player.getEyePosition());
		boolean canSeeSky = level.canSeeSky(eyePos) || level.canSeeSky(player.blockPosition().above());
		int skyLight = Math.max(
			level.getBrightness(LightLayer.SKY, eyePos),
			level.getBrightness(LightLayer.SKY, player.blockPosition().above())
		);
		boolean hasRoof = false;
		for (int dy = 1; dy <= 12; dy++) {
			BlockPos check = eyePos.above(dy);
			if (level.getBlockState(check).isSolidRender(level, check)) {
				hasRoof = true;
				break;
			}
		}
		int enclosedSides = 0;
		for (Direction dir : Direction.Plane.HORIZONTAL) {
			BlockPos side = eyePos.relative(dir);
			BlockPos side2 = eyePos.relative(dir, 2);
			if (level.getBlockState(side).isSolidRender(level, side)
				|| level.getBlockState(side2).isSolidRender(level, side2)) {
				enclosedSides++;
			}
		}
		return FireMechanics.isPlayerEnclosed(canSeeSky, hasRoof, skyLight, enclosedSides);
	}

	@Nullable
	private Player findExposedTarget(ServerLevel level) {
		List<Player> players = level.getEntitiesOfClass(
			Player.class,
			this.getBoundingBox().inflate(48.0),
			p -> p.isAlive() && !p.isCreative() && !p.isSpectator()
		);
		return players.stream()
			.filter(p -> !isPlayerEnclosed(level, p))
			.min(Comparator.comparingDouble(this::distanceToSqr))
			.orElse(null);
	}

	private Vec3 findUnreachablePerch(ServerLevel level, @Nullable Player nearestPlayer) {
		BlockPos ref = nearestPlayer != null ? nearestPlayer.blockPosition() : this.blockPosition();
		double refY = ref.getY();

		// Pass 1: high open-sky solid perch at least 8 blocks above reference and 12 blocks away
		for (int attempt = 0; attempt < 24; attempt++) {
			double angle = (Math.PI * 2.0 * attempt) / 24.0;
			double dist = 14.0 + (attempt % 3) * 5.0;
			int tx = ref.getX() + (int) Math.round(Math.cos(angle) * dist);
			int tz = ref.getZ() + (int) Math.round(Math.sin(angle) * dist);
			int surfY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, tx, tz);
			if (FireMechanics.isPerchUnreachable(surfY, refY, dist)
				&& level.getBlockState(new BlockPos(tx, surfY, tz)).isAir()
				&& level.getBlockState(new BlockPos(tx, surfY + 1, tz)).isAir()) {
				return new Vec3(tx + 0.5, surfY + 0.5, tz + 0.5);
			}
		}

		// Pass 2: fallback sky-roost safely above reach on flat terrain / superflat worlds
		double angle = this.orbitAngle + 0.5;
		double rx = ref.getX() + Math.cos(angle) * 16.0;
		double rz = ref.getZ() + Math.sin(angle) * 16.0;
		double ry = Math.max(this.getY(), refY + 16.0);
		return new Vec3(rx, ry, rz);
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (this.level().isClientSide) {
			return;
		}
		ServerLevel serverLevel = (ServerLevel) this.level();

		if (this.isRebirthing()) {
			tickRebirthSequence(serverLevel);
			return;
		}

		this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());

		// Ambient plume particles
		if (this.tickCount % 3 == 0) {
			serverLevel.sendParticles(
				this.isReborn() ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME,
				this.getX(), this.getY() + (this.isPerched() ? 1.1 : 0.8), this.getZ(),
				this.isPerched() ? 1 : (this.isReborn() ? 4 : 3),
				this.isPerched() ? 0.35 : 0.85, 0.45, this.isPerched() ? 0.35 : 0.85, 0.025
			);
		}

		Player exposedTarget = findExposedTarget(serverLevel);

		// No exposed players (enclosed indoors/underground or nobody within 48 blocks) -> perch out of reach!
		if (exposedTarget == null) {
			Player nearestAny = serverLevel.getNearestPlayer(this, 64.0);
			tickPerchBehavior(serverLevel, nearestAny);
			return;
		}

		// Exposed player spotted! Wake up immediately if perched/seeking
		if (this.isPerched() || this.isSeekingPerch()) {
			this.takeOffFromPerch();
		}
		this.setTarget(exposedTarget);

		// Rhythmic synthesized wingbeat audio while flying
		this.flapSoundCooldown--;
		if (this.flapSoundCooldown <= 0) {
			this.playSound(ModSounds.PHOENIX_FLAP, 0.75F, this.isReborn() ? 1.12F : 0.96F);
			this.flapSoundCooldown = this.isReborn() ? 13 : 16;
		}

		this.orbitAngle += this.isReborn() ? 0.055 : 0.04;
		int attackState = this.getAttackState();

		if (this.activeAttackTicks > 0) {
			this.activeAttackTicks--;
			if (attackState == ATTACK_DIVE_BOMB) {
				tickDiveBomb(serverLevel, exposedTarget);
			} else if (attackState == ATTACK_CYCLONE) {
				tickCyclone(serverLevel);
			}
			if (this.activeAttackTicks == 0) {
				this.entityData.set(ATTACK_STATE, ATTACK_SOARING);
			}
			return;
		}

		// Continuous aerial soaring 6-9 blocks above target & always clear of terrain
		double desiredRadius = this.isReborn() ? 9.5 : 11.0;
		double desiredX = exposedTarget.getX() + Math.cos(this.orbitAngle) * desiredRadius;
		double desiredZ = exposedTarget.getZ() + Math.sin(this.orbitAngle) * desiredRadius;
		int groundY = serverLevel.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(desiredX), Mth.floor(desiredZ));
		double desiredY = Math.max(exposedTarget.getY() + 6.5, groundY + 6.0) + Math.sin(this.orbitAngle * 2.0) * 1.8;

		Vec3 toDesired = new Vec3(desiredX - this.getX(), desiredY - this.getY(), desiredZ - this.getZ());
		double speed = this.isReborn() ? 0.44 : 0.35;
		if (toDesired.lengthSqr() > 0.25) {
			Vec3 desiredVel = toDesired.normalize().scale(speed);
			Vec3 vel = this.getDeltaMovement().lerp(desiredVel, 0.16);
			this.setDeltaMovement(vel);
			faceDirection(vel);
			// Smooth wing bank roll into the turn
			this.entityData.set(BANK_ANGLE, (float) Mth.clamp(Math.sin(this.orbitAngle) * 0.32, -0.35, 0.35));
		}

		this.attackCooldown--;
		if (this.attackCooldown <= 0) {
			int roll = this.random.nextInt(3);
			if (roll == 0) {
				fireSolarFeatherBarrage(serverLevel, exposedTarget);
				this.attackCooldown = this.isReborn() ? 55 : 75;
			} else if (roll == 1) {
				this.entityData.set(ATTACK_STATE, ATTACK_DIVE_BOMB);
				this.activeAttackTicks = 30;
				this.playSound(ModSounds.PHOENIX_SCREECH, 1.25F, 1.15F);
				this.attackCooldown = this.isReborn() ? 65 : 85;
			} else {
				this.entityData.set(ATTACK_STATE, ATTACK_CYCLONE);
				this.activeAttackTicks = 36;
				this.playSound(ModSounds.PHOENIX_FLAP, 1.2F, 0.85F);
				this.attackCooldown = this.isReborn() ? 70 : 95;
			}
		}
	}

	private void tickPerchBehavior(ServerLevel level, @Nullable Player nearestAny) {
		this.activeAttackTicks = 0;
		this.setTarget(null);
		this.entityData.set(BANK_ANGLE, 0.0F);

		if (this.perchTarget == null) {
			this.perchTarget = findUnreachablePerch(level, nearestAny);
			this.entityData.set(ATTACK_STATE, ATTACK_SEEKING_PERCH);
		}

		if (this.isPerched()) {
			this.setDeltaMovement(Vec3.ZERO);
			if (nearestAny != null) {
				faceDirection(nearestAny.position().subtract(this.position()));
			}
			return;
		}

		// Glide smoothly toward the unreachable perch
		Vec3 toPerch = this.perchTarget.subtract(this.position());
		if (toPerch.lengthSqr() <= 2.25) {
			this.setPos(this.perchTarget.x, this.perchTarget.y, this.perchTarget.z);
			this.setDeltaMovement(Vec3.ZERO);
			this.entityData.set(ATTACK_STATE, ATTACK_PERCHED);
			this.playSound(ModSounds.PHOENIX_FLAP, 0.7F, 0.85F);
		} else {
			Vec3 vel = toPerch.normalize().scale(0.38);
			this.setDeltaMovement(this.getDeltaMovement().lerp(vel, 0.2));
			faceDirection(vel);
			this.flapSoundCooldown--;
			if (this.flapSoundCooldown <= 0) {
				this.playSound(ModSounds.PHOENIX_FLAP, 0.65F, 0.9F);
				this.flapSoundCooldown = 18;
			}
		}
	}

	private void tickRebirthSequence(ServerLevel level) {
		int t = this.getRebirthTicks() + 1;
		this.entityData.set(REBIRTH_TICKS, t);

		if (t < 35) {
			this.setDeltaMovement(0.0, -0.02, 0.0);
			this.bossEvent.setProgress(0.0F);
			for (int i = 0; i < 6; i++) {
				double angle = (t * 0.45) + (i * Math.PI / 3.0);
				double r = 1.6 - (t / 35.0) * 0.7;
				level.sendParticles(ParticleTypes.ASH, this.getX() + Math.cos(angle) * r, this.getY() + 0.8, this.getZ() + Math.sin(angle) * r, 2, 0.1, 0.15, 0.1, 0.01);
				level.sendParticles(ParticleTypes.LARGE_SMOKE, this.getX() + Math.cos(angle) * r, this.getY() + 0.9, this.getZ() + Math.sin(angle) * r, 1, 0.05, 0.1, 0.05, 0.01);
			}
		} else if (t < 60) {
			this.setDeltaMovement(0.0, 0.04, 0.0);
			float progress = (t - 35.0F) / 25.0F;
			this.bossEvent.setProgress(progress);
			this.setHealth(Math.max(1.0F, progress * this.getMaxHealth()));
			if (t == 35) {
				this.playSound(ModSounds.PHOENIX_REBIRTH_CHARGE, 1.4F, 1.0F);
			}
			for (int i = 0; i < 10; i++) {
				double angle = (t * 0.65) + (i * Math.PI / 5.0);
				double r = 1.1 + progress * 1.4;
				level.sendParticles(ParticleTypes.FLAME, this.getX() + Math.cos(angle) * r, this.getY() + 0.5 + progress * 1.0, this.getZ() + Math.sin(angle) * r, 1, 0.05, 0.05, 0.05, 0.04);
				level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, this.getX() - Math.cos(angle) * r, this.getY() + 0.8, this.getZ() - Math.sin(angle) * r, 1, 0.05, 0.05, 0.05, 0.03);
			}
		} else if (t == 60) {
			this.setDeltaMovement(0.0, 0.35, 0.0);
			this.playSound(ModSounds.PHOENIX_REBIRTH_BURST, 1.7F, 1.0F);
			level.sendParticles(ParticleTypes.FLAME, this.getX(), this.getY() + 1.0, this.getZ(), 80, 2.5, 2.0, 2.5, 0.18);
			level.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 1.0, this.getZ(), 45, 2.2, 1.8, 2.2, 0.14);
			level.sendParticles(ParticleTypes.LAVA, this.getX(), this.getY() + 1.0, this.getZ(), 32, 1.8, 1.5, 1.8, 0.1);
			ModNetworking.sendPhoenixRebirthNearby(level, this.getX(), this.getY() + 1.0, this.getZ(), 1, 64.0);

			Vec3 origin = this.position();
			List<LivingEntity> nearby = level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(9.0), e -> e != this && !(e instanceof ArmorStand) && e.isAlive());
			for (LivingEntity e : nearby) {
				Vec3 push = FireMechanics.computeRadialKnockback(origin, e.position(), 1.35);
				e.push(push.x, 0.55, push.z);
				e.hurtMarked = true;
				e.igniteForSeconds(4.0F);
			}
		} else if (t > 60 && t < FireMechanics.PHOENIX_REBIRTH_DURATION_TICKS) {
			this.setDeltaMovement(this.getDeltaMovement().scale(0.84));
			this.bossEvent.setProgress(1.0F);
			level.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 0.6, this.getZ(), 2, 0.8, 0.4, 0.8, 0.03);
			level.sendParticles(ParticleTypes.FLAME, this.getX(), this.getY() + 0.5, this.getZ(), 3, 0.9, 0.5, 0.9, 0.04);
		} else if (t >= FireMechanics.PHOENIX_REBIRTH_DURATION_TICKS) {
			completeRebirth();
		}
	}

	private void faceDirection(Vec3 dir) {
		if (dir.x * dir.x + dir.z * dir.z < 1.0E-4) {
			return;
		}
		float yaw = (float) (Mth.atan2(dir.z, dir.x) * (180.0 / Math.PI)) - 90.0F;
		this.setYRot(yaw);
		this.yBodyRot = yaw;
		this.yHeadRot = yaw;
	}

	private void fireSolarFeatherBarrage(ServerLevel level, LivingEntity target) {
		this.entityData.set(ATTACK_STATE, ATTACK_FEATHER_BARRAGE);
		this.activeAttackTicks = 14;
		Vec3 start = this.getEyePosition();
		Vec3 baseDir = target.getBoundingBox().getCenter().subtract(start).normalize();
		int count = this.isReborn() ? 5 : 3;
		int half = count / 2;

		for (int i = -half; i <= half; i++) {
			Vec3 rotated = baseDir.yRot((float) (i * 0.16));
			SmallFireball fireball = new SmallFireball(level, this, rotated);
			fireball.setPos(start.x, start.y, start.z);
			level.addFreshEntity(fireball);
		}
		this.playSound(ModSounds.PHOENIX_SCREECH, 1.35F, this.isReborn() ? 1.18F : 1.0F);
	}

	private void tickDiveBomb(ServerLevel level, LivingEntity target) {
		Vec3 dir = target.position().add(0.0, 0.6, 0.0).subtract(this.position());
		double dist = dir.length();
		if (dist > 2.2 && this.activeAttackTicks > 1) {
			Vec3 diveVel = dir.normalize().scale(this.isReborn() ? 0.95 : 0.78);
			this.setDeltaMovement(diveVel);
			faceDirection(diveVel);
			level.sendParticles(ParticleTypes.FLAME, this.getX(), this.getY() + 0.5, this.getZ(), 5, 0.5, 0.3, 0.5, 0.05);
		} else {
			double radius = 7.0;
			AABB box = this.getBoundingBox().inflate(radius, 3.0, radius);
			List<LivingEntity> victims = level.getEntitiesOfClass(LivingEntity.class, box, e -> e != this && !(e instanceof ArmorStand) && e.isAlive());
			for (LivingEntity e : victims) {
				if (e.position().distanceToSqr(this.position()) <= radius * radius) {
					e.hurt(level.damageSources().mobAttack(this), this.isReborn() ? 14.0F : 11.0F);
					e.igniteForSeconds(6.0F);
					Vec3 push = FireMechanics.computeRadialKnockback(this.position(), e.position(), 1.2);
					e.push(push.x, 0.5, push.z);
					e.hurtMarked = true;
				}
			}
			this.playSound(ModSounds.EMBER_SOVEREIGN_SLAM, 1.4F, 1.15F);
			for (int i = 0; i < 40; i++) {
				double angle = Math.PI * 2.0 * i / 40.0;
				level.sendParticles(ParticleTypes.FLAME, this.getX() + Math.cos(angle) * 3.8, this.getY() + 0.5, this.getZ() + Math.sin(angle) * 3.8, 2, 0.15, 0.15, 0.15, 0.12);
			}
			// Pull straight back up into the sky after dive-bomb shockwave
			this.setDeltaMovement(0.0, 0.65, 0.0);
			this.activeAttackTicks = 0;
			this.entityData.set(ATTACK_STATE, ATTACK_SOARING);
		}
	}

	private void tickCyclone(ServerLevel level) {
		this.orbitAngle += 0.25;
		Vec3 cycloneVel = new Vec3(Math.cos(this.orbitAngle) * 0.45, 0.12, Math.sin(this.orbitAngle) * 0.45);
		this.setDeltaMovement(cycloneVel);
		faceDirection(cycloneVel);
		double radius = 6.5;
		for (int i = 0; i < 8; i++) {
			double a = this.orbitAngle + i * (Math.PI / 4.0);
			level.sendParticles(
				this.isReborn() ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME,
				this.getX() + Math.cos(a) * 3.0, this.getY() + 0.5, this.getZ() + Math.sin(a) * 3.0,
				1, 0.1, 0.2, 0.1, 0.08
			);
		}
		if (this.activeAttackTicks % 8 == 0) {
			List<LivingEntity> victims = level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(radius, 4.0, radius), e -> e != this && !(e instanceof ArmorStand) && e.isAlive());
			for (LivingEntity e : victims) {
				e.igniteForSeconds(4.0F);
				e.hurt(level.damageSources().onFire(), this.isReborn() ? 5.5F : 4.0F);
			}
		}
	}

	@Override
	public void addAdditionalSaveData(CompoundTag tag) {
		super.addAdditionalSaveData(tag);
		tag.putBoolean("HasReborn", this.hasReborn);
		tag.putInt("PhaseState", this.getPhaseState());
		tag.putInt("RebirthTicks", this.getRebirthTicks());
	}

	@Override
	public void readAdditionalSaveData(CompoundTag tag) {
		super.readAdditionalSaveData(tag);
		this.hasReborn = tag.getBoolean("HasReborn");
		int phase = tag.getInt("PhaseState");
		this.entityData.set(PHASE_STATE, phase);
		this.entityData.set(REBIRTH_TICKS, tag.getInt("RebirthTicks"));
		if (phase == PHASE_REBORN || this.hasReborn) {
			this.bossEvent.setColor(BossEvent.BossBarColor.PURPLE);
			this.bossEvent.setName(Component.translatable("entity.embercraft.phoenix.reborn"));
			this.setInvulnerable(false);
		} else if (phase == PHASE_REBIRTHING) {
			this.setInvulnerable(true);
		}
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return ModSounds.PHOENIX_AMBIENT;
	}

	@Override
	public float getVoicePitch() {
		return this.isReborn() ? 0.85F : 1.0F;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return ModSounds.PHOENIX_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return ModSounds.PHOENIX_DEATH;
	}
}
