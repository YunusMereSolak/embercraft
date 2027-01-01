package com.embercraft.block;

import com.embercraft.mechanics.FireMechanics;
import com.embercraft.item.ModItems;
import com.embercraft.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * Ember Crucible block entity:
 * - Mode 1: Melts Cobblestone / Basalt / Netherrack / Obsidian into liquid lava (0..1000 mB, 4 stones = 1 bucket).
 * - Mode 2: Recycles damaged Iron/Gold/Blazing gear into ingots/nuggets proportional to durability.
 * - Mode 3: Alloy smelting: Iron Ingot + Ember Crystal -> Blazing Ingot without coal.
 * Implements WorldlyContainer for full Hopper & Comparator automation.
 */
public class EmberCrucibleBlockEntity extends BlockEntity implements WorldlyContainer {
	public static final int SLOT_INPUT = 0;
	public static final int SLOT_CATALYST = 1;
	public static final int SLOT_OUTPUT = 2;
	public static final int MAX_LAVA_MB = 1000;
	public static final int MELT_TIME_TICKS = 60;

	private static final int[] TOP_SLOTS = {SLOT_INPUT};
	private static final int[] SIDE_SLOTS = {SLOT_CATALYST, SLOT_INPUT};
	private static final int[] BOTTOM_SLOTS = {SLOT_OUTPUT};

	private final NonNullList<ItemStack> items = NonNullList.withSize(3, ItemStack.EMPTY);
	private int lavaMb;
	private int progress;

	public EmberCrucibleBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.EMBER_CRUCIBLE, pos, state);
	}

	public int getLavaMb() {
		return this.lavaMb;
	}

	public int getProgress() {
		return this.progress;
	}

	public ItemStack getDisplayItem() {
		if (!this.items.get(SLOT_INPUT).isEmpty()) {
			return this.items.get(SLOT_INPUT);
		}
		if (!this.items.get(SLOT_OUTPUT).isEmpty()) {
			return this.items.get(SLOT_OUTPUT);
		}
		return ItemStack.EMPTY;
	}

	public boolean isHeated() {
		if (this.level == null) {
			return false;
		}
		BlockState below = this.level.getBlockState(this.worldPosition.below());
		return below.is(Blocks.LAVA)
			|| below.is(ModBlocks.BLAZING_BLOCK)
			|| below.is(Blocks.MAGMA_BLOCK)
			|| (below.is(ModBlocks.EMBER_BRAZIER) && below.getValue(EmberBrazierBlock.LIT));
	}

	public int getComparatorSignal() {
		return FireMechanics.computeCrucibleComparatorSignal(this.lavaMb, !this.items.get(SLOT_OUTPUT).isEmpty());
	}

	public boolean tryDrainBucket() {
		if (this.lavaMb >= MAX_LAVA_MB) {
			this.lavaMb -= MAX_LAVA_MB;
			if (this.level != null) {
				this.level.playSound(null, this.worldPosition, ModSounds.EMBER_CRUCIBLE_POUR, SoundSource.BLOCKS, 0.9F, 1.0F);
				sync();
			}
			return true;
		}
		return false;
	}

	public boolean insertLavaBucket() {
		if (this.lavaMb == 0) {
			this.lavaMb = MAX_LAVA_MB;
			if (this.level != null) {
				this.level.playSound(null, this.worldPosition, ModSounds.EMBER_CRUCIBLE_POUR, SoundSource.BLOCKS, 0.9F, 0.85F);
				sync();
			}
			return true;
		}
		return false;
	}

	public static int getLavaYield(ItemStack stack) {
		if (stack.is(Items.OBSIDIAN) || stack.is(Items.CRYING_OBSIDIAN)) {
			return 500;
		}
		if (stack.is(Items.COBBLESTONE) || stack.is(Items.COBBLED_DEEPSLATE)
			|| stack.is(Items.BASALT) || stack.is(Items.NETHERRACK) || stack.is(Items.BLACKSTONE)) {
			return 250;
		}
		return 0;
	}

	private static final Map<Item, Integer> IRON_RECYCLE_MAP = Map.ofEntries(
		Map.entry(Items.IRON_PICKAXE, 3), Map.entry(Items.IRON_AXE, 3), Map.entry(Items.IRON_SWORD, 2),
		Map.entry(Items.IRON_SHOVEL, 1), Map.entry(Items.IRON_HOE, 2),
		Map.entry(Items.IRON_HELMET, 5), Map.entry(Items.IRON_CHESTPLATE, 8),
		Map.entry(Items.IRON_LEGGINGS, 7), Map.entry(Items.IRON_BOOTS, 4)
	);
	private static final Map<Item, Integer> GOLD_RECYCLE_MAP = Map.ofEntries(
		Map.entry(Items.GOLDEN_PICKAXE, 3), Map.entry(Items.GOLDEN_AXE, 3), Map.entry(Items.GOLDEN_SWORD, 2),
		Map.entry(Items.GOLDEN_SHOVEL, 1), Map.entry(Items.GOLDEN_HOE, 2),
		Map.entry(Items.GOLDEN_HELMET, 5), Map.entry(Items.GOLDEN_CHESTPLATE, 8),
		Map.entry(Items.GOLDEN_LEGGINGS, 7), Map.entry(Items.GOLDEN_BOOTS, 4)
	);
	private static final Map<Item, Integer> EMBER_RECYCLE_MAP = Map.ofEntries(
		Map.entry(ModItems.EMBER_PICKAXE, 3), Map.entry(ModItems.INFERNO_BLADE, 2),
		Map.entry(ModItems.CINDER_HAMMER, 5), Map.entry(ModItems.EMBER_HELMET, 5),
		Map.entry(ModItems.EMBER_CHESTPLATE, 8), Map.entry(ModItems.EMBER_LEGGINGS, 7),
		Map.entry(ModItems.EMBER_BOOTS, 4)
	);

	@Nullable
	public static ItemStack computeRecycleResult(ItemStack stack) {
		Item item = stack.getItem();
		if (IRON_RECYCLE_MAP.containsKey(item)) {
			int out = FireMechanics.computeRecycleOutput(IRON_RECYCLE_MAP.get(item), stack.getDamageValue(), stack.getMaxDamage());
			return new ItemStack(Items.IRON_INGOT, out);
		}
		if (GOLD_RECYCLE_MAP.containsKey(item)) {
			int out = FireMechanics.computeRecycleOutput(GOLD_RECYCLE_MAP.get(item), stack.getDamageValue(), stack.getMaxDamage());
			return new ItemStack(Items.GOLD_INGOT, out);
		}
		if (EMBER_RECYCLE_MAP.containsKey(item)) {
			int out = FireMechanics.computeRecycleOutput(EMBER_RECYCLE_MAP.get(item), stack.getDamageValue(), stack.getMaxDamage());
			return new ItemStack(ModItems.BLAZING_INGOT, out);
		}
		return null;
	}

	private boolean canAcceptOutput(ItemStack result) {
		ItemStack existing = this.items.get(SLOT_OUTPUT);
		if (existing.isEmpty()) {
			return true;
		}
		return ItemStack.isSameItemSameComponents(existing, result) && existing.getCount() + result.getCount() <= existing.getMaxStackSize();
	}

	private void addOutput(ItemStack result) {
		ItemStack existing = this.items.get(SLOT_OUTPUT);
		if (existing.isEmpty()) {
			this.items.set(SLOT_OUTPUT, result.copy());
		} else {
			existing.grow(result.getCount());
		}
	}

	public static void serverTick(Level level, BlockPos pos, BlockState state, EmberCrucibleBlockEntity be) {
		boolean heated = be.isHeated();
		if (state.getValue(EmberCrucibleBlock.HEATED) != heated) {
			level.setBlock(pos, state.setValue(EmberCrucibleBlock.HEATED, heated), Block.UPDATE_ALL);
		}
		if (!heated) {
			if (be.progress > 0) {
				be.progress = Math.max(0, be.progress - 1);
			}
			return;
		}

		ItemStack input = be.items.get(SLOT_INPUT);
		ItemStack catalyst = be.items.get(SLOT_CATALYST);

		// Mode 3: Alloy smelting (Iron Ingot + Ember Crystal -> Blazing Ingot)
		boolean canAlloy = input.is(Items.IRON_INGOT) && catalyst.is(ModItems.EMBER_CRYSTAL)
			&& be.canAcceptOutput(new ItemStack(ModItems.BLAZING_INGOT, 1));
		// Mode 2: Recycle equipment
		ItemStack recycleOut = canAlloy ? null : computeRecycleResult(input);
		boolean canRecycle = recycleOut != null && be.canAcceptOutput(recycleOut);
		// Mode 1: Lava melting
		int lavaYield = (canAlloy || canRecycle) ? 0 : getLavaYield(input);
		boolean canMelt = lavaYield > 0 && be.lavaMb + lavaYield <= MAX_LAVA_MB;

		if (!canAlloy && !canRecycle && !canMelt) {
			be.progress = 0;
			return;
		}

		be.progress++;
		if (be.progress % 15 == 0 && level instanceof ServerLevel sl) {
			sl.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 0.95, pos.getZ() + 0.5, 2, 0.2, 0.08, 0.2, 0.02);
		}
		if (be.progress >= MELT_TIME_TICKS) {
			be.progress = 0;
			if (canAlloy) {
				input.shrink(1);
				catalyst.shrink(1);
				be.addOutput(new ItemStack(ModItems.BLAZING_INGOT, 1));
				level.playSound(null, pos, ModSounds.EMBER_CRUCIBLE_RECYCLE, SoundSource.BLOCKS, 0.85F, 1.15F);
			} else if (canRecycle) {
				input.shrink(1);
				be.addOutput(recycleOut);
				level.playSound(null, pos, ModSounds.EMBER_CRUCIBLE_RECYCLE, SoundSource.BLOCKS, 0.9F, 0.95F);
			} else {
				input.shrink(1);
				be.lavaMb = Math.min(MAX_LAVA_MB, be.lavaMb + lavaYield);
				level.playSound(null, pos, ModSounds.EMBER_CRUCIBLE_MELT, SoundSource.BLOCKS, 0.85F, 1.0F);
			}
			if (level instanceof ServerLevel sl) {
				sl.sendParticles(ParticleTypes.LAVA, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 6, 0.25, 0.12, 0.25, 0.04);
			}
			be.sync();
		}
	}

	public void sync() {
		this.setChanged();
		if (this.level != null) {
			this.level.updateNeighbourForOutputSignal(this.worldPosition, this.getBlockState().getBlock());
			this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	@Override
	public int[] getSlotsForFace(Direction side) {
		if (side == Direction.UP) return TOP_SLOTS;
		if (side == Direction.DOWN) return BOTTOM_SLOTS;
		return SIDE_SLOTS;
	}

	@Override
	public boolean canPlaceItemThroughFace(int index, ItemStack stack, @Nullable Direction direction) {
		if (index == SLOT_OUTPUT) return false;
		if (index == SLOT_CATALYST) return stack.is(ModItems.EMBER_CRYSTAL);
		return getLavaYield(stack) > 0 || computeRecycleResult(stack) != null || stack.is(Items.IRON_INGOT);
	}

	@Override
	public boolean canTakeItemThroughFace(int index, ItemStack stack, Direction direction) {
		return index == SLOT_OUTPUT;
	}

	@Override
	public int getContainerSize() {
		return this.items.size();
	}

	@Override
	public boolean isEmpty() {
		for (ItemStack s : this.items) {
			if (!s.isEmpty()) return false;
		}
		return true;
	}

	@Override
	public ItemStack getItem(int slot) {
		return this.items.get(slot);
	}

	@Override
	public ItemStack removeItem(int slot, int amount) {
		ItemStack res = ContainerHelper.removeItem(this.items, slot, amount);
		if (!res.isEmpty()) sync();
		return res;
	}

	@Override
	public ItemStack removeItemNoUpdate(int slot) {
		return ContainerHelper.takeItem(this.items, slot);
	}

	@Override
	public void setItem(int slot, ItemStack stack) {
		this.items.set(slot, stack);
		sync();
	}

	@Override
	public boolean stillValid(Player player) {
		return this.level != null && this.level.getBlockEntity(this.worldPosition) == this
			&& player.distanceToSqr(this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.5, this.worldPosition.getZ() + 0.5) <= 64.0;
	}

	@Override
	public void clearContent() {
		this.items.clear();
		sync();
	}

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.saveAdditional(tag, registries);
		ContainerHelper.saveAllItems(tag, this.items, registries);
		tag.putInt("LavaMb", this.lavaMb);
		tag.putInt("Progress", this.progress);
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);
		this.items.clear();
		ContainerHelper.loadAllItems(tag, this.items, registries);
		this.lavaMb = Math.max(0, Math.min(MAX_LAVA_MB, tag.getInt("LavaMb")));
		this.progress = Math.max(0, tag.getInt("Progress"));
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		return this.saveWithoutMetadata(registries);
	}

	@Nullable
	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}
}
