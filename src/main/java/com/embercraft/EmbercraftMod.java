package com.embercraft;

import com.embercraft.advancement.ModCriteria;
import com.embercraft.block.EmberBrazierBlock;
import com.embercraft.block.ModBlockEntities;
import com.embercraft.block.ModBlocks;
import com.embercraft.effect.ModEffects;
import com.embercraft.effect.ModPotions;
import com.embercraft.entity.ModEntities;
import com.embercraft.event.AegisOfEmbersHandler;
import com.embercraft.event.CinderHammerMiningHandler;
import com.embercraft.event.EmberArmorHandler;
import com.embercraft.event.EmberAutoSmeltHandler;
import com.embercraft.event.EmberEnchantmentHandler;
import com.embercraft.event.EmberGauntletTrailHandler;
import com.embercraft.event.FlameCharmRescueHandler;
import com.embercraft.event.HearthstoneChannelHandler;
import com.embercraft.event.PhoenixEggSummonHandler;
import com.embercraft.event.PhoenixHeartLightHandler;
import com.embercraft.event.PhoenixMantleHandler;
import com.embercraft.event.SalamanderShoulderHandler;
import com.embercraft.event.SoulfireHandler;
import com.embercraft.event.VolcanicFarmingHandler;
import com.embercraft.item.ModArmorMaterials;
import com.embercraft.item.ModItemGroups;
import com.embercraft.item.ModItems;
import com.embercraft.network.ModNetworking;
import com.embercraft.registry.ModDataComponents;
import com.embercraft.registry.ModVillagers;
import com.embercraft.sound.ModSounds;
import com.embercraft.world.ModWorldGeneration;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.registry.FuelRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class EmbercraftMod implements ModInitializer {
	public static final String MOD_ID = "embercraft";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static final int EMBER_CRYSTAL_BURN_TIME = 3200;

	@Override
	public void onInitialize() {
		ModDataComponents.register();
		ModSounds.register();
		ModArmorMaterials.register();
		ModEffects.register();
		ModBlocks.register();
		ModBlockEntities.register();
		ModEntities.register();
		ModItems.register();
		ModPotions.register();
		ModItemGroups.register();
		ModCriteria.register();
		ModNetworking.registerPayloads();
		ModVillagers.register();

		FuelRegistry.INSTANCE.add(ModItems.EMBER_CRYSTAL, EMBER_CRYSTAL_BURN_TIME);

		// Dispenser automation: dispensing Ember Crystal into a lit Ember Brazier triggers a Solar Flare
		DispenserBlock.registerBehavior(ModItems.EMBER_CRYSTAL, new DefaultDispenseItemBehavior() {
			@Override
			protected ItemStack execute(BlockSource source, ItemStack stack) {
				ServerLevel level = source.level();
				BlockPos front = source.pos().relative(source.state().getValue(DispenserBlock.FACING));
				BlockState frontState = level.getBlockState(front);
				if (frontState.is(ModBlocks.EMBER_BRAZIER) && frontState.getValue(EmberBrazierBlock.LIT)) {
					EmberBrazierBlock.triggerSolarFlare(level, front);
					stack.shrink(1);
					return stack;
				}
				return super.execute(source, stack);
			}
		});

		EmberAutoSmeltHandler.register();
		FlameCharmRescueHandler.register();
		EmberArmorHandler.register();
		EmberGauntletTrailHandler.register();
		CinderHammerMiningHandler.register();
		EmberEnchantmentHandler.register();
		PhoenixEggSummonHandler.register();
		PhoenixHeartLightHandler.register();
		PhoenixMantleHandler.register();
		AegisOfEmbersHandler.register();
		SoulfireHandler.register();
		HearthstoneChannelHandler.register();
		SalamanderShoulderHandler.register();
		VolcanicFarmingHandler.register();
		com.embercraft.entity.EmberSkiffEntity.registerPassengerSafety();
		ModWorldGeneration.register();

		LOGGER.info("Embercraft 3.0 initialized! 10 new features, custom synthesized OGG audio, 16x16 art & upgraded Phoenix AI ready.");
	}

	public static ResourceLocation id(String path) {
		return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
	}
}
