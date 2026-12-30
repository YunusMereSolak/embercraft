package com.embercraft.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Guaranteed drop from the reborn Phoenix Final Boss.
 * Radiates torch-like dynamic light and Fire Resistance when held above ground;
 * its flame sleeps when carried underground or outside the Overworld.
 */
public class PhoenixHeartItem extends Item {
	public PhoenixHeartItem(Properties properties) {
		super(properties);
	}

	@Override
	public boolean isFoil(ItemStack stack) {
		return true;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
		tooltipComponents.add(Component.translatable("tooltip.embercraft.phoenix_heart.1").withStyle(ChatFormatting.GOLD));
		tooltipComponents.add(Component.translatable("tooltip.embercraft.phoenix_heart.2").withStyle(ChatFormatting.YELLOW));
		tooltipComponents.add(Component.translatable("tooltip.embercraft.phoenix_heart.3").withStyle(ChatFormatting.GRAY));
	}
}
