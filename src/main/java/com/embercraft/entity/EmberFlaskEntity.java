package com.embercraft.entity;

import com.embercraft.item.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;

public class EmberFlaskEntity extends ThrowableItemProjectile {
	public EmberFlaskEntity(EntityType<? extends EmberFlaskEntity> entityType, Level level) {
		super(entityType, level);
	}

	public EmberFlaskEntity(Level level, LivingEntity shooter) {
		super(ModEntities.EMBER_FLASK, shooter, level);
	}

	@Override
	protected Item getDefaultItem() {
		return ModItems.EMBER_FLASK;
	}

	@Override
	protected double getDefaultGravity() {
		return 0.05;
	}

	@Override
	protected void onHit(HitResult result) {
		super.onHit(result);
		if (!this.level().isClientSide && this.level() instanceof ServerLevel serverLevel) {
			serverLevel.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.SPLASH_POTION_BREAK, SoundSource.PLAYERS, 1.0F, 0.9F);
			serverLevel.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.0F, 1.1F);
			serverLevel.sendParticles(ParticleTypes.FLAME, this.getX(), this.getY() + 0.2, this.getZ(), 28, 0.9, 0.3, 0.9, 0.08);

			EmberPoolEntity pool = ModEntities.EMBER_POOL.create(serverLevel);
			if (pool != null) {
				pool.moveTo(this.getX(), this.getY(), this.getZ(), 0.0F, 0.0F);
				if (this.getOwner() != null) {
					pool.setOwnerUuid(this.getOwner().getUUID());
				}
				serverLevel.addFreshEntity(pool);
			}
			this.discard();
		}
	}
}
