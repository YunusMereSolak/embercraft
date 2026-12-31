package com.embercraft.item;

import net.fabricmc.fabric.api.entity.event.v1.FabricElytraItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Phoenix Mantle: Thermal gliding wings crafted from Elytra + Phoenix Heart + Blazing Ingot.
 */
public class PhoenixMantleItem extends Item implements Equipable, FabricElytraItem {
	public PhoenixMantleItem(Properties properties) {
		super(properties);
	}

	@Override
	public EquipmentSlot getEquipmentSlot() {
		return EquipmentSlot.CHEST;
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand usedHand) {
		return this.swapWithEquipmentSlot(this, level, player, usedHand);
	}

	@Override
	public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
		return repair.is(ModItems.PHOENIX_FEATHER) || repair.is(ModItems.BLAZING_INGOT) || super.isValidRepairItem(toRepair, repair);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		tooltip.add(Component.translatable("tooltip.embercraft.phoenix_mantle.1").withStyle(ChatFormatting.GOLD));
		tooltip.add(Component.translatable("tooltip.embercraft.phoenix_mantle.2").withStyle(ChatFormatting.YELLOW));
	}
}
