package com.embercraft.event;

import com.embercraft.entity.CinderSalamanderEntity;
import com.embercraft.entity.ModEntities;
import com.embercraft.network.ModNetworking;
import com.embercraft.sound.ModSounds;
import com.embercraft.world.SalamanderShoulderData;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * Manages Cinder Salamanders perched on a player's shoulder with full NBT persistence
 * across logouts, dimension changes, and server restarts, synced to all multiplayer observers by UUID.
 */
public final class SalamanderShoulderHandler {
	private SalamanderShoulderHandler() {
	}

	public static void register() {
		UseBlockCallback.EVENT.register((player, level, hand, hitResult) -> {
			if (hand != InteractionHand.MAIN_HAND || !player.isShiftKeyDown() || !player.getMainHandItem().isEmpty()) {
				return InteractionResult.PASS;
			}
			if (!level.isClientSide && player instanceof ServerPlayer sp && isPerched(sp.getServer(), sp.getUUID())) {
				BlockPos spawn = hitResult.getBlockPos().relative(hitResult.getDirection());
				if (dismount(sp, Vec3.atBottomCenterOf(spawn))) {
					return InteractionResult.SUCCESS;
				}
			}
			return InteractionResult.PASS;
		});

		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof ServerPlayer sp && isPerched(sp.getServer(), sp.getUUID())) {
				dismount(sp, sp.position());
			}
		});

		// Sync all perched shoulder states on join (and notify others if joining player has one perched)
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			ServerPlayer joining = handler.player;
			SalamanderShoulderData data = SalamanderShoulderData.get(server);
			for (UUID perchedOwner : data.snapshot().keySet()) {
				ModNetworking.sendSalamanderShoulderToPlayer(joining, perchedOwner, true);
			}
			if (data.hasPerched(joining.getUUID())) {
				ModNetworking.sendSalamanderShoulderToAll(server, joining.getUUID(), true);
			}
		});

		// Re-sync on dimension change
		ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, origin, destination) -> {
			MinecraftServer server = player.getServer();
			if (server == null) {
				return;
			}
			SalamanderShoulderData data = SalamanderShoulderData.get(server);
			if (data.hasPerched(player.getUUID())) {
				ModNetworking.sendSalamanderShoulderToAll(server, player.getUUID(), true);
			}
		});

		ServerTickEvents.END_SERVER_TICK.register(server -> {
			SalamanderShoulderData data = SalamanderShoulderData.get(server);
			if (data.snapshot().isEmpty()) {
				return;
			}
			for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
				if ((server.getTickCount() + sp.getId()) % 100 != 0) {
					continue;
				}
				if (!data.hasPerched(sp.getUUID())) {
					continue;
				}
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

	public static boolean isPerched(MinecraftServer server, UUID playerId) {
		return server != null && SalamanderShoulderData.get(server).hasPerched(playerId);
	}

	public static boolean tryPerch(ServerPlayer player, CinderSalamanderEntity salamander) {
		MinecraftServer server = player.getServer();
		if (server == null) {
			return false;
		}
		SalamanderShoulderData data = SalamanderShoulderData.get(server);
		if (data.hasPerched(player.getUUID())) {
			return false;
		}
		CompoundTag saved = new CompoundTag();
		salamander.saveWithoutId(saved);
		saved.remove("UUID");
		data.putPerched(player.getUUID(), saved);
		salamander.discard();
		ModNetworking.sendSalamanderShoulderToAll(server, player.getUUID(), true);
		return true;
	}

	public static boolean dismount(ServerPlayer player, Vec3 preferredPos) {
		MinecraftServer server = player.getServer();
		if (server == null) {
			return false;
		}
		SalamanderShoulderData data = SalamanderShoulderData.get(server);
		CompoundTag saved = data.removePerched(player.getUUID());
		if (saved == null) {
			return false;
		}
		ServerLevel level = player.serverLevel();
		CinderSalamanderEntity sal = ModEntities.CINDER_SALAMANDER.create(level);
		if (sal != null) {
			sal.load(saved);
			sal.moveTo(preferredPos.x, preferredPos.y, preferredPos.z, player.getYRot(), 0.0F);
			if (!level.noCollision(sal)) {
				sal.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), 0.0F);
			}
			sal.setOwnerUUID(player.getUUID());
			sal.setTame(true, false);
			sal.setOrderedToSit(false);
			level.addFreshEntity(sal);
		}
		ModNetworking.sendSalamanderShoulderToAll(server, player.getUUID(), false);
		return true;
	}
}
