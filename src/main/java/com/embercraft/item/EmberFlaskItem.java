package com.embercraft.item;

import com.embercraft.entity.EmberFlaskEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Throwable Ember Flask that shatters into a griefing-free burning ember zone for 6 seconds.
 */
public class EmberFlaskItem extends Item {
	public EmberFlaskItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		level.playSound(player, player.getX(), player.getY(), player.getZ(), SoundEvents.SPLASH_POTION_THROW, SoundSource.PLAYERS, 0.7F, 0.9F + level.random.nextFloat() * 0.2F);

		if (!level.isClientSide) {
			EmberFlaskEntity flask = new EmberFlaskEntity(level, player);
			flask.setItem(stack);
			flask.shootFromRotation(player, player.getXRot(), player.getYRot(), -15.0F, 0.65F, 1.0F);
			level.addFreshEntity(flask);
		}

		player.awardStat(Stats.ITEM_USED.get(this));
		if (!player.getAbilities().instabuild) {
			stack.shrink(1);
		}
		return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
		tooltipComponents.add(Component.translatable("tooltip.embercraft.ember_flask.1").withStyle(ChatFormatting.GOLD));
		tooltipComponents.add(Component.translatable("tooltip.embercraft.ember_flask.2").withStyle(ChatFormatting.GRAY));
	}
}
