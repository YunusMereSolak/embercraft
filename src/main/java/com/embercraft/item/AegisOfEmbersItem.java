package com.embercraft.item;

import com.embercraft.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Aegis of Embers: Parry shield that stores up to 3 Heat Charges on timed blocks (<= 5 ticks).
 * Sneak + Right-click at 3 charges discharges a blazing cone.
 */
public class AegisOfEmbersItem extends ShieldItem {
	public static final int MAX_HEAT = 3;

	public AegisOfEmbersItem(Properties properties) {
		super(properties);
	}

	public static int getHeat(ItemStack stack) {
		return Math.max(0, Math.min(MAX_HEAT, stack.getOrDefault(ModDataComponents.AEGIS_HEAT, 0)));
	}

	public static void setHeat(ItemStack stack, int heat) {
		stack.set(ModDataComponents.AEGIS_HEAT, Math.max(0, Math.min(MAX_HEAT, heat)));
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (player.isSpectator()) {
			return InteractionResultHolder.pass(stack);
		}
		if (player.isShiftKeyDown() && getHeat(stack) >= MAX_HEAT) {
			if (!level.isClientSide && level instanceof net.minecraft.server.level.ServerLevel sl && player instanceof net.minecraft.server.level.ServerPlayer sp) {
				com.embercraft.event.AegisOfEmbersHandler.dischargeHeatBurst(sl, sp, stack);
			}
			return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
		}
		return super.use(level, player, hand);
	}

	@Override
	public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
		return repair.is(ModItems.BLAZING_INGOT) || super.isValidRepairItem(toRepair, repair);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		tooltip.add(Component.translatable("tooltip.embercraft.aegis_of_embers.1").withStyle(ChatFormatting.GOLD));
		tooltip.add(Component.translatable("tooltip.embercraft.aegis_of_embers.2").withStyle(ChatFormatting.YELLOW));
		tooltip.add(Component.translatable("tooltip.embercraft.aegis_of_embers.heat", getHeat(stack), MAX_HEAT).withStyle(ChatFormatting.RED));
	}
}
