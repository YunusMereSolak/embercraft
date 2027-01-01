package com.embercraft.item;

import com.embercraft.event.EmberGauntletTrailHandler;
import com.embercraft.mechanics.FireMechanics;
import com.embercraft.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Charged fiery mobility gauntlet: dashes forward leaving a blazing trail,
 * recharged by sneaking + right-clicking with Ember Crystals in inventory.
 */
public class EmberGauntletItem extends Item {
	public EmberGauntletItem(Properties properties) {
		super(properties);
	}

	public static int getCharge(ItemStack stack) {
		return Math.max(0, Math.min(FireMechanics.GAUNTLET_MAX_CHARGE,
			stack.getOrDefault(ModDataComponents.EMBER_CHARGE, FireMechanics.GAUNTLET_MAX_CHARGE)));
	}

	public static void setCharge(ItemStack stack, int charge) {
		stack.set(ModDataComponents.EMBER_CHARGE, Math.max(0, Math.min(FireMechanics.GAUNTLET_MAX_CHARGE, charge)));
	}

	@Override
	public boolean isBarVisible(ItemStack stack) {
		return getCharge(stack) < FireMechanics.GAUNTLET_MAX_CHARGE;
	}

	@Override
	public int getBarWidth(ItemStack stack) {
		return Math.round(getCharge(stack) * 13.0F / FireMechanics.GAUNTLET_MAX_CHARGE);
	}

	@Override
	public int getBarColor(ItemStack stack) {
		return 0xFF6A00;
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (player.isSpectator()) {
			return InteractionResultHolder.pass(stack);
		}
		int currentCharge = getCharge(stack);

		// Sneak + Right-click recharges using Ember Crystal from inventory
		if (player.isShiftKeyDown()) {
			if (currentCharge >= FireMechanics.GAUNTLET_MAX_CHARGE) {
				return InteractionResultHolder.pass(stack);
			}
			if (!player.getAbilities().instabuild && findEmberCrystalSlot(player) < 0) {
				return InteractionResultHolder.fail(stack);
			}
			if (!level.isClientSide && level instanceof ServerLevel serverLevel) {
				boolean recharged = rechargeFromInventory(serverLevel, player, stack);
				if (!recharged) {
					return InteractionResultHolder.fail(stack);
				}
			}
			return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
		}

		if (player.getCooldowns().isOnCooldown(this) || currentCharge <= 0) {
			return InteractionResultHolder.fail(stack);
		}
		if (player.isPassenger()) {
			return InteractionResultHolder.pass(stack);
		}

		if (!level.isClientSide && level instanceof ServerLevel serverLevel) {
			performDash(serverLevel, player, stack);
		}
		return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
	}

	public static boolean rechargeFromInventory(ServerLevel level, Player player, ItemStack gauntlet) {
		int current = getCharge(gauntlet);
		if (current >= FireMechanics.GAUNTLET_MAX_CHARGE) {
			return false;
		}
		if (!player.getAbilities().instabuild) {
			int slot = findEmberCrystalSlot(player);
			if (slot < 0) {
				return false;
			}
			player.getInventory().getItem(slot).shrink(1);
		}
		setCharge(gauntlet, current + FireMechanics.GAUNTLET_RECHARGE_AMOUNT);
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.7F, 1.5F);
		level.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 1.0, player.getZ(), 14, 0.35, 0.35, 0.35, 0.06);
		return true;
	}

	private static int findEmberCrystalSlot(Player player) {
		for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
			if (player.getInventory().getItem(i).is(ModItems.EMBER_CRYSTAL)) {
				return i;
			}
		}
		return -1;
	}

	public static void performDash(ServerLevel level, Player player, ItemStack gauntlet) {
		if (!player.getAbilities().instabuild) {
			setCharge(gauntlet, getCharge(gauntlet) - 1);
		}
		Vec3 look = player.getLookAngle().normalize();
		double vy = Math.max(look.y * 0.85, 0.0) + FireMechanics.GAUNTLET_DASH_LIFT;
		player.setDeltaMovement(
			look.x * FireMechanics.GAUNTLET_DASH_SPEED,
			vy,
			look.z * FireMechanics.GAUNTLET_DASH_SPEED
		);
		player.hurtMarked = true;
		player.resetFallDistance();
		player.getCooldowns().addCooldown(ModItems.EMBER_GAUNTLET, FireMechanics.GAUNTLET_COOLDOWN_TICKS);

		EmberGauntletTrailHandler.startDash(player);

		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.0F, 1.35F);
		level.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 0.6, player.getZ(), 18, 0.4, 0.3, 0.4, 0.08);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
		int charge = getCharge(stack);
		tooltipComponents.add(Component.translatable("tooltip.embercraft.ember_gauntlet.1").withStyle(ChatFormatting.GOLD));
		tooltipComponents.add(Component.translatable("tooltip.embercraft.ember_gauntlet.2").withStyle(ChatFormatting.YELLOW));
		tooltipComponents.add(Component.translatable("tooltip.embercraft.ember_gauntlet.charge", charge, FireMechanics.GAUNTLET_MAX_CHARGE)
			.withStyle(ChatFormatting.RED));
	}
}
