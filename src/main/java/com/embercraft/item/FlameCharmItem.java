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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

public class FlameCharmItem extends Item {
	public FlameCharmItem(Properties properties) {
		super(properties);
	}

	@Override
	public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
		return repair.is(ModItems.EMBER_CRYSTAL) || super.isValidRepairItem(toRepair, repair);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (player.isSpectator() || player.getCooldowns().isOnCooldown(this)) {
			return InteractionResultHolder.pass(stack);
		}

		if (!level.isClientSide && level instanceof ServerLevel serverLevel) {
			activateProtection(serverLevel, player, stack, LivingEntity.getSlotForHand(hand));
		}

		return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
	}

	public static void activateProtection(ServerLevel level, Player player, ItemStack stack, EquipmentSlot slot) {
		player.clearFire();
		player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, FireMechanics.FLAME_CHARM_FIRE_RESIST_TICKS, 0));
		player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, FireMechanics.FLAME_CHARM_ABSORPTION_TICKS, 0));
		player.getCooldowns().addCooldown(ModItems.FLAME_CHARM, FireMechanics.FLAME_CHARM_COOLDOWN_TICKS);
		stack.hurtAndBreak(1, player, slot);

		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.8F, 1.3F);
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.9F, 1.1F);
		level.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 1.0, player.getZ(), 18, 0.5, 0.7, 0.5, 0.06);

		if (player instanceof ServerPlayer serverPlayer) {
			ModCriteria.trigger(serverPlayer, ModCriteria.EVENT_CHARM_RESCUE);
			ModNetworking.sendCharmRescue(serverPlayer, false);
		}
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
		tooltipComponents.add(Component.translatable("tooltip.embercraft.flame_charm.1").withStyle(ChatFormatting.GOLD));
		tooltipComponents.add(Component.translatable("tooltip.embercraft.flame_charm.2").withStyle(ChatFormatting.YELLOW));
	}
}
