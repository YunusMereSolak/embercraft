package com.embercraft.block;

import com.embercraft.event.EmberArmorHandler;
import com.embercraft.item.ModItems;
import com.embercraft.mechanics.CombatSafety;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Ashberry Bush: grows on Scorched Farmland, Netherrack, Soul Soil, or Grass/Dirt.
 * Harvests Ashberries at age >= 2 and lightly burns unprotected entities stepping through mature bushes.
 */
public class AshberryBushBlock extends Block {
	public static final IntegerProperty AGE = BlockStateProperties.AGE_3;
	private static final VoxelShape SMALL = Block.box(3.0, 0.0, 3.0, 13.0, 8.0, 13.0);
	private static final VoxelShape LARGE = Block.box(1.0, 0.0, 1.0, 15.0, 16.0, 15.0);

	public AshberryBushBlock(Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(AGE, 0));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(AGE);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return state.getValue(AGE) == 0 ? SMALL : LARGE;
	}

	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		BlockState below = level.getBlockState(pos.below());
		return below.is(ModBlocks.SCORCHED_FARMLAND) || below.is(Blocks.NETHERRACK)
			|| below.is(Blocks.BASALT) || below.is(Blocks.SOUL_SOIL)
			|| below.is(Blocks.DIRT) || below.is(Blocks.GRASS_BLOCK);
	}

	@Override
	protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
		return !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState() : super.updateShape(state, direction, neighborState, level, pos, neighborPos);
	}

	@Override
	protected boolean isRandomlyTicking(BlockState state) {
		return state.getValue(AGE) < 3;
	}

	@Override
	protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		int age = state.getValue(AGE);
		if (age < 3) {
			boolean onHeated = level.getBlockState(pos.below()).is(ModBlocks.SCORCHED_FARMLAND)
				&& level.getBlockState(pos.below()).getValue(ScorchedFarmlandBlock.HEAT) > 0;
			if (random.nextInt(onHeated ? 3 : 6) == 0) {
				level.setBlock(pos, state.setValue(AGE, age + 1), Block.UPDATE_CLIENTS);
			}
		}
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		int age = state.getValue(AGE);
		if (age >= 2) {
			if (!level.isClientSide) {
				int count = 1 + (age == 3 ? 1 + level.random.nextInt(2) : level.random.nextInt(2));
				popResource(level, pos, new ItemStack(ModItems.ASHBERRY, count));
				level.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1.0F, 0.8F + level.random.nextFloat() * 0.4F);
				level.setBlock(pos, state.setValue(AGE, 1), Block.UPDATE_CLIENTS);
			}
			return InteractionResult.sidedSuccess(level.isClientSide);
		}
		return InteractionResult.PASS;
	}

	@Override
	protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
		if (!level.isClientSide && state.getValue(AGE) >= 2 && entity instanceof LivingEntity living) {
			if (!CombatSafety.isValidMobTarget(living)) return;
			if (living.fireImmune() || EmberArmorHandler.hasAnyEmberArmor(living)) return;
			if (living.tickCount % 12 == 0) {
				living.igniteForSeconds(1.5F);
				living.hurt(level.damageSources().onFire(), 1.0F);
			}
		}
	}
}
