package com.embercraft.entity;

import com.embercraft.block.ModBlocks;
import com.embercraft.item.ModItems;
import com.embercraft.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Cinder Salamander: tameable fire-immune companion mob.
 * - Tame with Ember Crystal or Magma Cream.
 * - Sniffs out Ember Ore & Ancient Debris within 12 blocks with spark trail.
 * - Sitting near furnaces accelerates smelting slightly.
 * - Sneak + Right-click when tamed perches on the player's shoulder.
 */
public class CinderSalamanderEntity extends TamableAnimal {
	private static final EntityDataAccessor<Integer> SNIFF_TICKS = SynchedEntityData.defineId(
		CinderSalamanderEntity.class, EntityDataSerializers.INT
	);
	private int sniffCooldown = 80;

	public CinderSalamanderEntity(EntityType<? extends CinderSalamanderEntity> type, Level level) {
		super(type, level);
		this.setTame(false, false);
		this.setPathfindingMalus(PathType.LAVA, 0.0F);
		this.setPathfindingMalus(PathType.DANGER_FIRE, 0.0F);
		this.setPathfindingMalus(PathType.WATER, 8.0F);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return TamableAnimal.createMobAttributes()
			.add(Attributes.MAX_HEALTH, 16.0)
			.add(Attributes.MOVEMENT_SPEED, 0.28)
			.add(Attributes.FOLLOW_RANGE, 24.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(SNIFF_TICKS, 0);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
		this.goalSelector.addGoal(2, new BreedGoal(this, 1.0));
		this.goalSelector.addGoal(3, new FollowOwnerGoal(this, 1.15, 6.0F, 2.0F));
		this.goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.85));
		this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 8.0F));
	}

	public int getSniffTicks() {
		return this.entityData.get(SNIFF_TICKS);
	}

	@Override
	public boolean fireImmune() {
		return true;
	}

	@Override
	public boolean isFood(ItemStack stack) {
		return stack.is(ModItems.EMBER_CRYSTAL) || stack.is(Items.MAGMA_CREAM);
	}

	@Nullable
	@Override
	public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
		CinderSalamanderEntity baby = ModEntities.CINDER_SALAMANDER.create(level);
		if (baby != null && this.isTame() && this.getOwnerUUID() != null) {
			baby.setOwnerUUID(this.getOwnerUUID());
			baby.setTame(true, true);
		}
		return baby;
	}

	@Override
	public InteractionResult mobInteract(Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (!this.isTame() && this.isFood(stack)) {
			if (!this.level().isClientSide) {
				if (!player.getAbilities().instabuild) {
					stack.shrink(1);
				}
				if (this.random.nextInt(2) == 0) {
					this.tame(player);
					this.navigation.stop();
					this.setOrderedToSit(true);
					this.level().broadcastEntityEvent(this, (byte) 7);
				} else {
					this.level().broadcastEntityEvent(this, (byte) 6);
				}
			}
			return InteractionResult.sidedSuccess(this.level().isClientSide);
		}
		if (this.isTame() && this.isOwnedBy(player)) {
			if (this.isFood(stack)) {
				if (this.getHealth() < this.getMaxHealth()) {
					if (!this.level().isClientSide) {
						this.heal(4.0F);
						if (!player.getAbilities().instabuild) {
							stack.shrink(1);
						}
						this.level().broadcastEntityEvent(this, (byte) 7);
					}
					return InteractionResult.sidedSuccess(this.level().isClientSide);
				}
				if (!player.isShiftKeyDown()) {
					InteractionResult superRes = super.mobInteract(player, hand);
					if (superRes.consumesAction()) {
						return superRes;
					}
				}
			}
			if (!this.level().isClientSide && player.isShiftKeyDown() && player instanceof net.minecraft.server.level.ServerPlayer sp) {
				if (com.embercraft.event.SalamanderShoulderHandler.tryPerch(sp, this)) {
					return InteractionResult.SUCCESS;
				}
			}
			if (!this.level().isClientSide) {
				this.setOrderedToSit(!this.isOrderedToSit());
				this.jumping = false;
				this.navigation.stop();
			}
			return InteractionResult.sidedSuccess(this.level().isClientSide);
		}
		return super.mobInteract(player, hand);
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (this.level().isClientSide || !this.isAlive()) {
			return;
		}
		ServerLevel sl = (ServerLevel) this.level();

		// Heal near lava
		if (this.tickCount % 40 == 0 && this.getHealth() < this.getMaxHealth()) {
			if (isNearLava(sl, this.blockPosition())) {
				this.heal(1.5F);
				sl.sendParticles(ParticleTypes.HEART, this.getX(), this.getY() + 0.6, this.getZ(), 1, 0.2, 0.2, 0.2, 0.02);
			}
		}

		// Water discomfort: emit steam
		if (this.isInWaterOrBubble() && this.tickCount % 10 == 0) {
			sl.sendParticles(ParticleTypes.SMOKE, this.getX(), this.getY() + 0.35, this.getZ(), 2, 0.2, 0.15, 0.2, 0.02);
		}

		// Sitting near furnaces boosts smelting slightly (loaded chunks only)
		if (this.isInSittingPose() && this.tickCount % 6 == 0) {
			for (BlockPos bp : BlockPos.betweenClosed(this.blockPosition().offset(-4, -1, -4), this.blockPosition().offset(4, 1, 4))) {
				if (!sl.isLoaded(bp)) {
					continue;
				}
				BlockState st = sl.getBlockState(bp);
				if (st.getBlock() instanceof AbstractFurnaceBlock && st.getValue(AbstractFurnaceBlock.LIT)
					&& sl.getBlockEntity(bp) instanceof AbstractFurnaceBlockEntity furnace
					&& !furnace.getItem(0).isEmpty()) {
					var out = furnace.getItem(2);
					if (out.isEmpty() || out.getCount() < out.getMaxStackSize()) {
						AbstractFurnaceBlockEntity.serverTick(sl, bp.immutable(), st, furnace);
					}
				}
			}
		}

		// Ore sniffing animation & directional spark trail (only when tamed or player nearby)
		int st = this.getSniffTicks();
		if (st > 0) {
			this.entityData.set(SNIFF_TICKS, st - 1);
		}
		this.sniffCooldown--;
		if (this.sniffCooldown <= 0) {
			this.sniffCooldown = 100 + this.random.nextInt(40);
			if (this.isTame() || sl.getNearestPlayer(this, 16.0) != null) {
				BlockPos ore = findNearbyValuableOre(sl, this.blockPosition(), 12);
				if (ore != null) {
					this.entityData.set(SNIFF_TICKS, 24);
					this.playSound(ModSounds.CINDER_SALAMANDER_SNIFF, 0.9F, 1.0F);
					Vec3 from = this.position().add(0.0, 0.35, 0.0);
					Vec3 dir = Vec3.atCenterOf(ore).subtract(from).normalize();
					for (int i = 1; i <= 5; i++) {
						Vec3 pt = from.add(dir.scale(i * 0.55));
						sl.sendParticles(ParticleTypes.FLAME, pt.x, pt.y, pt.z, 1, 0.04, 0.04, 0.04, 0.01);
					}
				}
			}
		}
	}

	@Nullable
	public static BlockPos findNearbyValuableOre(ServerLevel level, BlockPos center, int radius) {
		BlockPos best = null;
		double bestSq = Double.POSITIVE_INFINITY;
		for (BlockPos p : BlockPos.betweenClosed(center.offset(-radius, -6, -radius), center.offset(radius, 6, radius))) {
			if (!level.isLoaded(p)) {
				continue;
			}
			BlockState st = level.getBlockState(p);
			if (st.is(ModBlocks.EMBER_ORE) || st.is(ModBlocks.DEEPSLATE_EMBER_ORE) || st.is(Blocks.ANCIENT_DEBRIS)) {
				double dSq = p.distSqr(center);
				if (dSq < bestSq) {
					bestSq = dSq;
					best = p.immutable();
				}
			}
		}
		return best;
	}

	private static boolean isNearLava(ServerLevel level, BlockPos pos) {
		for (BlockPos p : BlockPos.betweenClosed(pos.offset(-3, -1, -3), pos.offset(3, 1, 3))) {
			if (level.isLoaded(p) && level.getBlockState(p).is(Blocks.LAVA)) {
				return true;
			}
		}
		return false;
	}

	@Override
	public void addAdditionalSaveData(CompoundTag tag) {
		super.addAdditionalSaveData(tag);
	}

	@Override
	public void readAdditionalSaveData(CompoundTag tag) {
		super.readAdditionalSaveData(tag);
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return ModSounds.CINDER_SALAMANDER_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return ModSounds.CINDER_SALAMANDER_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return ModSounds.CINDER_SALAMANDER_DEATH;
	}
}
