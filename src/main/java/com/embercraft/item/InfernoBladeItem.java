package com.embercraft.item;

import com.embercraft.event.SoulfireHandler;
import com.embercraft.mechanics.CombatSafety;
import com.embercraft.mechanics.FireMechanics;
import com.embercraft.sound.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class InfernoBladeItem extends SwordItem {
	public InfernoBladeItem(Tier tier, Properties properties) {
		super(tier, properties);
	}

	@Override
	public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
		if (!attacker.level().isClientSide && CombatSafety.canHarmTarget(attacker, target)) {
			boolean soulfire = SoulfireHandler.isSoulfireInfused(stack);
			boolean wasAlreadyOnFire = target.isOnFire();
			target.igniteForSeconds(soulfire ? FireMechanics.INFERNO_BLADE_IGNITE_SECONDS * 0.75F : FireMechanics.INFERNO_BLADE_IGNITE_SECONDS);

			if (soulfire && attacker.level() instanceof ServerLevel soulLevel) {
				SoulfireHandler.applySoulBurn(soulLevel, target, attacker);
			} else {
				float bonusDamage = FireMechanics.computeInfernoBonusDamage(wasAlreadyOnFire);
				if (bonusDamage > 0.0F && target.isAlive() && !target.fireImmune()
					&& !target.hasEffect(MobEffects.FIRE_RESISTANCE)) {
					int prevInvuln = target.invulnerableTime;
					target.invulnerableTime = 0;
					target.hurt(attacker.level().damageSources().onFire(), bonusDamage);
					target.invulnerableTime = Math.max(prevInvuln, target.invulnerableTime);
				}
			}
			if (attacker.level() instanceof ServerLevel serverLevel) {
				serverLevel.sendParticles(
					soulfire ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME,
					target.getX(),
					target.getY() + target.getBbHeight() * 0.5,
					target.getZ(),
					wasAlreadyOnFire ? 14 : 6,
					0.3,
					0.4,
					0.3,
					0.06
				);
			}
		}

		return super.hurtEnemy(stack, target, attacker);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (player.isSpectator() || player.getCooldowns().isOnCooldown(this)) {
			return InteractionResultHolder.pass(stack);
		}

		if (!level.isClientSide && level instanceof ServerLevel serverLevel) {
			castFlameWave(serverLevel, player, SoulfireHandler.isSoulfireInfused(stack));
			player.getCooldowns().addCooldown(this, FireMechanics.FLAME_WAVE_COOLDOWN_TICKS);
			stack.hurtAndBreak(2, player, LivingEntity.getSlotForHand(hand));
		}

		return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
	}

	public static int castFlameWave(ServerLevel level, Player player) {
		return castFlameWave(level, player, false);
	}

	public static int castFlameWave(ServerLevel level, Player player, boolean soulfire) {
		Vec3 origin = player.getEyePosition();
		Vec3 look = player.getLookAngle().normalize();
		double range = FireMechanics.FLAME_WAVE_RANGE;

		AABB searchBox = player.getBoundingBox().inflate(range);
		List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, searchBox, e -> CombatSafety.canHarmTarget(player, e));

		int hitCount = 0;
		for (LivingEntity target : targets) {
			Vec3 targetCenter = target.getBoundingBox().getCenter();
			if (FireMechanics.isWithinFlameCone(origin, look, targetCenter, range, FireMechanics.FLAME_WAVE_MIN_DOT)) {
				target.igniteForSeconds(soulfire ? FireMechanics.FLAME_WAVE_IGNITE_SECONDS * 0.75F : FireMechanics.FLAME_WAVE_IGNITE_SECONDS);
				if (soulfire) {
					target.hurt(level.damageSources().indirectMagic(player, player), 4.0F);
					SoulfireHandler.applySoulBurn(level, target, player);
				} else {
					target.hurt(level.damageSources().playerAttack(player), FireMechanics.FLAME_WAVE_DAMAGE);
				}
				hitCount++;
			}
		}

		if (soulfire) {
			level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.SOULFIRE_BURN, SoundSource.PLAYERS, 1.0F, 1.05F);
		} else {
			level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.0F, 1.1F);
		}

		for (int step = 1; step <= 10; step++) {
			double dist = (range * step) / 10.0;
			Vec3 point = origin.add(look.scale(dist));
			level.sendParticles(
				soulfire ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME,
				point.x,
				point.y - 0.15,
				point.z,
				4,
				0.2 + dist * 0.08,
				0.15,
				0.2 + dist * 0.08,
				0.04
			);
		}

		return hitCount;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
		if (SoulfireHandler.isSoulfireInfused(stack)) {
			tooltipComponents.add(Component.translatable("tooltip.embercraft.soulfire_infused").withStyle(ChatFormatting.AQUA));
		}
		tooltipComponents.add(Component.translatable("tooltip.embercraft.inferno_blade.1").withStyle(ChatFormatting.GOLD));
		tooltipComponents.add(Component.translatable("tooltip.embercraft.inferno_blade.2").withStyle(ChatFormatting.RED));
	}
}
