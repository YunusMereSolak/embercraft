package com.embercraft.event;

import com.embercraft.block.ModBlocks;
import com.embercraft.entity.ModEntities;
import com.embercraft.entity.PhoenixEntity;
import com.embercraft.mechanics.FireMechanics;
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

import java.util.List;

/**
 * Watches dropped Phoenix Egg items entering lava.
 * If the lava is on the Overworld surface (open sky, near/above sea level),
 * awakens the Phoenix Final Boss. Otherwise preserves the egg and hints the player.
 */
public final class PhoenixEggSummonHandler {
	private PhoenixEggSummonHandler() {
	}

	public static void register() {
		ServerTickEvents.END_WORLD_TICK.register(PhoenixEggSummonHandler::onWorldTick);
	}

	private static void onWorldTick(ServerLevel level) {
		if (level.getGameTime() % 5 != 0) {
			return;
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
				summonPhoenix(level, eggEntity, pos);
			} else if (eggEntity.tickCount % 40 == 0) {
				// Reject underground/Nether lava without destroying the egg!
				level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.7F, 0.65F);
				level.sendParticles(ParticleTypes.SMOKE, eggEntity.getX(), eggEntity.getY() + 0.4, eggEntity.getZ(), 6, 0.25, 0.2, 0.25, 0.02);
				Player nearest = level.getNearestPlayer(eggEntity, 16.0);
				if (nearest != null) {
					nearest.displayClientMessage(Component.translatable("message.embercraft.phoenix_egg_needs_surface_lava"), true);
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
			double sy = lavaPos.getY() + 2.5;
			double sz = lavaPos.getZ() + 0.5;
			phoenix.moveTo(sx, sy, sz, level.random.nextFloat() * 360.0F, 0.0F);
			level.addFreshEntity(phoenix);

			level.playSound(null, lavaPos, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 1.8F, 0.9F);
			level.playSound(null, lavaPos, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 1.6F, 0.85F);
			level.playSound(null, lavaPos, SoundEvents.TOTEM_USE, SoundSource.HOSTILE, 1.2F, 0.8F);

			for (int y = 0; y < 12; y++) {
				level.sendParticles(ParticleTypes.FLAME, sx, lavaPos.getY() + y * 0.6, sz, 14, 0.6, 0.2, 0.6, 0.08);
			}
			level.sendParticles(ParticleTypes.END_ROD, sx, sy + 1.0, sz, 40, 1.5, 1.2, 1.5, 0.12);
			level.sendParticles(ParticleTypes.LAVA, sx, lavaPos.getY() + 1.0, sz, 30, 0.9, 0.5, 0.9, 0.1);
		}
		return phoenix;
	}
}
