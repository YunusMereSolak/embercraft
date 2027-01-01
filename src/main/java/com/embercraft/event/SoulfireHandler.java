package com.embercraft.event;

import com.embercraft.mechanics.CombatSafety;
import com.embercraft.registry.ModDataComponents;
import com.embercraft.sound.ModSounds;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Handles Soulfire-infused weapon status (Soul Burn: 1.5F attributed indirectMagic dmg every 15 ticks
 * for 60 ticks, bypasses Nether fire immunity, persists through water, never stalls on continuous hits)
 * and Piglin deterrence.
 */
public final class SoulfireHandler {
	private static final int DURATION_TICKS = 60;
	private static final int DAMAGE_INTERVAL_TICKS = 15;
	private static final Map<UUID, SoulBurnState> BURNING = new HashMap<>();

	private record SoulBurnState(int remainingTicks, int ticksUntilDamage, UUID attackerId) {
	}

	private SoulfireHandler() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(SoulfireHandler::tick);
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> BURNING.clear());
	}

	public static boolean isSoulfireInfused(ItemStack stack) {
		return Boolean.TRUE.equals(stack.get(ModDataComponents.SOULFIRE_INFUSED));
	}

	public static void applySoulBurn(ServerLevel level, LivingEntity target, LivingEntity attacker) {
		if (!CombatSafety.isValidMobTarget(target)) {
			return;
		}
		if (attacker instanceof ServerPlayer sp && !CombatSafety.canHarmTarget(sp, target)) {
			return;
		}
		UUID attackerUuid = attacker != null ? attacker.getUUID() : null;
		SoulBurnState existing = BURNING.get(target.getUUID());
		// Preserve existing damage countdown on refresh so rapid melee swings never starve Soul Burn ticks!
		int countdown = existing != null ? existing.ticksUntilDamage() : 10;
		BURNING.put(target.getUUID(), new SoulBurnState(DURATION_TICKS, countdown, attackerUuid));
		level.playSound(null, target.blockPosition(), ModSounds.SOULFIRE_BURN, SoundSource.PLAYERS, 0.85F, 1.0F);
		level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(), 10, 0.3, 0.4, 0.3, 0.04);
	}

	public static boolean isSoulBurning(UUID entityId) {
		return BURNING.containsKey(entityId);
	}

	public static void tickBurnForServer(MinecraftServer server) {
		if (BURNING.isEmpty()) {
			return;
		}
		Iterator<Map.Entry<UUID, SoulBurnState>> it = BURNING.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<UUID, SoulBurnState> entry = it.next();
			LivingEntity target = findLiving(server, entry.getKey());
			if (target == null || !target.isAlive() || !(target.level() instanceof ServerLevel sl)) {
				it.remove();
				continue;
			}
			SoulBurnState st = entry.getValue();
			int rem = st.remainingTicks() - 1;
			int nextDmg = st.ticksUntilDamage() - 1;
			if (nextDmg <= 0) {
				nextDmg = DAMAGE_INTERVAL_TICKS;
				LivingEntity attacker = st.attackerId() != null ? findLiving(server, st.attackerId()) : null;
				if (attacker instanceof Player p) {
					target.setLastHurtByPlayer(p);
				}
				DamageSource dmgSource = attacker != null
					? sl.damageSources().indirectMagic(attacker, attacker)
					: sl.damageSources().magic();
				target.hurt(dmgSource, 1.5F);
				sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(), 4, 0.25, 0.3, 0.25, 0.02);
			}
			if (rem <= 0) {
				it.remove();
			} else {
				entry.setValue(new SoulBurnState(rem, nextDmg, st.attackerId()));
			}
		}
	}

	private static void tick(MinecraftServer server) {
		tickBurnForServer(server);

		// Gently deter nearby unprovoked adult Piglins when holding a Soulfire-infused weapon
		if (server.getTickCount() % 20 == 0) {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				if (isSoulfireInfused(player.getMainHandItem()) || isSoulfireInfused(player.getOffhandItem())) {
					List<Piglin> piglins = player.serverLevel().getEntitiesOfClass(Piglin.class, player.getBoundingBox().inflate(8.0));
					for (Piglin piglin : piglins) {
						if (piglin.getTarget() == null && !piglin.isBaby()) {
							Vec3 away = piglin.position().subtract(player.position());
							if (away.lengthSqr() > 0.01) {
								Vec3 push = away.normalize().scale(0.18);
								piglin.push(push.x, 0.0, push.z);
								piglin.hurtMarked = true;
							}
						}
					}
				}
			}
		}
	}

	private static LivingEntity findLiving(MinecraftServer server, UUID id) {
		Player player = server.getPlayerList().getPlayer(id);
		if (player != null) {
			return player;
		}
		for (ServerLevel sl : server.getAllLevels()) {
			var e = sl.getEntity(id);
			if (e instanceof LivingEntity le) {
				return le;
			}
		}
		return null;
	}
}
