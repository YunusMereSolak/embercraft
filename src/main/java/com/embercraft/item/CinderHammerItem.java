package com.embercraft.item;

import com.embercraft.mechanics.CombatSafety;
import com.embercraft.mechanics.FireMechanics;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Heavy Ember War-Hammer: mines a 3x3 plane (no auto-smelt) and unleashes a fiery shockwave
 * on right-click or when landing a falling strike.
 */
public class CinderHammerItem extends PickaxeItem {
	public CinderHammerItem(Tier tier, Properties properties) {
		super(tier, properties);
	}

	@Override
	public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
		if (!attacker.level().isClientSide && CombatSafety.canHarmTarget(attacker, target)) {
			target.igniteForSeconds(3.0F);
			if (attacker.level() instanceof ServerLevel serverLevel && attacker.fallDistance > 1.5F) {
				if (attacker instanceof Player player) {
					if (!player.getCooldowns().isOnCooldown(this)) {
						triggerShockwave(serverLevel, player, target.position());
						player.getCooldowns().addCooldown(this, Math.max(60, FireMechanics.HAMMER_COOLDOWN_TICKS - 40));
						if (!player.getAbilities().instabuild) {
							stack.hurtAndBreak(2, player, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
						}
					}
				} else {
					triggerShockwave(serverLevel, attacker, target.position());
				}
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
			triggerShockwave(serverLevel, player, player.position());
			player.getCooldowns().addCooldown(this, FireMechanics.HAMMER_COOLDOWN_TICKS);
			stack.hurtAndBreak(3, player, LivingEntity.getSlotForHand(hand));
		}
		return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
	}

	public static int triggerShockwave(ServerLevel level, LivingEntity attacker, Vec3 center) {
		double radius = FireMechanics.HAMMER_SHOCKWAVE_RADIUS;
		AABB box = new AABB(
			center.x - radius, center.y - 1.5, center.z - radius,
			center.x + radius, center.y + 3.0, center.z + radius
		);

		List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, box, e -> CombatSafety.canHarmTarget(attacker, e));
		int hit = 0;
		for (LivingEntity target : targets) {
			if (target.position().distanceToSqr(center) <= radius * radius) {
				target.igniteForSeconds(FireMechanics.HAMMER_SHOCKWAVE_IGNITE_SECONDS);
				if (attacker instanceof Player player) {
					target.hurt(level.damageSources().playerAttack(player), FireMechanics.HAMMER_SHOCKWAVE_DAMAGE);
				} else {
					target.hurt(level.damageSources().mobAttack(attacker), FireMechanics.HAMMER_SHOCKWAVE_DAMAGE);
				}
				Vec3 push = FireMechanics.computeRadialKnockback(center, target.position(), 0.85);
				target.push(push.x, 0.52, push.z);
				target.hurtMarked = true;
				hit++;
			}
		}

		level.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.8F, 0.65F);
		level.playSound(null, center.x, center.y, center.z, SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.6F, 0.7F);
		for (int i = 0; i < 32; i++) {
			double angle = (Math.PI * 2.0 * i) / 32.0;
			double px = center.x + Math.cos(angle) * 2.6;
			double pz = center.z + Math.sin(angle) * 2.6;
			level.sendParticles(ParticleTypes.FLAME, px, center.y + 0.3, pz, 2, 0.12, 0.1, 0.12, 0.08);
			level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, px, center.y + 0.2, pz, 1, 0.08, 0.08, 0.08, 0.03);
		}
		return hit;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
		tooltipComponents.add(Component.translatable("tooltip.embercraft.cinder_hammer.1").withStyle(ChatFormatting.GOLD));
		tooltipComponents.add(Component.translatable("tooltip.embercraft.cinder_hammer.2").withStyle(ChatFormatting.RED));
	}
}
