package com.embercraft.block;

import com.embercraft.mechanics.FireMechanics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.List;

public class EmberBrazierBlockEntity extends BlockEntity {
	private int tickCounter;

	public EmberBrazierBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.EMBER_BRAZIER, pos, state);
	}

	public static void serverTick(Level level, BlockPos pos, BlockState state, EmberBrazierBlockEntity be) {
		if (level.isClientSide || !state.getValue(EmberBrazierBlock.LIT)) {
			return;
		}
		be.tickCounter++;

		// Accelerate adjacent furnaces every 3 ticks (~33% faster smelting) without mixins or reflection
		if (be.tickCounter % 3 == 0) {
			boostNearbyFurnaces(level, pos);
		}

		// Passive warmth aura every second (20 ticks): thaw players & melt nearby snow layers
		if (be.tickCounter % 20 == 0 && level instanceof ServerLevel serverLevel) {
			applyWarmthAura(serverLevel, pos);
		}
	}

	private static void boostNearbyFurnaces(Level level, BlockPos pos) {
		for (Direction dir : Direction.values()) {
			BlockPos adjPos = pos.relative(dir);
			if (!level.isLoaded(adjPos)) {
				continue;
			}
			BlockEntity adjBe = level.getBlockEntity(adjPos);
			if (adjBe instanceof AbstractFurnaceBlockEntity furnace) {
				BlockState adjState = level.getBlockState(adjPos);
				if (isActivelySmelting(adjState, furnace)) {
					AbstractFurnaceBlockEntity.serverTick(level, adjPos, adjState, furnace);
				}
			}
		}
		// Also check diagonal horizontal neighbors 1 block out
		for (int dx = -1; dx <= 1; dx += 2) {
			for (int dz = -1; dz <= 1; dz += 2) {
				BlockPos diagPos = pos.offset(dx, 0, dz);
				if (!level.isLoaded(diagPos)) {
					continue;
				}
				BlockEntity diagBe = level.getBlockEntity(diagPos);
				if (diagBe instanceof AbstractFurnaceBlockEntity furnace) {
					BlockState diagState = level.getBlockState(diagPos);
					if (isActivelySmelting(diagState, furnace)) {
						AbstractFurnaceBlockEntity.serverTick(level, diagPos, diagState, furnace);
					}
				}
			}
		}
	}

	private static boolean isActivelySmelting(BlockState state, AbstractFurnaceBlockEntity furnace) {
		if (!state.hasProperty(AbstractFurnaceBlock.LIT)
			|| !state.getValue(AbstractFurnaceBlock.LIT)
			|| furnace.getItem(0).isEmpty()) {
			return false;
		}
		var out = furnace.getItem(2);
		return out.isEmpty() || out.getCount() < out.getMaxStackSize();
	}

	private static void applyWarmthAura(ServerLevel level, BlockPos pos) {
		double radius = FireMechanics.BRAZIER_AURA_RADIUS;
		AABB auraBox = new AABB(
			pos.getX() - radius, pos.getY() - 2.0, pos.getZ() - radius,
			pos.getX() + 1.0 + radius, pos.getY() + 4.0, pos.getZ() + 1.0 + radius
		);
		List<Player> players = level.getEntitiesOfClass(Player.class, auraBox, p -> p.isAlive() && !p.isSpectator());
		for (Player player : players) {
			if (player.getTicksFrozen() > 0) {
				player.setTicksFrozen(0);
			}
		}

		// Gently melt one random nearby snow layer per second within 4 blocks
		for (int attempt = 0; attempt < 4; attempt++) {
			int dx = level.random.nextInt(9) - 4;
			int dz = level.random.nextInt(9) - 4;
			int dy = level.random.nextInt(3) - 1;
			BlockPos target = pos.offset(dx, dy, dz);
			if (!level.isLoaded(target)) {
				continue;
			}
			BlockState targetState = level.getBlockState(target);
			if (targetState.is(Blocks.SNOW)) {
				level.setBlock(target, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
				level.sendParticles(
					ParticleTypes.SMOKE,
					target.getX() + 0.5,
					target.getY() + 0.15,
					target.getZ() + 0.5,
					2,
					0.15,
					0.05,
					0.15,
					0.01
				);
				break;
			}
		}
	}
}
