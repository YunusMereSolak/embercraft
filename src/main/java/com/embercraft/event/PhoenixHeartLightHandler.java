package com.embercraft.event;

import com.embercraft.block.ModBlocks;
import com.embercraft.item.ModItems;
import com.embercraft.mechanics.FireMechanics;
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
 * Provides dynamic torch-like illumination while holding the Phoenix Heart in hand above ground.
 * Immediately extinguishes the light underground or outside the Overworld.
 */
public final class PhoenixHeartLightHandler {
	private static final Map<UUID, LightRecord> ACTIVE_LIGHTS = new HashMap<>();
	private static int tickCounter;

	private PhoenixHeartLightHandler() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(PhoenixHeartLightHandler::onServerTick);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			LightRecord prev = ACTIVE_LIGHTS.remove(handler.player.getUUID());
			if (prev != null) {
				clearPrevious(server, prev);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			for (LightRecord record : ACTIVE_LIGHTS.values()) {
				clearPrevious(server, record);
			}
			ACTIVE_LIGHTS.clear();
		});
	}

	private static void onServerTick(MinecraftServer server) {
		tickCounter++;
		if (tickCounter % 2 != 0) {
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

	/**
	 * Single shared check used by both PhoenixHeartLightHandler and PhoenixLightBlock
	 * so block ticks and player ticks always agree on the surface boundary (no flickering).
	 */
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

	private static void updatePlayerLight(MinecraftServer server, ServerPlayer player) {
		UUID id = player.getUUID();
		LightRecord prev = ACTIVE_LIGHTS.get(id);

		if (!isHoldingPhoenixHeart(player) || !player.isAlive()) {
			if (prev != null) {
				clearPrevious(server, prev);
				ACTIVE_LIGHTS.remove(id);
			}
			return;
		}

		ServerLevel level = player.serverLevel();
		BlockPos eyePos = BlockPos.containing(player.getEyePosition());

		if (!canPlayerIlluminate(level, player)) {
			if (prev != null) {
				clearPrevious(server, prev);
				ACTIVE_LIGHTS.remove(id);
			}
			if (tickCounter % 20 == 0) {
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
			clearPrevious(server, prev);
		}

		BlockState state = level.getBlockState(targetPos);
		if (state.isAir() || state.is(ModBlocks.PHOENIX_LIGHT)) {
			if (!state.is(ModBlocks.PHOENIX_LIGHT)) {
				level.setBlock(targetPos, ModBlocks.PHOENIX_LIGHT.defaultBlockState(), Block.UPDATE_ALL);
			}
			level.scheduleTick(targetPos, ModBlocks.PHOENIX_LIGHT, 6);
			ACTIVE_LIGHTS.put(id, new LightRecord(level.dimension(), targetPos));
		}

		if (tickCounter % 6 == 0) {
			level.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 1.15, player.getZ(), 1, 0.28, 0.2, 0.28, 0.015);
		}
		if (tickCounter % 18 == 0) {
			level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.35, player.getZ(), 1, 0.3, 0.2, 0.3, 0.01);
		}
	}

	private static void clearPrevious(MinecraftServer server, LightRecord prev) {
		ServerLevel prevLevel = server.getLevel(prev.dimension);
		if (prevLevel != null && prevLevel.getBlockState(prev.pos).is(ModBlocks.PHOENIX_LIGHT)) {
			prevLevel.setBlock(prev.pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		}
	}

	private record LightRecord(ResourceKey<Level> dimension, BlockPos pos) {
	}
}
