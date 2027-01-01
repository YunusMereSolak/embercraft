package com.embercraft.event;

import com.embercraft.block.ModBlocks;
import com.embercraft.item.ModItems;
import com.embercraft.mechanics.FireMechanics;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Multiplayer-safe dynamic torch illumination for the Phoenix Heart above ground.
 * Tracks per-player LightRecords with reference-counted cleanup so one player putting
 * away their heart never extinguishes another nearby player's overlapping light.
 */
public final class PhoenixHeartLightHandler {
	private static final Map<UUID, LightRecord> ACTIVE_LIGHTS = new HashMap<>();

	private PhoenixHeartLightHandler() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(PhoenixHeartLightHandler::onServerTick);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> clearPlayerLight(server, handler.player.getUUID()));
		ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> clearPlayerLight(newPlayer.getServer(), oldPlayer.getUUID()));
		ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, origin, destination) -> clearPlayerLight(player.getServer(), player.getUUID()));
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			for (LightRecord record : ACTIVE_LIGHTS.values()) {
				ServerLevel lvl = server.getLevel(record.dimension);
				if (lvl != null && lvl.isLoaded(record.pos) && lvl.getBlockState(record.pos).is(ModBlocks.PHOENIX_LIGHT)) {
					lvl.setBlock(record.pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
				}
			}
			ACTIVE_LIGHTS.clear();
		});
	}

	private static void onServerTick(MinecraftServer server) {
		if (server.getTickCount() % 2 != 0) {
			return;
		}
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			updatePlayerLight(server, player);
		}
	}

	public static boolean isHoldingPhoenixHeart(Player player) {
		return player.getMainHandItem().is(ModItems.PHOENIX_HEART)
			|| player.getOffhandItem().is(ModItems.PHOENIX_HEART);
	}

	public static boolean canPlayerIlluminate(ServerLevel level, Player player) {
		boolean isOverworld = level.dimension() == Level.OVERWORLD;
		BlockPos eyePos = BlockPos.containing(player.getEyePosition());
		boolean canSeeSky = level.canSeeSky(eyePos) || level.canSeeSky(player.blockPosition().above());
		int skyLight = Math.max(
			level.getBrightness(LightLayer.SKY, eyePos),
			level.getBrightness(LightLayer.SKY, player.blockPosition().above())
		);
		return FireMechanics.canPhoenixHeartIlluminate(
			isOverworld,
			canSeeSky,
			skyLight,
			player.blockPosition().getY(),
			level.getSeaLevel()
		);
	}

	public static void clearPlayerLight(MinecraftServer server, UUID playerId) {
		LightRecord prev = ACTIVE_LIGHTS.remove(playerId);
		if (prev != null && server != null) {
			clearIfUnshared(server, prev, playerId);
		}
	}

	public static void updatePlayerLight(MinecraftServer server, ServerPlayer player) {
		UUID id = player.getUUID();
		LightRecord prev = ACTIVE_LIGHTS.get(id);

		if (!isHoldingPhoenixHeart(player) || !player.isAlive() || player.isSpectator()) {
			if (prev != null) {
				ACTIVE_LIGHTS.remove(id);
				clearIfUnshared(server, prev, id);
			}
			return;
		}

		ServerLevel level = player.serverLevel();
		BlockPos eyePos = BlockPos.containing(player.getEyePosition());
		int tick = server.getTickCount();

		if (!canPlayerIlluminate(level, player)) {
			if (prev != null) {
				ACTIVE_LIGHTS.remove(id);
				clearIfUnshared(server, prev, id);
			}
			if (tick % 20 == 0) {
				level.sendParticles(ParticleTypes.SMOKE, player.getX(), player.getY() + 1.2, player.getZ(), 1, 0.25, 0.2, 0.25, 0.01);
			}
			return;
		}

		player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 40, 0, true, false, true));

		BlockPos targetPos = eyePos;
		BlockState currentAtTarget = level.getBlockState(targetPos);
		if (!currentAtTarget.isAir() && !currentAtTarget.is(ModBlocks.PHOENIX_LIGHT)) {
			targetPos = player.blockPosition();
		}

		if (prev != null && (!prev.dimension.equals(level.dimension()) || !prev.pos.equals(targetPos))) {
			ACTIVE_LIGHTS.remove(id);
			clearIfUnshared(server, prev, id);
		}

		BlockState state = level.getBlockState(targetPos);
		if (state.isAir() || state.is(ModBlocks.PHOENIX_LIGHT)) {
			if (!state.is(ModBlocks.PHOENIX_LIGHT)) {
				level.setBlock(targetPos, ModBlocks.PHOENIX_LIGHT.defaultBlockState(), Block.UPDATE_CLIENTS);
			}
			level.scheduleTick(targetPos, ModBlocks.PHOENIX_LIGHT, 6);
			ACTIVE_LIGHTS.put(id, new LightRecord(level.dimension(), targetPos));
		}

		if (tick % 6 == 0) {
			level.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 1.15, player.getZ(), 1, 0.28, 0.2, 0.28, 0.015);
		}
		if (tick % 18 == 0) {
			level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.35, player.getZ(), 1, 0.3, 0.2, 0.3, 0.01);
		}
	}

	private static void clearIfUnshared(MinecraftServer server, LightRecord prev, UUID excludedId) {
		for (Map.Entry<UUID, LightRecord> entry : ACTIVE_LIGHTS.entrySet()) {
			if (!entry.getKey().equals(excludedId) && entry.getValue().equals(prev)) {
				return; // Another player is actively illuminating this exact block!
			}
		}
		ServerLevel prevLevel = server.getLevel(prev.dimension);
		if (prevLevel != null && prevLevel.isLoaded(prev.pos) && prevLevel.getBlockState(prev.pos).is(ModBlocks.PHOENIX_LIGHT)) {
			prevLevel.setBlock(prev.pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	private record LightRecord(ResourceKey<Level> dimension, BlockPos pos) {
	}
}
