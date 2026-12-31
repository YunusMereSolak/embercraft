package com.embercraft.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Giant 2x2x2 natural Phoenix Egg multiblock.
 * Breaking any of the 8 octants collapses the entire egg and drops exactly 1 egg item.
 */
public class PhoenixEggBlock extends Block {
	public static final IntegerProperty PART_X = IntegerProperty.create("part_x", 0, 1);
	public static final IntegerProperty PART_Y = IntegerProperty.create("part_y", 0, 1);
	public static final IntegerProperty PART_Z = IntegerProperty.create("part_z", 0, 1);

	private static final ThreadLocal<Boolean> CLEARING = ThreadLocal.withInitial(() -> false);
	private static final VoxelShape[] SHAPES = buildOctantShapes();

	public PhoenixEggBlock(Properties properties) {
		super(properties);
		this.registerDefaultState(
			this.stateDefinition.any()
				.setValue(PART_X, 0)
				.setValue(PART_Y, 0)
				.setValue(PART_Z, 0)
		);
	}

	private static VoxelShape[] buildOctantShapes() {
		VoxelShape[] shapes = new VoxelShape[8];
		for (int px = 0; px <= 1; px++) {
			for (int py = 0; py <= 1; py++) {
				for (int pz = 0; pz <= 1; pz++) {
					int idx = (px << 2) | (py << 1) | pz;
					double xMin0 = px == 0 ? 5.0 : 0.0;
					double xMax0 = px == 0 ? 16.0 : 11.0;
					double zMin0 = pz == 0 ? 5.0 : 0.0;
					double zMax0 = pz == 0 ? 16.0 : 11.0;

					double xMin1 = px == 0 ? 2.0 : 0.0;
					double xMax1 = px == 0 ? 16.0 : 14.0;
					double zMin1 = pz == 0 ? 2.0 : 0.0;
					double zMax1 = pz == 0 ? 16.0 : 14.0;

					double xMin2 = px == 0 ? 1.0 : 0.0;
					double xMax2 = px == 0 ? 16.0 : 15.0;
					double zMin2 = pz == 0 ? 1.0 : 0.0;
					double zMax2 = pz == 0 ? 16.0 : 15.0;

					if (py == 0) {
						// Bottom half: slightly narrow base widening up to the equator
						VoxelShape s0 = Block.box(xMin0, 0.0, zMin0, xMax0, 3.0, zMax0);
						VoxelShape s1 = Block.box(xMin1, 3.0, zMin1, xMax1, 8.0, zMax1);
						VoxelShape s2 = Block.box(xMin2, 8.0, zMin2, xMax2, 16.0, zMax2);
						shapes[idx] = Shapes.or(s0, s1, s2);
					} else {
						// Top half: wide at equator tapering gracefully to a rounded apex cap
						VoxelShape s0 = Block.box(xMin2, 0.0, zMin2, xMax2, 6.0, zMax2);
						VoxelShape s1 = Block.box(xMin1, 6.0, zMin1, xMax1, 11.0, zMax1);
						VoxelShape s2 = Block.box(xMin0, 11.0, zMin0, xMax0, 15.0, zMax0);
						double xCapMin = px == 0 ? 9.0 : 0.0;
						double xCapMax = px == 0 ? 16.0 : 7.0;
						double zCapMin = pz == 0 ? 9.0 : 0.0;
						double zCapMax = pz == 0 ? 16.0 : 7.0;
						VoxelShape s3 = Block.box(xCapMin, 15.0, zCapMin, xCapMax, 16.0, zCapMax);
						shapes[idx] = Shapes.or(s0, s1, s2, s3);
					}
				}
			}
		}
		return shapes;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(PART_X, PART_Y, PART_Z);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		int idx = (state.getValue(PART_X) << 2) | (state.getValue(PART_Y) << 1) | state.getValue(PART_Z);
		return SHAPES[idx];
	}

	public static BlockPos getOrigin(BlockPos pos, BlockState state) {
		return pos.offset(-state.getValue(PART_X), -state.getValue(PART_Y), -state.getValue(PART_Z));
	}

	public static boolean canPlaceFullEgg(LevelAccessor level, BlockPos origin) {
		for (int dx = 0; dx <= 1; dx++) {
			for (int dy = 0; dy <= 1; dy++) {
				for (int dz = 0; dz <= 1; dz++) {
					BlockPos target = origin.offset(dx, dy, dz);
					BlockState existing = level.getBlockState(target);
					if (!existing.getFluidState().isEmpty()) {
						return false;
					}
					if (!existing.isAir() && !existing.canBeReplaced()) {
						return false;
					}
				}
			}
		}
		return true;
	}

	public static void placeFullEgg(LevelAccessor level, BlockPos origin) {
		BlockState base = ModBlocks.PHOENIX_EGG.defaultBlockState();
		for (int dx = 0; dx <= 1; dx++) {
			for (int dy = 0; dy <= 1; dy++) {
				for (int dz = 0; dz <= 1; dz++) {
					BlockPos target = origin.offset(dx, dy, dz);
					BlockState part = base.setValue(PART_X, dx).setValue(PART_Y, dy).setValue(PART_Z, dz);
					level.setBlock(target, part, Block.UPDATE_ALL);
				}
			}
		}
	}

	@Nullable
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockPos origin = context.getClickedPos();
		Level level = context.getLevel();
		for (int dx = 0; dx <= 1; dx++) {
			for (int dy = 0; dy <= 1; dy++) {
				for (int dz = 0; dz <= 1; dz++) {
					BlockPos target = origin.offset(dx, dy, dz);
					BlockState partState = this.defaultBlockState()
						.setValue(PART_X, dx)
						.setValue(PART_Y, dy)
						.setValue(PART_Z, dz);
					if (!level.isInWorldBounds(target)
						|| !level.getWorldBorder().isWithinBounds(target)
						|| (context.getPlayer() != null && !level.mayInteract(context.getPlayer(), target))
						|| !level.getBlockState(target).canBeReplaced(context)
						|| !level.isUnobstructed(partState, target, CollisionContext.empty())) {
						return null;
					}
				}
			}
		}
		return this.defaultBlockState();
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
		super.setPlacedBy(level, pos, state, placer, stack);
		if (!level.isClientSide) {
			placeFullEgg(level, pos);
		}
	}

	@Override
	public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
		if (!level.isClientSide && state.is(ModBlocks.PHOENIX_EGG)) {
			BlockPos origin = getOrigin(pos, state);
			boolean isOrigin = pos.equals(origin);
			BlockState originState = level.getBlockState(origin);
			boolean originIntact = originState.is(ModBlocks.PHOENIX_EGG)
				&& originState.getValue(PART_X) == 0
				&& originState.getValue(PART_Y) == 0
				&& originState.getValue(PART_Z) == 0;
			if (!player.getAbilities().instabuild && !isOrigin && originIntact
				&& level.getGameRules().getBoolean(GameRules.RULE_DOBLOCKDROPS)) {
				// Origin won't invoke its loot table when removed via UPDATE_SUPPRESS_DROPS, so drop 1 egg explicitly.
				popResource(level, origin, new ItemStack(ModBlocks.PHOENIX_EGG.asItem()));
			}
			clearOtherParts(level, origin, pos);
		}
		return super.playerWillDestroy(level, pos, state, player);
	}

	@Override
	protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
		if (!level.isClientSide && !state.is(newState.getBlock()) && !CLEARING.get()) {
			BlockPos origin = getOrigin(pos, state);
			clearOtherParts(level, origin, pos);
		}
		super.onRemove(state, level, pos, newState, movedByPiston);
	}

	public static void clearOtherParts(Level level, BlockPos origin, BlockPos exclude) {
		CLEARING.set(true);
		try {
			for (int dx = 0; dx <= 1; dx++) {
				for (int dy = 0; dy <= 1; dy++) {
					for (int dz = 0; dz <= 1; dz++) {
						BlockPos partPos = origin.offset(dx, dy, dz);
						if (!partPos.equals(exclude)) {
							BlockState partState = level.getBlockState(partPos);
							if (partState.is(ModBlocks.PHOENIX_EGG)
								&& partState.getValue(PART_X) == dx
								&& partState.getValue(PART_Y) == dy
								&& partState.getValue(PART_Z) == dz) {
								level.setBlock(
									partPos,
									Blocks.AIR.defaultBlockState(),
									Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS
								);
							}
						}
					}
				}
			}
		} finally {
			CLEARING.set(false);
		}
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (state.getValue(PART_X) == 0 && state.getValue(PART_Y) == 1 && state.getValue(PART_Z) == 0) {
			double cx = pos.getX() + 1.0;
			double cy = pos.getY() + 0.35;
			double cz = pos.getZ() + 1.0;

			if (random.nextInt(2) == 0) {
				double angle = random.nextDouble() * Math.PI * 2.0;
				double radius = 0.85 + random.nextDouble() * 0.45;
				level.addParticle(
					ParticleTypes.FLAME,
					cx + Math.cos(angle) * radius,
					cy + (random.nextDouble() - 0.5) * 1.1,
					cz + Math.sin(angle) * radius,
					0.0, 0.035, 0.0
				);
			}
			if (random.nextInt(5) == 0) {
				level.addParticle(
					ParticleTypes.END_ROD,
					cx + (random.nextDouble() - 0.5) * 1.4,
					cy + random.nextDouble() * 0.9,
					cz + (random.nextDouble() - 0.5) * 1.4,
					0.0, 0.04, 0.0
				);
			}
			if (random.nextInt(4) == 0) {
				level.addParticle(
					ParticleTypes.ASH,
					cx + (random.nextDouble() - 0.5) * 1.6,
					cy + random.nextDouble() * 1.0,
					cz + (random.nextDouble() - 0.5) * 1.6,
					0.0, 0.02, 0.0
				);
			}
			if (random.nextInt(45) == 0) {
				level.playLocalSound(
					cx, cy, cz,
					SoundEvents.CAMPFIRE_CRACKLE,
					SoundSource.BLOCKS,
					0.45F, 0.65F + random.nextFloat() * 0.2F,
					false
				);
			}
		}
	}
}
