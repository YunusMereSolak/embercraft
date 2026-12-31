package com.embercraft.event;

import com.embercraft.block.ModBlocks;
import com.embercraft.entity.ModEntities;
import com.embercraft.entity.PhoenixEntity;
import com.embercraft.mechanics.FireMechanics;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Watches dropped Phoenix Egg items entering lava.
 * If in Overworld surface lava under the open sky, awakens the Phoenix Final Boss.
 * Multiplayer-safe per-egg hint cooldown prevents spamming nearby players.
 */
public final class PhoenixEggSummonHandler {
	private static final Map<UUID, Long> LAST_HINT_TICK = new HashMap<>();

	private PhoenixEggSummonHandler() {
	}

	public static void register() {
		ServerTickEvents.END_WORLD_TICK.register(PhoenixEggSummonHandler::onWorldTick);
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> LAST_HINT_TICK.clear());
	}

	private static void onWorldTick(ServerLevel level) {
		long gameTime = level.getGameTime();
		if (gameTime % 5 != 0) {
			return;
		}
		if (gameTime % 200 == 0 && !LAST_HINT_TICK.isEmpty()) {
			LAST_HINT_TICK.entrySet().removeIf(e -> gameTime < e.getValue() || (gameTime - e.getValue()) > 200L);
		}

		List<? extends ItemEntity> eggs = level.getEntities(
			EntityType.ITEM,
			item -> item.isAlive() && item.getItem().is(ModBlocks.PHOENIX_EGG.asItem())
		);
		for (ItemEntity eggEntity : eggs) {
			BlockPos pos = eggEntity.blockPosition();
			FluidState fluid = level.getFluidState(pos);
			boolean inLava = eggEntity.isInLava() || fluid.is(FluidTags.LAVA);
			if (!inLava) {
				continue;
			}

			boolean isOverworld = level.dimension() == Level.OVERWORLD;
			boolean canSeeSky = level.canSeeSky(pos.above()) || level.canSeeSky(pos.above(2));
			int seaLevel = level.getSeaLevel();

			if (!FireMechanics.isSurfaceLavaValid(isOverworld, canSeeSky, pos.getY(), seaLevel)) {
				emitHint(level, eggEntity, pos, gameTime, "message.embercraft.phoenix_egg_needs_surface_lava");
				continue;
			}

			BlockPos poolOrigin = findValidTwoByTwoLavaOrigin(level, pos);
			if (poolOrigin == null) {
				emitHint(level, eggEntity, pos, gameTime, "message.embercraft.phoenix_egg_needs_2x2_lava");
				continue;
			}

			LAST_HINT_TICK.remove(eggEntity.getUUID());
			summonPhoenix(level, eggEntity, poolOrigin);
		}
	}

	private static void emitHint(ServerLevel level, ItemEntity eggEntity, BlockPos pos, long gameTime, String translationKey) {
		long last = LAST_HINT_TICK.getOrDefault(eggEntity.getUUID(), -100L);
		if (gameTime < last || (gameTime - last) >= 60L) {
			LAST_HINT_TICK.put(eggEntity.getUUID(), gameTime);
			level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.7F, 0.65F);
			level.sendParticles(ParticleTypes.SMOKE, eggEntity.getX(), eggEntity.getY() + 0.4, eggEntity.getZ(), 6, 0.25, 0.2, 0.25, 0.02);
			Player hintTarget = eggEntity.getOwner() instanceof Player owner && owner.isAlive()
				? owner
				: level.getNearestPlayer(eggEntity, 12.0);
			if (hintTarget != null) {
				hintTarget.displayClientMessage(Component.translatable(translationKey), true);
			}
		}
	}

	@Nullable
	public static BlockPos findValidTwoByTwoLavaOrigin(ServerLevel level, BlockPos pos) {
		BlockPos fallback = null;
		for (int ox = -1; ox <= 0; ox++) {
			for (int oz = -1; oz <= 0; oz++) {
				BlockPos origin = pos.offset(ox, 0, oz);
				if (!isTwoByTwoLava(level, origin)) {
					continue;
				}
				if (hasClearEmergenceColumn(level, origin)) {
					return origin;
				}
				if (fallback == null) {
					fallback = origin;
				}
			}
		}
		return fallback;
	}

	private static boolean isTwoByTwoLava(ServerLevel level, BlockPos origin) {
		for (int dx = 0; dx <= 1; dx++) {
			for (int dz = 0; dz <= 1; dz++) {
				BlockPos check = origin.offset(dx, 0, dz);
				if (!level.isLoaded(check) || !level.getFluidState(check).is(FluidTags.LAVA)) {
					return false;
				}
			}
		}
		return true;
	}

	private static boolean hasClearEmergenceColumn(ServerLevel level, BlockPos origin) {
		for (int dx = 0; dx <= 1; dx++) {
			for (int dz = 0; dz <= 1; dz++) {
				for (int dy = 1; dy <= 3; dy++) {
					if (level.getBlockState(origin.offset(dx, dy, dz)).blocksMotion()) {
						return false;
					}
				}
			}
		}
		return true;
	}

	public static PhoenixEntity summonPhoenix(ServerLevel level, ItemEntity eggEntity, BlockPos lavaPos) {
		PhoenixEntity phoenix = ModEntities.PHOENIX.create(level);
		if (phoenix == null) {
			return null;
		}
		BlockPos poolOrigin = findValidTwoByTwoLavaOrigin(level, lavaPos);
		double sx = poolOrigin != null ? poolOrigin.getX() + 1.0 : lavaPos.getX() + 0.5;
		double sy = lavaPos.getY() + 0.85;
		double sz = poolOrigin != null ? poolOrigin.getZ() + 1.0 : lavaPos.getZ() + 0.5;

		Player nearest = level.getNearestPlayer(sx, sy, sz, 24.0, false);
		if (nearest != null) {
			double dx = nearest.getX() - sx;
			double dz = nearest.getZ() - sz;
			float yaw = (float) (Math.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
			phoenix.setYRot(yaw);
			phoenix.yBodyRot = yaw;
			phoenix.yHeadRot = yaw;
		}
		phoenix.startLavaEmergence(sx, sy, sz);
		if (!level.addFreshEntity(phoenix)) {
			return null;
		}

		ItemStack stack = eggEntity.getItem();
		stack.shrink(1);
		if (stack.isEmpty()) {
			eggEntity.discard();
		} else {
			eggEntity.setItem(stack);
		}

		level.playSound(null, lavaPos, SoundEvents.BUCKET_EMPTY_LAVA, SoundSource.HOSTILE, 1.4F, 0.75F);
		level.playSound(null, lavaPos, SoundEvents.LAVA_EXTINGUISH, SoundSource.HOSTILE, 1.0F, 0.85F);
		level.sendParticles(ParticleTypes.LAVA, sx, sy + 0.2, sz, 28, 0.9, 0.35, 0.9, 0.1);
		level.sendParticles(ParticleTypes.FLAME, sx, sy + 0.3, sz, 24, 0.8, 0.3, 0.8, 0.06);
		return phoenix;
	}
}
