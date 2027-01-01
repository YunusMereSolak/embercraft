package com.embercraft.event;

import com.embercraft.advancement.ModCriteria;
import com.embercraft.block.HearthstoneAnchorBlockEntity;
import com.embercraft.block.ModBlocks;
import com.embercraft.item.ModItems;
import com.embercraft.network.ModNetworking;
import com.embercraft.sound.ModSounds;
import com.embercraft.world.HearthstoneNetworkData;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Handles the 60-tick (3s) stationary Hearthstone Anchor teleportation channel.
 * Cancels safely (without consuming Ember Crystal) if player moves > 0.6 blocks, takes damage,
 * disconnects, or either anchor is broken.
 */
public final class HearthstoneChannelHandler {
	public static final int CHANNEL_TICKS = 60;
	private static final Map<UUID, ChannelState> ACTIVE = new HashMap<>();

	private record ChannelState(
		String channel,
		GlobalPos origin,
		GlobalPos target,
		Vec3 startPos,
		InteractionHand hand,
		int ticks
	) {
		ChannelState advance() {
			return new ChannelState(channel, origin, target, startPos, hand, ticks + 1);
		}
	}

	private HearthstoneChannelHandler() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(HearthstoneChannelHandler::tick);
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamageTaken, damageTaken, blocked) -> {
			if (!blocked && damageTaken > 0.0F && entity instanceof ServerPlayer player && ACTIVE.remove(player.getUUID()) != null) {
				player.displayClientMessage(Component.translatable("message.embercraft.hearthstone_cancelled"), true);
				ModNetworking.sendHearthstoneChannel(player, 0, CHANNEL_TICKS);
			}
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> ACTIVE.remove(handler.player.getUUID()));
		ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> cancel(newPlayer));
		ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, origin, destination) -> cancel(player));
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> ACTIVE.clear());
	}

	public static boolean startChannel(ServerPlayer player, String channel, GlobalPos origin, GlobalPos target, InteractionHand hand) {
		if (ACTIVE.containsKey(player.getUUID())) {
			return false;
		}
		ACTIVE.put(player.getUUID(), new ChannelState(channel, origin, target, player.position(), hand, 0));
		player.serverLevel().playSound(null, player.blockPosition(), ModSounds.HEARTHSTONE_CHANNEL, SoundSource.PLAYERS, 0.9F, 1.0F);
		ModNetworking.sendHearthstoneChannel(player, 1, CHANNEL_TICKS);
		return true;
	}

	public static boolean isChanneling(UUID playerId) {
		return ACTIVE.containsKey(playerId);
	}

	public static void cancel(ServerPlayer player) {
		if (ACTIVE.remove(player.getUUID()) != null) {
			ModNetworking.sendHearthstoneChannel(player, 0, CHANNEL_TICKS);
		}
	}

	private static void tick(MinecraftServer server) {
		if (ACTIVE.isEmpty()) {
			return;
		}
		Iterator<Map.Entry<UUID, ChannelState>> it = ACTIVE.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<UUID, ChannelState> entry = it.next();
			ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
			if (player == null) {
				it.remove();
				continue;
			}
			if (!player.isAlive()) {
				it.remove();
				ModNetworking.sendHearthstoneChannel(player, 0, CHANNEL_TICKS);
				continue;
			}
			ChannelState st = entry.getValue();
			// Cancel on dimension change or movement > 0.6 blocks
			if (!player.serverLevel().dimension().equals(st.origin().dimension())
				|| player.position().distanceToSqr(st.startPos()) > 0.36) {
				it.remove();
				player.displayClientMessage(Component.translatable("message.embercraft.hearthstone_cancelled"), true);
				ModNetworking.sendHearthstoneChannel(player, 0, CHANNEL_TICKS);
				continue;
			}
			// Verify origin anchor still exists
			ServerLevel originLevel = server.getLevel(st.origin().dimension());
			if (originLevel == null || !originLevel.getBlockState(st.origin().pos()).is(ModBlocks.HEARTHSTONE_ANCHOR)) {
				it.remove();
				player.displayClientMessage(Component.translatable("message.embercraft.hearthstone_cancelled"), true);
				ModNetworking.sendHearthstoneChannel(player, 0, CHANNEL_TICKS);
				continue;
			}

			int nextTick = st.ticks() + 1;
			ServerLevel pl = player.serverLevel();
			double angle = nextTick * 0.45;
			double r = 1.15 - (nextTick / (double) CHANNEL_TICKS) * 0.55;
			pl.sendParticles(ParticleTypes.FLAME, player.getX() + Math.cos(angle) * r, player.getY() + (nextTick / (double) CHANNEL_TICKS) * 1.8, player.getZ() + Math.sin(angle) * r, 2, 0.05, 0.05, 0.05, 0.02);
			ModNetworking.sendHearthstoneChannel(player, nextTick, CHANNEL_TICKS);

			if (nextTick >= CHANNEL_TICKS) {
				it.remove();
				ModNetworking.sendHearthstoneChannel(player, 0, CHANNEL_TICKS);
				completeTeleport(server, player, st);
			} else {
				entry.setValue(st.advance());
			}
		}
	}

	@Nullable
	public static BlockPos findSafeTeleportPos(ServerLevel level, BlockPos anchorPos) {
		BlockPos above = anchorPos.above();
		if (isSafeStandingSpot(level, above, false)) {
			return above;
		}
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				if (dx == 0 && dz == 0) continue;
				BlockPos candidate = anchorPos.offset(dx, 1, dz);
				if (isSafeStandingSpot(level, candidate, true)) {
					return candidate;
				}
				BlockPos lower = anchorPos.offset(dx, 0, dz);
				if (isSafeStandingSpot(level, lower, true)) {
					return lower;
				}
			}
		}
		return null;
	}

	private static boolean isSafeStandingSpot(ServerLevel level, BlockPos feetPos, boolean requireFloor) {
		if (!level.isInWorldBounds(feetPos) || !level.isInWorldBounds(feetPos.above())) {
			return false;
		}
		if (requireFloor && !level.getBlockState(feetPos.below()).blocksMotion()) {
			return false;
		}
		if (level.getFluidState(feetPos.below()).is(FluidTags.LAVA)
			|| level.getFluidState(feetPos).is(FluidTags.LAVA)
			|| level.getFluidState(feetPos.above()).is(FluidTags.LAVA)) {
			return false;
		}
		return !level.getBlockState(feetPos).blocksMotion()
			&& !level.getBlockState(feetPos.above()).blocksMotion();
	}

	private static void completeTeleport(MinecraftServer server, ServerPlayer player, ChannelState st) {
		ServerLevel targetLevel = server.getLevel(st.target().dimension());
		BlockPos targetPos = st.target().pos();
		if (targetLevel == null
			|| !targetLevel.getBlockState(targetPos).is(ModBlocks.HEARTHSTONE_ANCHOR)
			|| !(targetLevel.getBlockEntity(targetPos) instanceof HearthstoneAnchorBlockEntity be)
			|| !st.channel().equals(be.getChannel())) {
			HearthstoneNetworkData.get(server).removeAnchor(st.target());
			player.displayClientMessage(Component.translatable("message.embercraft.hearthstone_missing"), true);
			return;
		}
		BlockPos safeFeet = findSafeTeleportPos(targetLevel, targetPos);
		if (safeFeet == null) {
			player.displayClientMessage(Component.translatable("message.embercraft.hearthstone_cancelled"), true);
			return;
		}
		// Consume 1 un-named Ember Crystal only upon successful completion
		if (!player.getAbilities().instabuild) {
			ItemStack held = player.getItemInHand(st.hand());
			if (held.is(ModItems.EMBER_CRYSTAL) && !held.has(DataComponents.CUSTOM_NAME)) {
				held.shrink(1);
			} else {
				int foundSlot = -1;
				for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
					ItemStack invStack = player.getInventory().getItem(i);
					if (invStack.is(ModItems.EMBER_CRYSTAL) && !invStack.has(DataComponents.CUSTOM_NAME)) {
						foundSlot = i;
						break;
					}
				}
				if (foundSlot < 0) {
					player.displayClientMessage(Component.translatable("message.embercraft.hearthstone_needs_crystal"), true);
					return;
				}
				player.getInventory().getItem(foundSlot).shrink(1);
			}
		}
		double tx = safeFeet.getX() + 0.5;
		double ty = safeFeet.getY() + 0.05;
		double tz = safeFeet.getZ() + 0.5;
		player.stopRiding();
		player.serverLevel().playSound(null, player.blockPosition(), ModSounds.HEARTHSTONE_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
		player.serverLevel().sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 1.0, player.getZ(), 24, 0.5, 0.8, 0.5, 0.1);
		player.teleportTo(targetLevel, tx, ty, tz, player.getYRot(), player.getXRot());
		player.fallDistance = 0.0F;
		targetLevel.playSound(null, safeFeet, ModSounds.HEARTHSTONE_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.1F);
		targetLevel.sendParticles(ParticleTypes.END_ROD, tx, ty + 0.8, tz, 24, 0.5, 0.8, 0.5, 0.08);
		ModCriteria.trigger(player, ModCriteria.EVENT_HEARTHSTONE_TP);
	}
}
