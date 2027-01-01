package com.embercraft.effect;

import com.embercraft.block.BlazingBlock;
import com.embercraft.block.EmberBrazierBlock;
import com.embercraft.block.MagmaVentBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;

public class FirebornMobEffect extends MobEffect {
	public FirebornMobEffect(MobEffectCategory category, int color) {
		super(category, color);
	}

	@Override
	public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
		return duration == MobEffectInstance.INFINITE_DURATION || duration % 10 == 0;
	}

	@Override
	public boolean applyEffectTick(LivingEntity entity, int amplifier) {
		if (entity.level().isClientSide) {
			return true;
		}
		if (entity.tickCount % 10 != 0) {
			return true;
		}
		if (isInFireContext(entity)) {
			entity.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 40, amplifier, true, false, true));
			entity.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 40, amplifier, true, false, true));
			if (entity.level() instanceof ServerLevel serverLevel) {
				serverLevel.sendParticles(
					ParticleTypes.FLAME,
					entity.getX(),
					entity.getY() + entity.getBbHeight() * 0.5,
					entity.getZ(),
					4,
					0.35,
					0.45,
					0.35,
					0.03
				);
			}
		}
		return true;
	}

	public static boolean isInFireContext(LivingEntity entity) {
		if (entity.isOnFire() || entity.isInLava()) {
			return true;
		}
		BlockPos feetPos = entity.blockPosition();
		BlockPos belowPos = feetPos.below();
		return isHotBlock(entity.level().getBlockState(feetPos))
			|| isHotBlock(entity.level().getBlockState(belowPos))
			|| entity.level().getFluidState(belowPos).is(FluidTags.LAVA);
	}

	private static boolean isHotBlock(BlockState state) {
		if (state.getBlock() instanceof BlazingBlock || state.is(Blocks.MAGMA_BLOCK)
			|| state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE) || state.is(Blocks.LAVA_CAULDRON)) {
			return true;
		}
		if ((state.is(Blocks.CAMPFIRE) || state.is(Blocks.SOUL_CAMPFIRE)) && state.getValue(CampfireBlock.LIT)) {
			return true;
		}
		if (state.getBlock() instanceof MagmaVentBlock && state.getValue(MagmaVentBlock.ACTIVE)) {
			return true;
		}
		return state.getBlock() instanceof EmberBrazierBlock && state.getValue(EmberBrazierBlock.LIT);
	}
}
