package com.embercraft.event;

import com.embercraft.block.ModBlocks;
import com.embercraft.entity.ModEntities;
import com.embercraft.entity.PhoenixEntity;
import com.embercraft.mechanics.FireMechanics;
import com.embercraft.sound.ModSounds;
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
			LAST_HINT_TICK.entrySet().removeIf(e -> (gameTime - e.getValue()) > 200L);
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

			if (FireMechanics.isSurfaceLavaValid(isOverworld, canSeeSky, pos.getY(), seaLevel)) {
				LAST_HINT_TICK.remove(eggEntity.getUUID());
				summonPhoenix(level, eggEntity, pos);
			} else {
				long last = LAST_HINT_TICK.getOrDefault(eggEntity.getUUID(), -100L);
				if (gameTime - last >= 60L) {
					LAST_HINT_TICK.put(eggEntity.getUUID(), gameTime);
					level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.7F, 0.65F);
					level.sendParticles(ParticleTypes.SMOKE, eggEntity.getX(), eggEntity.getY() + 0.4, eggEntity.getZ(), 6, 0.25, 0.2, 0.25, 0.02);
					Player hintTarget = eggEntity.getOwner() instanceof Player owner && owner.isAlive()
						? owner
						: level.getNearestPlayer(eggEntity, 12.0);
					if (hintTarget != null) {
						hintTarget.displayClientMessage(Component.translatable("message.embercraft.phoenix_egg_needs_surface_lava"), true);
					}
				}
			}
		}
	}

	public static PhoenixEntity summonPhoenix(ServerLevel level, ItemEntity eggEntity, BlockPos lavaPos) {
		ItemStack stack = eggEntity.getItem();
		stack.shrink(1);
		if (stack.isEmpty()) {
			eggEntity.discard();
		} else {
			eggEntity.setItem(stack);
		}

		PhoenixEntity phoenix = ModEntities.PHOENIX.create(level);
		if (phoenix != null) {
			double sx = lavaPos.getX() + 0.5;
			double sy = lavaPos.getY() + 3.0;
			double sz = lavaPos.getZ() + 0.5;
			phoenix.moveTo(sx, sy, sz, level.random.nextFloat() * 360.0F, 0.0F);
			level.addFreshEntity(phoenix);

			level.playSound(null, lavaPos, ModSounds.PHOENIX_REBIRTH_BURST, SoundSource.HOSTILE, 1.8F, 0.95F);
			level.playSound(null, lavaPos, ModSounds.PHOENIX_SCREECH, SoundSource.HOSTILE, 1.6F, 1.0F);

			for (int y = 0; y < 12; y++) {
				level.sendParticles(ParticleTypes.FLAME, sx, lavaPos.getY() + y * 0.6, sz, 14, 0.6, 0.2, 0.6, 0.08);
			}
			level.sendParticles(ParticleTypes.END_ROD, sx, sy + 1.0, sz, 40, 1.5, 1.2, 1.5, 0.12);
			level.sendParticles(ParticleTypes.LAVA, sx, lavaPos.getY() + 1.0, sz, 30, 0.9, 0.5, 0.9, 0.1);
		}
		return phoenix;
	}
}
