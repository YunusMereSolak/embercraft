package com.embercraft.mechanics;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Shared multiplayer-safe target filtering for AoE attacks, projectiles, trails, and boss abilities.
 */
public final class CombatSafety {
	private CombatSafety() {
	}

	public static boolean isValidMobTarget(@Nullable LivingEntity target) {
		if (target == null || !target.isAlive() || target.isInvulnerable() || target instanceof ArmorStand) {
			return false;
		}
		return !(target instanceof Player player && (player.isCreative() || player.isSpectator()));
	}

	public static boolean canHarmTarget(@Nullable LivingEntity attacker, LivingEntity target) {
		if (!isValidMobTarget(target) || target == attacker) {
			return false;
		}
		if (target instanceof Player targetPlayer && attacker instanceof Player attackerPlayer) {
			if (target.level() instanceof ServerLevel serverLevel && !serverLevel.getServer().isPvpAllowed()) {
				return false;
			}
			if (!attackerPlayer.canHarmPlayer(targetPlayer)) {
				return false;
			}
		}
		if (attacker != null && target instanceof OwnableEntity ownable) {
			UUID ownerId = ownable.getOwnerUUID();
			if (ownerId != null && ownerId.equals(attacker.getUUID())) {
				return false;
			}
			if (attacker instanceof Player && target.level() instanceof ServerLevel serverLevel && !serverLevel.getServer().isPvpAllowed() && ownerId != null) {
				return false;
			}
			if (attacker instanceof Player attackerPlayer && ownable.getOwner() instanceof Player ownerPlayer) {
				if (target.level() instanceof ServerLevel serverLevel && !serverLevel.getServer().isPvpAllowed()) {
					return false;
				}
				if (!attackerPlayer.canHarmPlayer(ownerPlayer)) {
					return false;
				}
			}
		}
		if (attacker != null && attacker.isAlliedTo(target)) {
			return false;
		}
		return true;
	}

	public static boolean canHarmOwnedTarget(ServerLevel level, @Nullable UUID ownerUuid, @Nullable LivingEntity owner, LivingEntity target) {
		if (owner != null) {
			return canHarmTarget(owner, target);
		}
		if (!isValidMobTarget(target)) {
			return false;
		}
		if (ownerUuid != null && ownerUuid.equals(target.getUUID())) {
			return false;
		}
		if (ownerUuid != null && target instanceof OwnableEntity ownable) {
			UUID petOwner = ownable.getOwnerUUID();
			if (ownerUuid.equals(petOwner)) {
				return false;
			}
			if (petOwner != null && !level.getServer().isPvpAllowed()) {
				return false;
			}
		}
		if (ownerUuid != null && target instanceof Player && !level.getServer().isPvpAllowed()) {
			return false;
		}
		return true;
	}
}
