package com.embercraft.event;

import com.embercraft.item.EternalFlameCharmItem;
import com.embercraft.item.FlameCharmItem;
import com.embercraft.item.ModItems;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class FlameCharmRescueHandler {
	private FlameCharmRescueHandler() {
	}

	public static void register() {
		ServerLivingEntityEvents.ALLOW_DAMAGE.register(FlameCharmRescueHandler::onAllowDamage);
	}

	private static boolean onAllowDamage(LivingEntity entity, DamageSource source, float amount) {
		if (!(entity instanceof Player player) || !(entity.level() instanceof ServerLevel serverLevel)) {
			return true;
		}
		if (!source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
			|| amount <= 0.0F || !player.isAlive()
			|| player.isCreative() || player.isSpectator() || player.fireImmune()
			|| player.hasEffect(MobEffects.FIRE_RESISTANCE) || player.isInvulnerableTo(source)) {
			return true;
		}

		// Prioritize Eternal Flame Charm if present
		if (!player.getCooldowns().isOnCooldown(ModItems.ETERNAL_FLAME_CHARM)) {
			ItemStack offhand = player.getOffhandItem();
			if (offhand.is(ModItems.ETERNAL_FLAME_CHARM)) {
				EternalFlameCharmItem.activateEternalProtection(serverLevel, player);
				return false;
			}
			ItemStack mainhand = player.getMainHandItem();
			if (mainhand.is(ModItems.ETERNAL_FLAME_CHARM)) {
				EternalFlameCharmItem.activateEternalProtection(serverLevel, player);
				return false;
			}
		}

		// Standard Flame Charm fallback
		if (!player.getCooldowns().isOnCooldown(ModItems.FLAME_CHARM)) {
			ItemStack offhand = player.getOffhandItem();
			if (offhand.is(ModItems.FLAME_CHARM)) {
				FlameCharmItem.activateProtection(serverLevel, player, offhand, EquipmentSlot.OFFHAND);
				return false;
			}
			ItemStack mainhand = player.getMainHandItem();
			if (mainhand.is(ModItems.FLAME_CHARM)) {
				FlameCharmItem.activateProtection(serverLevel, player, mainhand, EquipmentSlot.MAINHAND);
				return false;
			}
		}

		return true;
	}
}
