package com.embercraft.block;

import com.embercraft.event.HearthstoneChannelHandler;
import com.embercraft.item.ModItems;
import com.embercraft.registry.ModDataComponents;
import com.embercraft.sound.ModSounds;
import com.embercraft.world.HearthstoneNetworkData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Hearthstone Anchor block:
 * - Link two anchors using an Ember Seal (or renamed Ember Crystal).
 * - Right-click a linked anchor with an Ember Crystal to channel a 3s teleport to its pair.
 */
public class HearthstoneAnchorBlock extends Block implements EntityBlock {
	public HearthstoneAnchorBlock(Properties properties) {
		super(properties);
	}

	@Nullable
	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new HearthstoneAnchorBlockEntity(pos, state);
	}

	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		if (!(level instanceof ServerLevel sl) || !(player instanceof ServerPlayer sp)) {
			return (stack.is(ModItems.EMBER_SEAL) || stack.is(ModItems.EMBER_CRYSTAL))
				? ItemInteractionResult.SUCCESS
				: ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		}
		if (!(level.getBlockEntity(pos) instanceof HearthstoneAnchorBlockEntity be)) {
			return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		}
		HearthstoneNetworkData data = HearthstoneNetworkData.get(sl.getServer());
		GlobalPos here = GlobalPos.of(sl.dimension(), pos);

		// Link with Ember Seal or renamed Ember Crystal
		boolean isNamedCrystal = stack.is(ModItems.EMBER_CRYSTAL) && stack.has(DataComponents.CUSTOM_NAME);
		if (stack.is(ModItems.EMBER_SEAL) || isNamedCrystal) {
			if (!sl.mayInteract(sp, pos) || sl.getServer().isUnderSpawnProtection(sl, pos, sp)) {
				return ItemInteractionResult.FAIL;
			}
			String channel;
			if (stack.has(DataComponents.CUSTOM_NAME)) {
				channel = stack.getHoverName().getString().trim();
				if (channel.isEmpty()) {
					channel = "seal-" + UUID.randomUUID().toString().substring(0, 8);
				}
			} else if (stack.has(ModDataComponents.HEARTHSTONE_LINK)) {
				channel = stack.get(ModDataComponents.HEARTHSTONE_LINK);
			} else {
				channel = "seal-" + UUID.randomUUID().toString().substring(0, 8);
			}
			be.setChannel(channel);
			data.registerAnchor(channel, here);
			stack.set(ModDataComponents.HEARTHSTONE_LINK, channel);
			sl.playSound(null, pos, ModSounds.HEARTHSTONE_LINK, SoundSource.BLOCKS, 1.0F, 1.0F);
			sl.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1.15, pos.getZ() + 0.5, 14, 0.35, 0.3, 0.35, 0.05);
			sp.displayClientMessage(Component.translatable("message.embercraft.hearthstone_linked", channel), true);
			return ItemInteractionResult.SUCCESS;
		}

		// Teleport with un-named Ember Crystal
		if (stack.is(ModItems.EMBER_CRYSTAL)) {
			String channel = be.getChannel();
			if (channel == null || channel.isBlank()) {
				sp.displayClientMessage(Component.translatable("message.embercraft.hearthstone_unlinked"), true);
				return ItemInteractionResult.FAIL;
			}
			GlobalPos paired = data.findPairedAnchor(channel, here);
			if (paired == null) {
				sp.displayClientMessage(Component.translatable("message.embercraft.hearthstone_missing"), true);
				return ItemInteractionResult.FAIL;
			}
			return HearthstoneChannelHandler.startChannel(sp, channel, here, paired, hand)
				? ItemInteractionResult.SUCCESS
				: ItemInteractionResult.FAIL;
		}

		return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
	}

	@Override
	protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
		if (!state.is(newState.getBlock()) && level instanceof ServerLevel sl) {
			HearthstoneNetworkData.get(sl.getServer()).removeAnchor(GlobalPos.of(sl.dimension(), pos));
		}
		super.onRemove(state, level, pos, newState, movedByPiston);
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (random.nextInt(5) == 0) {
			level.addParticle(ParticleTypes.FLAME, pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.5, pos.getY() + 1.05, pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.5, 0.0, 0.04, 0.0);
		}
	}
}
