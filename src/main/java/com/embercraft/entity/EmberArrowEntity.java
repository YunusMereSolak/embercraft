package com.embercraft.entity;

import com.embercraft.block.EmberBrazierBlock;
import com.embercraft.block.ModBlocks;
import com.embercraft.mechanics.CombatSafety;
import com.embercraft.mechanics.FireMechanics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class EmberArrowEntity extends AbstractArrow {
	public EmberArrowEntity(EntityType<? extends EmberArrowEntity> entityType, Level level) {
		super(entityType, level);
	}

	public EmberArrowEntity(Level level, LivingEntity owner, ItemStack pickupItemStack, @Nullable ItemStack firedFromWeapon) {
		super(ModEntities.EMBER_ARROW, owner, level, pickupItemStack, firedFromWeapon);
	}

	@Override
	protected ItemStack getDefaultPickupItem() {
		return new ItemStack(Items.ARROW);
	}

	@Override
	public void tick() {
		super.tick();
		if (this.level().isClientSide && !this.inGround) {
			this.level().addParticle(ParticleTypes.FLAME, this.getX(), this.getY(), this.getZ(), 0.0, 0.0, 0.0);
			if (this.random.nextInt(3) == 0) {
				this.level().addParticle(ParticleTypes.SMOKE, this.getX(), this.getY(), this.getZ(), 0.0, 0.01, 0.0);
			}
		}
	}

	@Override
	protected void onHitEntity(EntityHitResult result) {
		LivingEntity attacker = this.getOwner() instanceof LivingEntity living ? living : null;
		boolean isEnderman = result.getEntity().getType() == EntityType.ENDERMAN;
		var arrowSource = this.damageSources().arrow(this, this.getOwner());
		boolean blocked = result.getEntity() instanceof LivingEntity living
			&& living.isDamageSourceBlocked(arrowSource);
		boolean invulnerable = result.getEntity().isInvulnerableTo(arrowSource)
			|| (result.getEntity() instanceof PhoenixEntity phoenix
				&& (phoenix.isEmerging() || phoenix.isRebirthing() || phoenix.isSafePerched()));
		boolean canHitTarget = !(result.getEntity() instanceof LivingEntity living)
			|| CombatSafety.canHarmTarget(attacker, living);
		boolean soulfire = this.getWeaponItem() != null && com.embercraft.event.SoulfireHandler.isSoulfireInfused(this.getWeaponItem());
		super.onHitEntity(result);
		if (!isEnderman && !blocked && !invulnerable && canHitTarget
			&& !this.level().isClientSide && this.level() instanceof ServerLevel serverLevel) {
			if (soulfire && result.getEntity() instanceof LivingEntity targetLiving) {
				com.embercraft.event.SoulfireHandler.applySoulBurn(serverLevel, targetLiving, attacker);
			} else {
				result.getEntity().igniteForSeconds(FireMechanics.EMBER_ARROW_IGNITE_SECONDS);
			}
			if (this.isCritArrow()) {
				triggerSparkBurst(serverLevel, result.getLocation(), FireMechanics.EMBER_ARROW_BURST_RADIUS, 2.5F);
			}
		}
	}

	public void triggerBlockHit(BlockHitResult result) {
		this.onHitBlock(result);
	}

	@Override
	protected void onHitBlock(BlockHitResult result) {
		BlockPos hitPos = result.getBlockPos();
		BlockState state = this.level().getBlockState(hitPos);
		if (!this.level().isClientSide && this.level() instanceof ServerLevel serverLevel) {
			if (state.is(ModBlocks.EMBER_BRAZIER)) {
				boolean lit = state.getValue(EmberBrazierBlock.LIT);
				if (!lit) {
					boolean allowed = !(this.getOwner() instanceof ServerPlayer sp)
						|| (!serverLevel.getServer().isUnderSpawnProtection(serverLevel, hitPos, sp)
							&& serverLevel.mayInteract(sp, hitPos));
					if (allowed) {
						serverLevel.setBlock(hitPos, state.setValue(EmberBrazierBlock.LIT, true), Block.UPDATE_ALL);
						serverLevel.playSound(null, hitPos, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1.0F, 1.1F);
						serverLevel.sendParticles(ParticleTypes.FLAME, hitPos.getX() + 0.5, hitPos.getY() + 1.1, hitPos.getZ() + 0.5, 14, 0.3, 0.2, 0.3, 0.05);
						EmberBrazierBlock.tryUnlockAshenSanctum(serverLevel, hitPos, this.getOwner() instanceof ServerPlayer sp ? sp : null);
					}
				} else {
					triggerSparkBurst(serverLevel, Vec3.atCenterOf(hitPos).add(0.0, 0.6, 0.0), FireMechanics.EMBER_ARROW_BRAZIER_SPARK_RADIUS, 4.0F);
				}
			} else if (this.isCritArrow()) {
				triggerSparkBurst(serverLevel, result.getLocation(), FireMechanics.EMBER_ARROW_BURST_RADIUS, 1.5F);
			}
		}
		super.onHitBlock(result);
	}

	private void triggerSparkBurst(ServerLevel level, Vec3 center, double radius, float damage) {
		AABB area = new AABB(
			center.x - radius, center.y - 1.5, center.z - radius,
			center.x + radius, center.y + 2.0, center.z + radius
		);
		LivingEntity owner = this.getOwner() instanceof LivingEntity living ? living : null;
		var ownerUuid = owner != null ? owner.getUUID() : null;
		List<LivingEntity> entities = level.getEntitiesOfClass(
			LivingEntity.class,
			area,
			e -> CombatSafety.canHarmOwnedTarget(level, ownerUuid, owner, e)
		);
		for (LivingEntity entity : entities) {
			if (entity.position().distanceToSqr(center) <= radius * radius) {
				entity.igniteForSeconds(3.0F);
				entity.hurt(level.damageSources().onFire(), damage);
			}
		}
		level.playSound(null, center.x, center.y, center.z, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.7F, 1.3F);
		level.sendParticles(ParticleTypes.FLAME, center.x, center.y, center.z, 18, radius * 0.35, 0.3, radius * 0.35, 0.06);
	}
}
