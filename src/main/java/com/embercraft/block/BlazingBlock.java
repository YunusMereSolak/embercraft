package com.embercraft.block;

import com.embercraft.event.EmberArmorHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class BlazingBlock extends Block {
	public BlazingBlock(Properties properties) {
		super(properties);
	}

	@Override
	public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
		if (!level.isClientSide && !entity.isSteppingCarefully() && entity instanceof LivingEntity
			&& !(entity instanceof ArmorStand)
			&& !(entity instanceof Player p && (p.isCreative() || p.isSpectator()))
			&& !entity.fireImmune()
			&& !EmberArmorHandler.hasAnyEmberArmor(entity)) {
			entity.igniteForSeconds(3.0F);
			entity.hurt(level.damageSources().hotFloor(), 1.0F);
		}
		super.stepOn(level, pos, state, entity);
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (random.nextInt(3) == 0) {
			double x = pos.getX() + 0.1 + random.nextDouble() * 0.8;
			double y = pos.getY() + 1.05;
			double z = pos.getZ() + 0.1 + random.nextDouble() * 0.8;
			level.addParticle(ParticleTypes.FLAME, x, y, z, 0.0, 0.03, 0.0);
		}
		if (random.nextInt(8) == 0) {
			double x = pos.getX() + 0.2 + random.nextDouble() * 0.6;
			double y = pos.getY() + 1.02;
			double z = pos.getZ() + 0.2 + random.nextDouble() * 0.6;
			level.addParticle(ParticleTypes.LAVA, x, y, z, 0.0, 0.0, 0.0);
		}
	}
}
