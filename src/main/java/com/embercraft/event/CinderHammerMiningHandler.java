package com.embercraft.event;

import com.embercraft.block.ModBlocks;
import com.embercraft.item.ModItems;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 3x3 mining handler for the Cinder Hammer (no auto-smelt, sneaking mines 1x1).
 * Captures hit face in BEFORE while the block is still solid so 3x3 plane orientation is always accurate.
 */
public final class CinderHammerMiningHandler {
	private static final Set<UUID> MINING_PLAYERS = new HashSet<>();
	private static final Map<UUID, Direction> LAST_HIT_FACE = new HashMap<>();

	private CinderHammerMiningHandler() {
	}

	public static void register() {
		PlayerBlockBreakEvents.BEFORE.register(CinderHammerMiningHandler::onBeforeBlockBreak);
		PlayerBlockBreakEvents.CANCELED.register(CinderHammerMiningHandler::onCanceledBlockBreak);
		PlayerBlockBreakEvents.AFTER.register(CinderHammerMiningHandler::onAfterBlockBreak);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			UUID id = handler.player.getUUID();
			LAST_HIT_FACE.remove(id);
			MINING_PLAYERS.remove(id);
		});
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			LAST_HIT_FACE.clear();
			MINING_PLAYERS.clear();
		});
	}

	private static boolean onBeforeBlockBreak(Level level, Player player, BlockPos pos, BlockState state, BlockEntity blockEntity) {
		if (level.isClientSide || MINING_PLAYERS.contains(player.getUUID())) {
			return true;
		}
		if (player.isCreative() || player.isSpectator() || player.isShiftKeyDown()
			|| !player.getMainHandItem().is(ModItems.CINDER_HAMMER)) {
			LAST_HIT_FACE.remove(player.getUUID());
			return true;
		}
		HitResult hit = player.pick(player.blockInteractionRange() + 1.0, 1.0F, false);
		if (hit instanceof BlockHitResult blockHit && blockHit.getType() == HitResult.Type.BLOCK
			&& blockHit.getBlockPos().equals(pos)) {
			LAST_HIT_FACE.put(player.getUUID(), blockHit.getDirection());
		} else {
			LAST_HIT_FACE.put(player.getUUID(), fallbackFaceFromLook(player.getLookAngle()));
		}
		return true;
	}

	private static void onCanceledBlockBreak(Level level, Player player, BlockPos pos, BlockState state, BlockEntity blockEntity) {
		if (!level.isClientSide) {
			LAST_HIT_FACE.remove(player.getUUID());
		}
	}

	private static Direction fallbackFaceFromLook(Vec3 look) {
		if (Math.abs(look.y) > 0.7) {
			return Direction.UP;
		}
		return Math.abs(look.x) > Math.abs(look.z) ? Direction.EAST : Direction.NORTH;
	}

	private static void onAfterBlockBreak(Level level, Player player, BlockPos pos, BlockState state, BlockEntity blockEntity) {
		if (level.isClientSide || !(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer serverPlayer)) {
			return;
		}
		UUID playerId = player.getUUID();
		if (MINING_PLAYERS.contains(playerId) || player.isCreative() || player.isSpectator() || player.isShiftKeyDown()) {
			return;
		}
		ItemStack tool = player.getMainHandItem();
		if (!tool.is(ModItems.CINDER_HAMMER)) {
			LAST_HIT_FACE.remove(playerId);
			return;
		}
		if (!state.is(BlockTags.MINEABLE_WITH_PICKAXE) || state.is(ModBlocks.PHOENIX_EGG)) {
			LAST_HIT_FACE.remove(playerId);
			return;
		}

		float centerHardness = state.getDestroySpeed(level, pos);
		if (centerHardness < 0.0F) {
			LAST_HIT_FACE.remove(playerId);
			return;
		}

		Direction face = LAST_HIT_FACE.remove(playerId);
		if (face == null) {
			face = fallbackFaceFromLook(player.getLookAngle());
		}

		MINING_PLAYERS.add(playerId);
		try {
			Direction.Axis axis = face.getAxis();
			for (int a = -1; a <= 1; a++) {
				for (int b = -1; b <= 1; b++) {
					if (a == 0 && b == 0) {
						continue;
					}
					if (!player.getMainHandItem().is(ModItems.CINDER_HAMMER)) {
						return;
					}
					BlockPos target = switch (axis) {
						case Y -> pos.offset(a, 0, b);
						case X -> pos.offset(0, a, b);
						case Z -> pos.offset(a, b, 0);
					};
					if (serverLevel.getServer().isUnderSpawnProtection(serverLevel, target, serverPlayer)
						|| !serverLevel.mayInteract(serverPlayer, target)) {
						continue;
					}
					BlockState targetState = serverLevel.getBlockState(target);
					if (targetState.isAir() || targetState.is(ModBlocks.PHOENIX_EGG)) {
						continue;
					}
					if (!targetState.is(BlockTags.MINEABLE_WITH_PICKAXE)) {
						continue;
					}
					float hardness = targetState.getDestroySpeed(serverLevel, target);
					if (hardness < 0.0F || hardness > Math.max(centerHardness * 2.5F, 1.5F)) {
						continue;
					}
					if (!player.hasCorrectToolForDrops(targetState)) {
						continue;
					}
					if (serverPlayer.gameMode.destroyBlock(target)) {
						serverLevel.sendParticles(
							ParticleTypes.FLAME,
							target.getX() + 0.5, target.getY() + 0.5, target.getZ() + 0.5,
							2, 0.25, 0.25, 0.25, 0.02
						);
					}
				}
			}
		} finally {
			MINING_PLAYERS.remove(playerId);
		}
	}
}
