package com.embercraft.event;

import com.embercraft.mechanics.CombatSafety;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class EmberGauntletTrailHandler {
	private static final Map<UUID, DashState> ACTIVE_DASHES = new HashMap<>();
	private static final List<TrailNode> TRAIL_NODES = new ArrayList<>();

	private EmberGauntletTrailHandler() {
	}

	private static final int MAX_TRAIL_NODES = 256;

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(EmberGauntletTrailHandler::onServerTick);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> ACTIVE_DASHES.remove(handler.player.getUUID()));
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			ACTIVE_DASHES.clear();
			TRAIL_NODES.clear();
		});
	}

	public static void startDash(Player player) {
		ACTIVE_DASHES.put(player.getUUID(), new DashState(player.level().dimension(), player.position(), FireMechanics.GAUNTLET_TRAIL_TICKS));
	}

	private static void onServerTick(MinecraftServer server) {
		// 1. Update active player dashes (spawn trail nodes + dash collision knockback)
		if (!ACTIVE_DASHES.isEmpty()) {
			Iterator<Map.Entry<UUID, DashState>> it = ACTIVE_DASHES.entrySet().iterator();
			while (it.hasNext()) {
				Map.Entry<UUID, DashState> entry = it.next();
				ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
				DashState state = entry.getValue();
				if (player == null || !player.isAlive() || player.isSpectator()
					|| !player.serverLevel().dimension().equals(state.dimension) || state.ticksLeft <= 0) {
					it.remove();
					continue;
				}
				ServerLevel level = player.serverLevel();
				Vec3 pos = player.position();
				if (pos.distanceToSqr(state.lastPos) > 100.0) {
					it.remove();
					continue;
				}
				state.lastPos = pos;
				state.ticksLeft--;
				level.sendParticles(ParticleTypes.FLAME, pos.x, pos.y + 0.3, pos.z, 4, 0.2, 0.15, 0.2, 0.03);
				if (state.ticksLeft % 2 == 0) {
					if (TRAIL_NODES.size() >= MAX_TRAIL_NODES) {
						TRAIL_NODES.remove(0);
					}
					TRAIL_NODES.add(new TrailNode(level.dimension(), player.getUUID(), pos, FireMechanics.GAUNTLET_TRAIL_NODE_LIFETIME_TICKS));
				}

				// Dash body collision
				List<LivingEntity> victims = level.getEntitiesOfClass(
					LivingEntity.class,
					player.getBoundingBox().inflate(1.2),
					e -> CombatSafety.canHarmTarget(player, e) && !state.hitIds.contains(e.getUUID())
				);
				for (LivingEntity victim : victims) {
					state.hitIds.add(victim.getUUID());
					victim.igniteForSeconds(4.0F);
					victim.hurt(level.damageSources().playerAttack(player), FireMechanics.GAUNTLET_DASH_IMPACT_DAMAGE);
					Vec3 push = FireMechanics.computeRadialKnockback(pos, victim.position(), 0.9);
					victim.push(push.x, 0.35, push.z);
					victim.hurtMarked = true;
				}
			}
		}

		// 2. Tick blazing ground trail nodes
		if (!TRAIL_NODES.isEmpty()) {
			Iterator<TrailNode> it = TRAIL_NODES.iterator();
			while (it.hasNext()) {
				TrailNode node = it.next();
				node.ticksLeft--;
				if (node.ticksLeft <= 0) {
					it.remove();
					continue;
				}
				ServerLevel level = server.getLevel(node.dimension);
				if (level == null) {
					it.remove();
					continue;
				}
				if (!level.isLoaded(BlockPos.containing(node.pos))) {
					continue;
				}
				if (node.ticksLeft % 4 == 0) {
					level.sendParticles(ParticleTypes.FLAME, node.pos.x, node.pos.y + 0.15, node.pos.z, 2, 0.25, 0.05, 0.25, 0.01);
				}
				if (node.ticksLeft % 10 == 0) {
					LivingEntity owner = server.getPlayerList().getPlayer(node.ownerUuid);
					if (owner == null && level.getEntity(node.ownerUuid) instanceof LivingEntity livingOwner) {
						owner = livingOwner;
					}
					LivingEntity resolvedOwner = owner;
					AABB area = new AABB(node.pos.x - 0.9, node.pos.y - 0.4, node.pos.z - 0.9, node.pos.x + 0.9, node.pos.y + 1.5, node.pos.z + 0.9);
					List<LivingEntity> stepped = level.getEntitiesOfClass(
						LivingEntity.class,
						area,
						e -> CombatSafety.canHarmOwnedTarget(level, node.ownerUuid, resolvedOwner, e)
					);
					for (LivingEntity entity : stepped) {
						entity.igniteForSeconds(2.5F);
						entity.hurt(level.damageSources().onFire(), FireMechanics.GAUNTLET_TRAIL_DAMAGE);
					}
				}
			}
		}
	}

	private static final class DashState {
		final ResourceKey<Level> dimension;
		Vec3 lastPos;
		int ticksLeft;
		final Set<UUID> hitIds = new HashSet<>();

		DashState(ResourceKey<Level> dimension, Vec3 startPos, int ticksLeft) {
			this.dimension = dimension;
			this.lastPos = startPos;
			this.ticksLeft = ticksLeft;
		}
	}

	private static final class TrailNode {
		final ResourceKey<Level> dimension;
		final UUID ownerUuid;
		final Vec3 pos;
		int ticksLeft;

		TrailNode(ResourceKey<Level> dimension, UUID ownerUuid, Vec3 pos, int ticksLeft) {
			this.dimension = dimension;
			this.ownerUuid = ownerUuid;
			this.pos = pos;
			this.ticksLeft = ticksLeft;
		}
	}
}
