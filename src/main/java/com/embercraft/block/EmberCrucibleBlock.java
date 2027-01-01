package com.embercraft.block;

import com.embercraft.item.ModItems;
import com.embercraft.registry.ModDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class EmberCrucibleBlock extends Block implements EntityBlock {
	public static final BooleanProperty HEATED = BooleanProperty.create("heated");
	private static final VoxelShape SHAPE = Block.box(1.0, 0.0, 1.0, 15.0, 14.0, 15.0);

	public EmberCrucibleBlock(Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(HEATED, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(HEATED);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Nullable
	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new EmberCrucibleBlockEntity(pos, state);
	}

	@Nullable
	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		if (level.isClientSide || type != ModBlockEntities.EMBER_CRUCIBLE) {
			return null;
		}
		return (lvl, p, st, be) -> EmberCrucibleBlockEntity.serverTick(lvl, p, st, (EmberCrucibleBlockEntity) be);
	}

	@Override
	protected boolean hasAnalogOutputSignal(BlockState state) {
		return true;
	}

	@Override
	protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
		if (level.getBlockEntity(pos) instanceof EmberCrucibleBlockEntity be) {
			return be.getComparatorSignal();
		}
		return 0;
	}

	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		if (!(level.getBlockEntity(pos) instanceof EmberCrucibleBlockEntity be)) {
			return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		}
		if (stack.is(Items.BUCKET)) {
			if (!level.isClientSide && be.tryDrainBucket()) {
				ItemStack filled = new ItemStack(Items.LAVA_BUCKET);
				if (!player.getAbilities().instabuild) {
					stack.shrink(1);
					if (stack.isEmpty()) {
						player.setItemInHand(hand, filled);
					} else if (!player.getInventory().add(filled)) {
						player.drop(filled, false);
					}
				} else if (!player.getInventory().contains(filled)) {
					player.getInventory().add(filled);
				}
				return ItemInteractionResult.SUCCESS;
			}
			return be.getLavaMb() >= EmberCrucibleBlockEntity.MAX_LAVA_MB
				? ItemInteractionResult.sidedSuccess(level.isClientSide)
				: ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		}
		if (stack.is(Items.LAVA_BUCKET)) {
			if (!level.isClientSide) {
				if (!be.insertLavaBucket()) {
					return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
				}
				if (!player.getAbilities().instabuild) {
					player.setItemInHand(hand, new ItemStack(Items.BUCKET));
				}
				return ItemInteractionResult.SUCCESS;
			}
			return be.getLavaMb() == 0
				? ItemInteractionResult.sidedSuccess(level.isClientSide)
				: ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		}
		if (stack.is(ModItems.EMBER_CRYSTAL) && !stack.has(DataComponents.CUSTOM_NAME) && !stack.has(ModDataComponents.HEARTHSTONE_LINK)) {
			if (!level.isClientSide) {
				ItemStack cat = be.getItem(EmberCrucibleBlockEntity.SLOT_CATALYST);
				if (cat.isEmpty()) {
					ItemStack toPut = player.getAbilities().instabuild ? stack.copyWithCount(1) : stack.split(1);
					be.setItem(EmberCrucibleBlockEntity.SLOT_CATALYST, toPut);
					return ItemInteractionResult.SUCCESS;
				} else if (ItemStack.isSameItemSameComponents(cat, stack) && cat.getCount() < cat.getMaxStackSize()) {
					cat.grow(1);
					if (!player.getAbilities().instabuild) stack.shrink(1);
					be.sync();
					return ItemInteractionResult.SUCCESS;
				}
				return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
			}
			return ItemInteractionResult.sidedSuccess(level.isClientSide);
		}
		if (EmberCrucibleBlockEntity.getLavaYield(stack) > 0
			|| EmberCrucibleBlockEntity.computeRecycleResult(stack) != null
			|| stack.is(Items.IRON_INGOT)) {
			if (!level.isClientSide) {
				ItemStack cur = be.getItem(EmberCrucibleBlockEntity.SLOT_INPUT);
				if (cur.isEmpty()) {
					ItemStack toPut = player.getAbilities().instabuild ? stack.copyWithCount(1) : stack.split(1);
					be.setItem(EmberCrucibleBlockEntity.SLOT_INPUT, toPut);
					return ItemInteractionResult.SUCCESS;
				} else if (ItemStack.isSameItemSameComponents(cur, stack) && cur.getCount() < cur.getMaxStackSize()) {
					cur.grow(1);
					if (!player.getAbilities().instabuild) stack.shrink(1);
					be.sync();
					return ItemInteractionResult.SUCCESS;
				}
				return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
			}
			return ItemInteractionResult.sidedSuccess(level.isClientSide);
		}
		return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!level.isClientSide && level.getBlockEntity(pos) instanceof EmberCrucibleBlockEntity be) {
			ItemStack out = be.getItem(EmberCrucibleBlockEntity.SLOT_OUTPUT);
			if (!out.isEmpty()) {
				if (!player.getInventory().add(out.copy())) {
					player.drop(out.copy(), false);
				}
				be.setItem(EmberCrucibleBlockEntity.SLOT_OUTPUT, ItemStack.EMPTY);
				return InteractionResult.SUCCESS;
			}
			ItemStack in = be.getItem(EmberCrucibleBlockEntity.SLOT_INPUT);
			if (!in.isEmpty()) {
				if (!player.getInventory().add(in.copy())) {
					player.drop(in.copy(), false);
				}
				be.setItem(EmberCrucibleBlockEntity.SLOT_INPUT, ItemStack.EMPTY);
				return InteractionResult.SUCCESS;
			}
			ItemStack cat = be.getItem(EmberCrucibleBlockEntity.SLOT_CATALYST);
			if (!cat.isEmpty()) {
				if (!player.getInventory().add(cat.copy())) {
					player.drop(cat.copy(), false);
				}
				be.setItem(EmberCrucibleBlockEntity.SLOT_CATALYST, ItemStack.EMPTY);
				return InteractionResult.SUCCESS;
			}
			return InteractionResult.PASS;
		}
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	@Override
	protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
		if (!state.is(newState.getBlock())) {
			if (level.getBlockEntity(pos) instanceof EmberCrucibleBlockEntity be) {
				Containers.dropContents(level, pos, be);
				level.updateNeighbourForOutputSignal(pos, this);
			}
			super.onRemove(state, level, pos, newState, movedByPiston);
		}
	}
}
