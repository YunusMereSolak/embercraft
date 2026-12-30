package com.embercraft.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

public class EmberPickaxeItem extends PickaxeItem {
	public EmberPickaxeItem(Tier tier, Properties properties) {
		super(tier, properties);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
		tooltipComponents.add(Component.translatable("tooltip.embercraft.ember_pickaxe.1").withStyle(ChatFormatting.GOLD));
		tooltipComponents.add(Component.translatable("tooltip.embercraft.ember_pickaxe.2").withStyle(ChatFormatting.GRAY));
	}
}
