package com.embercraft.item;

import com.embercraft.entity.EmberSkiffEntity;
import com.embercraft.entity.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;

import java.util.List;

public class EmberSkiffItem extends Item {
	private final boolean hasChest;

	public EmberSkiffItem(boolean hasChest, Properties properties) {
		super(properties);
		this.hasChest = hasChest;
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		HitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.ANY);
		if (hit.getType() != HitResult.Type.BLOCK) {
			return InteractionResultHolder.pass(stack);
		}
		if (!level.isClientSide) {
			EmberSkiffEntity skiff = ModEntities.EMBER_SKIFF.create(level);
			if (skiff != null) {
				skiff.setHasChest(this.hasChest);
				skiff.moveTo(hit.getLocation().x, hit.getLocation().y + 0.1, hit.getLocation().z, player.getYRot(), 0.0F);
				level.addFreshEntity(skiff);
				if (!player.getAbilities().instabuild) {
					stack.shrink(1);
				}
			}
		}
		return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		tooltip.add(Component.translatable(this.hasChest ? "tooltip.embercraft.chest_ember_skiff" : "tooltip.embercraft.ember_skiff").withStyle(ChatFormatting.GOLD));
	}
}
