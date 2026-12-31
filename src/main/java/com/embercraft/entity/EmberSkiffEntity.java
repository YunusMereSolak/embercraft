package com.embercraft.entity;

import com.embercraft.item.ModItems;
import com.embercraft.sound.ModSounds;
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
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

/**
 * Ember Skiff: fire-immune lava boat supporting 2 passengers OR 1 passenger + 27-slot chest.
 * Load Ember Crystals to trigger a 50-tick Lava Surge boost (Space / jump while steering on lava).
 * Floats slowly with steam particles on water.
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

	private final SimpleContainer chestInventory = new SimpleContainer(27);
	private int paddleSoundCooldown;
	public float paddlePhase;

	public EmberSkiffEntity(EntityType<? extends EmberSkiffEntity> type, Level level) {
		super(type, level);
		this.blocksBuilding = true;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(HAS_CHEST, false);
		builder.define(BOOST_FUEL, 0);
		builder.define(BOOST_TICKS, 0);
		builder.define(DATA_ID_HURT, 0);
		builder.define(DATA_ID_HURTDIR, 1);
		builder.define(DATA_ID_DAMAGE, 0.0F);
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

	public static boolean isAllowedBreakTool(ItemStack stack) {
		return stack.is(Items.DIAMOND_PICKAXE)
			|| stack.is(Items.NETHERITE_PICKAXE)
			|| stack.is(ModItems.EMBER_PICKAXE);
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

	public SimpleContainer getChestInventory() {
		return this.chestInventory;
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
	public boolean isPushable() {
		return true;
	}

	@Override
	protected boolean canAddPassenger(Entity passenger) {
		return this.getPassengers().size() < (this.hasChest() ? 1 : 2);
	}

	@Override
	protected Vec3 getPassengerAttachmentPoint(Entity passenger, net.minecraft.world.entity.EntityDimensions dims, float partialTick) {
		int idx = this.getPassengers().indexOf(passenger);
		double offset = this.getPassengers().size() > 1 ? (idx == 0 ? 0.35 : -0.45) : (this.hasChest() ? 0.3 : 0.0);
		float rad = this.getYRot() * Mth.DEG_TO_RAD;
		return new Vec3(-Math.sin(rad) * offset, 0.38, Math.cos(rad) * offset);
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

	public boolean isOnOrInLava() {
		return this.isInLava()
			|| this.level().getFluidState(this.blockPosition()).is(FluidTags.LAVA)
			|| this.level().getFluidState(this.blockPosition().below()).is(FluidTags.LAVA);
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
	public void tick() {
		super.tick();
		if (this.getHurtTime() > 0) {
			this.setHurtTime(this.getHurtTime() - 1);
		}
		if (this.getDamage() > 0.0F) {
			this.setDamage(Math.max(0.0F, this.getDamage() - 1.0F));
		}
		int boost = this.getBoostTicks();
		if (!this.level().isClientSide && boost > 0) {
			this.entityData.set(BOOST_TICKS, boost - 1);
		}

		boolean inLava = this.level().getFluidState(this.blockPosition()).is(FluidTags.LAVA)
			|| this.level().getFluidState(this.blockPosition().below()).is(FluidTags.LAVA);
		boolean inWater = this.isInWater();

		// Buoyancy
		Vec3 vel = this.getDeltaMovement();
		double vy = vel.y;
		if (inLava) {
			double surface = Math.floor(this.getY()) + 0.85;
			vy = Mth.clamp((surface - this.getY()) * 0.25, -0.05, 0.14);
		} else if (inWater) {
			vy = Math.min(0.06, vy + 0.04);
			if (!this.level().isClientSide && this.tickCount % 6 == 0 && this.level() instanceof ServerLevel sl) {
				sl.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 0.35, this.getZ(), 2, 0.35, 0.08, 0.35, 0.02);
			}
		} else if (!this.isNoGravity()) {
			vy -= 0.04;
		}

		// Driver steering
		Entity driver = this.getFirstPassenger();
		if (driver instanceof LivingEntity living) {
			this.setYRot(Mth.approachDegrees(this.getYRot(), living.getYRot(), 14.0F));
			float forward = living.zza;
			if (Math.abs(forward) > 0.05F) {
				this.paddlePhase += 0.25F;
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

		this.setDeltaMovement(vel);
		this.move(MoverType.SELF, this.getDeltaMovement());
	}

	@Override
	public void animateHurt(float yaw) {
		this.setHurtDir(-this.getHurtDir());
		this.setHurtTime(10);
		this.setDamage(this.getDamage() * 11.0F);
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
		this.entityData.set(BOOST_FUEL, tag.getInt("BoostFuel"));
		this.entityData.set(BOOST_TICKS, tag.getInt("BoostTicks"));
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
