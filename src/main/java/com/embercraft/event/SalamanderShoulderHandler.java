package com.embercraft.event;

import com.embercraft.entity.CinderSalamanderEntity;
import com.embercraft.entity.ModEntities;
import com.embercraft.network.ModNetworking;
import com.embercraft.sound.ModSounds;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Manages Cinder Salamanders perched on a player's shoulder and syncs state to clients.
 */
public final class SalamanderShoulderHandler {
	private static final Map<UUID, Boolean> PERCHED = new HashMap<>();

	private SalamanderShoulderHandler() {
	}

	public static void register() {
		UseBlockCallback.EVENT.register((player, level, hand, hitResult) -> {
			if (!level.isClientSide && player instanceof ServerPlayer sp
				&& sp.isShiftKeyDown() && sp.getItemInHand(hand).isEmpty() && isPerched(sp.getUUID())) {
				BlockPos spawn = hitResult.getBlockPos().relative(hitResult.getDirection());
				dismount(sp, Vec3.atBottomCenterOf(spawn));
				return InteractionResult.SUCCESS;
			}
			return InteractionResult.PASS;
		});

		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof ServerPlayer sp && isPerched(sp.getUUID())) {
				dismount(sp, sp.position());
			}
		});

		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			ServerPlayer sp = handler.player;
			if (isPerched(sp.getUUID())) {
				dismount(sp, sp.position());
			}
		});

		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (PERCHED.isEmpty() || server.getTickCount() % 100 != 0) {
				return;
			}
			for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
				if (!isPerched(sp.getUUID())) continue;
				ServerLevel sl = sp.serverLevel();
				BlockPos ore = CinderSalamanderEntity.findNearbyValuableOre(sl, sp.blockPosition(), 12);
				if (ore != null) {
					sl.playSound(null, sp.blockPosition(), ModSounds.CINDER_SALAMANDER_SNIFF, SoundSource.NEUTRAL, 0.8F, 1.05F);
					Vec3 from = sp.getEyePosition();
					Vec3 dir = Vec3.atCenterOf(ore).subtract(from).normalize();
					for (int i = 1; i <= 5; i++) {
						Vec3 pt = from.add(dir.scale(i * 0.6));
						sl.sendParticles(ParticleTypes.FLAME, pt.x, pt.y, pt.z, 1, 0.04, 0.04, 0.04, 0.01);
					}
				}
			}
		});
	}

	public static boolean isPerched(UUID playerId) {
		return Boolean.TRUE.equals(PERCHED.get(playerId));
	}

	public static boolean tryPerch(ServerPlayer player, CinderSalamanderEntity salamander) {
		if (isPerched(player.getUUID())) {
			return false;
		}
		PERCHED.put(player.getUUID(), true);
		salamander.discard();
		ModNetworking.sendSalamanderShoulder(player.serverLevel(), player.getId(), true);
		return true;
	}

	public static void dismount(ServerPlayer player, Vec3 pos) {
		if (!PERCHED.remove(player.getUUID())) {
			return;
		}
		ServerLevel level = player.serverLevel();
		CinderSalamanderEntity sal = ModEntities.CINDER_SALAMANDER.create(level);
		if (sal != null) {
			sal.moveTo(pos.x, pos.y, pos.z, player.getYRot(), 0.0F);
			sal.tame(player);
			sal.setOrderedToSit(false);
			level.addFreshEntity(sal);
		}
		ModNetworking.sendSalamanderShoulder(level, player.getId(), false);
	}
}
