package com.embercraft.event;

import com.embercraft.block.EmberBrazierBlock;
import com.embercraft.block.MagmaVentBlock;
import com.embercraft.block.ModBlocks;
import com.embercraft.item.ModItems;
import com.embercraft.sound.ModSounds;
import net.fabricmc.fabric.api.entity.event.v1.EntityElytraEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Handles Phoenix Mantle thermal updrafts (lava, lit brazier, campfire, blazing block, active magma vent)
 * and sneak-brake safe landing (negates fall damage).
 */
public final class PhoenixMantleHandler {
	private static final Set<UUID> SAFE_LANDING_GRACE = new HashSet<>();

	private PhoenixMantleHandler() {
	}

	public static void register() {
		EntityElytraEvents.CUSTOM.register((entity, tickElytra) -> {
			ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
			if (!chest.is(ModItems.PHOENIX_MANTLE)) {
				return false;
			}
			return chest.getDamageValue() < chest.getMaxDamage() - 1;
		});

		ServerTickEvents.END_SERVER_TICK.register(PhoenixMantleHandler::tickPlayers);

		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
			if (entity instanceof ServerPlayer player && source.is(DamageTypeTags.IS_FALL)) {
				ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
				if (chest.is(ModItems.PHOENIX_MANTLE) && (player.isShiftKeyDown() || SAFE_LANDING_GRACE.remove(player.getUUID()))) {
					player.serverLevel().playSound(null, player.blockPosition(), ModSounds.PHOENIX_MANTLE_LAND, SoundSource.PLAYERS, 0.8F, 1.0F);
					player.serverLevel().sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 0.2, player.getZ(), 16, 0.6, 0.15, 0.6, 0.05);
					return false;
				}
			}
			return true;
		});
	}

	public static boolean isThermalHeatBlock(BlockState st) {
		if (st.is(Blocks.LAVA) || st.is(ModBlocks.BLAZING_BLOCK)) {
			return true;
		}
		if (st.is(ModBlocks.EMBER_BRAZIER) && st.getValue(EmberBrazierBlock.LIT)) {
			return true;
		}
		if ((st.is(Blocks.CAMPFIRE) || st.is(Blocks.SOUL_CAMPFIRE)) && st.getValue(CampfireBlock.LIT)) {
			return true;
		}
		return st.is(ModBlocks.MAGMA_VENT) && st.getValue(MagmaVentBlock.ACTIVE);
	}

	public static boolean hasThermalBelow(ServerLevel level, BlockPos pos) {
		for (int dy = 1; dy <= 16; dy++) {
			BlockPos check = pos.below(dy);
			if (isThermalHeatBlock(level.getBlockState(check))) {
				return true;
			}
			if (level.getBlockState(check).isSolidRender(level, check)) {
				return false;
			}
		}
		return false;
	}

	private static void tickPlayers(MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
			if (!chest.is(ModItems.PHOENIX_MANTLE)) {
				SAFE_LANDING_GRACE.remove(player.getUUID());
				continue;
			}
			if (player.isFallFlying()) {
				ServerLevel level = player.serverLevel();
				if (player.isShiftKeyDown()) {
					// Sneak mid-flight: gentle hover-brake descent & safe landing flag
					Vec3 vel = player.getDeltaMovement();
					player.setDeltaMovement(vel.x * 0.85, Math.max(vel.y, -0.22), vel.z * 0.85);
					player.fallDistance = 0.0F;
					player.hurtMarked = true;
					SAFE_LANDING_GRACE.add(player.getUUID());
				}
				// Thermal updraft disabled in rain or water
				if (!player.isInWaterRainOrBubble() && hasThermalBelow(level, player.blockPosition())) {
					Vec3 vel = player.getDeltaMovement();
					player.setDeltaMovement(vel.x, Math.min(0.65, vel.y + 0.09), vel.z);
					player.hurtMarked = true;
					level.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY(), player.getZ(), 2, 0.35, 0.1, 0.35, 0.03);
					if (player.tickCount % 18 == 0) {
						level.playSound(null, player.blockPosition(), ModSounds.PHOENIX_MANTLE_UPDRAFT, SoundSource.PLAYERS, 0.7F, 1.0F);
					}
				}
			} else if (player.onGround()) {
				SAFE_LANDING_GRACE.remove(player.getUUID());
			}
		}
	}
}
