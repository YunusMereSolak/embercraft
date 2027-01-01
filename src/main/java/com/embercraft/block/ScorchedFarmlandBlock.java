package com.embercraft.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Volcanic farmland fed by nearby lava, Blazing Block, or lit Ember Brazier (4-block radius).
 * Allows farming Ashberry Bushes, Blazeblooms, and Nether Wart in the Nether or Overworld.
 */
public class ScorchedFarmlandBlock extends Block {
	public static final IntegerProperty HEAT = IntegerProperty.create("heat", 0, 7);
	private static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 15.0, 16.0);

	public ScorchedFarmlandBlock(Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(HEAT, 0));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(HEAT);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	protected boolean useShapeForLightOcclusion(BlockState state) {
		return true;
	}

	@Override
	protected boolean isRandomlyTicking(BlockState state) {
		return true;
	}

	public static boolean isNearHeatSource(Level level, BlockPos pos) {
		for (BlockPos check : BlockPos.betweenClosed(pos.offset(-4, -1, -4), pos.offset(4, 1, 4))) {
			if (!level.isLoaded(check)) {
				continue;
			}
			BlockState st = level.getBlockState(check);
			if (st.is(Blocks.LAVA) || st.is(ModBlocks.BLAZING_BLOCK)
				|| (st.is(ModBlocks.EMBER_BRAZIER) && st.getValue(EmberBrazierBlock.LIT))) {
				return true;
			}
		}
		return false;
	}

	@Override
	protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		int cur = state.getValue(HEAT);
		boolean near = isNearHeatSource(level, pos);
		if (near && cur < 7) {
			level.setBlock(pos, state.setValue(HEAT, 7), Block.UPDATE_CLIENTS);
		} else if (!near && cur > 0) {
			level.setBlock(pos, state.setValue(HEAT, Math.max(0, cur - 1)), Block.UPDATE_CLIENTS);
		}
		if (cur > 0 && random.nextInt(3) == 0) {
			level.sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 1, 0.25, 0.05, 0.25, 0.01);
		}
		// Gently accelerate crops above heated scorched farmland
		if (cur >= 4) {
			BlockPos above = pos.above();
			BlockState crop = level.getBlockState(above);
			if (crop.is(ModBlocks.ASHBERRY_BUSH) && crop.getValue(AshberryBushBlock.AGE) < 3 && random.nextInt(3) == 0) {
				level.setBlock(above, crop.setValue(AshberryBushBlock.AGE, crop.getValue(AshberryBushBlock.AGE) + 1), Block.UPDATE_CLIENTS);
			}
		}
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (state.getValue(HEAT) >= 4 && random.nextInt(14) == 0) {
			level.addParticle(ParticleTypes.FLAME, pos.getX() + random.nextDouble(), pos.getY() + 0.98, pos.getZ() + random.nextDouble(), 0.0, 0.02, 0.0);
		}
	}
}
