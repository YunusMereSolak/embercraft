package com.embercraft.block;

import com.embercraft.event.EmberArmorHandler;
import com.embercraft.mechanics.CombatSafety;
import com.embercraft.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * Magma Vent trap & thermal elevator block found in Ashen Sanctums.
 * Erupts vertically when powered by redstone or periodically over lava/Blazing Block.
 */
public class MagmaVentBlock extends Block {
	public static final BooleanProperty ACTIVE = BooleanProperty.create("active");
	public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
	public static final int ERUPT_HEIGHT = 5;

	public MagmaVentBlock(Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(ACTIVE, false).setValue(POWERED, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(ACTIVE, POWERED);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		boolean powered = context.getLevel().hasNeighborSignal(context.getClickedPos());
		return this.defaultBlockState().setValue(POWERED, powered).setValue(ACTIVE, powered);
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		super.onPlace(state, level, pos, oldState, movedByPiston);
		if (!level.isClientSide && !oldState.is(state.getBlock())) {
			if (state.getValue(POWERED)) {
				level.scheduleTick(pos, this, 1);
			} else if (hasHeatSourceBelow(level, pos)) {
				level.scheduleTick(pos, this, 40);
			}
		}
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos neighborPos, boolean movedByPiston) {
		if (!level.isClientSide) {
			boolean powered = level.hasNeighborSignal(pos);
			if (powered != state.getValue(POWERED)) {
				level.setBlock(pos, state.setValue(POWERED, powered).setValue(ACTIVE, powered), Block.UPDATE_ALL);
				if (powered && level instanceof ServerLevel sl) {
					erupt(sl, pos);
					level.scheduleTick(pos, this, 10);
				} else if (!powered && hasHeatSourceBelow(level, pos)) {
					level.scheduleTick(pos, this, 40);
				}
			} else if (!powered && hasHeatSourceBelow(level, pos) && !level.getBlockTicks().hasScheduledTick(pos, this)) {
				level.scheduleTick(pos, this, 40);
			}
		}
	}

	@Override
	protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (!state.getValue(POWERED) && hasHeatSourceBelow(level, pos) && !level.getBlockTicks().hasScheduledTick(pos, this)) {
			level.scheduleTick(pos, this, 10);
		}
	}

	private static boolean hasHeatSourceBelow(Level level, BlockPos pos) {
		BlockState below = level.getBlockState(pos.below());
		return below.is(Blocks.LAVA) || below.is(Blocks.MAGMA_BLOCK)
			|| below.is(ModBlocks.BLAZING_BLOCK)
			|| (below.is(ModBlocks.EMBER_BRAZIER) && below.getValue(EmberBrazierBlock.LIT));
	}

	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (state.getValue(POWERED)) {
			erupt(level, pos);
			level.scheduleTick(pos, this, 10);
			return;
		}
		if (hasHeatSourceBelow(level, pos)) {
			boolean nextActive = !state.getValue(ACTIVE);
			level.setBlock(pos, state.setValue(ACTIVE, nextActive), Block.UPDATE_ALL);
			if (nextActive) {
				erupt(level, pos);
				level.scheduleTick(pos, this, 30);
			} else {
				level.playSound(null, pos, ModSounds.MAGMA_VENT_HISS, SoundSource.BLOCKS, 0.55F, 0.9F + random.nextFloat() * 0.2F);
				level.scheduleTick(pos, this, 60);
			}
		} else if (state.getValue(ACTIVE)) {
			level.setBlock(pos, state.setValue(ACTIVE, false), Block.UPDATE_ALL);
		}
	}

	public static void erupt(ServerLevel level, BlockPos pos) {
		level.playSound(null, pos, ModSounds.MAGMA_VENT_ERUPT, SoundSource.BLOCKS, 0.9F, 0.95F + level.random.nextFloat() * 0.15F);
		int maxHeight = 0;
		for (int dy = 1; dy <= ERUPT_HEIGHT; dy++) {
			if (level.getBlockState(pos.above(dy)).blocksMotion()) {
				break;
			}
			maxHeight = dy;
		}
		if (maxHeight == 0) {
			return;
		}
		double cx = pos.getX() + 0.5;
		double cz = pos.getZ() + 0.5;
		for (int dy = 1; dy <= maxHeight; dy++) {
			level.sendParticles(ParticleTypes.FLAME, cx, pos.getY() + dy * 0.9, cz, 3, 0.22, 0.15, 0.22, 0.05);
			level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, cx, pos.getY() + dy * 0.9, cz, 1, 0.18, 0.15, 0.18, 0.03);
		}
		AABB column = new AABB(pos.getX(), pos.getY() + 0.8, pos.getZ(), pos.getX() + 1.0, pos.getY() + maxHeight + 1.0, pos.getZ() + 1.0);
		List<Entity> entities = level.getEntities(null, column);
		for (Entity entity : entities) {
			if (!(entity instanceof LivingEntity living)) {
				continue;
			}
			if (living instanceof Player p && (p.isSpectator() || p.getAbilities().flying)) {
				continue;
			}
			if (!(living instanceof Player) && !CombatSafety.isValidMobTarget(living)) {
				continue;
			}
			// Lift upward smoothly (acts as vertical elevator)
			living.setDeltaMovement(living.getDeltaMovement().x, Math.max(living.getDeltaMovement().y, 0.78), living.getDeltaMovement().z);
			living.fallDistance = 0.0F;
			living.hurtMarked = true;
			if (!living.fireImmune() && !EmberArmorHandler.hasAnyEmberArmor(living)) {
				if (!(living instanceof Player p && p.isCreative())) {
					living.igniteForSeconds(2.0F);
					living.hurt(level.damageSources().hotFloor(), 1.5F);
				}
			}
		}
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (!state.getValue(ACTIVE)) {
			if (random.nextInt(8) == 0) {
				level.addParticle(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5, 0.0, 0.04, 0.0);
			}
			return;
		}
		level.addParticle(ParticleTypes.FLAME, pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.4, pos.getY() + 1.1, pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.4, 0.0, 0.35, 0.0);
		level.addParticle(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + 1.3, pos.getZ() + 0.5, 0.0, 0.25, 0.0);
	}
}
