package com.embercraft.item;

import com.embercraft.entity.EmberArrowEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Ember Bow: converts fired arrows into blazing Ember Arrows that spark on full draw
 * and can ignite/trigger Ember Braziers from afar.
 */
public class EmberBowItem extends BowItem {
	public EmberBowItem(Properties properties) {
		super(properties);
	}

	@Override
	public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
		return repair.is(ModItems.BLAZING_INGOT) || super.isValidRepairItem(toRepair, repair);
	}

	@Override
	protected Projectile createProjectile(Level level, LivingEntity shooter, ItemStack weapon, ItemStack ammo, boolean isCrit) {
		EmberArrowEntity arrow = new EmberArrowEntity(level, shooter, ammo.copyWithCount(1), weapon);
		if (isCrit) {
			arrow.setCritArrow(true);
		}
		arrow.igniteForSeconds(10.0F);
		return arrow;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
		tooltipComponents.add(Component.translatable("tooltip.embercraft.ember_bow.1").withStyle(ChatFormatting.GOLD));
		tooltipComponents.add(Component.translatable("tooltip.embercraft.ember_bow.2").withStyle(ChatFormatting.RED));
	}
}
