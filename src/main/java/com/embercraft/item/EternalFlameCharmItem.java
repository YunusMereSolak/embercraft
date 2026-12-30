package com.embercraft.item;

import com.embercraft.advancement.ModCriteria;
import com.embercraft.mechanics.FireMechanics;
import com.embercraft.network.ModNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Unbreakable, upgraded Flame Charm forged with the Undying Ember Heart.
 * Half cooldown and stronger regeneration & absorption.
 */
public class EternalFlameCharmItem extends FlameCharmItem {
	public EternalFlameCharmItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (player.getCooldowns().isOnCooldown(this)) {
			return InteractionResultHolder.pass(stack);
		}
		if (!level.isClientSide && level instanceof ServerLevel serverLevel) {
			activateEternalProtection(serverLevel, player, stack, LivingEntity.getSlotForHand(hand));
		}
		return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
	}

	public static void activateEternalProtection(ServerLevel level, Player player, ItemStack stack, EquipmentSlot slot) {
		player.clearFire();
		player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, FireMechanics.ETERNAL_CHARM_FIRE_RESIST_TICKS, 0));
		player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, FireMechanics.ETERNAL_CHARM_ABSORPTION_TICKS, 1));
		player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, FireMechanics.ETERNAL_CHARM_REGEN_TICKS, 0));
		player.getCooldowns().addCooldown(ModItems.ETERNAL_FLAME_CHARM, FireMechanics.ETERNAL_CHARM_COOLDOWN_TICKS);

		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.85F, 1.35F);
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.7F, 1.2F);
		level.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 1.0, player.getZ(), 26, 0.6, 0.8, 0.6, 0.08);
		level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0, player.getZ(), 10, 0.5, 0.6, 0.5, 0.05);

		if (player instanceof ServerPlayer serverPlayer) {
			ModCriteria.trigger(serverPlayer, ModCriteria.EVENT_CHARM_RESCUE);
			ModNetworking.sendCharmRescue(serverPlayer, true);
		}
	}

	@Override
	public boolean isFoil(ItemStack stack) {
		return true;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
		tooltipComponents.add(Component.translatable("tooltip.embercraft.eternal_flame_charm.1").withStyle(ChatFormatting.GOLD));
		tooltipComponents.add(Component.translatable("tooltip.embercraft.eternal_flame_charm.2").withStyle(ChatFormatting.LIGHT_PURPLE));
	}
}
