package com.embercraft.entity;

import com.embercraft.advancement.ModCriteria;
import com.embercraft.mechanics.CombatSafety;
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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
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
	public static final int PHASE_EMERGING = 3;

	public static final int ATTACK_SOARING = 0;
	public static final int ATTACK_FEATHER_BARRAGE = 1;
	public static final int ATTACK_DIVE_BOMB = 2;
	public static final int ATTACK_CYCLONE = 3;
	public static final int ATTACK_SEEKING_PERCH = 4;
	public static final int ATTACK_PERCHED = 5;
	public static final int ATTACK_DESCENDING_REST = 6;
	public static final int ATTACK_RESTING = 7;

	private static final EntityDataAccessor<Integer> PHASE_STATE = SynchedEntityData.defineId(
		PhoenixEntity.class, EntityDataSerializers.INT
	);
	private static final EntityDataAccessor<Integer> REBIRTH_TICKS = SynchedEntityData.defineId(
		PhoenixEntity.class, EntityDataSerializers.INT
	);
	private static final EntityDataAccessor<Integer> EMERGE_TICKS = SynchedEntityData.defineId(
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
	private int perchSeekTicks;
	private int perchRescanCooldown;
	private boolean perchUsedCloseFallback;
	@Nullable
	private Vec3 perchTarget;
	private double emergeBaseX;
	private double emergeBaseY;
	private double emergeBaseZ;
	private int flightStaminaTicks = FireMechanics.PHOENIX_FLIGHT_STAMINA_TICKS;
	private int restTicksRemaining;
	private float damageTakenDuringRest;
	@Nullable
	private Vec3 restTarget;
	private int restSeekTicks;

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
			.add(Attributes.FOLLOW_RANGE, 256.0);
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
		builder.define(EMERGE_TICKS, 0);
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

	public int getEmergeTicks() {
		return this.entityData.get(EMERGE_TICKS);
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

	public boolean isEmerging() {
		return this.getPhaseState() == PHASE_EMERGING;
	}

	public boolean isSeekingPerch() {
		return this.getAttackState() == ATTACK_SEEKING_PERCH;
	}

	public boolean isPerched() {
		return this.getAttackState() == ATTACK_PERCHED;
	}

	public boolean isSafePerched() {
		return this.getAttackState() == ATTACK_PERCHED;
	}

	public boolean isDescendingToRest() {
		return this.getAttackState() == ATTACK_DESCENDING_REST;
	}

	public boolean isResting() {
		return this.getAttackState() == ATTACK_RESTING;
	}

	public int getFlightStaminaTicks() {
		return this.flightStaminaTicks;
	}

	public void triggerExhaustedRest() {
		this.flightStaminaTicks = 0;
		this.activeAttackTicks = 0;
		this.restTarget = null;
		this.restSeekTicks = 0;
		this.entityData.set(ATTACK_STATE, ATTACK_DESCENDING_REST);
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
	public void setCustomName(@Nullable Component name) {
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
	public void remove(RemovalReason reason) {
		super.remove(reason);
		this.bossEvent.removeAllPlayers();
	}

	@Override
	public boolean isAlliedTo(Entity other) {
		return other instanceof PhoenixEntity || super.isAlliedTo(other);
	}

	@Override
	public boolean isInvulnerableTo(DamageSource source) {
		if (source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypeTags.IS_LIGHTNING) || source.is(DamageTypes.CACTUS)) {
			return true;
		}
		return super.isInvulnerableTo(source);
	}

	@Override
	public void thunderHit(ServerLevel level, LightningBolt lightning) {
		// Immune to lightning strikes and fire ignition
	}

	@Override
	public boolean isPushable() {
		return !this.isEmerging() && !this.isRebirthing() && super.isPushable();
	}

	@Override
	public boolean hurt(DamageSource source, float amount) {
		if (source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypeTags.IS_LIGHTNING) || source.is(DamageTypes.CACTUS)) {
			return false;
		}
		if ((this.isEmerging() || this.isRebirthing()) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			return false;
		}
		if (this.isSafePerched() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
			&& (source.is(DamageTypeTags.IS_PROJECTILE) || source.getDirectEntity() instanceof AbstractArrow)) {
			if (!this.level().isClientSide && this.level() instanceof ServerLevel serverLevel) {
				serverLevel.sendParticles(ParticleTypes.SMOKE, this.getX(), this.getY() + 1.0, this.getZ(), 6, 0.4, 0.4, 0.4, 0.03);
				this.playSound(SoundEvents.SHIELD_BLOCK, 0.5F, 1.35F);
			}
			return false;
		}
		float hpBefore = this.getHealth();
		boolean result = super.hurt(source, amount);
		if (result) {
			if (this.isResting()) {
				this.damageTakenDuringRest += Math.max(0.0F, hpBefore - this.getHealth());
			} else if ((this.isSafePerched() || this.isSeekingPerch()) && !this.isRebirthing() && !this.isEmerging()) {
				this.takeOffFromPerch();
			}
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
		if (!this.level().isClientSide && this.level() instanceof ServerLevel serverLevel && this.hasReborn) {
			List<ServerPlayer> nearby = serverLevel.getEntitiesOfClass(
				ServerPlayer.class,
				this.getBoundingBox().inflate(64.0),
				p -> !p.isSpectator()
			);
			for (ServerPlayer player : nearby) {
				ModCriteria.trigger(player, ModCriteria.EVENT_SLAY_PHOENIX);
			}
			if (source.getEntity() instanceof ServerPlayer killer && !killer.isSpectator() && !nearby.contains(killer)) {
				ModCriteria.trigger(killer, ModCriteria.EVENT_SLAY_PHOENIX);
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
		this.perchSeekTicks = 0;
		this.restTarget = null;
		this.restSeekTicks = 0;
		this.restTicksRemaining = 0;
		this.damageTakenDuringRest = 0.0F;
		this.entityData.set(ATTACK_STATE, ATTACK_SOARING);
		this.setDeltaMovement(0.0, 0.45, 0.0);
		if (!this.level().isClientSide && this.level() instanceof ServerLevel serverLevel) {
			this.playSound(ModSounds.PHOENIX_SCREECH, 1.3F, this.isReborn() ? 0.9F : 1.05F);
			serverLevel.sendParticles(ParticleTypes.FLAME, this.getX(), this.getY() + 0.6, this.getZ(), 18, 0.9, 0.5, 0.9, 0.08);
		}
	}

	public void startLavaEmergence(double centerX, double lavaSurfaceY, double centerZ) {
		this.emergeBaseX = centerX;
		this.emergeBaseY = lavaSurfaceY;
		this.emergeBaseZ = centerZ;
		this.perchTarget = null;
		this.perchSeekTicks = 0;
		this.restTarget = null;
		this.restSeekTicks = 0;
		this.restTicksRemaining = 0;
		this.damageTakenDuringRest = 0.0F;
		this.flightStaminaTicks = FireMechanics.PHOENIX_FLIGHT_STAMINA_TICKS;
		this.entityData.set(PHASE_STATE, PHASE_EMERGING);
		this.entityData.set(EMERGE_TICKS, 0);
		this.entityData.set(ATTACK_STATE, ATTACK_SOARING);
		this.entityData.set(BANK_ANGLE, 0.0F);
		this.setInvulnerable(true);
		this.noPhysics = true;
		this.setDeltaMovement(Vec3.ZERO);
		this.setPos(centerX, lavaSurfaceY - 1.35, centerZ);
		this.bossEvent.setColor(BossEvent.BossBarColor.RED);
		this.bossEvent.setProgress(0.0F);
	}

	public void completeLavaEmergence() {
		this.entityData.set(PHASE_STATE, PHASE_FIRST_LIFE);
		this.entityData.set(EMERGE_TICKS, FireMechanics.PHOENIX_EMERGE_DURATION_TICKS);
		this.entityData.set(ATTACK_STATE, ATTACK_SOARING);
		this.entityData.set(BANK_ANGLE, 0.0F);
		this.noPhysics = false;
		this.setInvulnerable(false);
		this.flightStaminaTicks = FireMechanics.PHOENIX_FLIGHT_STAMINA_TICKS;
		if (this.level() instanceof ServerLevel serverLevel) {
			preventBlockEmbedding(serverLevel);
			if (serverLevel.noCollision(this, this.getBoundingBox().move(0.0, 0.4, 0.0))) {
				this.setDeltaMovement(0.0, 0.35, 0.0);
			} else {
				this.setDeltaMovement(Vec3.ZERO);
			}
		} else {
			this.setDeltaMovement(0.0, 0.35, 0.0);
		}
		this.bossEvent.setColor(BossEvent.BossBarColor.YELLOW);
		this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());
	}

	public void startRebirth() {
		this.dead = false;
		this.deathTime = 0;
		this.perchTarget = null;
		this.perchSeekTicks = 0;
		this.restTarget = null;
		this.restSeekTicks = 0;
		this.restTicksRemaining = 0;
		this.damageTakenDuringRest = 0.0F;
		this.activeAttackTicks = 0;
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
		if (!this.hasCustomName()) {
			this.bossEvent.setName(Component.translatable("entity.embercraft.phoenix.reborn"));
		}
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
			List<ServerPlayer> nearby = serverLevel.getEntitiesOfClass(
				ServerPlayer.class,
				this.getBoundingBox().inflate(64.0),
				p -> !p.isSpectator()
			);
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
			BlockState state = level.getBlockState(check);
			if (state.isSolidRender(level, check) && !state.is(BlockTags.LEAVES)) {
				hasRoof = true;
				break;
			}
		}
		int enclosedSides = 0;
		for (Direction dir : Direction.Plane.HORIZONTAL) {
			BlockPos side = eyePos.relative(dir);
			BlockPos side2 = eyePos.relative(dir, 2);
			BlockState s1 = level.getBlockState(side);
			BlockState s2 = level.getBlockState(side2);
			if ((s1.isSolidRender(level, side) && !s1.is(BlockTags.LEAVES))
				|| (s2.isSolidRender(level, side2) && !s2.is(BlockTags.LEAVES))) {
				enclosedSides++;
			}
		}
		return FireMechanics.isPlayerEnclosed(canSeeSky, hasRoof, skyLight, enclosedSides);
	}

	private List<Player> collectActivePlayers(ServerLevel level) {
		double maxRange = 192.0;
		double maxRangeSq = maxRange * maxRange;
		java.util.LinkedHashMap<java.util.UUID, Player> map = new java.util.LinkedHashMap<>();
		for (ServerPlayer sp : level.players()) {
			if (sp.isAlive() && !sp.isCreative() && !sp.isSpectator() && this.distanceToSqr(sp) <= maxRangeSq) {
				map.put(sp.getUUID(), sp);
			}
		}
		for (Player p : level.getEntitiesOfClass(
			Player.class,
			this.getBoundingBox().inflate(maxRange),
			pl -> pl.isAlive() && !pl.isCreative() && !pl.isSpectator()
		)) {
			map.putIfAbsent(p.getUUID(), p);
		}
		return new java.util.ArrayList<>(map.values());
	}

	@Nullable
	private Player findExposedTarget(ServerLevel level) {
		// Engagement radius (192 blocks, zero spawn leash) prevents abandoning a live fight for a player 5000 blocks away
		// while preserving long-range 120+ block pursuit!
		List<Player> exposed = collectActivePlayers(level).stream()
			.filter(p -> !isPlayerEnclosed(level, p))
			.toList();
		if (exposed.isEmpty()) {
			return null;
		}
		Player nearest = exposed.stream()
			.min(Comparator.comparingDouble(this::distanceToSqr))
			.orElse(null);
		LivingEntity current = this.getTarget();
		if (current instanceof Player cp && cp.level() == level
			&& cp.isAlive() && !cp.isCreative() && !cp.isSpectator()
			&& this.distanceToSqr(cp) <= 192.0 * 192.0
			&& !isPlayerEnclosed(level, cp)) {
			if (nearest != null && nearest != cp && this.distanceToSqr(nearest) < this.distanceToSqr(cp) * 0.42) {
				return nearest;
			}
			return cp;
		}
		return nearest;
	}

	/**
	 * Finds a real solid natural perch (NEVER mid-air!):
	 * Priority: 1. Nearest tree (logs/leaves) -> 2. Nearest cactus -> 3. Nearest ice spike/ice -> 4. Solid ground.
	 * Solid ground fallback prefers distant (>= 20 blocks) or elevated (>= 6 blocks) spots when survival players are sheltered.
	 */
	@Nullable
	private Vec3 findNaturalPerch(ServerLevel level) {
		BlockPos origin = this.blockPosition();
		int maxR = FireMechanics.PHOENIX_PERCH_SCAN_RADIUS;
		List<Player> survivalPlayers = collectActivePlayers(level);
		double nearestPlayerY = survivalPlayers.stream()
			.min(Comparator.comparingDouble(this::distanceToSqr))
			.map(Player::getY)
			.orElse(this.getY());

		Vec3 bestTree = null;
		double bestTreeSq = Double.POSITIVE_INFINITY;
		Vec3 bestCactus = null;
		double bestCactusSq = Double.POSITIVE_INFINITY;
		Vec3 bestIce = null;
		double bestIceSq = Double.POSITIVE_INFINITY;
		Vec3 bestDistantGround = null;
		double bestDistantGroundSq = Double.POSITIVE_INFINITY;
		Vec3 bestGround = null;
		double bestGroundSq = Double.POSITIVE_INFINITY;
		this.perchUsedCloseFallback = false;

		BlockPos.MutableBlockPos mpos = new BlockPos.MutableBlockPos();
		// Step by 1 inside 16 blocks for exact tree/cactus/ice detection, step by 2 beyond for fast server tick
		for (int dx = -maxR; dx <= maxR; ) {
			int stepX = Math.abs(dx) <= 16 ? 1 : 2;
			for (int dz = -maxR; dz <= maxR; ) {
				int stepZ = Math.abs(dz) <= 16 ? 1 : 2;
				int distSqXZ = dx * dx + dz * dz;
				if (distSqXZ <= maxR * maxR) {
					int tx = origin.getX() + dx;
					int tz = origin.getZ() + dz;
					mpos.set(tx, origin.getY(), tz);
					if (level.isLoaded(mpos)) {
						int surfY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, tx, tz);
						// Skip invisible Barrier blocks (map boundaries / test ceilings) so Phoenix perches on real natural surfaces
						while (surfY > level.getMinBuildHeight() + 2 && level.getBlockState(mpos.set(tx, surfY - 1, tz)).is(Blocks.BARRIER)) {
							surfY--;
						}
						while (surfY > level.getMinBuildHeight() + 2 && level.getBlockState(mpos.set(tx, surfY - 1, tz)).isAir()) {
							surfY--;
						}
						if (surfY > level.getMinBuildHeight() + 1 && surfY < level.getMaxBuildHeight() - 3) {
							mpos.set(tx, surfY - 1, tz);
							BlockState top = level.getBlockState(mpos);
							if (!top.isAir() && !top.is(Blocks.BARRIER) && top.getFluidState().isEmpty() && top.blocksMotion()) {
								Vec3 cand = new Vec3(tx + 0.5, surfY, tz + 0.5);
								double dSq = cand.distanceToSqr(this.position());

								if (top.is(BlockTags.LOGS) || top.is(BlockTags.LEAVES)) {
									if (dSq < bestTreeSq && canOccupyPerch(level, cand)) {
										bestTreeSq = dSq;
										bestTree = cand;
									}
								} else if (top.is(Blocks.CACTUS)) {
									if (dSq < bestCactusSq && canOccupyPerch(level, cand)) {
										bestCactusSq = dSq;
										bestCactus = cand;
									}
								} else if (top.is(Blocks.PACKED_ICE) || top.is(Blocks.BLUE_ICE) || top.is(Blocks.ICE)) {
									BlockState below = level.getBlockState(mpos.below());
									double weighted = (below.is(Blocks.PACKED_ICE) || below.is(Blocks.BLUE_ICE) || below.is(Blocks.ICE))
										? dSq * 0.5 : dSq;
									if (weighted < bestIceSq && canOccupyPerch(level, cand)) {
										bestIceSq = weighted;
										bestIce = cand;
									}
								} else if (isSafeSolidPerch(level, mpos)) {
									boolean farFromAll = survivalPlayers.isEmpty() || survivalPlayers.stream().allMatch(p -> {
										double px = p.getX() - cand.x;
										double pz = p.getZ() - cand.z;
										return (px * px + pz * pz) >= (FireMechanics.PHOENIX_SAFE_PERCH_MIN_DIST * FireMechanics.PHOENIX_SAFE_PERCH_MIN_DIST);
									});
									boolean elevated = cand.y >= nearestPlayerY + 6.0;
									if ((farFromAll || elevated) && dSq < bestDistantGroundSq) {
										bestDistantGroundSq = dSq;
										bestDistantGround = cand;
									}
									if (dSq < bestGroundSq) {
										bestGroundSq = dSq;
										bestGround = cand;
									}
								}
							}
						}
					}
				}
				dz += stepZ;
			}
			dx += stepX;
		}

		Vec3 chosenGround = bestDistantGround != null ? bestDistantGround : bestGround;
		// Strict priority: Tree -> Cactus -> Ice Spikes -> Solid Ground (NEVER mid-air)
		FireMechanics.PhoenixPerchKind kind = FireMechanics.choosePhoenixPerchKind(
			bestTree != null, bestCactus != null, bestIce != null, chosenGround != null
		);
		if (kind == null) {
			return null;
		}
		Vec3 chosen = switch (kind) {
			case TREE -> bestTree;
			case CACTUS -> bestCactus;
			case ICE_SPIKE -> bestIce;
			case SOLID_GROUND -> chosenGround;
		};
		if (chosen != null && !survivalPlayers.isEmpty()) {
			boolean anyClose = survivalPlayers.stream().anyMatch(p -> {
				double dx = p.getX() - chosen.x;
				double dz = p.getZ() - chosen.z;
				return (dx * dx + dz * dz) < 144.0;
			});
			this.perchUsedCloseFallback = anyClose;
		}
		return chosen;
	}

	private boolean canOccupyPerch(ServerLevel level, Vec3 pos) {
		AABB box = this.getDimensions(Pose.STANDING).makeBoundingBox(pos);
		return level.noCollision(this, box) && !level.containsAnyLiquid(box);
	}

	private boolean hasValidPerchSupport(ServerLevel level, Vec3 pos) {
		BlockPos below = BlockPos.containing(pos.x, pos.y - 0.15, pos.z);
		if (!level.isLoaded(below)) {
			return false;
		}
		BlockState state = level.getBlockState(below);
		return !state.isAir() && !state.is(Blocks.BARRIER) && state.getFluidState().isEmpty() && state.blocksMotion();
	}

	private boolean canSafelyOccupy(ServerLevel level, Vec3 pos) {
		AABB box = this.getDimensions(Pose.STANDING).makeBoundingBox(pos);
		return level.noCollision(this, box) && !level.containsAnyLiquid(box);
	}

	private boolean hasClearLineOfFlight(ServerLevel level, Vec3 from, Vec3 to) {
		double dist = from.distanceTo(to);
		if (dist < 0.1) {
			return canSafelyOccupy(level, to);
		}
		int steps = Math.max(2, Mth.ceil(dist / 0.65));
		for (int i = 1; i <= steps; i++) {
			double frac = (double) i / steps;
			Vec3 sample = new Vec3(
				Mth.lerp(frac, from.x, to.x),
				Mth.lerp(frac, from.y, to.y),
				Mth.lerp(frac, from.z, to.z)
			);
			if (!canSafelyOccupy(level, sample)) {
				return false;
			}
		}
		return true;
	}

	private boolean isSafeSolidPerch(ServerLevel level, BlockPos floorPos) {
		BlockState floor = level.getBlockState(floorPos);
		if (!floor.blocksMotion() || !floor.getFluidState().isEmpty()) {
			return false;
		}
		// Require full 3x3 horizontal x 2 vertical clearance so the 1.8x1.8 hitbox never clips walls/trees
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				for (int dy = 1; dy <= 2; dy++) {
					BlockPos check = floorPos.offset(dx, dy, dz);
					BlockState state = level.getBlockState(check);
					if (state.blocksMotion() || !state.getFluidState().isEmpty()) {
						return false;
					}
				}
			}
		}
		return canSafelyOccupy(level, new Vec3(floorPos.getX() + 0.5, floorPos.getY() + 1.0, floorPos.getZ() + 0.5));
	}

	@Nullable
	private Vec3 findCombatRestSpot(ServerLevel level, Player exposedTarget) {
		double baseAngle = Math.atan2(this.getZ() - exposedTarget.getZ(), this.getX() - exposedTarget.getX());
		for (double dist : new double[]{6.5, 8.0, 9.5, 5.0}) {
			for (int attempt = 0; attempt < 12; attempt++) {
				double angle = baseAngle + attempt * (Math.PI / 6.0);
				int tx = Mth.floor(exposedTarget.getX() + Math.cos(angle) * dist);
				int tz = Mth.floor(exposedTarget.getZ() + Math.sin(angle) * dist);
				if (!level.isLoaded(new BlockPos(tx, exposedTarget.blockPosition().getY(), tz))) {
					continue;
				}
				int surfY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, tx, tz);
				if (isSafeSolidPerch(level, new BlockPos(tx, surfY - 1, tz))) {
					return new Vec3(tx + 0.5, surfY, tz + 0.5);
				}
			}
		}
		return null;
	}

	private Vec3 steerClearOfBlocks(ServerLevel level, Vec3 desiredVel, double minGroundClearance) {
		double speed = desiredVel.length();
		if (speed < 1.0E-4) {
			return Vec3.ZERO;
		}
		Vec3 adjusted = desiredVel;
		if (minGroundClearance > 0.0
			&& !level.noCollision(this, this.getBoundingBox().move(0.0, -minGroundClearance, 0.0))
			&& adjusted.y < 0.05) {
			adjusted = new Vec3(adjusted.x, Math.max(0.12, adjusted.y), adjusted.z);
		}
		Vec3 lookahead = adjusted.normalize().scale(Math.max(1.4, adjusted.length() * 3.0));
		boolean clearNow = level.noCollision(this, this.getBoundingBox().move(adjusted).inflate(0.25, 0.05, 0.25));
		boolean clearAhead = level.noCollision(this, this.getBoundingBox().move(lookahead).inflate(0.25, 0.05, 0.25));
		if (clearNow && clearAhead && !this.horizontalCollision && !this.verticalCollision) {
			return adjusted;
		}

		Vec3 dir = adjusted.normalize();
		Vec3[] candidates = new Vec3[]{
			new Vec3(dir.x, Math.max(0.65, dir.y + 0.7), dir.z),
			dir.yRot((float) (Math.PI / 4.0)).add(0.0, 0.35, 0.0),
			dir.yRot((float) (-Math.PI / 4.0)).add(0.0, 0.35, 0.0),
			dir.yRot((float) (Math.PI / 2.0)).add(0.0, 0.25, 0.0),
			dir.yRot((float) (-Math.PI / 2.0)).add(0.0, 0.25, 0.0),
			new Vec3(0.0, 1.0, 0.0),
			new Vec3(-dir.x, 0.65, -dir.z)
		};
		Vec3 best = null;
		double bestScore = Double.NEGATIVE_INFINITY;
		for (Vec3 cand : candidates) {
			Vec3 vel = cand.normalize().scale(speed);
			AABB moved = this.getBoundingBox().move(vel.scale(2.0)).inflate(0.2, 0.05, 0.2);
			AABB immediate = this.getBoundingBox().move(vel).inflate(0.2, 0.05, 0.2);
			if (level.noCollision(this, immediate) && level.noCollision(this, moved)) {
				double score = vel.normalize().dot(dir);
				if (score > bestScore) {
					bestScore = score;
					best = vel;
				}
			}
		}
		if (best != null) {
			return best;
		}
		// Fallback: rise straight up if any headroom exists, otherwise hold still
		Vec3 up = new Vec3(0.0, speed, 0.0);
		return level.noCollision(this, this.getBoundingBox().move(up)) ? up : Vec3.ZERO;
	}

	private void preventBlockEmbedding(ServerLevel level) {
		this.noPhysics = false;
		if (level.noCollision(this)) {
			return;
		}
		for (double dy : new double[]{0.5, 1.0, 1.5, 2.0, 2.5, 3.0}) {
			Vec3 up = new Vec3(this.getX(), this.getY() + dy, this.getZ());
			if (canSafelyOccupy(level, up)) {
				this.setPos(up.x, up.y, up.z);
				this.setDeltaMovement(Vec3.ZERO);
				return;
			}
		}
		double[] offsets = new double[]{-1.0, 0.0, 1.0, -1.5, 1.5};
		Vec3 best = null;
		double bestDistSq = Double.POSITIVE_INFINITY;
		for (double dx : offsets) {
			for (double dz : offsets) {
				if (dx == 0.0 && dz == 0.0) {
					continue;
				}
				Vec3 candidate = new Vec3(this.getX() + dx, this.getY() + 0.5, this.getZ() + dz);
				if (canSafelyOccupy(level, candidate)) {
					double dSq = candidate.distanceToSqr(this.position());
					if (dSq < bestDistSq) {
						bestDistSq = dSq;
						best = candidate;
					}
				}
			}
		}
		if (best != null) {
			this.setPos(best.x, best.y, best.z);
			this.setDeltaMovement(Vec3.ZERO);
		}
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (this.level().isClientSide || !this.isAlive()) {
			return;
		}
		ServerLevel serverLevel = (ServerLevel) this.level();

		if (this.isEmerging()) {
			tickLavaEmergence(serverLevel);
			return;
		}

		if (this.isRebirthing()) {
			tickRebirthSequence(serverLevel);
			preventBlockEmbedding(serverLevel);
			return;
		}

		this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());

		// Ambient plume particles
		if (this.tickCount % 3 == 0) {
			serverLevel.sendParticles(
				this.isReborn() ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME,
				this.getX(), this.getY() + (this.isSafePerched() || this.isResting() ? 1.1 : 0.8), this.getZ(),
				this.isSafePerched() || this.isResting() ? 1 : (this.isReborn() ? 4 : 3),
				this.isSafePerched() || this.isResting() ? 0.35 : 0.85, 0.45, this.isSafePerched() || this.isResting() ? 0.35 : 0.85, 0.025
			);
		}

		Player exposedTarget = findExposedTarget(serverLevel);

		// No exposed players (all enclosed indoors/underground or absent) -> perch on Tree -> Cactus -> Ice Spikes -> Ground!
		if (exposedTarget == null) {
			this.restTarget = null;
			this.restSeekTicks = 0;
			this.restTicksRemaining = 0;
			Player nearestAny = collectActivePlayers(serverLevel).stream()
				.min(Comparator.comparingDouble(this::distanceToSqr))
				.orElse(null);
			tickPerchBehavior(serverLevel, nearestAny);
			preventBlockEmbedding(serverLevel);
			return;
		}

		// Exposed player spotted! Wake up immediately if safe-perched/seeking
		if (this.isSafePerched() || this.isSeekingPerch()) {
			this.takeOffFromPerch();
		}
		this.setTarget(exposedTarget);

		// Periodic combat exhaustion: descend and rest on ground so players can strike freely
		if (this.isDescendingToRest() || this.isResting()) {
			tickExhaustedRest(serverLevel, exposedTarget);
			preventBlockEmbedding(serverLevel);
			return;
		}

		// Rhythmic wingbeat audio while flying
		this.flapSoundCooldown--;
		if (this.flapSoundCooldown <= 0) {
			this.playSound(ModSounds.PHOENIX_FLAP, 0.75F, this.isReborn() ? 1.12F : 0.96F);
			this.flapSoundCooldown = this.isReborn() ? 13 : 16;
		}

		this.flightStaminaTicks--;
		if (this.flightStaminaTicks <= 0 && this.activeAttackTicks == 0) {
			this.triggerExhaustedRest();
			return;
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
			preventBlockEmbedding(serverLevel);
			return;
		}

		// Continuous aerial soaring 6-9 blocks above target & always clear of terrain
		double desiredRadius = this.isReborn() ? 9.5 : 11.0;
		double desiredX = exposedTarget.getX() + Math.cos(this.orbitAngle) * desiredRadius;
		double desiredZ = exposedTarget.getZ() + Math.sin(this.orbitAngle) * desiredRadius;
		int groundY = serverLevel.isLoaded(BlockPos.containing(desiredX, this.getY(), desiredZ))
			? serverLevel.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(desiredX), Mth.floor(desiredZ))
			: Mth.floor(exposedTarget.getY());
		double desiredY = Math.min(
			serverLevel.getMaxBuildHeight() - 4,
			Math.max(exposedTarget.getY() + 6.5, groundY + 6.0) + Math.sin(this.orbitAngle * 2.0) * 1.8
		);

		Vec3 toDesired = new Vec3(desiredX - this.getX(), desiredY - this.getY(), desiredZ - this.getZ());
		double speed = this.isReborn() ? 0.44 : 0.35;
		if (toDesired.lengthSqr() > 0.25) {
			Vec3 desiredVel = steerClearOfBlocks(serverLevel, toDesired.normalize().scale(speed), 1.2);
			Vec3 vel = this.getDeltaMovement().lerp(desiredVel, 0.22);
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
		preventBlockEmbedding(serverLevel);
	}

	private static double smoothstep(double t) {
		double clamped = Mth.clamp(t, 0.0, 1.0);
		return clamped * clamped * (3.0 - 2.0 * clamped);
	}

	private void tickLavaEmergence(ServerLevel level) {
		int t = this.getEmergeTicks() + 1;
		this.entityData.set(EMERGE_TICKS, t);
		this.setInvulnerable(true);
		this.noPhysics = true;
		this.setDeltaMovement(Vec3.ZERO);
		this.bossEvent.setProgress(Math.min(1.0F, t / (float) FireMechanics.PHOENIX_EMERGE_DURATION_TICKS));

		if (t <= 25) {
			double y = Mth.lerp(smoothstep(t / 25.0), this.emergeBaseY - 1.35, this.emergeBaseY - 0.70);
			this.setPos(this.emergeBaseX, y, this.emergeBaseZ);
			if (t % 3 == 0) {
				level.sendParticles(ParticleTypes.LAVA, this.emergeBaseX, this.emergeBaseY + 0.15, this.emergeBaseZ, 3, 0.55, 0.15, 0.55, 0.04);
			}
		} else if (t <= 55) {
			double y = Mth.lerp(smoothstep((t - 25.0) / 30.0), this.emergeBaseY - 0.70, this.emergeBaseY + 0.20);
			this.setPos(this.emergeBaseX, y, this.emergeBaseZ);
			if (t == 30) {
				this.playSound(ModSounds.PHOENIX_AMBIENT, 1.2F, 0.95F);
			}
			if (t % 2 == 0) {
				level.sendParticles(ParticleTypes.FLAME, this.emergeBaseX, this.emergeBaseY + 0.35, this.emergeBaseZ, 4, 0.75, 0.25, 0.75, 0.05);
				level.sendParticles(ParticleTypes.LAVA, this.emergeBaseX, this.emergeBaseY + 0.2, this.emergeBaseZ, 2, 0.65, 0.2, 0.65, 0.04);
			}
		} else if (t <= 80) {
			double bob = Math.sin((t - 55) * 0.22) * 0.06;
			double targetY = this.emergeBaseY + 0.20 + bob;
			if (level.noCollision(this, this.getDimensions(Pose.STANDING).makeBoundingBox(this.emergeBaseX, targetY, this.emergeBaseZ))) {
				this.setPos(this.emergeBaseX, targetY, this.emergeBaseZ);
			} else {
				double safeY = Math.min(targetY, this.getY());
				this.setPos(this.emergeBaseX, safeY, this.emergeBaseZ);
			}
			if (t % 3 == 0) {
				double angle = t * 0.45;
				level.sendParticles(ParticleTypes.FLAME, this.emergeBaseX + Math.cos(angle) * 1.1, this.emergeBaseY + 0.5, this.emergeBaseZ + Math.sin(angle) * 1.1, 2, 0.12, 0.2, 0.12, 0.03);
			}
		} else if (t < FireMechanics.PHOENIX_EMERGE_DURATION_TICKS) {
			if (t == 81) {
				this.playSound(ModSounds.PHOENIX_SCREECH, 1.7F, 1.0F);
				this.playSound(ModSounds.PHOENIX_FLAP, 1.2F, 0.9F);
				level.sendParticles(ParticleTypes.FLAME, this.emergeBaseX, this.emergeBaseY + 0.6, this.emergeBaseZ, 36, 1.3, 0.9, 1.3, 0.12);
				level.sendParticles(ParticleTypes.END_ROD, this.emergeBaseX, this.emergeBaseY + 0.8, this.emergeBaseZ, 24, 1.2, 0.9, 1.2, 0.1);
			} else if (t == 92) {
				this.playSound(ModSounds.PHOENIX_FLAP, 1.0F, 1.05F);
			}
			double targetY = Mth.lerp(smoothstep((t - 80.0) / 20.0), this.emergeBaseY + 0.20, this.emergeBaseY + 3.0);
			if (level.noCollision(this, this.getDimensions(Pose.STANDING).makeBoundingBox(this.emergeBaseX, targetY, this.emergeBaseZ))) {
				this.setPos(this.emergeBaseX, targetY, this.emergeBaseZ);
			} else {
				double highestSafeY = this.getY();
				double step = 0.25;
				for (double cy = this.getY() + step; cy <= targetY; cy += step) {
					if (level.noCollision(this, this.getDimensions(Pose.STANDING).makeBoundingBox(this.emergeBaseX, cy, this.emergeBaseZ))) {
						highestSafeY = cy;
					} else {
						break;
					}
				}
				this.setPos(this.emergeBaseX, highestSafeY, this.emergeBaseZ);
			}
		} else {
			completeLavaEmergence();
		}
	}

	private void tickExhaustedRest(ServerLevel level, Player exposedTarget) {
		this.activeAttackTicks = 0;
		this.entityData.set(BANK_ANGLE, 0.0F);

		if (this.isDescendingToRest()) {
			if (this.restTarget == null) {
				this.restTarget = findCombatRestSpot(level, exposedTarget);
				this.restSeekTicks = 0;
				if (this.restTarget == null) {
					this.entityData.set(ATTACK_STATE, ATTACK_SOARING);
					this.flightStaminaTicks = 120;
					return;
				}
			}
			this.restSeekTicks++;
			Vec3 toSpot = this.restTarget.subtract(this.position());
			boolean arrivedAtTarget = toSpot.lengthSqr() <= 1.44
				&& canSafelyOccupy(level, this.restTarget)
				&& hasClearLineOfFlight(level, this.position(), this.restTarget);
			boolean landedSafely = this.onGround() && canSafelyOccupy(level, this.position());
			if (arrivedAtTarget || landedSafely) {
				if (arrivedAtTarget && !this.onGround()) {
					this.setPos(this.restTarget.x, this.restTarget.y, this.restTarget.z);
				}
				this.setDeltaMovement(Vec3.ZERO);
				this.entityData.set(ATTACK_STATE, ATTACK_RESTING);
				this.restTicksRemaining = FireMechanics.PHOENIX_REST_DURATION_TICKS;
				this.damageTakenDuringRest = 0.0F;
				this.playSound(ModSounds.PHOENIX_FLAP, 0.8F, 0.8F);
			} else if (this.restSeekTicks == 80) {
				Vec3 retry = findCombatRestSpot(level, exposedTarget);
				if (retry != null) {
					this.restTarget = retry;
				}
			} else if (this.restSeekTicks > 130) {
				this.entityData.set(ATTACK_STATE, ATTACK_SOARING);
				this.flightStaminaTicks = 100;
				this.restTarget = null;
				this.restSeekTicks = 0;
			} else {
				double minGround = toSpot.lengthSqr() <= 16.0 ? 0.0 : 0.6;
				Vec3 vel = steerClearOfBlocks(level, toSpot.normalize().scale(0.32), minGround);
				this.setDeltaMovement(this.getDeltaMovement().lerp(vel, 0.25));
				faceDirection(vel);
				if (this.tickCount % 6 == 0) {
					level.sendParticles(ParticleTypes.ASH, this.getX(), this.getY() + 0.6, this.getZ(), 2, 0.4, 0.2, 0.4, 0.02);
				}
			}
			return;
		}

		// Grounded resting state: wake immediately if blocks are placed overlapping us
		if (!level.noCollision(this)) {
			this.entityData.set(ATTACK_STATE, ATTACK_SOARING);
			this.flightStaminaTicks = 100;
			this.restTarget = null;
			this.restSeekTicks = 0;
			this.restTicksRemaining = 0;
			this.damageTakenDuringRest = 0.0F;
			preventBlockEmbedding(level);
			return;
		}
		this.setDeltaMovement(0.0, this.onGround() ? 0.0 : -0.15, 0.0);
		faceDirection(exposedTarget.position().subtract(this.position()));
		if (this.tickCount % 8 == 0) {
			level.sendParticles(ParticleTypes.ASH, this.getX(), this.getY() + 0.5, this.getZ(), 3, 0.45, 0.25, 0.45, 0.02);
		}
		this.restTicksRemaining--;
		if (this.restTicksRemaining <= 0 || this.damageTakenDuringRest >= FireMechanics.PHOENIX_REST_WAKE_DAMAGE_THRESHOLD) {
			this.entityData.set(ATTACK_STATE, ATTACK_SOARING);
			this.flightStaminaTicks = this.isReborn()
				? FireMechanics.PHOENIX_REBORN_FLIGHT_STAMINA_TICKS
				: FireMechanics.PHOENIX_FLIGHT_STAMINA_TICKS;
			this.restTarget = null;
			this.restSeekTicks = 0;
			this.restTicksRemaining = 0;
			this.damageTakenDuringRest = 0.0F;
			this.setDeltaMovement(0.0, 0.55, 0.0);
			this.playSound(ModSounds.PHOENIX_SCREECH, 1.25F, this.isReborn() ? 0.92F : 1.02F);
			this.playSound(ModSounds.PHOENIX_FLAP, 0.95F, 1.0F);
		}
	}

	private void tickPerchBehavior(ServerLevel level, @Nullable Player nearestAny) {
		this.activeAttackTicks = 0;
		this.setTarget(null);
		this.entityData.set(BANK_ANGLE, 0.0F);

		if (this.perchTarget == null) {
			if (this.perchRescanCooldown > 0) {
				this.perchRescanCooldown--;
				this.orbitAngle += 0.05;
				Vec3 sweep = new Vec3(Math.cos(this.orbitAngle) * 0.35, 0.0, Math.sin(this.orbitAngle) * 0.35);
				Vec3 safeVel = steerClearOfBlocks(level, sweep, 2.0);
				this.setDeltaMovement(this.getDeltaMovement().lerp(safeVel, 0.2));
				faceDirection(safeVel);
				return;
			}
			this.perchTarget = findNaturalPerch(level);
			this.perchSeekTicks = 0;
			this.entityData.set(ATTACK_STATE, ATTACK_SEEKING_PERCH);
			if (this.perchTarget == null) {
				this.perchRescanCooldown = 40;
				// No solid perch in range yet (e.g. over open ocean): keep gliding forward smoothly until rescan
				this.orbitAngle += 0.05;
				Vec3 sweep = new Vec3(Math.cos(this.orbitAngle) * 0.35, 0.0, Math.sin(this.orbitAngle) * 0.35);
				Vec3 safeVel = steerClearOfBlocks(level, sweep, 2.0);
				this.setDeltaMovement(this.getDeltaMovement().lerp(safeVel, 0.2));
				faceDirection(safeVel);
				return;
			}
		}

		if (this.isSafePerched()) {
			// Verify perch support block still exists — NEVER hover in mid-air if tree/cactus/ice breaks!
			if (this.tickCount % 5 == 0 && (!canSafelyOccupy(level, this.position()) || !hasValidPerchSupport(level, this.position()))) {
				this.takeOffFromPerch();
				return;
			}
			// If an enclosed Survival player gets too close (within 12 blocks), relocate only when this wasn't the sole close fallback
			if (!this.perchUsedCloseFallback) {
				List<Player> closePlayers = level.getEntitiesOfClass(
					Player.class,
					this.getBoundingBox().inflate(12.0),
					p -> p.isAlive() && !p.isCreative() && !p.isSpectator()
				);
				boolean tooClose = false;
				for (Player cp : closePlayers) {
					double dx = cp.getX() - this.getX();
					double dz = cp.getZ() - this.getZ();
					if (dx * dx + dz * dz < 144.0) {
						tooClose = true;
						break;
					}
				}
				if (tooClose) {
					this.perchTarget = null;
					this.perchSeekTicks = 0;
					this.perchRescanCooldown = 20;
					this.entityData.set(ATTACK_STATE, ATTACK_SEEKING_PERCH);
					this.setDeltaMovement(0.0, 0.4, 0.0);
					this.playSound(ModSounds.PHOENIX_FLAP, 0.85F, 1.05F);
					return;
				}
			}
			this.setDeltaMovement(Vec3.ZERO);
			if (nearestAny != null) {
				faceDirection(nearestAny.position().subtract(this.position()));
			}
			return;
		}

		this.perchSeekTicks++;
		if (this.perchSeekTicks > 140 || !hasValidPerchSupport(level, this.perchTarget)) {
			this.perchTarget = findNaturalPerch(level);
			this.perchSeekTicks = 0;
			if (this.perchTarget == null) {
				this.perchRescanCooldown = 40;
				return;
			}
		}

		// Glide smoothly toward the natural solid perch without clipping through walls
		Vec3 toPerch = this.perchTarget.subtract(this.position());
		if (toPerch.lengthSqr() <= 1.44
			&& canSafelyOccupy(level, this.perchTarget)
			&& hasValidPerchSupport(level, this.perchTarget)
			&& hasClearLineOfFlight(level, this.position(), this.perchTarget)) {
			this.setPos(this.perchTarget.x, this.perchTarget.y, this.perchTarget.z);
			this.setDeltaMovement(Vec3.ZERO);
			this.perchSeekTicks = 0;
			this.entityData.set(ATTACK_STATE, ATTACK_PERCHED);
			this.playSound(ModSounds.PHOENIX_FLAP, 0.7F, 0.85F);
		} else {
			double minGround = toPerch.lengthSqr() <= 16.0 ? 0.0 : 0.8;
			Vec3 vel = steerClearOfBlocks(level, toPerch.normalize().scale(0.38), minGround);
			this.setDeltaMovement(this.getDeltaMovement().lerp(vel, 0.25));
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
			if (!this.onGround() && level.noCollision(this, this.getBoundingBox().move(0.0, -0.1, 0.0))) {
				this.setDeltaMovement(0.0, -0.02, 0.0);
			} else {
				this.setDeltaMovement(Vec3.ZERO);
			}
			this.bossEvent.setProgress(0.0F);
			for (int i = 0; i < 6; i++) {
				double angle = (t * 0.45) + (i * Math.PI / 3.0);
				double r = 1.6 - (t / 35.0) * 0.7;
				level.sendParticles(ParticleTypes.ASH, this.getX() + Math.cos(angle) * r, this.getY() + 0.8, this.getZ() + Math.sin(angle) * r, 2, 0.1, 0.15, 0.1, 0.01);
				level.sendParticles(ParticleTypes.LARGE_SMOKE, this.getX() + Math.cos(angle) * r, this.getY() + 0.9, this.getZ() + Math.sin(angle) * r, 1, 0.05, 0.1, 0.05, 0.01);
			}
		} else if (t < 60) {
			if (level.noCollision(this, this.getBoundingBox().move(0.0, 0.2, 0.0))) {
				this.setDeltaMovement(0.0, 0.04, 0.0);
			} else {
				this.setDeltaMovement(Vec3.ZERO);
			}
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
			if (level.noCollision(this, this.getBoundingBox().move(0.0, 0.4, 0.0))) {
				this.setDeltaMovement(0.0, 0.35, 0.0);
			} else {
				this.setDeltaMovement(Vec3.ZERO);
			}
			this.playSound(ModSounds.PHOENIX_REBIRTH_BURST, 1.7F, 1.0F);
			level.sendParticles(ParticleTypes.FLAME, this.getX(), this.getY() + 1.0, this.getZ(), 80, 2.5, 2.0, 2.5, 0.18);
			level.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 1.0, this.getZ(), 45, 2.2, 1.8, 2.2, 0.14);
			level.sendParticles(ParticleTypes.LAVA, this.getX(), this.getY() + 1.0, this.getZ(), 32, 1.8, 1.5, 1.8, 0.1);
			ModNetworking.sendPhoenixRebirthNearby(level, this.getX(), this.getY() + 1.0, this.getZ(), 1, 64.0);

			Vec3 origin = this.position();
			List<LivingEntity> nearby = level.getEntitiesOfClass(
				LivingEntity.class,
				this.getBoundingBox().inflate(9.0),
				e -> e != this && !this.isAlliedTo(e) && CombatSafety.isValidMobTarget(e)
			);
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
		faceDirection(dir, 18.0F);
	}

	private void faceDirection(Vec3 dir, float maxTurnDeg) {
		if (dir.x * dir.x + dir.z * dir.z < 1.0E-4) {
			return;
		}
		float targetYaw = (float) (Mth.atan2(dir.z, dir.x) * (180.0 / Math.PI)) - 90.0F;
		float smoothed = Mth.approachDegrees(this.getYRot(), targetYaw, maxTurnDeg);
		this.setYRot(smoothed);
		this.yBodyRot = smoothed;
		this.yHeadRot = smoothed;
	}

	private void fireSolarFeatherBarrage(ServerLevel level, LivingEntity target) {
		this.entityData.set(ATTACK_STATE, ATTACK_FEATHER_BARRAGE);
		this.activeAttackTicks = 14;
		Vec3 start = this.getEyePosition();
		Vec3 diff = target.getBoundingBox().getCenter().subtract(start);
		Vec3 baseDir = diff.lengthSqr() < 1.0E-4 ? this.getLookAngle() : diff.normalize();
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
		Vec3 dir = target.position().add(0.0, 1.2, 0.0).subtract(this.position());
		double dist = dir.length();
		Vec3 diveVel = dist > 1.0E-4 ? dir.normalize().scale(this.isReborn() ? 0.95 : 0.78) : Vec3.ZERO;
		boolean blocked = this.horizontalCollision
			|| this.verticalCollision
			|| this.onGround()
			|| !level.noCollision(this, this.getBoundingBox().move(diveVel));
		if (dist > 2.2 && this.activeAttackTicks > 1 && !blocked) {
			this.setDeltaMovement(diveVel);
			faceDirection(diveVel, 28.0F);
			level.sendParticles(ParticleTypes.FLAME, this.getX(), this.getY() + 0.5, this.getZ(), 5, 0.5, 0.3, 0.5, 0.05);
		} else {
			double radius = 7.0;
			AABB box = this.getBoundingBox().inflate(radius, 3.0, radius);
			List<LivingEntity> victims = level.getEntitiesOfClass(
				LivingEntity.class,
				box,
				e -> e != this && !this.isAlliedTo(e) && CombatSafety.isValidMobTarget(e)
			);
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
			this.setDeltaMovement(steerClearOfBlocks(level, new Vec3(0.0, 0.65, 0.0), 0.0));
			this.activeAttackTicks = 0;
			this.entityData.set(ATTACK_STATE, ATTACK_SOARING);
		}
	}

	private void tickCyclone(ServerLevel level) {
		this.orbitAngle += 0.25;
		Vec3 rawVel = new Vec3(Math.cos(this.orbitAngle) * 0.45, 0.12, Math.sin(this.orbitAngle) * 0.45);
		Vec3 cycloneVel = steerClearOfBlocks(level, rawVel, 1.4);
		this.setDeltaMovement(cycloneVel);
		faceDirection(cycloneVel, 24.0F);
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
			List<LivingEntity> victims = level.getEntitiesOfClass(
				LivingEntity.class,
				this.getBoundingBox().inflate(radius, 4.0, radius),
				e -> e != this && !this.isAlliedTo(e) && CombatSafety.isValidMobTarget(e)
			);
			for (LivingEntity e : victims) {
				if (e.position().distanceToSqr(this.position()) <= radius * radius) {
					e.igniteForSeconds(4.0F);
					e.hurt(level.damageSources().mobAttack(this), this.isReborn() ? 5.5F : 4.0F);
				}
			}
		}
	}

	@Override
	public void addAdditionalSaveData(CompoundTag tag) {
		super.addAdditionalSaveData(tag);
		tag.putBoolean("HasReborn", this.hasReborn);
		tag.putInt("PhaseState", this.getPhaseState());
		tag.putInt("RebirthTicks", this.getRebirthTicks());
		tag.putInt("EmergeTicks", this.getEmergeTicks());
		tag.putDouble("EmergeBaseX", this.emergeBaseX);
		tag.putDouble("EmergeBaseY", this.emergeBaseY);
		tag.putDouble("EmergeBaseZ", this.emergeBaseZ);
		tag.putInt("FlightStaminaTicks", this.flightStaminaTicks);
	}

	@Override
	public void readAdditionalSaveData(CompoundTag tag) {
		super.readAdditionalSaveData(tag);
		this.hasReborn = tag.getBoolean("HasReborn");
		int phase = tag.getInt("PhaseState");
		this.entityData.set(PHASE_STATE, phase);
		this.entityData.set(REBIRTH_TICKS, tag.getInt("RebirthTicks"));
		this.entityData.set(EMERGE_TICKS, tag.getInt("EmergeTicks"));
		this.emergeBaseX = tag.getDouble("EmergeBaseX");
		this.emergeBaseY = tag.getDouble("EmergeBaseY");
		this.emergeBaseZ = tag.getDouble("EmergeBaseZ");
		if (tag.contains("FlightStaminaTicks")) {
			this.flightStaminaTicks = Math.max(0, tag.getInt("FlightStaminaTicks"));
		}
		if (phase == PHASE_REBORN || this.hasReborn) {
			this.hasReborn = true;
			this.entityData.set(PHASE_STATE, PHASE_REBORN);
			this.bossEvent.setColor(BossEvent.BossBarColor.PURPLE);
			if (!this.hasCustomName()) {
				this.bossEvent.setName(Component.translatable("entity.embercraft.phoenix.reborn"));
			}
			var dmgAttr = this.getAttribute(Attributes.ATTACK_DAMAGE);
			if (dmgAttr != null) {
				dmgAttr.setBaseValue(16.0);
			}
			var spdAttr = this.getAttribute(Attributes.FLYING_SPEED);
			if (spdAttr != null) {
				spdAttr.setBaseValue(0.68);
			}
			this.noPhysics = false;
			this.setInvulnerable(false);
		} else if (phase == PHASE_EMERGING) {
			if (this.emergeBaseX == 0.0 && this.emergeBaseY == 0.0 && this.emergeBaseZ == 0.0) {
				this.emergeBaseX = this.getX();
				this.emergeBaseY = this.getY();
				this.emergeBaseZ = this.getZ();
			}
			this.bossEvent.setColor(BossEvent.BossBarColor.RED);
			this.noPhysics = true;
			this.setInvulnerable(true);
		} else if (phase == PHASE_REBIRTHING) {
			this.bossEvent.setColor(BossEvent.BossBarColor.WHITE);
			this.noPhysics = false;
			this.setInvulnerable(true);
		} else {
			this.bossEvent.setColor(BossEvent.BossBarColor.YELLOW);
			this.noPhysics = false;
			this.setInvulnerable(false);
		}
		this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());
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
