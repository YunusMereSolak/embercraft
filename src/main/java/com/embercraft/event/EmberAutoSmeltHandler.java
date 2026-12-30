package com.embercraft.event;

import com.embercraft.advancement.ModCriteria;
import com.embercraft.enchantment.ModEnchantments;
import com.embercraft.item.ModItems;
import com.embercraft.mechanics.FireMechanics;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class EmberAutoSmeltHandler {
	private EmberAutoSmeltHandler() {
	}

	public static void register() {
		PlayerBlockBreakEvents.BEFORE.register(EmberAutoSmeltHandler::handleBlockBreak);
	}

	private static boolean handleBlockBreak(Level level, Player player, BlockPos pos, BlockState state, BlockEntity blockEntity) {
		if (level.isClientSide || !(level instanceof ServerLevel serverLevel)) {
			return true;
		}
		if (player.isCreative() || player.isShiftKeyDown()) {
			return true;
		}

		ItemStack tool = player.getMainHandItem();
		if (!tool.is(ModItems.EMBER_PICKAXE)) {
			return true;
		}
		if (!player.hasCorrectToolForDrops(state)) {
			return true;
		}

		var enchantmentRegistry = serverLevel.registryAccess().registryOrThrow(Registries.ENCHANTMENT);
		int silkTouchLevel = EnchantmentHelper.getItemEnchantmentLevel(
			enchantmentRegistry.getHolderOrThrow(Enchantments.SILK_TOUCH),
			tool
		);
		if (silkTouchLevel > 0) {
			return true;
		}

		int moltenVeinLevel = ModEnchantments.getLevel(serverLevel, tool, ModEnchantments.MOLTEN_VEIN);
		float bonusChance = FireMechanics.computeMoltenVeinBonusChance(moltenVeinLevel);

		List<ItemStack> originalDrops = Block.getDrops(state, serverLevel, pos, blockEntity, player, tool);
		if (originalDrops.isEmpty()) {
			return true;
		}

		List<ItemStack> finalDrops = new ArrayList<>(originalDrops.size());
		boolean smeltedAny = false;
		float totalXp = 0.0F;

		for (ItemStack drop : originalDrops) {
			Optional<RecipeHolder<SmeltingRecipe>> recipe = serverLevel.getRecipeManager()
				.getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(drop), serverLevel);

			if (recipe.isPresent()) {
				ItemStack result = recipe.get().value().getResultItem(serverLevel.registryAccess()).copy();
				if (!result.isEmpty()) {
					int count = result.getCount() * drop.getCount();
					// Molten Vein: bonus smelted ingot/crystal chance on raw ore drops (avoid self-block loops like cobblestone)
					boolean isRawOreDrop = drop.getItem() != state.getBlock().asItem();
					if (moltenVeinLevel > 0 && isRawOreDrop && serverLevel.random.nextFloat() < bonusChance) {
						count += 1;
					}
					result.setCount(count);
					finalDrops.add(result);
					float xpMultiplier = 1.0F + 0.25F * moltenVeinLevel;
					totalXp += recipe.get().value().getExperience() * drop.getCount() * xpMultiplier;
					smeltedAny = true;
					continue;
				}
			}
			finalDrops.add(drop);
		}

		if (!smeltedAny) {
			return true;
		}

		serverLevel.removeBlock(pos, false);
		player.awardStat(Stats.BLOCK_MINED.get(state.getBlock()));
		player.causeFoodExhaustion(0.005F);
		tool.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);

		for (ItemStack drop : finalDrops) {
			Block.popResource(serverLevel, pos, drop);
		}

		int xpInt = (int) Math.ceil(totalXp);
		if (xpInt > 0) {
			ExperienceOrb.award(serverLevel, Vec3.atCenterOf(pos), xpInt);
		}

		if (player instanceof ServerPlayer serverPlayer) {
			ModCriteria.trigger(serverPlayer, ModCriteria.EVENT_AUTO_SMELT);
		}

		serverLevel.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.35F, 1.8F);
		serverLevel.sendParticles(
			ParticleTypes.FLAME,
			pos.getX() + 0.5,
			pos.getY() + 0.5,
			pos.getZ() + 0.5,
			8,
			0.25,
			0.25,
			0.25,
			0.03
		);

		return false;
	}
}
