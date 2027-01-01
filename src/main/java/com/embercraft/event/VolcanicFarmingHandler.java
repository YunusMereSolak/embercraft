package com.embercraft.event;

import com.embercraft.block.ModBlocks;
import com.embercraft.block.ScorchedFarmlandBlock;
import com.embercraft.item.ModItems;
import com.embercraft.registry.ModDataComponents;
import com.embercraft.sound.ModSounds;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Allows tilling Netherrack/Basalt/Blackstone near lava (with a Hoe) or using an Ember Crystal
 * on Netherrack/Farmland to create Scorched Farmland.
 */
public final class VolcanicFarmingHandler {
	private VolcanicFarmingHandler() {
	}

	public static void register() {
		UseBlockCallback.EVENT.register((player, level, hand, hitResult) -> {
			if (player.isSpectator() || !player.mayBuild()) {
				return InteractionResult.PASS;
			}
			BlockPos pos = hitResult.getBlockPos();
			if (!level.mayInteract(player, pos)) {
				return InteractionResult.PASS;
			}
			BlockState state = level.getBlockState(pos);
			ItemStack stack = player.getItemInHand(hand);

			boolean isVolcanic = state.is(Blocks.NETHERRACK) || state.is(Blocks.BASALT) || state.is(Blocks.BLACKSTONE);
			boolean isHoe = stack.is(ItemTags.HOES);
			boolean isCrystal = stack.is(ModItems.EMBER_CRYSTAL)
				&& !stack.has(DataComponents.CUSTOM_NAME)
				&& !stack.has(ModDataComponents.HEARTHSTONE_LINK);

			boolean canConvert = (isVolcanic && isHoe && ScorchedFarmlandBlock.isNearHeatSource(level, pos))
				|| ((isVolcanic || state.is(Blocks.FARMLAND)) && isCrystal);
			if (!canConvert) {
				return InteractionResult.PASS;
			}
			if (!level.getBlockState(pos.above()).isAir()) {
				return InteractionResult.PASS;
			}

			if (!level.isClientSide && level instanceof ServerLevel sl) {
				if (player instanceof ServerPlayer sp && sl.getServer().isUnderSpawnProtection(sl, pos, sp)) {
					return InteractionResult.PASS;
				}
				int heat = ScorchedFarmlandBlock.isNearHeatSource(sl, pos) ? 7 : 3;
				sl.setBlock(pos, ModBlocks.SCORCHED_FARMLAND.defaultBlockState().setValue(ScorchedFarmlandBlock.HEAT, heat), Block.UPDATE_ALL);
				sl.playSound(null, pos, ModSounds.EMBER_CRUCIBLE_MELT, SoundSource.BLOCKS, 0.7F, 1.1F);
				sl.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 8, 0.25, 0.1, 0.25, 0.02);
				if (isHoe) {
					stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
				} else if (!player.getAbilities().instabuild) {
					stack.shrink(1);
				}
			}
			return InteractionResult.sidedSuccess(level.isClientSide);
		});
	}
}
