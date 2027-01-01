package com.embercraft.entity;

import com.embercraft.item.ModItems;
import com.embercraft.sound.ModSounds;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Ember Skiff: fire-immune lava boat supporting 2 passengers OR 1 passenger + 27-slot chest.
 * Load Ember Crystals to trigger a 50-tick Lava Surge boost (Space / jump while steering on lava).
 * Breakable ONLY with Diamond, Netherite, or Ember Pickaxe (or /kill) with vanilla boat wobble animation.
 * Includes proper multiplayer lerp, safe lava passenger height & protection, safe dismount, and chest validity.
 */
public class EmberSkiffEntity extends Entity {
	private static final EntityDataAccessor<Boolean> HAS_CHEST = SynchedEntityData.defineId(
		EmberSkiffEntity.class, EntityDataSerializers.BOOLEAN
	);
	private static final EntityDataAccessor<Integer> BOOST_FUEL = SynchedEntityData.defineId(
		EmberSkiffEntity.class, EntityDataSerializers.INT
	);
	private static final EntityDataAccessor<Integer> BOOST_TICKS = SynchedEntityData.defineId(
		EmberSkiffEntity.class, EntityDataSerializers.INT
	);
	private static final EntityDataAccessor<Integer> DATA_ID_HURT = SynchedEntityData.defineId(
		EmberSkiffEntity.class, EntityDataSerializers.INT
	);
	private static final EntityDataAccessor<Integer> DATA_ID_HURTDIR = SynchedEntityData.defineId(
		EmberSkiffEntity.class, EntityDataSerializers.INT
	);
	private static final EntityDataAccessor<Float> DATA_ID_DAMAGE = SynchedEntityData.defineId(
		EmberSkiffEntity.class, EntityDataSerializers.FLOAT
	);
	private static final EntityDataAccessor<Boolean> IS_PADDLING = SynchedEntityData.defineId(
		EmberSkiffEntity.class, EntityDataSerializers.BOOLEAN
	);

	private final SimpleContainer chestInventory = new SimpleContainer(27) {
		@Override
		public boolean stillValid(Player player) {
			return !EmberSkiffEntity.this.isRemoved()
				&& player.level() == EmberSkiffEntity.this.level()
				&& player.distanceToSqr(EmberSkiffEntity.this) <= 64.0;
		}
	};

	private int paddleSoundCooldown;
	public float paddlePhase;
	public float prevPaddlePhase;
	private int lerpSteps;
	private double lerpX;
	private double lerpY;
	private double lerpZ;
	private double lerpYRot;

	public EmberSkiffEntity(EntityType<? extends EmberSkiffEntity> type, Level level) {
		super(type, level);
		this.blocksBuilding = true;
	}

	public static void registerPassengerSafety() {
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
			if (source.is(DamageTypeTags.IS_FIRE)
				&& !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
				&& entity.getVehicle() instanceof EmberSkiffEntity skiff
				&& !skiff.isRemoved()
				&& !entity.isEyeInFluid(FluidTags.LAVA)) {
				entity.clearFire();
				return false;
			}
			return true;
		});
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(HAS_CHEST, false);
		builder.define(BOOST_FUEL, 0);
		builder.define(BOOST_TICKS, 0);
		builder.define(DATA_ID_HURT, 0);
		builder.define(DATA_ID_HURTDIR, 1);
		builder.define(DATA_ID_DAMAGE, 0.0F);
		builder.define(IS_PADDLING, false);
	}

	public boolean hasChest() {
		return this.entityData.get(HAS_CHEST);
	}

	public void setHasChest(boolean hasChest) {
		this.entityData.set(HAS_CHEST, hasChest);
	}

	public int getBoostFuel() {
		return this.entityData.get(BOOST_FUEL);
	}

	public int getBoostTicks() {
		return this.entityData.get(BOOST_TICKS);
	}

	public int getHurtTime() {
		return this.entityData.get(DATA_ID_HURT);
	}

	public void setHurtTime(int hurtTime) {
		this.entityData.set(DATA_ID_HURT, hurtTime);
	}

	public int getHurtDir() {
		return this.entityData.get(DATA_ID_HURTDIR);
	}

	public void setHurtDir(int hurtDir) {
		this.entityData.set(DATA_ID_HURTDIR, hurtDir);
	}

	public float getDamage() {
		return this.entityData.get(DATA_ID_DAMAGE);
	}

	public void setDamage(float damage) {
		this.entityData.set(DATA_ID_DAMAGE, damage);
	}

	public boolean isPaddling() {
		return this.entityData.get(IS_PADDLING);
	}

	public SimpleContainer getChestInventory() {
		return this.chestInventory;
	}

	public static boolean isAllowedBreakTool(ItemStack stack) {
		return stack.is(Items.DIAMOND_PICKAXE)
			|| stack.is(Items.NETHERITE_PICKAXE)
			|| stack.is(ModItems.EMBER_PICKAXE);
	}

	@Override
	public boolean fireImmune() {
		return true;
	}

	@Override
	public boolean isPickable() {
		return !this.isRemoved();
	}

	@Override
	public boolean canBeCollidedWith() {
		return true;
	}

	@Override
	public boolean isPushable() {
		return true;
	}

	@Nullable
	@Override
	public LivingEntity getControllingPassenger() {
		return this.getFirstPassenger() instanceof LivingEntity living ? living : null;
	}

	@Override
	protected boolean canAddPassenger(Entity passenger) {
		return this.getPassengers().size() < (this.hasChest() ? 1 : 2);
	}

	@Override
	protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dims, float partialTick) {
		int idx = this.getPassengers().indexOf(passenger);
		double offset = this.getPassengers().size() > 1 ? (idx == 0 ? 0.35 : -0.45) : (this.hasChest() ? 0.3 : 0.0);
		float rad = this.getYRot() * Mth.DEG_TO_RAD;
		// Elevated seat (0.90) keeps player minY safely above lava surface (0.90 - 0.60 = +0.30 above skiff origin)
		return new Vec3(-Math.sin(rad) * offset, 0.90, Math.cos(rad) * offset);
	}

	@Override
	public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
		Vec3 base = this.position();
		float yaw = this.getYRot();
		double[] radii = {1.45, 2.1, 2.75};
		double[] angles = {90.0, -90.0, 45.0, -45.0, 135.0, -135.0, 180.0, 0.0};
		for (double radius : radii) {
			for (double angleDeg : angles) {
				double rad = (yaw + angleDeg) * Mth.DEG_TO_RAD;
				double dx = -Math.sin(rad) * radius;
				double dz = Math.cos(rad) * radius;
				for (int dy = -1; dy <= 1; dy++) {
					BlockPos candidate = BlockPos.containing(base.x + dx, Math.floor(base.y) + dy, base.z + dz);
					if (this.level().getFluidState(candidate.below()).is(FluidTags.LAVA)
						|| this.level().getFluidState(candidate).is(FluidTags.LAVA)) {
						continue;
					}
					Vec3 safe = DismountHelper.findSafeDismountLocation(passenger.getType(), this.level(), candidate, true);
					if (safe != null) {
						return safe;
					}
				}
			}
		}
		return new Vec3(this.getX(), this.getBoundingBox().maxY + 0.1, this.getZ());
	}

	@Override
	public InteractionResult interact(Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (stack.is(ModItems.EMBER_CRYSTAL) && this.getBoostFuel() < 4) {
			if (!this.level().isClientSide) {
				this.entityData.set(BOOST_FUEL, this.getBoostFuel() + 1);
				if (!player.getAbilities().instabuild) {
					stack.shrink(1);
				}
				this.level().playSound(null, this.blockPosition(), ModSounds.EMBER_SKIFF_BOOST, SoundSource.NEUTRAL, 0.55F, 1.3F);
			}
			return InteractionResult.sidedSuccess(this.level().isClientSide);
		}
		if (this.hasChest() && player.isShiftKeyDown()) {
			if (!this.level().isClientSide) {
				player.openMenu(new SimpleMenuProvider(
					(id, inv, p) -> ChestMenu.threeRows(id, inv, this.chestInventory),
					Component.translatable("entity.embercraft.ember_skiff.chest")
				));
			}
			return InteractionResult.sidedSuccess(this.level().isClientSide);
		}
		if (!this.level().isClientSide) {
			return player.startRiding(this) ? InteractionResult.CONSUME : InteractionResult.PASS;
		}
		return InteractionResult.SUCCESS;
	}

	@Nullable
	public Double findFluidSurfaceY(TagKey<Fluid> fluidTag) {
		BlockPos start = this.blockPosition().below();
		int maxY = start.getY() + 5;
		BlockPos.MutableBlockPos mpos = new BlockPos.MutableBlockPos(start.getX(), start.getY(), start.getZ());
		Double topSurface = null;
		for (int y = start.getY(); y <= maxY; y++) {
			mpos.setY(y);
			if (!this.level().isLoaded(mpos)) {
				break;
			}
			FluidState fs = this.level().getFluidState(mpos);
			if (fs.is(fluidTag)) {
				topSurface = y + (double) fs.getHeight(this.level(), mpos);
			} else if (topSurface != null) {
				break;
			}
		}
		return topSurface;
	}

	public boolean isOnOrInLava() {
		return findFluidSurfaceY(FluidTags.LAVA) != null;
	}

	public boolean triggerBoost() {
		if (this.getBoostFuel() > 0 && this.getBoostTicks() == 0 && this.isOnOrInLava()) {
			this.entityData.set(BOOST_FUEL, this.getBoostFuel() - 1);
			this.entityData.set(BOOST_TICKS, 50);
			if (!this.level().isClientSide) {
				this.level().playSound(null, this.blockPosition(), ModSounds.EMBER_SKIFF_BOOST, SoundSource.NEUTRAL, 1.0F, 1.0F);
			}
			return true;
		}
		return false;
	}

	@Override
	public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
		this.lerpX = x;
		this.lerpY = y;
		this.lerpZ = z;
		this.lerpYRot = yRot;
		this.lerpSteps = 10;
	}

	private void tickLerp() {
		if (this.isControlledByLocalInstance()) {
			this.lerpSteps = 0;
			this.syncPacketPositionCodec(this.getX(), this.getY(), this.getZ());
		}
		if (this.lerpSteps > 0) {
			double nx = this.getX() + (this.lerpX - this.getX()) / (double) this.lerpSteps;
			double ny = this.getY() + (this.lerpY - this.getY()) / (double) this.lerpSteps;
			double nz = this.getZ() + (this.lerpZ - this.getZ()) / (double) this.lerpSteps;
			double dRot = Mth.wrapDegrees(this.lerpYRot - (double) this.getYRot());
			this.setYRot(this.getYRot() + (float) dRot / (float) this.lerpSteps);
			this.lerpSteps--;
			this.setPos(nx, ny, nz);
			this.setRot(this.getYRot(), this.getXRot());
		}
	}

	@Override
	public void tick() {
		this.prevPaddlePhase = this.paddlePhase;
		super.tick();
		if (this.getHurtTime() > 0) {
			this.setHurtTime(this.getHurtTime() - 1);
		}
		if (this.getDamage() > 0.0F) {
			this.setDamage(Math.max(0.0F, this.getDamage() - 1.0F));
		}

		// Keep passengers safely extinguished over lava
		if (!this.level().isClientSide) {
			for (Entity p : this.getPassengers()) {
				if (p.isOnFire() && !p.isEyeInFluid(FluidTags.LAVA)) {
					p.clearFire();
				}
			}
		}

		this.tickLerp();
		int boost = this.getBoostTicks();
		if (!this.level().isClientSide && boost > 0) {
			this.entityData.set(BOOST_TICKS, boost - 1);
		}

		if (this.isControlledByLocalInstance()) {
			Double lavaSurface = findFluidSurfaceY(FluidTags.LAVA);
			Double waterSurface = lavaSurface == null ? findFluidSurfaceY(FluidTags.WATER) : null;
			boolean inLava = lavaSurface != null;
			boolean inWater = waterSurface != null;

			Vec3 vel = this.getDeltaMovement();
			double vy = vel.y;
			if (inLava) {
				double targetY = lavaSurface - 0.05;
				vy = Mth.clamp((targetY - this.getY()) * 0.30, -0.08, 0.22);
			} else if (inWater) {
				double targetY = waterSurface - 0.08;
				vy = Mth.clamp((targetY - this.getY()) * 0.25, -0.08, 0.16);
				if (!this.level().isClientSide && this.tickCount % 6 == 0 && this.level() instanceof ServerLevel sl) {
					sl.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 0.35, this.getZ(), 2, 0.35, 0.08, 0.35, 0.02);
				}
			} else if (!this.isNoGravity()) {
				vy -= 0.04;
			}

			LivingEntity driver = this.getControllingPassenger();
			boolean paddlingNow = false;
			if (driver != null) {
				// Support both A/D steering and gentle mouse-yaw tracking
				float turn = driver.xxa;
				if (Math.abs(turn) > 0.05F) {
					this.setYRot(this.getYRot() - turn * 3.5F);
				} else {
					this.setYRot(Mth.approachDegrees(this.getYRot(), driver.getYRot(), 14.0F));
				}
				float forward = driver.zza;
				if (Math.abs(forward) > 0.05F) {
					paddlingNow = true;
					double baseSpeed = inLava ? 0.36 : (inWater ? 0.14 : 0.06);
					if (boost > 0 && inLava) {
						baseSpeed *= 1.6;
						if (!this.level().isClientSide && this.level() instanceof ServerLevel sl) {
							sl.sendParticles(ParticleTypes.FLAME, this.getX(), this.getY() + 0.25, this.getZ(), 3, 0.3, 0.1, 0.3, 0.04);
						}
					}
					float rad = this.getYRot() * Mth.DEG_TO_RAD;
					double vx = -Math.sin(rad) * forward * baseSpeed;
					double vz = Math.cos(rad) * forward * baseSpeed;
					vel = new Vec3(Mth.lerp(0.25, vel.x, vx), vy, Mth.lerp(0.25, vel.z, vz));
					if (!this.level().isClientSide) {
						this.paddleSoundCooldown--;
						if (this.paddleSoundCooldown <= 0) {
							this.level().playSound(null, this.blockPosition(), ModSounds.EMBER_SKIFF_PADDLE, SoundSource.NEUTRAL, 0.6F, inLava ? 0.95F : 1.15F);
							this.paddleSoundCooldown = 14;
						}
					}
				} else {
					vel = new Vec3(vel.x * 0.85, vy, vel.z * 0.85);
				}
			} else {
				vel = new Vec3(vel.x * 0.8, vy, vel.z * 0.8);
			}
			if (!this.level().isClientSide) {
				this.entityData.set(IS_PADDLING, paddlingNow);
			}
			if (paddlingNow) {
				this.paddlePhase += 0.25F;
			}
			this.setDeltaMovement(vel);
			this.move(MoverType.SELF, this.getDeltaMovement());
		} else if (this.isPaddling()) {
			// Remote observer smooth oar animation
			this.paddlePhase += 0.25F;
		}
	}

	@Override
	public void animateHurt(float yaw) {
		this.setHurtDir(-this.getHurtDir());
		this.setHurtTime(10);
		this.setDamage(Math.min(50.0F, this.getDamage() + 10.0F));
	}

	@Override
	public ItemStack getPickResult() {
		return new ItemStack(this.hasChest() ? ModItems.CHEST_EMBER_SKIFF : ModItems.EMBER_SKIFF);
	}

	@Override
	public boolean hurt(DamageSource source, float amount) {
		if (this.level().isClientSide || this.isRemoved()) {
			return true;
		}
		if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			this.discard();
			return true;
		}
		if (!(source.getEntity() instanceof Player player) || !isAllowedBreakTool(player.getMainHandItem())) {
			if (source.getEntity() instanceof Player) {
				this.level().playSound(null, this.blockPosition(), SoundEvents.BASALT_HIT, SoundSource.NEUTRAL, 0.5F, 1.4F);
			}
			return false;
		}
		this.setHurtDir(-this.getHurtDir());
		this.setHurtTime(10);
		this.markHurt();
		float hitDamage = Mth.clamp(amount * 3.0F, 11.0F, 16.0F);
		this.setDamage(this.getDamage() + hitDamage);
		this.gameEvent(GameEvent.ENTITY_DAMAGE, player);
		boolean creative = player.getAbilities().instabuild;
		if (creative || this.getDamage() > 40.0F) {
			this.ejectPassengers();
			if (this.hasChest()) {
				Containers.dropContents(this.level(), this.blockPosition(), this.chestInventory);
				this.chestInventory.clearContent();
			}
			if (!creative && this.level().getGameRules().getBoolean(GameRules.RULE_DOENTITYDROPS)) {
				this.spawnAtLocation(this.hasChest() ? ModItems.CHEST_EMBER_SKIFF : ModItems.EMBER_SKIFF);
			}
			this.level().playSound(null, this.blockPosition(), SoundEvents.BASALT_BREAK, SoundSource.NEUTRAL, 0.9F, 0.9F);
			if (this.level() instanceof ServerLevel sl) {
				sl.sendParticles(ParticleTypes.SMOKE, this.getX(), this.getY() + 0.35, this.getZ(), 10, 0.4, 0.2, 0.4, 0.04);
				sl.sendParticles(ParticleTypes.FLAME, this.getX(), this.getY() + 0.35, this.getZ(), 8, 0.35, 0.18, 0.35, 0.05);
			}
			this.gameEvent(GameEvent.ENTITY_DIE, player);
			this.discard();
		} else {
			this.level().playSound(null, this.blockPosition(), SoundEvents.BASALT_HIT, SoundSource.NEUTRAL, 0.75F, 0.95F + this.random.nextFloat() * 0.2F);
			if (this.level() instanceof ServerLevel sl) {
				sl.sendParticles(ParticleTypes.ASH, this.getX(), this.getY() + 0.35, this.getZ(), 5, 0.3, 0.15, 0.3, 0.02);
				sl.sendParticles(ParticleTypes.FLAME, this.getX(), this.getY() + 0.35, this.getZ(), 3, 0.25, 0.12, 0.25, 0.03);
			}
		}
		return true;
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag tag) {
		this.setHasChest(tag.getBoolean("HasChest"));
		this.entityData.set(BOOST_FUEL, Mth.clamp(tag.getInt("BoostFuel"), 0, 4));
		this.entityData.set(BOOST_TICKS, Mth.clamp(tag.getInt("BoostTicks"), 0, 50));
		NonNullList<ItemStack> tmp = NonNullList.withSize(27, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(tag, tmp, this.registryAccess());
		for (int i = 0; i < 27; i++) {
			this.chestInventory.setItem(i, tmp.get(i));
		}
	}

	@Override
	protected void addAdditionalSaveData(CompoundTag tag) {
		tag.putBoolean("HasChest", this.hasChest());
		tag.putInt("BoostFuel", this.getBoostFuel());
		tag.putInt("BoostTicks", this.getBoostTicks());
		NonNullList<ItemStack> tmp = NonNullList.withSize(27, ItemStack.EMPTY);
		for (int i = 0; i < 27; i++) {
			tmp.set(i, this.chestInventory.getItem(i));
		}
		ContainerHelper.saveAllItems(tag, tmp, this.registryAccess());
	}
}
