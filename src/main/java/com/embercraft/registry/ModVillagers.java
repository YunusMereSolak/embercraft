package com.embercraft.registry;

import com.embercraft.EmbercraftMod;
import com.embercraft.block.ModBlocks;
import com.embercraft.enchantment.ModEnchantments;
import com.embercraft.item.ModItems;
import com.embercraft.mechanics.FireMechanics;
import com.embercraft.sound.ModSounds;
import com.google.common.collect.ImmutableSet;
import net.fabricmc.fabric.api.object.builder.v1.trade.TradeOfferHelper;
import net.fabricmc.fabric.api.object.builder.v1.world.poi.PointOfInterestHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

import java.util.Optional;

/**
 * Pyrosmith villager profession tied to the Ember Crucible workstation.
 * Offers balanced progression trades, an Ashen Sanctum Explorer Map (Level 3),
 * and a Phoenix Nest Region Map (Level 5). NEVER sells boss relics.
 */
public final class ModVillagers {
	public static final ResourceKey<PoiType> PYROSMITH_POI_KEY = ResourceKey.create(
		Registries.POINT_OF_INTEREST_TYPE, EmbercraftMod.id("pyrosmith_poi")
	);

	public static final PoiType PYROSMITH_POI = PointOfInterestHelper.register(
		EmbercraftMod.id("pyrosmith_poi"),
		1,
		1,
		ModBlocks.EMBER_CRUCIBLE
	);

	public static final VillagerProfession PYROSMITH = Registry.register(
		BuiltInRegistries.VILLAGER_PROFESSION,
		EmbercraftMod.id("pyrosmith"),
		new VillagerProfession(
			"pyrosmith",
			holder -> holder.is(PYROSMITH_POI_KEY),
			holder -> holder.is(PYROSMITH_POI_KEY),
			ImmutableSet.of(),
			ImmutableSet.of(),
			ModSounds.PYROSMITH_WORK
		)
	);

	private ModVillagers() {
	}

	public static void register() {
		// Level 1: Novice
		TradeOfferHelper.registerVillagerOffers(PYROSMITH, 1, factories -> {
			factories.add((entity, random) -> new MerchantOffer(
				new ItemCost(Items.COAL, 12), new ItemStack(ModItems.EMBER_CRYSTAL, 2), 12, 2, 0.05F
			));
			factories.add((entity, random) -> new MerchantOffer(
				new ItemCost(Items.EMERALD, 3), new ItemStack(ModItems.CINDER_APPLE, 1), 8, 2, 0.05F
			));
		});

		// Level 2: Apprentice
		TradeOfferHelper.registerVillagerOffers(PYROSMITH, 2, factories -> {
			factories.add((entity, random) -> new MerchantOffer(
				new ItemCost(Items.EMERALD, 4), Optional.of(new ItemCost(Items.IRON_INGOT, 2)), new ItemStack(ModItems.BLAZING_INGOT, 1), 10, 5, 0.05F
			));
			factories.add((entity, random) -> new MerchantOffer(
				new ItemCost(Items.EMERALD, 3), new ItemStack(ModItems.ASHBERRY, 4), 12, 4, 0.05F
			));
		});

		// Level 3: Journeyman (includes Ashen Sanctum Explorer Map!)
		TradeOfferHelper.registerVillagerOffers(PYROSMITH, 3, factories -> {
			factories.add((entity, random) -> new MerchantOffer(
				new ItemCost(Items.EMERALD, 6), new ItemStack(ModItems.EMBER_FLASK, 2), 6, 10, 0.05F
			));
			factories.add((entity, random) -> {
				ItemStack map = entity.level() instanceof ServerLevel sl
					? createAshenSanctumMap(sl, entity.blockPosition())
					: new ItemStack(Items.MAP);
				return new MerchantOffer(new ItemCost(Items.EMERALD, 14), Optional.of(new ItemCost(Items.COMPASS, 1)), map, 3, 15, 0.1F);
			});
		});

		// Level 4: Expert (mod enchantment book)
		TradeOfferHelper.registerVillagerOffers(PYROSMITH, 4, factories -> {
			factories.add((entity, random) -> {
				ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
				var enchRegistry = entity.level().registryAccess().registryOrThrow(Registries.ENCHANTMENT);
				var key = switch (random.nextInt(3)) {
					case 0 -> ModEnchantments.CINDER_BURST;
					case 1 -> ModEnchantments.HEAT_SIPHON;
					default -> ModEnchantments.MOLTEN_VEIN;
				};
				enchRegistry.getHolder(key).ifPresent(holder -> {
					ItemEnchantments.Mutable mut = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
					mut.set(holder, 1);
					book.set(DataComponents.STORED_ENCHANTMENTS, mut.toImmutable());
				});
				return new MerchantOffer(new ItemCost(Items.EMERALD, 18), Optional.of(new ItemCost(Items.BOOK, 1)), book, 3, 20, 0.15F);
			});
		});

		// Level 5: Master (Phoenix Nest Region Map — never sells boss relics!)
		TradeOfferHelper.registerVillagerOffers(PYROSMITH, 5, factories -> {
			factories.add((entity, random) -> {
				ItemStack map = entity.level() instanceof ServerLevel sl
					? createPhoenixNestHintMap(sl, entity.blockPosition())
					: new ItemStack(Items.MAP);
				return new MerchantOffer(new ItemCost(Items.EMERALD, 28), Optional.of(new ItemCost(Items.COMPASS, 1)), map, 1, 30, 0.2F);
			});
		});
	}

	public static ItemStack createAshenSanctumMap(ServerLevel level, BlockPos near) {
		int regX = Math.floorDiv(near.getX() >> 4, FireMechanics.ASHEN_SANCTUM_REGION_CHUNKS);
		int regZ = Math.floorDiv(near.getZ() >> 4, FireMechanics.ASHEN_SANCTUM_REGION_CHUNKS);
		int[] chunk = FireMechanics.computeAshenSanctumRegionChunk(level.getSeed(), regX, regZ);
		BlockPos target = new BlockPos((chunk[0] << 4) + 8, -24, (chunk[1] << 4) + 8);
		ItemStack map = MapItem.create(level, target.getX(), target.getZ(), (byte) 2, true, true);
		MapItemSavedData.addTargetDecoration(map, target, "+", MapDecorationTypes.TARGET_X);
		map.set(DataComponents.CUSTOM_NAME, Component.translatable("item.embercraft.ashen_sanctum_map"));
		return map;
	}

	public static ItemStack createPhoenixNestHintMap(ServerLevel level, BlockPos near) {
		int regX = Math.floorDiv(near.getX() >> 4, FireMechanics.PHOENIX_EGG_REGION_CHUNKS);
		int regZ = Math.floorDiv(near.getZ() >> 4, FireMechanics.PHOENIX_EGG_REGION_CHUNKS);
		int[] chunk = FireMechanics.computePhoenixEggRegionChunk(level.getSeed(), regX, regZ);
		BlockPos target = new BlockPos((chunk[0] << 4) + 8, 70, (chunk[1] << 4) + 8);
		ItemStack map = MapItem.create(level, target.getX(), target.getZ(), (byte) 3, true, true);
		MapItemSavedData.addTargetDecoration(map, target, "+", MapDecorationTypes.TARGET_X);
		map.set(DataComponents.CUSTOM_NAME, Component.translatable("item.embercraft.phoenix_nest_map"));
		return map;
	}
}
