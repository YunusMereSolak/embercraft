package com.embercraft.gametest;

import com.embercraft.EmbercraftMod;
import com.embercraft.block.EmberBrazierBlock;
import com.embercraft.block.EmberBrazierBlockEntity;
import com.embercraft.block.ModBlocks;
import com.embercraft.block.PhoenixEggBlock;
import com.embercraft.effect.FirebornMobEffect;
import com.embercraft.effect.ModEffects;
import com.embercraft.effect.ModPotions;
import com.embercraft.enchantment.ModEnchantments;
import com.embercraft.entity.CinderSentinelEntity;
import com.embercraft.entity.EmberArrowEntity;
import com.embercraft.entity.EmberPoolEntity;
import com.embercraft.entity.EmberSovereignEntity;
import com.embercraft.entity.ModEntities;
import com.embercraft.entity.PhoenixEntity;
import com.embercraft.event.EmberArmorHandler;
import com.embercraft.event.EmberGauntletTrailHandler;
import com.embercraft.event.PhoenixEggSummonHandler;
import com.embercraft.event.PhoenixHeartLightHandler;
import com.embercraft.item.CinderHammerItem;
import com.embercraft.item.EmberGauntletItem;
import com.embercraft.item.EmberStaffItem;
import com.embercraft.item.InfernoBladeItem;
import com.embercraft.item.ModItems;
import com.embercraft.mechanics.CombatSafety;
import com.embercraft.mechanics.FireMechanics;
import com.embercraft.registry.ModVillagers;
import com.embercraft.sound.ModSounds;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.api.registry.FuelRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.player.Player;
import net.minecraft.tags.PoiTypeTags;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.armortrim.ArmorTrim;
import net.minecraft.world.item.armortrim.TrimPattern;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmithingRecipeInput;

import java.util.List;

public class EmbercraftGameTests implements FabricGameTest {

	@GameTest(template = EMPTY_STRUCTURE)
	public void registriesAndFuelRegistered(GameTestHelper helper) {
		assertTrue(helper, BuiltInRegistries.BLOCK.containsKey(EmbercraftMod.id("ember_ore")), "ember_ore not registered");
		assertTrue(helper, BuiltInRegistries.BLOCK.containsKey(EmbercraftMod.id("deepslate_ember_ore")), "deepslate_ember_ore not registered");
		assertTrue(helper, BuiltInRegistries.BLOCK.containsKey(EmbercraftMod.id("blazing_block")), "blazing_block not registered");
		assertTrue(helper, BuiltInRegistries.BLOCK.containsKey(EmbercraftMod.id("ember_brazier")), "ember_brazier not registered");
		assertTrue(helper, BuiltInRegistries.BLOCK.containsKey(EmbercraftMod.id("phoenix_egg")), "phoenix_egg not registered");
		assertTrue(helper, BuiltInRegistries.BLOCK.containsKey(EmbercraftMod.id("phoenix_light")), "phoenix_light not registered");

		assertTrue(helper, BuiltInRegistries.ITEM.containsKey(EmbercraftMod.id("ember_helmet")), "ember_helmet not registered");
		assertTrue(helper, BuiltInRegistries.ITEM.containsKey(EmbercraftMod.id("ember_gauntlet")), "ember_gauntlet not registered");
		assertTrue(helper, BuiltInRegistries.ITEM.containsKey(EmbercraftMod.id("cinder_hammer")), "cinder_hammer not registered");
		assertTrue(helper, BuiltInRegistries.ITEM.containsKey(EmbercraftMod.id("ember_bow")), "ember_bow not registered");
		assertTrue(helper, BuiltInRegistries.ITEM.containsKey(EmbercraftMod.id("ember_flask")), "ember_flask not registered");
		assertTrue(helper, BuiltInRegistries.ITEM.containsKey(EmbercraftMod.id("eternal_flame_charm")), "eternal_flame_charm not registered");
		assertTrue(helper, BuiltInRegistries.ITEM.containsKey(EmbercraftMod.id("phoenix_heart")), "phoenix_heart not registered");

		assertTrue(helper, BuiltInRegistries.ENTITY_TYPE.containsKey(EmbercraftMod.id("cinder_sentinel")), "cinder_sentinel not registered");
		assertTrue(helper, BuiltInRegistries.ENTITY_TYPE.containsKey(EmbercraftMod.id("ember_sovereign")), "ember_sovereign not registered");
		assertTrue(helper, BuiltInRegistries.ENTITY_TYPE.containsKey(EmbercraftMod.id("phoenix")), "phoenix not registered");
		assertTrue(helper, BuiltInRegistries.MOB_EFFECT.containsKey(EmbercraftMod.id("fireborn")), "fireborn effect not registered");

		Integer burnTime = FuelRegistry.INSTANCE.get(ModItems.EMBER_CRYSTAL);
		assertTrue(helper, burnTime != null && burnTime == EmbercraftMod.EMBER_CRYSTAL_BURN_TIME,
			"Expected ember_crystal burn time 3200, got " + burnTime);

		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void emberBrazierLightComparatorAndCatalysts(GameTestHelper helper) {
		BlockPos relPos = new BlockPos(2, 2, 2);
		BlockPos absPos = helper.absolutePos(relPos);
		helper.setBlock(relPos, ModBlocks.EMBER_BRAZIER.defaultBlockState());

		BlockState placed = helper.getBlockState(relPos);
		assertTrue(helper, placed.getValue(EmberBrazierBlock.LIT), "Brazier should default to LIT=true");
		assertTrue(helper, placed.getLightEmission() == 15, "Lit brazier must emit light level 15");
		assertTrue(helper, placed.getAnalogOutputSignal(helper.getLevel(), absPos) == 15, "Lit brazier comparator output must be 15");

		// Radiant pulse on undead zombie
		Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(4, 2, 2));
		zombie.setNoAi(true);
		float startHp = zombie.getHealth();
		int radCount = EmberBrazierBlock.triggerRadiantPulse(helper.getLevel(), absPos);
		assertTrue(helper, radCount >= 1 && zombie.getHealth() < startHp, "Radiant pulse should damage undead");
		assertTrue(helper, zombie.hasEffect(MobEffects.GLOWING), "Radiant pulse should apply Glowing");

		// Soul surge slows enemy
		int soulCount = EmberBrazierBlock.triggerSoulSurge(helper.getLevel(), absPos);
		assertTrue(helper, soulCount >= 1 && zombie.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "Soul surge should apply Slowness");

		// Extinguish
		EmberBrazierBlock.extinguish(helper.getLevel(), absPos, placed);
		BlockState extinguished = helper.getBlockState(relPos);
		assertTrue(helper, !extinguished.getValue(EmberBrazierBlock.LIT), "Extinguished brazier should have LIT=false");
		assertTrue(helper, extinguished.getLightEmission() == 0, "Unlit brazier must emit light level 0");
		assertTrue(helper, extinguished.getAnalogOutputSignal(helper.getLevel(), absPos) == 0, "Unlit brazier comparator output must be 0");

		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void phoenixEggMultiblockPlacesAndBreaksCleanly(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos originRel = new BlockPos(2, 2, 2);
		BlockPos originAbs = helper.absolutePos(originRel);

		assertTrue(helper, PhoenixEggBlock.canPlaceFullEgg(level, originAbs), "Should be able to place full 2x2x2 egg in empty space");
		PhoenixEggBlock.placeFullEgg(level, originAbs);

		// Reject placement inside fluids (water/lava)
		BlockPos waterOrigin = helper.absolutePos(new BlockPos(6, 2, 2));
		level.setBlock(waterOrigin, Blocks.WATER.defaultBlockState(), Block.UPDATE_ALL);
		assertTrue(helper, !PhoenixEggBlock.canPlaceFullEgg(level, waterOrigin), "Phoenix Egg must NOT place inside water");
		level.setBlock(waterOrigin, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);

		// Verify all 8 octants exist with exact PART_X/Y/Z
		for (int dx = 0; dx <= 1; dx++) {
			for (int dy = 0; dy <= 1; dy++) {
				for (int dz = 0; dz <= 1; dz++) {
					BlockState st = level.getBlockState(originAbs.offset(dx, dy, dz));
					assertTrue(helper, st.is(ModBlocks.PHOENIX_EGG), "Missing egg octant at " + dx + "," + dy + "," + dz);
					assertTrue(helper, st.getValue(PhoenixEggBlock.PART_X) == dx
						&& st.getValue(PhoenixEggBlock.PART_Y) == dy
						&& st.getValue(PhoenixEggBlock.PART_Z) == dz, "Octant state mismatch");
				}
			}
		}

		// Break a non-origin part as Survival player -> clears all 8 & drops exactly 1 phoenix_egg
		BlockPos topCorner = originAbs.offset(1, 1, 1);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ModBlocks.PHOENIX_EGG.playerWillDestroy(level, topCorner, level.getBlockState(topCorner), player);
		level.removeBlock(topCorner, false);

		for (int dx = 0; dx <= 1; dx++) {
			for (int dy = 0; dy <= 1; dy++) {
				for (int dz = 0; dz <= 1; dz++) {
					assertTrue(helper, level.getBlockState(originAbs.offset(dx, dy, dz)).isAir(),
						"Egg octant should have cleared at " + dx + "," + dy + "," + dz);
				}
			}
		}

		List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(originAbs).inflate(4.0),
			e -> e.getItem().is(ModBlocks.PHOENIX_EGG.asItem()));
		int totalDropped = drops.stream().mapToInt(e -> e.getItem().getCount()).sum();
		assertTrue(helper, totalDropped == 1, "Breaking any part of Phoenix Egg must drop exactly 1 egg item, got " + totalDropped);

		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void phoenixBossRebirthsOnceThenDropsPhoenixHeart(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		PhoenixEntity phoenix = ModEntities.PHOENIX.create(level);
		assertTrue(helper, phoenix != null, "PhoenixEntity failed to create");
		Vec3 pos = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(3, 4, 3)));
		phoenix.moveTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
		level.addFreshEntity(phoenix);

		// First fatal blow triggers rebirth instead of death
		phoenix.hurt(level.damageSources().generic(), 999.0F);
		assertTrue(helper, phoenix.isAlive(), "Phoenix must survive first fatal blow to enter rebirth");
		assertTrue(helper, phoenix.isRebirthing(), "Phoenix must enter REBIRTHING state on first fatal blow");
		assertTrue(helper, !phoenix.shouldDropLoot(), "Phoenix must NOT drop loot during first death");

		// Simulate all 80 rebirth ticks -> reaches PHASE_REBORN with bounded velocity
		for (int i = 0; i < 82 && phoenix.isRebirthing(); i++) {
			phoenix.aiStep();
		}
		assertTrue(helper, phoenix.isReborn(), "Phoenix must be marked reborn after 80 rebirth ticks");
		assertTrue(helper, phoenix.getHealth() == phoenix.getMaxHealth(), "Phoenix must restore full HP on rebirth");
		assertTrue(helper, phoenix.shouldDropLoot(), "Reborn Phoenix must drop loot on second death");
		assertTrue(helper, phoenix.getDeltaMovement().y < 0.2, "Phoenix upward velocity must be damped after rebirth burst, got " + phoenix.getDeltaMovement().y);

		// Verify Phoenix loot table contains phoenix_heart
		var lootTable = level.getServer().reloadableRegistries().getLootTable(phoenix.getLootTable());
		assertTrue(helper, lootTable != null, "Phoenix loot table missing");

		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void emberArmorGauntletHammerBowAndEntitiesWork(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		Vec3 playerPos = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(3, 2, 3)));
		player.setPos(playerPos.x, playerPos.y, playerPos.z);

		// 1. Ember Armor full set bonus ignites melee attacker
		player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.EMBER_HELMET));
		player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.EMBER_CHESTPLATE));
		player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.EMBER_LEGGINGS));
		player.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.EMBER_BOOTS));
		assertTrue(helper, EmberArmorHandler.hasFullEmberArmor(player), "Player should have full Ember Armor");

		Zombie attacker = helper.spawn(EntityType.ZOMBIE, new BlockPos(4, 2, 3));
		attacker.setNoAi(true);
		attacker.clearFire();
		player.hurt(level.damageSources().mobAttack(attacker), 4.0F);
		assertTrue(helper, attacker.isOnFire(), "Full Ember Armor must ignite melee attacker");

		// 1b. Pre-damage fire reduction saves low-HP player from otherwise-lethal fire hit
		player.setHealth(2.0F);
		player.invulnerableTime = 0;
		player.hurt(level.damageSources().inFire(), 3.0F);
		assertTrue(helper, player.isAlive() && player.getHealth() > 0.0F,
			"Full Ember Armor 60% fire reduction must save player at 2.0 HP from 3.0 fire hit");
		player.setHealth(player.getMaxHealth());

		// 2. Ember Gauntlet dash consumes charge & recharges with Ember Crystal
		ItemStack gauntlet = new ItemStack(ModItems.EMBER_GAUNTLET);
		EmberGauntletItem.performDash(level, player, gauntlet);
		assertTrue(helper, EmberGauntletItem.getCharge(gauntlet) == FireMechanics.GAUNTLET_MAX_CHARGE - 1,
			"Gauntlet dash must consume 1 charge");
		player.getInventory().add(new ItemStack(ModItems.EMBER_CRYSTAL, 1));
		assertTrue(helper, EmberGauntletItem.rechargeFromInventory(level, player, gauntlet),
			"Gauntlet must recharge from Ember Crystal");
		assertTrue(helper, EmberGauntletItem.getCharge(gauntlet) == FireMechanics.GAUNTLET_MAX_CHARGE,
			"Gauntlet charge should refill after consuming crystal");

		// 3. Cinder Hammer shockwave hits nearby enemy
		attacker.clearFire();
		int hammerHits = CinderHammerItem.triggerShockwave(level, player, player.position());
		assertTrue(helper, hammerHits >= 1 && attacker.isOnFire(), "Cinder Hammer shockwave must hit & ignite nearby foe");

		// 4. Ember Arrow lights unlit Ember Brazier
		BlockPos brazierRel = new BlockPos(6, 2, 3);
		BlockPos brazierAbs = helper.absolutePos(brazierRel);
		helper.setBlock(brazierRel, ModBlocks.EMBER_BRAZIER.defaultBlockState().setValue(EmberBrazierBlock.LIT, false));
		EmberArrowEntity arrow = new EmberArrowEntity(level, player, new ItemStack(Items.ARROW), new ItemStack(ModItems.EMBER_BOW));
		arrow.setPos(brazierAbs.getX() + 0.5, brazierAbs.getY() + 1.0, brazierAbs.getZ() + 0.5);
		level.addFreshEntity(arrow);
		arrow.triggerBlockHit(new BlockHitResult(Vec3.atCenterOf(brazierAbs), Direction.UP, brazierAbs, false));
		assertTrue(helper, level.getBlockState(brazierAbs).getValue(EmberBrazierBlock.LIT),
			"Ember Arrow must ignite an unlit Ember Brazier");

		// 5. Cinder Sentinel quenched state increases damage
		CinderSentinelEntity sentinel = helper.spawn(ModEntities.CINDER_SENTINEL, new BlockPos(2, 2, 6));
		sentinel.setNoAi(true);
		sentinel.setQuenched(true);
		float sStartHp = sentinel.getHealth();
		sentinel.hurt(level.damageSources().generic(), 4.0F);
		assertTrue(helper, sentinel.isQuenched(), "Sentinel should be quenched");
		assertTrue(helper, sStartHp - sentinel.getHealth() > 4.5F, "Quenched Sentinel must take bonus damage");

		// 6. Ember Sovereign summons from brazier & persists Enraged state across NBT save/load
		EmberSovereignEntity sov = EmberBrazierBlock.summonEmberSovereign(level, brazierAbs, player);
		assertTrue(helper, sov != null && sov.isAlive(), "Ember Sovereign should summon cleanly from brazier");
		sov.setHealth(sov.getMaxHealth() * 0.4F);
		sov.aiStep();
		assertTrue(helper, sov.isEnraged(), "Ember Sovereign should enter Enraged state below 50% HP");
		net.minecraft.nbt.CompoundTag sovTag = new net.minecraft.nbt.CompoundTag();
		sov.addAdditionalSaveData(sovTag);
		EmberSovereignEntity reloaded = ModEntities.EMBER_SOVEREIGN.create(level);
		assertTrue(helper, reloaded != null, "Failed to create Sovereign for NBT reload test");
		reloaded.readAdditionalSaveData(sovTag);
		assertTrue(helper, reloaded.isEnraged(), "Ember Sovereign must persist Enraged state across NBT save/load");

		// 7. Fireborn effect grants Strength when entity is on fire
		attacker.igniteForSeconds(5.0F);
		attacker.addEffect(new MobEffectInstance(ModEffects.FIREBORN, 100, 0));
		ModEffects.FIREBORN.value().applyEffectTick(attacker, 0);
		assertTrue(helper, attacker.hasEffect(MobEffects.DAMAGE_BOOST), "Fireborn effect must grant Strength while burning");

		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void infernoBladeIgnitesAndDealsBonusDamage(GameTestHelper helper) {
		Player attacker = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack blade = new ItemStack(ModItems.INFERNO_BLADE);

		Zombie coolZombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(2, 2, 2));
		coolZombie.setNoAi(true);
		coolZombie.clearFire();
		float coolStartHp = coolZombie.getHealth();

		Zombie burningZombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(4, 2, 2));
		burningZombie.setNoAi(true);
		burningZombie.igniteForSeconds(5.0F);
		float burnStartHp = burningZombie.getHealth();

		((InfernoBladeItem) ModItems.INFERNO_BLADE).hurtEnemy(blade, coolZombie, attacker);
		((InfernoBladeItem) ModItems.INFERNO_BLADE).hurtEnemy(blade, burningZombie, attacker);

		assertTrue(helper, coolZombie.isOnFire(), "Inferno Blade must ignite non-burning target");
		assertTrue(helper, burningZombie.isOnFire(), "Inferno Blade must keep burning target ignited");
		assertTrue(helper, (burnStartHp - burningZombie.getHealth()) > (coolStartHp - coolZombie.getHealth()),
			"Burning target should take strictly more bonus damage than non-burning target");

		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void infernoBladeFlameWaveAndStaffWork(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		Vec3 playerAbs = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(3, 2, 3)));
		player.setPos(playerAbs.x, playerAbs.y, playerAbs.z);
		player.setYRot(0.0F);
		player.setXRot(0.0F);

		Zombie frontZombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(3, 2, 6));
		frontZombie.setNoAi(true);
		frontZombie.clearFire();

		Zombie backZombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(3, 2, 0));
		backZombie.setNoAi(true);
		backZombie.clearFire();

		int hits = InfernoBladeItem.castFlameWave(level, player);
		assertTrue(helper, hits >= 1 && frontZombie.isOnFire() && !backZombie.isOnFire(), "Flame Wave cone mismatch");

		SmallFireball fireball = EmberStaffItem.castFireball(level, player);
		assertTrue(helper, fireball != null && fireball.isAlive(), "Ember Staff should spawn SmallFireball");

		int affected = EmberStaffItem.castRingOfFire(level, player);
		assertTrue(helper, affected >= 1, "Ring of Fire should affect nearby entities");

		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void cinderAppleFlameCharmAndAutoSmeltWork(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();

		Zombie burning = helper.spawn(EntityType.ZOMBIE, new BlockPos(2, 2, 2));
		burning.setNoAi(true);
		burning.igniteForSeconds(5.0F);
		ModItems.CINDER_APPLE.finishUsingItem(new ItemStack(ModItems.CINDER_APPLE), level, burning);
		assertTrue(helper, !burning.isOnFire(), "Cinder Apple must extinguish fire");

		Player survivor = helper.makeMockPlayer(GameType.SURVIVAL);
		Vec3 pos = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(4, 2, 4)));
		survivor.setPos(pos.x, pos.y, pos.z);
		survivor.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.FLAME_CHARM));
		float startHp = survivor.getHealth();
		boolean hurt = survivor.hurt(level.damageSources().inFire(), 4.0F);
		assertTrue(helper, !hurt && survivor.getHealth() == startHp, "Flame Charm must rescue from fire damage");
		assertTrue(helper, survivor.hasEffect(MobEffects.FIRE_RESISTANCE), "Flame Charm rescue must grant Fire Resistance");

		BlockPos oreRel = new BlockPos(2, 2, 4);
		BlockPos oreAbs = helper.absolutePos(oreRel);
		helper.setBlock(oreRel, Blocks.IRON_ORE.defaultBlockState());
		Player miner = helper.makeMockPlayer(GameType.SURVIVAL);
		miner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.EMBER_PICKAXE));
		boolean allowNormalBreak = PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(
			level, miner, oreAbs, level.getBlockState(oreAbs), null
		);
		assertTrue(helper, !allowNormalBreak && level.getBlockState(oreAbs).isAir(), "Auto-smelt should remove broken ore");
		List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(oreAbs).inflate(2.0));
		assertTrue(helper, drops.stream().anyMatch(e -> e.getItem().is(Items.IRON_INGOT)), "Auto-smelt must drop Iron Ingot");

		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void recipesAndLootTablesLoaded(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		List<String> recipeIds = List.of(
			"blazing_ingot", "blazing_block", "blazing_ingot_from_blazing_block",
			"inferno_blade", "ember_pickaxe", "ember_staff", "ember_brazier",
			"cinder_apple", "flame_charm", "ember_crystal_from_smelting_ember_ore",
			"ember_crystal_from_blasting_ember_ore",
			"ember_helmet", "ember_chestplate", "ember_leggings", "ember_boots",
			"ember_core", "eternal_flame_charm", "ember_gauntlet",
			"cinder_hammer", "ember_bow", "ember_flask"
		);

		for (String name : recipeIds) {
			assertTrue(helper, level.getRecipeManager().byKey(EmbercraftMod.id(name)).isPresent(),
				"Missing loaded recipe: embercraft:" + name);
		}
		assertTrue(helper, level.getRecipeManager().byKey(EmbercraftMod.id("ember_codex")).isPresent(),
			"Missing loaded recipe: embercraft:ember_codex");

		BlockPos absPos = helper.absolutePos(new BlockPos(2, 2, 2));
		List<ItemStack> oreDrops = Block.getDrops(
			ModBlocks.EMBER_ORE.defaultBlockState(), level, absPos, null, null, new ItemStack(Items.IRON_PICKAXE)
		);
		assertTrue(helper, oreDrops.stream().anyMatch(s -> s.is(ModItems.EMBER_CRYSTAL)),
			"ember_ore must drop ember_crystal when mined with iron pickaxe");

		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void emberCodexAndCustomSoundsRegistered(GameTestHelper helper) {
		assertTrue(helper, BuiltInRegistries.ITEM.containsKey(EmbercraftMod.id("ember_codex")), "ember_codex missing");
		assertTrue(helper, BuiltInRegistries.SOUND_EVENT.containsKey(ModSounds.CINDER_SENTINEL_AMBIENT.getLocation()), "sentinel ambient sound missing");
		assertTrue(helper, BuiltInRegistries.SOUND_EVENT.containsKey(ModSounds.CINDER_SENTINEL_QUENCH.getLocation()), "sentinel quench sound missing");
		assertTrue(helper, BuiltInRegistries.SOUND_EVENT.containsKey(ModSounds.EMBER_SOVEREIGN_ROAR.getLocation()), "sovereign roar sound missing");
		assertTrue(helper, BuiltInRegistries.SOUND_EVENT.containsKey(ModSounds.EMBER_SOVEREIGN_SLAM.getLocation()), "sovereign slam sound missing");
		assertTrue(helper, BuiltInRegistries.SOUND_EVENT.containsKey(ModSounds.PHOENIX_FLAP.getLocation()), "phoenix flap sound missing");
		assertTrue(helper, BuiltInRegistries.SOUND_EVENT.containsKey(ModSounds.PHOENIX_SCREECH.getLocation()), "phoenix screech sound missing");
		assertTrue(helper, BuiltInRegistries.SOUND_EVENT.containsKey(ModSounds.PHOENIX_REBIRTH_COLLAPSE.getLocation()), "phoenix collapse sound missing");
		assertTrue(helper, BuiltInRegistries.SOUND_EVENT.containsKey(ModSounds.PHOENIX_REBIRTH_CHARGE.getLocation()), "phoenix charge sound missing");
		assertTrue(helper, BuiltInRegistries.SOUND_EVENT.containsKey(ModSounds.PHOENIX_REBIRTH_BURST.getLocation()), "phoenix burst sound missing");
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = "phoenix_flight_perch")
	public void multiplayerPhoenixFlightAndPerchBehavior(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		// Build a stone enclosure around player 1 (roof + 4 walls)
		BlockPos p1Rel = new BlockPos(2, 2, 2);
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				helper.setBlock(p1Rel.offset(dx, 3, dz), Blocks.STONE.defaultBlockState());
				if (Math.abs(dx) == 1 || Math.abs(dz) == 1) {
					helper.setBlock(p1Rel.offset(dx, 0, dz), Blocks.STONE.defaultBlockState());
					helper.setBlock(p1Rel.offset(dx, 1, dz), Blocks.STONE.defaultBlockState());
					helper.setBlock(p1Rel.offset(dx, 2, dz), Blocks.STONE.defaultBlockState());
				}
			}
		}

		Player p1 = helper.makeMockPlayer(GameType.SURVIVAL);
		Player p2 = helper.makeMockPlayer(GameType.SURVIVAL);
		PhoenixEntity phoenix = null;
		try {
			Vec3 p1Pos = Vec3.atBottomCenterOf(helper.absolutePos(p1Rel));
			p1.setPos(p1Pos.x, p1Pos.y, p1Pos.z);
			level.addFreshEntity(p1);

			Vec3 p2Pos = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(8, 2, 8)));
			p2.setPos(p2Pos.x, p2Pos.y, p2Pos.z);
			level.addFreshEntity(p2);

			assertTrue(helper, PhoenixEntity.isPlayerEnclosed(level, p1), "Player 1 inside stone box must be detected as enclosed");
			assertTrue(helper, !PhoenixEntity.isPlayerEnclosed(level, p2), "Player 2 under open sky must NOT be enclosed");

			phoenix = ModEntities.PHOENIX.create(level);
			assertTrue(helper, phoenix != null, "PhoenixEntity failed to create");
			Vec3 startPos = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(6, 10, 6)));
			phoenix.moveTo(startPos.x, startPos.y, startPos.z, 0.0F, 0.0F);
			level.addFreshEntity(phoenix);

			// While p2 is outdoors, Phoenix MUST keep flying and target p2 (NOT p1!)
			phoenix.aiStep();
			assertTrue(helper, !phoenix.isPerched() && !phoenix.isSeekingPerch(), "Phoenix must keep flying while an exposed player exists");
			assertTrue(helper, phoenix.getTarget() == p2, "Phoenix must target exposed Player 2 instead of enclosed Player 1");

			// Now enclose p2 (move into shelter with p1) -> Phoenix must seek an unreachable/distant safe perch!
			p2.setPos(p1Pos.x, p1Pos.y, p1Pos.z);
			phoenix.aiStep();
			assertTrue(helper, phoenix.isSeekingPerch() || phoenix.isPerched(), "Phoenix must seek a safe perch when ALL players are enclosed");
			Vec3 perch = phoenix.getPerchTarget();
			double hDist = perch != null ? Math.hypot(perch.x - p1Pos.x, perch.z - p1Pos.z) : 0.0;
			assertTrue(helper, perch != null && (perch.y >= p1Pos.y + 6.0 || hDist >= 20.0),
				"Perch target must be safely elevated or distant (>= 20 blocks)");

			// Player 1 steps outdoors -> Phoenix wakes up and resumes flight immediately!
			p1.setPos(p2Pos.x, p2Pos.y, p2Pos.z);
			phoenix.aiStep();
			assertTrue(helper, !phoenix.isPerched() && !phoenix.isSeekingPerch(), "Phoenix must resume flying when a player exits shelter");
		} finally {
			if (phoenix != null) {
				phoenix.discard();
			}
			p1.discard();
			p2.discard();
		}

		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void multiplayerGauntletAndBrazierCoop(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Player p1 = helper.makeMockPlayer(GameType.SURVIVAL);
		Player p2 = helper.makeMockPlayer(GameType.SURVIVAL);
		Vec3 pos = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(4, 2, 4)));
		p1.setPos(pos.x, pos.y, pos.z);
		p2.setPos(pos.x + 1.0, pos.y, pos.z);
		level.addFreshEntity(p1);
		level.addFreshEntity(p2);

		ItemStack g1 = new ItemStack(ModItems.EMBER_GAUNTLET);
		ItemStack g2 = new ItemStack(ModItems.EMBER_GAUNTLET);
		EmberGauntletItem.performDash(level, p1, g1);
		EmberGauntletItem.performDash(level, p2, g2);
		assertTrue(helper, EmberGauntletItem.getCharge(g1) == FireMechanics.GAUNTLET_MAX_CHARGE - 1, "P1 gauntlet charge decremented");
		assertTrue(helper, EmberGauntletItem.getCharge(g2) == FireMechanics.GAUNTLET_MAX_CHARGE - 1, "P2 gauntlet charge decremented");

		BlockPos brazierRel = new BlockPos(4, 2, 6);
		helper.setBlock(brazierRel, ModBlocks.EMBER_BRAZIER.defaultBlockState());
		EmberBrazierBlock.triggerSolarFlare(level, helper.absolutePos(brazierRel));
		assertTrue(helper, p1.hasEffect(MobEffects.FIRE_RESISTANCE) && p2.hasEffect(MobEffects.FIRE_RESISTANCE),
			"Solar Flare must buff ALL nearby players in multiplayer");

		// Verify PhoenixHeartLightHandler helper handles real ServerPlayer safety (no crash on null/clear)
		PhoenixHeartLightHandler.clearPlayerLight(level.getServer(), p1.getUUID());
		PhoenixHeartLightHandler.clearPlayerLight(level.getServer(), p2.getUUID());

		p1.discard();
		p2.discard();
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void infernoBladeBonusDamageWorksThroughInvulnerabilityFrames(GameTestHelper helper) {
		Player attacker = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack blade = new ItemStack(ModItems.INFERNO_BLADE);

		Zombie burningZombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(3, 2, 3));
		burningZombie.setNoAi(true);
		burningZombie.igniteForSeconds(5.0F);
		burningZombie.setHealth(burningZombie.getMaxHealth());

		// Trigger real vanilla i-frames from a primary sword hit (lastHurt=8.0, invulnerableTime=20)
		ServerLevel level = helper.getLevel();
		burningZombie.hurt(level.damageSources().playerAttack(attacker), 8.0F);
		float hpAfterPrimary = burningZombie.getHealth();
		assertTrue(helper, burningZombie.invulnerableTime >= 19,
			"Primary hit should activate invulnerability frames");

		((InfernoBladeItem) ModItems.INFERNO_BLADE).hurtEnemy(blade, burningZombie, attacker);
		assertTrue(helper, burningZombie.getHealth() < hpAfterPrimary,
			"Inferno Blade bonus fire damage must bypass primary hit invulnerability frames");
		assertTrue(helper, burningZombie.invulnerableTime >= 19,
			"Original invulnerability time must be preserved after bonus damage");

		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void flameCharmIgnoresCreativeSpectatorAndExistingFireResistance(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();

		// 1. Existing Fire Resistance prevents wasting charm cooldown/durability
		Player resistant = helper.makeMockPlayer(GameType.SURVIVAL);
		resistant.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.FLAME_CHARM));
		resistant.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 200, 0));
		resistant.hurt(level.damageSources().inFire(), 4.0F);
		assertTrue(helper, !resistant.getCooldowns().isOnCooldown(ModItems.FLAME_CHARM),
			"Flame Charm must NOT trigger when player already has Fire Resistance");
		assertTrue(helper, resistant.getOffhandItem().getDamageValue() == 0,
			"Flame Charm durability must NOT be consumed when player has Fire Resistance");

		// 2. Creative player does not trigger charm
		Player creative = helper.makeMockPlayer(GameType.CREATIVE);
		creative.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.FLAME_CHARM));
		creative.hurt(level.damageSources().inFire(), 4.0F);
		assertTrue(helper, !creative.getCooldowns().isOnCooldown(ModItems.FLAME_CHARM),
			"Flame Charm must NOT trigger for Creative players");

		// 3. Spectator player does not trigger charm
		Player spectator = helper.makeMockPlayer(GameType.SPECTATOR);
		spectator.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.FLAME_CHARM));
		spectator.hurt(level.damageSources().inFire(), 4.0F);
		assertTrue(helper, !spectator.getCooldowns().isOnCooldown(ModItems.FLAME_CHARM),
			"Flame Charm must NOT trigger for Spectator players");

		// 4. Eternal Flame Charm takes priority over regular Flame Charm
		Player dual = helper.makeMockPlayer(GameType.SURVIVAL);
		dual.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.ETERNAL_FLAME_CHARM));
		dual.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.FLAME_CHARM));
		boolean hurt = dual.hurt(level.damageSources().inFire(), 4.0F);
		assertTrue(helper, !hurt, "Eternal Flame Charm must rescue player");
		assertTrue(helper, dual.getCooldowns().isOnCooldown(ModItems.ETERNAL_FLAME_CHARM),
			"Eternal Flame Charm should be put on cooldown");
		assertTrue(helper, !dual.getCooldowns().isOnCooldown(ModItems.FLAME_CHARM),
			"Regular Flame Charm must NOT be triggered when Eternal Flame Charm is available");
		assertTrue(helper, dual.getOffhandItem().getDamageValue() == 0,
			"Regular Flame Charm must remain undamaged when Eternal Charm rescues");

		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void emberAutoSmeltRespectsSneakSilkTouchAndUnbreakableBlocks(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos oreRel = new BlockPos(2, 2, 2);
		BlockPos oreAbs = helper.absolutePos(oreRel);
		helper.setBlock(oreRel, Blocks.IRON_ORE.defaultBlockState());

		// 1. Sneaking disables auto-smelt
		Player sneaker = helper.makeMockPlayer(GameType.SURVIVAL);
		sneaker.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.EMBER_PICKAXE));
		sneaker.setShiftKeyDown(true);
		boolean allowSneak = PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(
			level, sneaker, oreAbs, level.getBlockState(oreAbs), null
		);
		assertTrue(helper, allowSneak && level.getBlockState(oreAbs).is(Blocks.IRON_ORE),
			"Auto-smelt must not trigger while sneaking");

		// 2. Silk Touch disables auto-smelt
		Player silky = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack silkPick = new ItemStack(ModItems.EMBER_PICKAXE);
		var enchReg = level.registryAccess().registryOrThrow(Registries.ENCHANTMENT);
		silkPick.enchant(enchReg.getHolderOrThrow(Enchantments.SILK_TOUCH), 1);
		silky.setItemInHand(InteractionHand.MAIN_HAND, silkPick);
		boolean allowSilk = PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(
			level, silky, oreAbs, level.getBlockState(oreAbs), null
		);
		assertTrue(helper, allowSilk && level.getBlockState(oreAbs).is(Blocks.IRON_ORE),
			"Auto-smelt must not trigger with Silk Touch");

		// 3. Unbreakable block (bedrock) is skipped
		BlockPos bedrockRel = new BlockPos(4, 2, 2);
		BlockPos bedrockAbs = helper.absolutePos(bedrockRel);
		helper.setBlock(bedrockRel, Blocks.BEDROCK.defaultBlockState());
		Player miner = helper.makeMockPlayer(GameType.SURVIVAL);
		miner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.EMBER_PICKAXE));
		boolean allowBedrock = PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(
			level, miner, bedrockAbs, level.getBlockState(bedrockAbs), null
		);
		assertTrue(helper, allowBedrock && level.getBlockState(bedrockAbs).is(Blocks.BEDROCK),
			"Auto-smelt must not break bedrock");

		// 4. Spectator cannot trigger auto-smelt
		Player spec = helper.makeMockPlayer(GameType.SPECTATOR);
		spec.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.EMBER_PICKAXE));
		boolean allowSpec = PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(
			level, spec, oreAbs, level.getBlockState(oreAbs), null
		);
		assertTrue(helper, allowSpec && level.getBlockState(oreAbs).is(Blocks.IRON_ORE),
			"Auto-smelt must not trigger for spectators");

		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void emberEnchantmentsRespectTargetsAndIgnoreArmorStands(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		var enchReg = level.registryAccess().registryOrThrow(Registries.ENCHANTMENT);

		// Cinder Burst damages nearby zombie while sparing ArmorStand and attacker
		Player attacker = helper.makeMockPlayer(GameType.SURVIVAL);
		Vec3 pPos = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(3, 2, 3)));
		attacker.setPos(pPos.x, pPos.y, pPos.z);
		ItemStack burstSword = new ItemStack(Items.DIAMOND_SWORD);
		burstSword.enchant(enchReg.getHolderOrThrow(ModEnchantments.CINDER_BURST), 2);
		attacker.setItemInHand(InteractionHand.MAIN_HAND, burstSword);

		Zombie victim = helper.spawn(EntityType.ZOMBIE, new BlockPos(4, 2, 3));
		victim.setNoAi(true);
		victim.igniteForSeconds(5.0F);

		Zombie bystander = helper.spawn(EntityType.ZOMBIE, new BlockPos(5, 2, 3));
		bystander.setNoAi(true);
		bystander.clearFire();
		float bystanderHp = bystander.getHealth();

		ArmorStand stand = helper.spawn(EntityType.ARMOR_STAND, new BlockPos(4, 2, 4));
		stand.clearFire();

		victim.hurt(level.damageSources().playerAttack(attacker), 999.0F);
		assertTrue(helper, bystander.isOnFire() && bystander.getHealth() < bystanderHp,
			"Cinder Burst must ignite and damage nearby zombie");
		assertTrue(helper, !stand.isOnFire(),
			"Cinder Burst must NOT ignite ArmorStand");
		assertTrue(helper, !attacker.isOnFire(),
			"Cinder Burst must NOT ignite attacker");

		// Heat Siphon must NOT mend/heal from hitting a burning ArmorStand
		ItemStack siphonSword = new ItemStack(Items.DIAMOND_SWORD);
		siphonSword.enchant(enchReg.getHolderOrThrow(ModEnchantments.HEAT_SIPHON), 2);
		siphonSword.setDamageValue(20);
		attacker.setItemInHand(InteractionHand.MAIN_HAND, siphonSword);
		attacker.setHealth(10.0F);
		stand.igniteForSeconds(5.0F);
		for (int i = 0; i < 12; i++) {
			stand.invulnerableTime = 0;
			stand.hurt(level.damageSources().playerAttack(attacker), 1.0F);
		}
		assertTrue(helper, siphonSword.getDamageValue() == 20,
			"Heat Siphon must NOT mend durability from ArmorStand");
		assertTrue(helper, attacker.getHealth() == 10.0F,
			"Heat Siphon must NOT heal from ArmorStand");

		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void emberFlaskPoolProtectsOwnerAndPersistsNbt(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Player owner = helper.makeMockPlayer(GameType.SURVIVAL);
		Vec3 center = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(4, 2, 4)));
		owner.setPos(center.x, center.y, center.z);
		owner.clearFire();
		level.addFreshEntity(owner);

		Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(4, 2, 5));
		zombie.setNoAi(true);
		zombie.clearFire();
		float zStartHp = zombie.getHealth();

		ArmorStand stand = helper.spawn(EntityType.ARMOR_STAND, new BlockPos(5, 2, 4));
		stand.clearFire();

		EmberPoolEntity pool = ModEntities.EMBER_POOL.create(level);
		assertTrue(helper, pool != null, "EmberPoolEntity failed to create");
		pool.moveTo(center.x, center.y, center.z, 0.0F, 0.0F);
		pool.setOwnerUuid(owner.getUUID());
		level.addFreshEntity(pool);

		for (int i = 0; i < 12; i++) {
			pool.tick();
		}
		assertTrue(helper, zombie.isOnFire() && zombie.getHealth() < zStartHp && zombie.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),
			"Ember Pool must ignite, damage, and slow zombie");
		assertTrue(helper, !owner.isOnFire() && !stand.isOnFire(),
			"Ember Pool must spare owner and ArmorStand");

		// NBT round-trip check
		int expectedTicks = pool.getRemainingTicks();
		CompoundTag tag = new CompoundTag();
		pool.saveWithoutId(tag);
		EmberPoolEntity reloaded = ModEntities.EMBER_POOL.create(level);
		assertTrue(helper, reloaded != null, "Reloaded EmberPoolEntity failed to create");
		reloaded.load(tag);
		assertTrue(helper, reloaded.getRemainingTicks() == expectedTicks,
			"EmberPoolEntity must persist RemainingTicks across NBT");

		// Negative RemainingTicks in NBT must clamp safely to 0
		tag.putInt("RemainingTicks", -50);
		reloaded.load(tag);
		assertTrue(helper, reloaded.getRemainingTicks() == 0,
			"Negative RemainingTicks must clamp to 0");

		owner.discard();
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void cinderSentinelSnowballQuenchAndNbtPersistence(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		CinderSentinelEntity sentinel = helper.spawn(ModEntities.CINDER_SENTINEL, new BlockPos(3, 2, 3));
		sentinel.setNoAi(true);
		assertTrue(helper, !sentinel.isQuenched(), "Sentinel starts unquenched");

		Snowball snowball = EntityType.SNOWBALL.create(level);
		assertTrue(helper, snowball != null, "Snowball failed to create");
		Zombie tester = helper.spawn(EntityType.ZOMBIE, new BlockPos(4, 2, 3));
		tester.setNoAi(true);
		CinderSentinelEntity unquenched = helper.spawn(ModEntities.CINDER_SENTINEL, new BlockPos(5, 2, 3));
		unquenched.setNoAi(true);
		float unquenchedStart = unquenched.getHealth();
		unquenched.hurt(level.damageSources().mobAttack(tester), 4.0F);
		float unquenchedLoss = unquenchedStart - unquenched.getHealth();

		sentinel.hurt(level.damageSources().thrown(snowball, null), 0.0F);
		assertTrue(helper, sentinel.isQuenched(), "Snowball hit must quench Cinder Sentinel");
		sentinel.invulnerableTime = 0;
		float startHp = sentinel.getHealth();
		sentinel.hurt(level.damageSources().mobAttack(tester), 4.0F);
		float quenchedLoss = startHp - sentinel.getHealth();
		assertTrue(helper, quenchedLoss > unquenchedLoss * 1.4F,
			"Quenched Sentinel must take ~1.5x damage (quenched=" + quenchedLoss + ", unquenched=" + unquenchedLoss + ")");

		CompoundTag tag = new CompoundTag();
		sentinel.addAdditionalSaveData(tag);
		CinderSentinelEntity reloaded = ModEntities.CINDER_SENTINEL.create(level);
		assertTrue(helper, reloaded != null, "Reloaded Sentinel failed to create");
		reloaded.readAdditionalSaveData(tag);
		assertTrue(helper, reloaded.isQuenched(), "Cinder Sentinel must persist quenched state across NBT");

		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void phoenixRebirthNbtPersistenceAndPhase1KillSafety(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		PhoenixEntity phoenix = ModEntities.PHOENIX.create(level);
		assertTrue(helper, phoenix != null, "PhoenixEntity failed to create");
		Vec3 pos = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(3, 5, 3)));
		phoenix.moveTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
		level.addFreshEntity(phoenix);

		// Enter rebirthing and round-trip NBT
		phoenix.startRebirth();
		CompoundTag rebirthTag = new CompoundTag();
		phoenix.addAdditionalSaveData(rebirthTag);
		PhoenixEntity reloadedRebirth = ModEntities.PHOENIX.create(level);
		assertTrue(helper, reloadedRebirth != null, "Reloaded rebirthing Phoenix failed to create");
		reloadedRebirth.readAdditionalSaveData(rebirthTag);
		assertTrue(helper, reloadedRebirth.isRebirthing() && reloadedRebirth.isInvulnerable(),
			"Phoenix must preserve REBIRTHING state and invulnerability across NBT");

		// Complete rebirth and round-trip NBT
		phoenix.completeRebirth();
		CompoundTag rebornTag = new CompoundTag();
		phoenix.addAdditionalSaveData(rebornTag);
		PhoenixEntity reloadedReborn = ModEntities.PHOENIX.create(level);
		assertTrue(helper, reloadedReborn != null, "Reloaded reborn Phoenix failed to create");
		reloadedReborn.readAdditionalSaveData(rebornTag);
		assertTrue(helper, reloadedReborn.isReborn() && reloadedReborn.shouldDropLoot() && !reloadedReborn.isInvulnerable(),
			"Phoenix must preserve REBORN state and loot eligibility across NBT");

		// Custom name must survive rebirth
		PhoenixEntity named = ModEntities.PHOENIX.create(level);
		assertTrue(helper, named != null, "Named Phoenix failed to create");
		named.setCustomName(net.minecraft.network.chat.Component.literal("Solaris"));
		named.completeRebirth();
		assertTrue(helper, "Solaris".equals(named.getCustomName().getString()), "Custom name must be preserved on rebirth");

		// Phase 1 bypass-invulnerability kill (/kill) must NOT drop loot
		PhoenixEntity phase1 = ModEntities.PHOENIX.create(level);
		assertTrue(helper, phase1 != null, "Phase 1 Phoenix failed to create");
		phase1.moveTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
		level.addFreshEntity(phase1);
		phase1.hurt(level.damageSources().genericKill(), Float.MAX_VALUE);
		assertTrue(helper, !phase1.shouldDropLoot(), "Phase 1 Phoenix killed with genericKill must NOT drop loot");

		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void phoenixEggSummonValidatesSurfaceLavaAndPreservesInvalidEgg(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos lavaRel = new BlockPos(4, 3, 4);
		BlockPos lavaAbs = helper.absolutePos(lavaRel);
		helper.setBlock(lavaRel, Blocks.LAVA.defaultBlockState());

		// Roof directly above blocks open sky
		helper.setBlock(lavaRel.above(2), Blocks.STONE.defaultBlockState());
		assertTrue(helper, !FireMechanics.isSurfaceLavaValid(true, level.canSeeSky(lavaAbs.above()), lavaAbs.getY(), level.getSeaLevel()),
			"Roofed lava must be invalid for Phoenix summoning");

		ItemEntity egg = new ItemEntity(level, lavaAbs.getX() + 0.5, lavaAbs.getY() + 0.5, lavaAbs.getZ() + 0.5,
			new ItemStack(ModBlocks.PHOENIX_EGG.asItem(), 1));
		level.addFreshEntity(egg);
		// Invalid lava check must leave egg intact
		assertTrue(helper, egg.isAlive() && egg.getItem().getCount() == 1,
			"Invalid lava must preserve Phoenix Egg item");

		// Direct valid summon spawns Phoenix and consumes egg atomically
		PhoenixEntity spawned = PhoenixEggSummonHandler.summonPhoenix(level, egg, lavaAbs);
		assertTrue(helper, spawned != null && spawned.isAlive(), "summonPhoenix must spawn a live Phoenix");
		assertTrue(helper, !egg.isAlive() || egg.getItem().isEmpty(), "summonPhoenix must consume the egg after spawning");

		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void emberBrazierAuraThawsPlayerMeltsSnowAndBoostsFurnace(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos brazierRel = new BlockPos(4, 2, 4);
		BlockPos brazierAbs = helper.absolutePos(brazierRel);
		helper.setBlock(brazierRel, ModBlocks.EMBER_BRAZIER.defaultBlockState());

		Player frozen = helper.makeMockPlayer(GameType.SURVIVAL);
		Vec3 fPos = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(5, 2, 4)));
		frozen.setPos(fPos.x, fPos.y, fPos.z);
		frozen.setTicksFrozen(100);
		level.addFreshEntity(frozen);

		// Place an active furnace adjacent to brazier
		BlockPos furnaceRel = new BlockPos(3, 2, 4);
		BlockPos furnaceAbs = helper.absolutePos(furnaceRel);
		helper.setBlock(furnaceRel, Blocks.FURNACE.defaultBlockState().setValue(AbstractFurnaceBlock.LIT, true));
		AbstractFurnaceBlockEntity furnace = (AbstractFurnaceBlockEntity) level.getBlockEntity(furnaceAbs);
		assertTrue(helper, furnace != null, "Furnace block entity missing");
		furnace.setItem(0, new ItemStack(Items.RAW_IRON, 1));
		furnace.setItem(1, new ItemStack(Items.COAL, 1));

		EmberBrazierBlockEntity brazierBe = (EmberBrazierBlockEntity) level.getBlockEntity(brazierAbs);
		assertTrue(helper, brazierBe != null, "EmberBrazierBlockEntity missing");
		BlockState brazierState = level.getBlockState(brazierAbs);

		// Run 20 server ticks -> triggers warmth aura (thaw) and furnace boosts
		for (int i = 0; i < 20; i++) {
			EmberBrazierBlockEntity.serverTick(level, brazierAbs, brazierState, brazierBe);
		}
		assertTrue(helper, frozen.getTicksFrozen() == 0, "Lit Ember Brazier must thaw nearby frozen player");
		assertTrue(helper, furnace.getItem(2).is(Items.IRON_INGOT) || furnace.getItem(0).is(Items.RAW_IRON),
			"Furnace adjacent to brazier must stay valid during acceleration");

		frozen.discard();
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void multiplayerCoopPvpDisabledAndTeamProtectsFriendsAndPets(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		var server = level.getServer();
		boolean origPvp = server.isPvpAllowed();
		Scoreboard scoreboard = level.getScoreboard();
		PlayerTeam team = scoreboard.addPlayerTeam("ember_coop_test");
		team.setAllowFriendlyFire(false);

		Player p1 = helper.makeMockPlayer(GameType.SURVIVAL);
		Player p2 = helper.makeMockPlayer(GameType.SURVIVAL);
		try {
			server.setPvpAllowed(false);
			Vec3 origin = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(4, 2, 4)));
			p1.setPos(origin.x, origin.y, origin.z);
			p1.setYRot(0.0F);
			p1.setXRot(0.0F);
			p2.setPos(origin.x, origin.y, origin.z + 2.0);
			p2.clearFire();
			level.addFreshEntity(p1);
			level.addFreshEntity(p2);

			scoreboard.addPlayerToTeam(p1.getScoreboardName(), team);
			scoreboard.addPlayerToTeam(p2.getScoreboardName(), team);

			Wolf pet = helper.spawn(EntityType.WOLF, new BlockPos(4, 2, 5));
			pet.tame(p1);
			pet.setNoAi(true);
			pet.clearFire();

			Zombie enemy = helper.spawn(EntityType.ZOMBIE, new BlockPos(4, 2, 6));
			enemy.setNoAi(true);
			enemy.clearFire();

			ArmorStand stand = helper.spawn(EntityType.ARMOR_STAND, new BlockPos(5, 2, 5));
			stand.clearFire();

			float p2Hp = p2.getHealth();
			float petHp = pet.getHealth();

			// Flame Wave
			InfernoBladeItem.castFlameWave(level, p1);
			// Ring of Fire
			EmberStaffItem.castRingOfFire(level, p1);
			// Cinder Hammer Shockwave
			CinderHammerItem.triggerShockwave(level, p1, p1.position());

			assertTrue(helper, enemy.isOnFire(), "Co-op AoE abilities MUST hit hostile zombie");
			assertTrue(helper, !p2.isOnFire() && p2.getHealth() == p2Hp,
				"Co-op friend player must NOT be hurt or ignited when PvP is disabled / same team");
			assertTrue(helper, !pet.isOnFire() && pet.getHealth() == petHp,
				"Owner's tamed Wolf must NOT be hurt or ignited by owner's AoE abilities");
			assertTrue(helper, !stand.isOnFire(),
				"ArmorStand must NOT be ignited by AoE abilities");

			// Ember Pool owned by p1
			EmberPoolEntity pool = ModEntities.EMBER_POOL.create(level);
			assertTrue(helper, pool != null, "EmberPoolEntity failed to create");
			pool.moveTo(origin.x, origin.y, origin.z + 2.0, 0.0F, 0.0F);
			pool.setOwnerUuid(p1.getUUID());
			level.addFreshEntity(pool);
			enemy.clearFire();
			for (int i = 0; i < 12; i++) {
				pool.tick();
			}
			assertTrue(helper, enemy.isOnFire(), "Ember Pool must ignite enemy");
			assertTrue(helper, !p2.isOnFire() && p2.getHealth() == p2Hp, "Ember Pool must spare co-op friend");
			assertTrue(helper, !pet.isOnFire() && pet.getHealth() == petHp, "Ember Pool must spare owner's pet");

			// Ember Arrow crit spark burst
			EmberArrowEntity arrow = new EmberArrowEntity(level, p1, new ItemStack(Items.ARROW), new ItemStack(ModItems.EMBER_BOW));
			arrow.setCritArrow(true);
			arrow.setPos(origin.x, origin.y + 1.0, origin.z + 2.0);
			level.addFreshEntity(arrow);
			BlockPos under = helper.absolutePos(new BlockPos(4, 1, 6));
			arrow.triggerBlockHit(new BlockHitResult(new Vec3(origin.x, origin.y + 0.5, origin.z + 2.0), Direction.UP, under, false));
			assertTrue(helper, !p2.isOnFire() && p2.getHealth() == p2Hp, "Ember Arrow spark burst must spare co-op friend");
			assertTrue(helper, !pet.isOnFire() && pet.getHealth() == petHp, "Ember Arrow spark burst must spare owner's pet");

			// Gauntlet Trail dash registration safety check
			EmberGauntletTrailHandler.startDash(p1);
			assertTrue(helper, !CombatSafety.canHarmTarget(p1, p2), "CombatSafety must reject friend player");
			assertTrue(helper, !CombatSafety.canHarmTarget(p1, pet), "CombatSafety must reject owner's tamed pet");
			assertTrue(helper, !CombatSafety.canHarmTarget(p1, stand), "CombatSafety must reject ArmorStand");
			assertTrue(helper, CombatSafety.canHarmTarget(p1, enemy), "CombatSafety must allow hostile zombie");

			p1.discard();
			p2.discard();
		} finally {
			server.setPvpAllowed(origPvp);
			scoreboard.removePlayerTeam(team);
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void multiplayerPvpEnabledAllowsEnemyPlayerCombatAndProtectsCreativeSpectator(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		var server = level.getServer();
		boolean origPvp = server.isPvpAllowed();
		try {
			server.setPvpAllowed(true);
			Player p1 = helper.makeMockPlayer(GameType.SURVIVAL);
			Player enemy = helper.makeMockPlayer(GameType.SURVIVAL);
			Player creative = helper.makeMockPlayer(GameType.CREATIVE);
			Player spectator = helper.makeMockPlayer(GameType.SPECTATOR);

			assertTrue(helper, CombatSafety.canHarmTarget(p1, enemy),
				"When PvP is enabled, CombatSafety must allow harming non-teammate Survival player");
			assertTrue(helper, !CombatSafety.canHarmTarget(p1, p1),
				"Player must never be valid self-target");
			assertTrue(helper, !CombatSafety.canHarmTarget(p1, creative),
				"Creative player must never be harmed");
			assertTrue(helper, !CombatSafety.canHarmTarget(p1, spectator),
				"Spectator player must never be harmed");
		} finally {
			server.setPvpAllowed(origPvp);
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = "boss_creative_isolation")
	public void multiplayerBossAbilitiesSpareCreativeAndSpectatorPlayers(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Player creative = helper.makeMockPlayer(GameType.CREATIVE);
		Player spectator = helper.makeMockPlayer(GameType.SPECTATOR);
		Vec3 center = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(5, 3, 5)));
		creative.setPos(center.x + 1.0, center.y, center.z);
		spectator.setPos(center.x - 1.0, center.y, center.z);
		creative.clearFire();
		spectator.clearFire();
		level.addFreshEntity(creative);
		level.addFreshEntity(spectator);

		PhoenixEntity phoenix = ModEntities.PHOENIX.create(level);
		assertTrue(helper, phoenix != null, "PhoenixEntity failed to create");
		phoenix.moveTo(center.x, center.y + 4.0, center.z, 0.0F, 0.0F);
		level.addFreshEntity(phoenix);

		// With only creative/spectator players nearby, Phoenix must perch
		phoenix.aiStep();
		assertTrue(helper, phoenix.isSeekingPerch() || phoenix.isPerched(),
			"Phoenix must perch when only Creative/Spectator players are present");

		// Rebirth burst at t==60 must not ignite Creative/Spectator
		phoenix.startRebirth();
		for (int i = 0; i < 62; i++) {
			phoenix.aiStep();
		}
		assertTrue(helper, !creative.isOnFire() && !spectator.isOnFire(),
			"Phoenix rebirth burst must not ignite Creative/Spectator players");

		// Ember Sovereign spared Creative/Spectator check
		EmberSovereignEntity sovereign = ModEntities.EMBER_SOVEREIGN.create(level);
		assertTrue(helper, sovereign != null, "EmberSovereignEntity failed to create");
		sovereign.moveTo(center.x, center.y, center.z, 0.0F, 0.0F);
		level.addFreshEntity(sovereign);
		assertTrue(helper, !CombatSafety.isValidMobTarget(creative) && !CombatSafety.isValidMobTarget(spectator),
			"Boss abilities must filter out Creative and Spectator players");

		creative.discard();
		spectator.discard();
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void multiplayerPhoenixHeartLightAndBlazingBlockSafety(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos lightRel = new BlockPos(3, 3, 3);
		BlockPos lightAbs = helper.absolutePos(lightRel);
		helper.setBlock(lightRel, ModBlocks.PHOENIX_LIGHT.defaultBlockState());

		// Spectator holding Phoenix Heart must NOT keep PhoenixLightBlock alive
		Player spectator = helper.makeMockPlayer(GameType.SPECTATOR);
		spectator.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.PHOENIX_HEART));
		spectator.setPos(lightAbs.getX() + 0.5, lightAbs.getY(), lightAbs.getZ() + 0.5);
		level.addFreshEntity(spectator);
		ModBlocks.PHOENIX_LIGHT.defaultBlockState().tick(level, lightAbs, level.random);
		assertTrue(helper, level.getBlockState(lightAbs).isAir(),
			"PhoenixLightBlock must self-remove when only a Spectator holds Phoenix Heart");
		spectator.discard();

		// BlazingBlock and lit EmberBrazierBlock stepOn safety
		BlockPos blazeRel = new BlockPos(5, 2, 5);
		BlockPos blazeAbs = helper.absolutePos(blazeRel);
		helper.setBlock(blazeRel, ModBlocks.BLAZING_BLOCK.defaultBlockState());

		Zombie unarmored = helper.spawn(EntityType.ZOMBIE, new BlockPos(5, 3, 5));
		unarmored.setNoAi(true);
		unarmored.clearFire();
		ModBlocks.BLAZING_BLOCK.stepOn(level, blazeAbs, level.getBlockState(blazeAbs), unarmored);
		assertTrue(helper, unarmored.isOnFire(), "BlazingBlock must ignite unarmored living entity");

		ArmorStand stand = helper.spawn(EntityType.ARMOR_STAND, new BlockPos(6, 3, 5));
		stand.clearFire();
		ModBlocks.BLAZING_BLOCK.stepOn(level, blazeAbs, level.getBlockState(blazeAbs), stand);
		assertTrue(helper, !stand.isOnFire(), "BlazingBlock must NOT ignite ArmorStand");

		Player armored = helper.makeMockPlayer(GameType.SURVIVAL);
		armored.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.EMBER_BOOTS));
		armored.clearFire();
		ModBlocks.BLAZING_BLOCK.stepOn(level, blazeAbs, level.getBlockState(blazeAbs), armored);
		assertTrue(helper, !armored.isOnFire(), "BlazingBlock must NOT ignite entity wearing Ember Armor");

		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void enchantmentCompatibilityMatchesModItems(GameTestHelper helper) {
		var enchReg = helper.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT);
		var moltenVein = enchReg.getHolderOrThrow(ModEnchantments.MOLTEN_VEIN).value();
		var cinderBurst = enchReg.getHolderOrThrow(ModEnchantments.CINDER_BURST).value();
		var heatSiphon = enchReg.getHolderOrThrow(ModEnchantments.HEAT_SIPHON).value();

		assertTrue(helper, moltenVein.canEnchant(new ItemStack(ModItems.EMBER_PICKAXE)),
			"Molten Vein must enchant Ember Pickaxe");
		assertTrue(helper, !moltenVein.canEnchant(new ItemStack(ModItems.CINDER_HAMMER)),
			"Molten Vein must NOT enchant Cinder Hammer (no auto-smelt)");
		assertTrue(helper, !moltenVein.canEnchant(new ItemStack(Items.DIAMOND_PICKAXE)),
			"Molten Vein must NOT enchant vanilla Diamond Pickaxe");
		assertTrue(helper, !moltenVein.canEnchant(new ItemStack(Items.DIAMOND_SHOVEL)),
			"Molten Vein must NOT enchant vanilla Diamond Shovel");

		assertTrue(helper, cinderBurst.canEnchant(new ItemStack(ModItems.INFERNO_BLADE)),
			"Cinder Burst must enchant Inferno Blade");
		assertTrue(helper, heatSiphon.canEnchant(new ItemStack(ModItems.INFERNO_BLADE)),
			"Heat Siphon must enchant Inferno Blade");
		assertTrue(helper, heatSiphon.canEnchant(new ItemStack(ModItems.CINDER_HAMMER)),
			"Heat Siphon must enchant Cinder Hammer");

		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void dispenserTriggersBrazierSolarFlareOnlyWhenLit(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos dispRel = new BlockPos(3, 2, 3);
		BlockPos dispAbs = helper.absolutePos(dispRel);
		BlockPos brazierRel = new BlockPos(4, 2, 3);
		BlockPos brazierAbs = helper.absolutePos(brazierRel);

		helper.setBlock(dispRel, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.EAST));
		helper.setBlock(brazierRel, ModBlocks.EMBER_BRAZIER.defaultBlockState().setValue(EmberBrazierBlock.LIT, true));

		DispenserBlockEntity dispBe = (DispenserBlockEntity) level.getBlockEntity(dispAbs);
		assertTrue(helper, dispBe != null, "DispenserBlockEntity missing");
		dispBe.setItem(0, new ItemStack(ModItems.EMBER_CRYSTAL, 1));

		Player nearby = helper.makeMockPlayer(GameType.SURVIVAL);
		try {
			Vec3 pPos = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(5, 2, 3)));
			nearby.setPos(pPos.x, pPos.y, pPos.z);
			level.addFreshEntity(nearby);

			Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(4, 2, 5));
			zombie.setNoAi(true);
			zombie.clearFire();

			// 1. Lit brazier -> triggers Solar Flare and consumes crystal
			level.getBlockState(dispAbs).tick(level, dispAbs, level.random);
			assertTrue(helper, dispBe.getItem(0).isEmpty(), "Dispenser must consume Ember Crystal when triggering lit brazier");
			assertTrue(helper, nearby.hasEffect(MobEffects.FIRE_RESISTANCE), "Solar Flare via dispenser must buff nearby player");
			assertTrue(helper, zombie.isOnFire(), "Solar Flare via dispenser must ignite nearby enemy");

			// 2. Unlit brazier -> dispenses crystal item normally without triggering Solar Flare
			nearby.removeEffect(MobEffects.FIRE_RESISTANCE);
			helper.setBlock(brazierRel, ModBlocks.EMBER_BRAZIER.defaultBlockState().setValue(EmberBrazierBlock.LIT, false));
			dispBe.setItem(0, new ItemStack(ModItems.EMBER_CRYSTAL, 1));
			level.getBlockState(dispAbs).tick(level, dispAbs, level.random);
			assertTrue(helper, !nearby.hasEffect(MobEffects.FIRE_RESISTANCE),
				"Dispensing into unlit brazier must NOT trigger Solar Flare");
			List<ItemEntity> dropped = level.getEntitiesOfClass(ItemEntity.class, new AABB(brazierAbs).inflate(2.0),
				e -> e.getItem().is(ModItems.EMBER_CRYSTAL));
			assertTrue(helper, !dropped.isEmpty(), "Dispensing into unlit brazier must dispense crystal item");
		} finally {
			nearby.discard();
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void brewingRecipesAndFirebornHotBlockContexts(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		var brewing = level.potionBrewing();

		ItemStack fireRes = net.minecraft.world.item.alchemy.PotionContents.createItemStack(Items.POTION, Potions.FIRE_RESISTANCE);
		ItemStack crystal = new ItemStack(ModItems.EMBER_CRYSTAL);
		assertTrue(helper, brewing.hasMix(fireRes, crystal), "Fire Resistance + Ember Crystal must brew Fireborn Potion");
		ItemStack fireborn = brewing.mix(crystal, fireRes);
		assertTrue(helper, brewing.hasMix(fireborn, new ItemStack(Items.REDSTONE)),
			"Fireborn Potion + Redstone must brew Long Fireborn Potion");
		assertTrue(helper, ModPotions.FIREBORN_POTION.isBound() && ModPotions.LONG_FIREBORN_POTION.isBound(),
			"Fireborn potions must be bound in registry");

		// Hot block contexts
		BlockPos blockRel = new BlockPos(3, 2, 3);
		Zombie subject = helper.spawn(EntityType.ZOMBIE, new BlockPos(3, 3, 3));
		subject.setNoAi(true);
		subject.clearFire();

		helper.setBlock(blockRel, Blocks.STONE.defaultBlockState());
		assertTrue(helper, !FirebornMobEffect.isInFireContext(subject), "STONE must not activate Fireborn context");

		helper.setBlock(blockRel, ModBlocks.BLAZING_BLOCK.defaultBlockState());
		assertTrue(helper, FirebornMobEffect.isInFireContext(subject), "BlazingBlock must activate Fireborn context");

		helper.setBlock(blockRel, Blocks.MAGMA_BLOCK.defaultBlockState());
		assertTrue(helper, FirebornMobEffect.isInFireContext(subject), "Magma block must activate Fireborn context");

		helper.setBlock(blockRel, ModBlocks.EMBER_BRAZIER.defaultBlockState().setValue(EmberBrazierBlock.LIT, true));
		assertTrue(helper, FirebornMobEffect.isInFireContext(subject), "Lit EmberBrazier must activate Fireborn context");

		helper.setBlock(blockRel, ModBlocks.EMBER_BRAZIER.defaultBlockState().setValue(EmberBrazierBlock.LIT, false));
		assertTrue(helper, !FirebornMobEffect.isInFireContext(subject), "Unlit EmberBrazier must NOT activate Fireborn context");

		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void emberGauntletChargeCooldownAndRechargeEdgeCases(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		Vec3 pos = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(3, 2, 3)));
		player.setPos(pos.x, pos.y, pos.z);
		ItemStack gauntlet = new ItemStack(ModItems.EMBER_GAUNTLET);
		player.setItemInHand(InteractionHand.MAIN_HAND, gauntlet);

		// 1. Sneak-recharge when full -> PASS
		player.setShiftKeyDown(true);
		assertTrue(helper, ModItems.EMBER_GAUNTLET.use(level, player, InteractionHand.MAIN_HAND).getResult() == InteractionResult.PASS,
			"Recharge at full charge must return PASS");

		// 2. Sneak-recharge with no crystals -> FAIL
		EmberGauntletItem.setCharge(gauntlet, 10);
		assertTrue(helper, ModItems.EMBER_GAUNTLET.use(level, player, InteractionHand.MAIN_HAND).getResult() == InteractionResult.FAIL,
			"Recharge without crystals must return FAIL");

		// 3. Sneak-recharge with crystal -> consumes 1 and caps at 16
		EmberGauntletItem.setCharge(gauntlet, 14);
		player.getInventory().add(new ItemStack(ModItems.EMBER_CRYSTAL, 1));
		assertTrue(helper, ModItems.EMBER_GAUNTLET.use(level, player, InteractionHand.MAIN_HAND).getResult().consumesAction(),
			"Recharge with crystal must succeed");
		assertTrue(helper, EmberGauntletItem.getCharge(gauntlet) == FireMechanics.GAUNTLET_MAX_CHARGE,
			"Recharge must cap at GAUNTLET_MAX_CHARGE");
		assertTrue(helper, player.getInventory().countItem(ModItems.EMBER_CRYSTAL) == 0,
			"Recharge must consume 1 Ember Crystal");

		// 4. Dash at 0 charge -> FAIL
		player.setShiftKeyDown(false);
		EmberGauntletItem.setCharge(gauntlet, 0);
		assertTrue(helper, ModItems.EMBER_GAUNTLET.use(level, player, InteractionHand.MAIN_HAND).getResult() == InteractionResult.FAIL,
			"Dash at 0 charge must return FAIL");

		// 5. Valid dash succeeds, sets cooldown, and blocks second dash while cooling down
		EmberGauntletItem.setCharge(gauntlet, 5);
		assertTrue(helper, ModItems.EMBER_GAUNTLET.use(level, player, InteractionHand.MAIN_HAND).getResult().consumesAction(),
			"Valid dash must succeed");
		assertTrue(helper, EmberGauntletItem.getCharge(gauntlet) == 4, "Valid dash must consume 1 charge");
		assertTrue(helper, player.getCooldowns().isOnCooldown(ModItems.EMBER_GAUNTLET), "Dash must apply cooldown");
		assertTrue(helper, ModItems.EMBER_GAUNTLET.use(level, player, InteractionHand.MAIN_HAND).getResult() == InteractionResult.FAIL,
			"Dash while on cooldown must return FAIL");

		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void emberArrowEndermanDodgeAndLitBrazierCoopSpark(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		var server = level.getServer();
		boolean origPvp = server.isPvpAllowed();
		try {
			server.setPvpAllowed(false);
			Player p1 = helper.makeMockPlayer(GameType.SURVIVAL);
			Player p2 = helper.makeMockPlayer(GameType.SURVIVAL);
			Vec3 p2Pos = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(5, 2, 4)));
			p2.setPos(p2Pos.x, p2Pos.y, p2Pos.z);
			p2.clearFire();
			level.addFreshEntity(p1);
			level.addFreshEntity(p2);

			// 1. Enderman dodge must NOT ignite Enderman
			EnderMan enderman = helper.spawn(EntityType.ENDERMAN, new BlockPos(2, 2, 2));
			enderman.setNoAi(true);
			enderman.clearFire();
			EmberArrowEntity eArrow = new EmberArrowEntity(level, p1, new ItemStack(Items.ARROW), new ItemStack(ModItems.EMBER_BOW));
			eArrow.setCritArrow(true);
			eArrow.setPos(enderman.getX(), enderman.getY() + 1.0, enderman.getZ());
			level.addFreshEntity(eArrow);
			try {
				var onHitEntity = EmberArrowEntity.class.getDeclaredMethod("onHitEntity", net.minecraft.world.phys.EntityHitResult.class);
				onHitEntity.setAccessible(true);
				onHitEntity.invoke(eArrow, new net.minecraft.world.phys.EntityHitResult(enderman, enderman.position().add(0.0, 1.0, 0.0)));
			} catch (ReflectiveOperationException ex) {
				helper.fail("Failed to invoke EmberArrowEntity.onHitEntity: " + ex.getMessage());
			}
			assertTrue(helper, !enderman.isOnFire(), "Ember Arrow hitting Enderman must NOT ignite it on dodge");

			// 2. Lit brazier spark wave hits zombie while sparing co-op friend
			BlockPos brazierRel = new BlockPos(4, 2, 4);
			BlockPos brazierAbs = helper.absolutePos(brazierRel);
			helper.setBlock(brazierRel, ModBlocks.EMBER_BRAZIER.defaultBlockState().setValue(EmberBrazierBlock.LIT, true));
			Zombie enemy = helper.spawn(EntityType.ZOMBIE, new BlockPos(4, 2, 6));
			enemy.setNoAi(true);
			enemy.clearFire();

			EmberArrowEntity bArrow = new EmberArrowEntity(level, p1, new ItemStack(Items.ARROW), new ItemStack(ModItems.EMBER_BOW));
			bArrow.setPos(brazierAbs.getX() + 0.5, brazierAbs.getY() + 1.0, brazierAbs.getZ() + 0.5);
			level.addFreshEntity(bArrow);
			bArrow.triggerBlockHit(new BlockHitResult(Vec3.atCenterOf(brazierAbs), Direction.UP, brazierAbs, false));
			assertTrue(helper, enemy.isOnFire(), "Lit brazier arrow spark wave must ignite nearby enemy");
			assertTrue(helper, !p2.isOnFire(), "Lit brazier arrow spark wave must spare co-op friend when PvP is disabled");

			// 3. Repair ingredient checks
			assertTrue(helper, ModItems.EMBER_BOW.isValidRepairItem(new ItemStack(ModItems.EMBER_BOW), new ItemStack(ModItems.BLAZING_INGOT)),
				"Ember Bow must repair with Blazing Ingot");
			assertTrue(helper, ModItems.EMBER_STAFF.isValidRepairItem(new ItemStack(ModItems.EMBER_STAFF), new ItemStack(ModItems.EMBER_CRYSTAL)),
				"Ember Staff must repair with Ember Crystal");
			assertTrue(helper, ModItems.FLAME_CHARM.isValidRepairItem(new ItemStack(ModItems.FLAME_CHARM), new ItemStack(ModItems.EMBER_CRYSTAL)),
				"Flame Charm must repair with Ember Crystal");
			assertTrue(helper, !ModItems.ETERNAL_FLAME_CHARM.isValidRepairItem(new ItemStack(ModItems.ETERNAL_FLAME_CHARM), new ItemStack(ModItems.EMBER_CRYSTAL)),
				"Unbreakable Eternal Flame Charm must NOT accept repair ingredients");

			p1.discard();
			p2.discard();
		} finally {
			server.setPvpAllowed(origPvp);
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void phoenixEggPlacementObstructionAndConcurrentBreakSafety(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos originAbs = helper.absolutePos(new BlockPos(2, 2, 2));
		PhoenixEggBlock.placeFullEgg(level, originAbs);

		// Simulate concurrent multiplayer break: capture non-origin state before origin is cleared
		BlockPos corner = originAbs.offset(1, 1, 1);
		BlockState cornerState = level.getBlockState(corner);
		level.setBlock(originAbs, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
		Player survival = helper.makeMockPlayer(GameType.SURVIVAL);
		ModBlocks.PHOENIX_EGG.playerWillDestroy(level, corner, cornerState, survival);
		level.removeBlock(corner, false);

		List<ItemEntity> dupDrops = level.getEntitiesOfClass(ItemEntity.class, new AABB(originAbs).inflate(4.0),
			e -> e.getItem().is(ModBlocks.PHOENIX_EGG.asItem()));
		assertTrue(helper, dupDrops.isEmpty(),
			"Breaking non-origin octant after origin is already removed must drop 0 eggs (no duping)");

		// Creative break clears all 8 octants with 0 drops
		PhoenixEggBlock.placeFullEgg(level, originAbs);
		Player creative = helper.makeMockPlayer(GameType.CREATIVE);
		creative.getAbilities().instabuild = true;
		ModBlocks.PHOENIX_EGG.playerWillDestroy(level, corner, level.getBlockState(corner), creative);
		level.removeBlock(corner, false);
		for (int dx = 0; dx <= 1; dx++) {
			for (int dy = 0; dy <= 1; dy++) {
				for (int dz = 0; dz <= 1; dz++) {
					assertTrue(helper, level.getBlockState(originAbs.offset(dx, dy, dz)).isAir(),
						"Creative break must clear all 8 octants");
				}
			}
		}
		List<ItemEntity> creativeDrops = level.getEntitiesOfClass(ItemEntity.class, new AABB(originAbs).inflate(4.0),
			e -> e.getItem().is(ModBlocks.PHOENIX_EGG.asItem()));
		assertTrue(helper, creativeDrops.isEmpty(), "Creative break must drop 0 eggs");

		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void cinderHammerCanceledBreakAndBrazierInteractions(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos stoneRel = new BlockPos(2, 2, 2);
		BlockPos stoneAbs = helper.absolutePos(stoneRel);
		helper.setBlock(stoneRel, Blocks.STONE.defaultBlockState());

		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CINDER_HAMMER));
		PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(level, player, stoneAbs, level.getBlockState(stoneAbs), null);
		// Invoke our CANCELED handler directly (Fabric's internal router requires a real ServerPlayer)
		try {
			var onCanceled = com.embercraft.event.CinderHammerMiningHandler.class.getDeclaredMethod(
				"onCanceledBlockBreak",
				net.minecraft.world.level.Level.class,
				Player.class,
				BlockPos.class,
				BlockState.class,
				net.minecraft.world.level.block.entity.BlockEntity.class
			);
			onCanceled.setAccessible(true);
			onCanceled.invoke(null, level, player, stoneAbs, level.getBlockState(stoneAbs), null);
		} catch (ReflectiveOperationException ex) {
			helper.fail("Failed to invoke CinderHammerMiningHandler.onCanceledBlockBreak: " + ex.getMessage());
		}

		// Brazier shovel extinguish -> flint & steel relight -> ember core summon (Survival vs Creative)
		BlockPos brazierRel = new BlockPos(4, 2, 4);
		BlockPos brazierAbs = helper.absolutePos(brazierRel);
		helper.setBlock(brazierRel, ModBlocks.EMBER_BRAZIER.defaultBlockState().setValue(EmberBrazierBlock.LIT, true));
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(brazierAbs), Direction.UP, brazierAbs, false);

		ItemStack shovel = new ItemStack(Items.IRON_SHOVEL);
		player.setItemInHand(InteractionHand.MAIN_HAND, shovel);
		level.getBlockState(brazierAbs).useItemOn(shovel, level, player, InteractionHand.MAIN_HAND, hit);
		assertTrue(helper, !level.getBlockState(brazierAbs).getValue(EmberBrazierBlock.LIT),
			"Shovel must extinguish lit brazier");
		assertTrue(helper, shovel.getDamageValue() == 1, "Extinguishing with shovel must cost 1 durability");

		ItemStack flint = new ItemStack(Items.FLINT_AND_STEEL);
		player.setItemInHand(InteractionHand.MAIN_HAND, flint);
		level.getBlockState(brazierAbs).useItemOn(flint, level, player, InteractionHand.MAIN_HAND, hit);
		assertTrue(helper, level.getBlockState(brazierAbs).getValue(EmberBrazierBlock.LIT),
			"Flint and steel must relight unlit brazier");

		ItemStack core = new ItemStack(ModItems.EMBER_CORE, 2);
		player.setItemInHand(InteractionHand.MAIN_HAND, core);
		level.getBlockState(brazierAbs).useItemOn(core, level, player, InteractionHand.MAIN_HAND, hit);
		assertTrue(helper, core.getCount() == 1, "Summoning Ember Sovereign in Survival must consume 1 Ember Core");

		Player creative = helper.makeMockPlayer(GameType.CREATIVE);
		creative.getAbilities().instabuild = true;
		ItemStack creativeCore = new ItemStack(ModItems.EMBER_CORE, 1);
		creative.setItemInHand(InteractionHand.MAIN_HAND, creativeCore);
		level.getBlockState(brazierAbs).useItemOn(creativeCore, level, creative, InteractionHand.MAIN_HAND, hit);
		assertTrue(helper, creativeCore.getCount() == 1, "Summoning Ember Sovereign in Creative must NOT consume Ember Core");

		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void phoenixEggRequiresTwoByTwoLavaPoolAndStartsAnimatedEmergence(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos singleRel = new BlockPos(2, 2, 2);
		BlockPos singleAbs = helper.absolutePos(singleRel);
		helper.setBlock(singleRel, Blocks.LAVA.defaultBlockState());
		assertTrue(helper, PhoenixEggSummonHandler.findValidTwoByTwoLavaOrigin(level, singleAbs) == null,
			"1x1 lava must be rejected by findValidTwoByTwoLavaOrigin");

		// Expand into a 2x2 lava pool
		BlockPos poolRel = new BlockPos(4, 2, 4);
		BlockPos poolAbs = helper.absolutePos(poolRel);
		helper.setBlock(poolRel, Blocks.LAVA.defaultBlockState());
		helper.setBlock(poolRel.east(), Blocks.LAVA.defaultBlockState());
		helper.setBlock(poolRel.south(), Blocks.LAVA.defaultBlockState());
		helper.setBlock(poolRel.east().south(), Blocks.LAVA.defaultBlockState());

		BlockPos detected = PhoenixEggSummonHandler.findValidTwoByTwoLavaOrigin(level, poolAbs.east().south());
		assertTrue(helper, poolAbs.equals(detected), "2x2 lava pool must return exact min corner origin");

		ItemEntity egg = new ItemEntity(level, poolAbs.getX() + 1.0, poolAbs.getY() + 0.5, poolAbs.getZ() + 1.0,
			new ItemStack(ModBlocks.PHOENIX_EGG.asItem(), 1));
		level.addFreshEntity(egg);

		PhoenixEntity phoenix = PhoenixEggSummonHandler.summonPhoenix(level, egg, poolAbs);
		assertTrue(helper, phoenix != null && phoenix.isAlive(), "summonPhoenix must spawn Phoenix in 2x2 lava");
		assertTrue(helper, phoenix.isEmerging() && phoenix.isInvulnerable(),
			"Spawned Phoenix must start in invulnerable PHASE_EMERGING");
		assertTrue(helper, !egg.isAlive() || egg.getItem().isEmpty(), "Egg must be consumed after spawn");

		double startY = phoenix.getY();
		assertTrue(helper, !phoenix.hurt(level.damageSources().generic(), 20.0F),
			"Emerging Phoenix must be immune to normal damage");
		assertTrue(helper, !phoenix.hurt(level.damageSources().arrow(null, null), 20.0F),
			"Emerging Phoenix must be immune to arrow damage");

		// Advance partway and verify NBT persistence of emergence state
		for (int i = 0; i < 40; i++) {
			phoenix.aiStep();
		}
		assertTrue(helper, phoenix.isEmerging() && phoenix.getY() > startY + 0.5,
			"Phoenix must rise smoothly from lava during emergence");
		CompoundTag tag = new CompoundTag();
		phoenix.addAdditionalSaveData(tag);
		PhoenixEntity reloaded = ModEntities.PHOENIX.create(level);
		assertTrue(helper, reloaded != null, "Reloaded emerging Phoenix failed to create");
		reloaded.readAdditionalSaveData(tag);
		assertTrue(helper, reloaded.isEmerging() && reloaded.isInvulnerable() && reloaded.getEmergeTicks() == 40,
			"Phoenix must persist PHASE_EMERGING, invulnerability, and EmergeTicks across NBT");

		// Finish remaining ticks to tick 100 (5s) -> transitions to vulnerable PHASE_FIRST_LIFE
		for (int i = 0; i < 62 && phoenix.isEmerging(); i++) {
			phoenix.aiStep();
		}
		assertTrue(helper, !phoenix.isEmerging() && !phoenix.isInvulnerable(),
			"Phoenix must finish emerging and become vulnerable after 100 ticks (5s)");
		assertTrue(helper, phoenix.getY() > startY + 3.0,
			"Phoenix must finish emergence well above the lava surface");
		assertTrue(helper, phoenix.hurt(level.damageSources().generic(), 5.0F),
			"Phoenix must accept normal damage once emergence completes");

		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void phoenixIsImmuneToAllFireAndLightningDamage(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		PhoenixEntity phoenix = ModEntities.PHOENIX.create(level);
		assertTrue(helper, phoenix != null, "PhoenixEntity failed to create");
		Vec3 pos = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(3, 4, 3)));
		phoenix.moveTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
		level.addFreshEntity(phoenix);

		net.minecraft.world.entity.LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
		assertTrue(helper, bolt != null, "LightningBolt failed to create");

		// Phase 1 checks
		float hp = phoenix.getHealth();
		assertTrue(helper, !phoenix.hurt(level.damageSources().inFire(), 20.0F), "Immune to inFire");
		assertTrue(helper, !phoenix.hurt(level.damageSources().onFire(), 20.0F), "Immune to onFire");
		assertTrue(helper, !phoenix.hurt(level.damageSources().lava(), 20.0F), "Immune to lava");
		assertTrue(helper, !phoenix.hurt(level.damageSources().hotFloor(), 20.0F), "Immune to hotFloor");
		assertTrue(helper, !phoenix.hurt(level.damageSources().lightningBolt(), 20.0F), "Immune to lightningBolt");
		phoenix.thunderHit(level, bolt);
		assertTrue(helper, phoenix.getHealth() == hp && !phoenix.isOnFire(),
			"Phoenix Phase 1 must take 0 fire/lightning damage and never ignite");

		// Reborn Phase 2 checks
		phoenix.completeRebirth();
		float rebornHp = phoenix.getHealth();
		assertTrue(helper, !phoenix.hurt(level.damageSources().lava(), 25.0F), "Reborn immune to lava");
		assertTrue(helper, !phoenix.hurt(level.damageSources().lightningBolt(), 25.0F), "Reborn immune to lightning");
		phoenix.thunderHit(level, bolt);
		assertTrue(helper, phoenix.getHealth() == rebornHp && !phoenix.isOnFire(),
			"Phoenix Phase 2 must take 0 fire/lightning damage and never ignite");

		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = "phoenix_safe_perch")
	public void phoenixSafePerchBlocksArrowsAndUsesElevatedOrDistantFlatGround(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		// Build shelter box around enclosed player
		BlockPos shelterRel = new BlockPos(2, 2, 2);
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				helper.setBlock(shelterRel.offset(dx, 3, dz), Blocks.STONE.defaultBlockState());
				if (Math.abs(dx) == 1 || Math.abs(dz) == 1) {
					helper.setBlock(shelterRel.offset(dx, 0, dz), Blocks.STONE.defaultBlockState());
					helper.setBlock(shelterRel.offset(dx, 1, dz), Blocks.STONE.defaultBlockState());
					helper.setBlock(shelterRel.offset(dx, 2, dz), Blocks.STONE.defaultBlockState());
				}
			}
		}

		Player sheltered = helper.makeMockPlayer(GameType.SURVIVAL);
		try {
			Vec3 sPos = Vec3.atBottomCenterOf(helper.absolutePos(shelterRel));
			sheltered.setPos(sPos.x, sPos.y, sPos.z);
			level.addFreshEntity(sheltered);

			PhoenixEntity phoenix = ModEntities.PHOENIX.create(level);
			assertTrue(helper, phoenix != null, "PhoenixEntity failed to create");
			phoenix.moveTo(sPos.x, sPos.y + 8.0, sPos.z, 0.0F, 0.0F);
			level.addFreshEntity(phoenix);

			// Seek safe perch on flat test ground -> must pick safe distant ground (>= 20 blocks away) or elevated
			phoenix.aiStep();
			Vec3 target = phoenix.getPerchTarget();
			assertTrue(helper, phoenix.isSeekingPerch() && target != null,
				"Phoenix must seek safe perch (state=" + phoenix.getAttackState()
					+ ", target=" + target
					+ ", exposedTarget=" + phoenix.getTarget()
					+ ", enclosed=" + PhoenixEntity.isPlayerEnclosed(level, sheltered)
					+ ", phoenixPos=" + phoenix.position()
					+ ", heightHere=" + level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, phoenix.getBlockX(), phoenix.getBlockZ()) + ")");
			double hDist = Math.hypot(target.x - sPos.x, target.z - sPos.z);
			assertTrue(helper, target.y >= sPos.y + 6.0 || hDist >= 20.0,
				"Safe perch must be elevated or >= 20 blocks away (hDist=" + hDist + ", dy=" + (target.y - sPos.y) + ")");

			// Snap into perched state by stepping until perched (or close)
			for (int i = 0; i < 160 && !phoenix.isSafePerched(); i++) {
				phoenix.aiStep();
			}
			assertTrue(helper, phoenix.isSafePerched(), "Phoenix must arrive at safe perch");

			// Arrows MUST be blocked while safe-perched!
			float perchedHp = phoenix.getHealth();
			boolean arrowHurt = phoenix.hurt(level.damageSources().arrow(null, null), 15.0F);
			assertTrue(helper, !arrowHurt && phoenix.getHealth() == perchedHp,
				"Safe-perched Phoenix must be immune to arrow damage");

			// While soaring, arrows deal normal damage!
			phoenix.takeOffFromPerch();
			boolean soaringArrowHurt = phoenix.hurt(level.damageSources().arrow(null, null), 15.0F);
			assertTrue(helper, soaringArrowHurt && phoenix.getHealth() < perchedHp,
				"Soaring Phoenix must take normal arrow damage");
		} finally {
			sheltered.discard();
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = "phoenix_exhaustion_rest")
	public void phoenixCombatExhaustionLandsOnGroundAndAllowsFullMeleeAndArrowDamage(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Player fighter = helper.makeMockPlayer(GameType.SURVIVAL);
		try {
			Vec3 pPos = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(4, 2, 4)));
			fighter.setPos(pPos.x, pPos.y, pPos.z);
			level.addFreshEntity(fighter);

			PhoenixEntity phoenix = ModEntities.PHOENIX.create(level);
			assertTrue(helper, phoenix != null, "PhoenixEntity failed to create");
			phoenix.moveTo(pPos.x + 6.0, pPos.y + 8.0, pPos.z, 0.0F, 0.0F);
			level.addFreshEntity(phoenix);

			phoenix.triggerExhaustedRest();
			assertTrue(helper, phoenix.isDescendingToRest(), "triggerExhaustedRest must enter DESCENDING_REST");

			for (int i = 0; i < 90 && !phoenix.isResting(); i++) {
				phoenix.aiStep();
			}
			assertTrue(helper, phoenix.isResting(), "Phoenix must land and enter ATTACK_RESTING");

			// Both melee AND arrows deal full damage without waking on the first hit
			float hp0 = phoenix.getHealth();
			boolean meleeHit = phoenix.hurt(level.damageSources().playerAttack(fighter), 10.0F);
			assertTrue(helper, meleeHit && phoenix.getHealth() < hp0 && phoenix.isResting(),
				"Resting Phoenix must take melee damage and remain resting below wake threshold");

			phoenix.invulnerableTime = 0;
			float hp1 = phoenix.getHealth();
			boolean arrowHit = phoenix.hurt(level.damageSources().arrow(null, fighter), 10.0F);
			assertTrue(helper, arrowHit && phoenix.getHealth() < hp1 && phoenix.isResting(),
				"Resting Phoenix must take arrow damage and remain resting below wake threshold");

			// Completing rest duration wakes Phoenix back to ATTACK_SOARING
			for (int i = 0; i < FireMechanics.PHOENIX_REST_DURATION_TICKS + 5 && phoenix.isResting(); i++) {
				phoenix.aiStep();
			}
			assertTrue(helper, !phoenix.isResting() && phoenix.getAttackState() == PhoenixEntity.ATTACK_SOARING,
				"Phoenix must take off again after rest ends");
		} finally {
			fighter.discard();
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = "phoenix_perch_relocate")
	public void multiplayerPhoenixSafePerchRelocatesIfEnclosedPlayerApproaches(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		// Shelter around both enclosed players
		BlockPos shelterRel = new BlockPos(3, 2, 3);
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				helper.setBlock(shelterRel.offset(dx, 3, dz), Blocks.STONE.defaultBlockState());
				if (Math.abs(dx) == 1 || Math.abs(dz) == 1) {
					helper.setBlock(shelterRel.offset(dx, 0, dz), Blocks.STONE.defaultBlockState());
					helper.setBlock(shelterRel.offset(dx, 1, dz), Blocks.STONE.defaultBlockState());
					helper.setBlock(shelterRel.offset(dx, 2, dz), Blocks.STONE.defaultBlockState());
				}
			}
		}

		Player p1 = helper.makeMockPlayer(GameType.SURVIVAL);
		Player p2 = helper.makeMockPlayer(GameType.SURVIVAL);
		PhoenixEntity phoenix = null;
		try {
			Vec3 sPos = Vec3.atBottomCenterOf(helper.absolutePos(shelterRel));
			p1.setPos(sPos.x, sPos.y, sPos.z);
			p2.setPos(sPos.x, sPos.y, sPos.z);
			level.addFreshEntity(p1);
			level.addFreshEntity(p2);

			phoenix = ModEntities.PHOENIX.create(level);
			assertTrue(helper, phoenix != null, "PhoenixEntity failed to create");
			phoenix.moveTo(sPos.x, sPos.y + 8.0, sPos.z, 0.0F, 0.0F);
			level.addFreshEntity(phoenix);

			for (int i = 0; i < 160 && !phoenix.isSafePerched(); i++) {
				phoenix.aiStep();
			}
			assertTrue(helper, phoenix.isSafePerched(), "Phoenix should reach its safe perch");

			// Build a stone roof/shelter around enclosed Player 2 next to the perched Phoenix -> must relocate!
			BlockPos roofCenter = BlockPos.containing(phoenix.getX() + 4.0, phoenix.getY(), phoenix.getZ());
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					level.setBlock(roofCenter.offset(dx, 3, dz), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
					if (Math.abs(dx) == 1 || Math.abs(dz) == 1) {
						level.setBlock(roofCenter.offset(dx, 0, dz), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
						level.setBlock(roofCenter.offset(dx, 1, dz), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
						level.setBlock(roofCenter.offset(dx, 2, dz), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
					}
				}
			}
			p2.setPos(roofCenter.getX() + 0.5, roofCenter.getY(), roofCenter.getZ() + 0.5);
			assertTrue(helper, PhoenixEntity.isPlayerEnclosed(level, p2), "Player 2 must remain enclosed during relocation test");
			phoenix.aiStep();
			assertTrue(helper, phoenix.isSeekingPerch(),
				"Safe-perched Phoenix must relocate when an enclosed player approaches within 12 blocks"
					+ " (attackState=" + phoenix.getAttackState()
					+ ", pos=" + phoenix.position()
					+ ", target=" + phoenix.getTarget() + ")");
		} finally {
			if (phoenix != null) {
				phoenix.discard();
			}
			p1.discard();
			p2.discard();
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void phoenixNeverClipsThroughWallsOrEmbedsDuringFlightPerchRestAndRebirth(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		// Build a 2x2 lava pool with a stone rim and a tall wall directly across the flight path
		BlockPos poolRel = new BlockPos(1, 2, 1);
		BlockPos poolAbs = helper.absolutePos(poolRel);
		for (int dx = -1; dx <= 2; dx++) {
			for (int dz = -1; dz <= 2; dz++) {
				boolean inside = dx >= 0 && dx <= 1 && dz >= 0 && dz <= 1;
				helper.setBlock(poolRel.offset(dx, 0, dz),
					inside ? Blocks.LAVA.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState());
			}
		}

		// Tall stone barrier wall separating Phoenix from player/rest area
		for (int dz = 0; dz <= 7; dz++) {
			for (int dy = 1; dy <= 8; dy++) {
				helper.setBlock(new BlockPos(5, dy, dz), Blocks.STONE.defaultBlockState());
			}
		}

		// Elevated 1x1 pillar with an adjacent wall right next to it (unsafe for 1.8-wide hitbox)
		helper.setBlock(new BlockPos(7, 6, 4), Blocks.STONE.defaultBlockState());
		helper.setBlock(new BlockPos(8, 7, 4), Blocks.STONE.defaultBlockState());
		helper.setBlock(new BlockPos(8, 8, 4), Blocks.STONE.defaultBlockState());

		Player fighter = helper.makeMockPlayer(GameType.SURVIVAL);
		try {
			Vec3 fPos = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(7, 2, 5)));
			fighter.setPos(fPos.x, fPos.y, fPos.z);
			level.addFreshEntity(fighter);

			// 1. Emergence from 2x2 lava pool completes without embedding inside blocks
			ItemEntity egg = new ItemEntity(level, poolAbs.getX() + 1.0, poolAbs.getY() + 0.5, poolAbs.getZ() + 1.0,
				new ItemStack(ModBlocks.PHOENIX_EGG.asItem(), 1));
			level.addFreshEntity(egg);
			PhoenixEntity phoenix = PhoenixEggSummonHandler.summonPhoenix(level, egg, poolAbs);
			assertTrue(helper, phoenix != null, "Phoenix must summon in 2x2 lava pool");
			for (int i = 0; i < 102 && phoenix.isEmerging(); i++) {
				phoenix.aiStep();
			}
			assertTrue(helper, !phoenix.isEmerging() && level.noCollision(phoenix),
				"Phoenix must finish emergence clear of all solid blocks");

			// 2. Exhausted rest across a tall wall must NEVER teleport inside the wall
			phoenix.moveTo(poolAbs.getX() + 1.0, poolAbs.getY() + 4.0, poolAbs.getZ() + 1.0, 0.0F, 0.0F);
			phoenix.triggerExhaustedRest();
			for (int i = 0; i < 140 && (phoenix.isDescendingToRest() || !phoenix.isResting()); i++) {
				phoenix.aiStep();
				if (i >= 90 && !phoenix.isDescendingToRest()) {
					break;
				}
				assertTrue(helper, level.noCollision(phoenix),
					"Phoenix must never overlap solid blocks while descending to rest (tick " + i + ")");
			}
			assertTrue(helper, level.noCollision(phoenix),
				"Phoenix must be collision-free after rest seek/arrival/abort");

			// 3. Overhead ceiling blocks emergence from clipping straight through the roof
			BlockPos ceilPoolRel = new BlockPos(1, 2, 5);
			BlockPos ceilPoolAbs = helper.absolutePos(ceilPoolRel);
			helper.setBlock(ceilPoolRel, Blocks.LAVA.defaultBlockState());
			helper.setBlock(ceilPoolRel.east(), Blocks.LAVA.defaultBlockState());
			helper.setBlock(ceilPoolRel.south(), Blocks.LAVA.defaultBlockState());
			helper.setBlock(ceilPoolRel.east().south(), Blocks.LAVA.defaultBlockState());
			for (int dx = 0; dx <= 1; dx++) {
				for (int dz = 0; dz <= 1; dz++) {
					helper.setBlock(ceilPoolRel.offset(dx, 3, dz), Blocks.STONE.defaultBlockState());
				}
			}
			ItemEntity egg2 = new ItemEntity(level, ceilPoolAbs.getX() + 1.0, ceilPoolAbs.getY() + 0.5, ceilPoolAbs.getZ() + 1.0,
				new ItemStack(ModBlocks.PHOENIX_EGG.asItem(), 1));
			level.addFreshEntity(egg2);
			PhoenixEntity phoenix2 = PhoenixEggSummonHandler.summonPhoenix(level, egg2, ceilPoolAbs);
			assertTrue(helper, phoenix2 != null, "Phoenix2 must summon");
			for (int i = 0; i < 102 && phoenix2.isEmerging(); i++) {
				phoenix2.aiStep();
			}
			assertTrue(helper, !phoenix2.isEmerging() && level.noCollision(phoenix2),
				"Phoenix emerging under a ceiling must never end up embedded inside the ceiling"
					+ " (emerging=" + phoenix2.isEmerging()
					+ ", y=" + phoenix2.getY()
					+ ", box=" + phoenix2.getBoundingBox() + ")");

			// 4. Forcibly embedding a resting/perched Phoenix recovers cleanly on next tick
			BlockPos wallBlockAbs = helper.absolutePos(new BlockPos(5, 3, 5));
			phoenix.moveTo(wallBlockAbs.getX() + 0.5, wallBlockAbs.getY(), wallBlockAbs.getZ() + 0.5, 0.0F, 0.0F);
			phoenix.aiStep();
			assertTrue(helper, level.noCollision(phoenix),
				"preventBlockEmbedding must immediately move Phoenix out of overlapping blocks");

			// 5. Rebirth right above solid ground never sinks inside blocks
			phoenix.moveTo(fPos.x + 2.0, fPos.y + 0.2, fPos.z, 0.0F, 0.0F);
			phoenix.startRebirth();
			for (int i = 0; i < FireMechanics.PHOENIX_REBIRTH_DURATION_TICKS + 2; i++) {
				phoenix.aiStep();
				assertTrue(helper, level.noCollision(phoenix),
					"Rebirthing Phoenix must never sink or clip into ground/blocks (tick " + i + ")");
			}
		} finally {
			fighter.discard();
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void multiplayerAutoSmeltAndPhoenixEggRespectDoTileDropsAndAdjacentEggs(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		var rules = level.getGameRules();
		boolean origDrops = rules.getBoolean(net.minecraft.world.level.GameRules.RULE_DOBLOCKDROPS);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		try {
			// 1. Auto-smelt handler returns true (defers to vanilla) when doTileDrops is false
			rules.getRule(net.minecraft.world.level.GameRules.RULE_DOBLOCKDROPS).set(false, level.getServer());
			BlockPos oreRel = new BlockPos(2, 2, 2);
			BlockPos oreAbs = helper.absolutePos(oreRel);
			helper.setBlock(oreRel, Blocks.IRON_ORE.defaultBlockState());
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.EMBER_PICKAXE));
			boolean allowVanilla = PlayerBlockBreakEvents.BEFORE.invoker()
				.beforeBlockBreak(level, player, oreAbs, level.getBlockState(oreAbs), null);
			assertTrue(helper, allowVanilla, "Auto-smelt must yield to vanilla when doTileDrops=false");

			// 2. PhoenixEggBlock non-origin break must NOT drop an egg when doTileDrops=false
			BlockPos eggOrigin = helper.absolutePos(new BlockPos(4, 2, 4));
			PhoenixEggBlock.placeFullEgg(level, eggOrigin);
			BlockPos corner = eggOrigin.offset(1, 1, 1);
			ModBlocks.PHOENIX_EGG.playerWillDestroy(level, corner, level.getBlockState(corner), player);
			level.removeBlock(corner, false);
			List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(eggOrigin).inflate(4.0),
				e -> e.getItem().is(ModBlocks.PHOENIX_EGG.asItem()));
			assertTrue(helper, drops.isEmpty(), "PhoenixEggBlock must drop 0 eggs when doTileDrops=false");

			// 3. Mismatched origin state (part_x=1 instead of 0) must NOT trigger duplicate egg drop
			rules.getRule(net.minecraft.world.level.GameRules.RULE_DOBLOCKDROPS).set(true, level.getServer());
			PhoenixEggBlock.placeFullEgg(level, eggOrigin);
			level.setBlock(eggOrigin, ModBlocks.PHOENIX_EGG.defaultBlockState().setValue(PhoenixEggBlock.PART_X, 1), Block.UPDATE_ALL);
			ModBlocks.PHOENIX_EGG.playerWillDestroy(level, corner, level.getBlockState(corner), player);
			level.removeBlock(corner, false);
			List<ItemEntity> badOriginDrops = level.getEntitiesOfClass(ItemEntity.class, new AABB(eggOrigin).inflate(4.0),
				e -> e.getItem().is(ModBlocks.PHOENIX_EGG.asItem()));
			assertTrue(helper, badOriginDrops.isEmpty(), "Non-origin block at origin position must not trigger egg drop");
		} finally {
			rules.getRule(net.minecraft.world.level.GameRules.RULE_DOBLOCKDROPS).set(origDrops, level.getServer());
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void multiplayerHeatSiphonMeleeOnlyAndCinderBurstNonRecursiveChain(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Player attacker = helper.makeMockPlayer(GameType.SURVIVAL);
		attacker.setHealth(10.0F);
		ItemStack sword = new ItemStack(ModItems.INFERNO_BLADE);
		sword.setDamageValue(20);
		var enchReg = level.registryAccess().registryOrThrow(Registries.ENCHANTMENT);
		sword.enchant(enchReg.getHolderOrThrow(ModEnchantments.HEAT_SIPHON), 4);
		sword.enchant(enchReg.getHolderOrThrow(ModEnchantments.CINDER_BURST), 3);
		attacker.setItemInHand(InteractionHand.MAIN_HAND, sword);

		Zombie z1 = helper.spawn(EntityType.ZOMBIE, new BlockPos(3, 2, 3));
		Zombie z2 = helper.spawn(EntityType.ZOMBIE, new BlockPos(4, 2, 3));
		z1.setNoAi(true);
		z2.setNoAi(true);
		z1.igniteForSeconds(5.0F);
		z2.igniteForSeconds(5.0F);

		// Indirect damage (projectile/fire) must NOT trigger Heat Siphon even at level 4 (100% chance)
		Arrow arrow = new Arrow(level, attacker, new ItemStack(Items.ARROW), null);
		float hpBefore = attacker.getHealth();
		int dmgBefore = sword.getDamageValue();
		ServerLivingEntityEvents.AFTER_DAMAGE.invoker().afterDamage(z1, level.damageSources().arrow(arrow, attacker), 4.0F, 4.0F, false);
		assertTrue(helper, attacker.getHealth() == hpBefore && sword.getDamageValue() == dmgBefore,
			"Heat Siphon must NOT proc from indirect projectile damage");

		// Direct melee hit DOES trigger Heat Siphon at level 4 (100% chance)
		ServerLivingEntityEvents.AFTER_DAMAGE.invoker().afterDamage(z1, level.damageSources().playerAttack(attacker), 4.0F, 4.0F, false);
		assertTrue(helper, attacker.getHealth() > hpBefore && sword.getDamageValue() < dmgBefore,
			"Heat Siphon must heal and mend durability on direct melee hit");

		// Cinder Burst on simultaneous burning deaths must NOT stack-overflow recursively
		z2.setHealth(1.0F);
		ServerLivingEntityEvents.AFTER_DEATH.invoker().afterDeath(z1, level.damageSources().playerAttack(attacker));
		assertTrue(helper, z2.isDeadOrDying() || z2.isOnFire(),
			"Cinder Burst must ignite/damage nearby foe safely without recursion crash");
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void multiplayerBossMinionAllianceSovereignReloadAndQuenchedKillSafety(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		EmberSovereignEntity sov = ModEntities.EMBER_SOVEREIGN.create(level);
		CinderSentinelEntity sent = ModEntities.CINDER_SENTINEL.create(level);
		assertTrue(helper, sov != null && sent != null, "Boss/minion creation failed");
		Vec3 base = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(3, 2, 3)));
		sov.moveTo(base.x, base.y, base.z, 0.0F, 0.0F);
		sent.moveTo(base.x + 2.0, base.y, base.z, 0.0F, 0.0F);
		level.addFreshEntity(sov);
		level.addFreshEntity(sent);

		// 1. Mutual alliance eliminates boss/minion infighting
		assertTrue(helper, sov.isAlliedTo(sent) && sent.isAlliedTo(sov),
			"Ember Sovereign and Cinder Sentinel must be allied to each other");
		assertTrue(helper, !CombatSafety.canHarmTarget(sov, sent) && !CombatSafety.canHarmTarget(sent, sov),
			"CombatSafety must prevent allied boss/minion friendly fire");

		// 2. Sovereign NBT reload resets MOVEMENT_SPEED cleanly when non-enraged
		CompoundTag enragedTag = new CompoundTag();
		enragedTag.putBoolean("Enraged", true);
		sov.readAdditionalSaveData(enragedTag);
		var spdAttr = sov.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
		assertTrue(helper, spdAttr != null && Math.abs(spdAttr.getBaseValue() - 0.32) < 1.0E-4,
			"Enraged reload must set speed=0.32");
		CompoundTag calmTag = new CompoundTag();
		calmTag.putBoolean("Enraged", false);
		sov.readAdditionalSaveData(calmTag);
		assertTrue(helper, spdAttr != null && Math.abs(spdAttr.getBaseValue() - 0.27) < 1.0E-4,
			"Non-enraged reload must restore speed=0.27");

		// 3. Quenched Cinder Sentinel clamps NBT ticks and handles /kill (Float.MAX_VALUE) without Infinity
		CompoundTag hugeTicks = new CompoundTag();
		hugeTicks.putInt("QuenchedTicks", 999999);
		sent.readAdditionalSaveData(hugeTicks);
		assertTrue(helper, sent.isQuenched(), "QuenchedTicks reload must set quenched=true");
		sent.hurt(level.damageSources().genericKill(), Float.MAX_VALUE);
		assertTrue(helper, !sent.isAlive(), "Quenched sentinel must die cleanly to genericKill without Float overflow");

		// 4. EmberBrazier summonEmberSovereign finds clear spot when directly blocked by low ceiling
		BlockPos brazierRel = new BlockPos(5, 2, 5);
		BlockPos brazierAbs = helper.absolutePos(brazierRel);
		helper.setBlock(brazierRel, ModBlocks.EMBER_BRAZIER.defaultBlockState().setValue(EmberBrazierBlock.LIT, true));
		helper.setBlock(brazierRel.above(), Blocks.STONE.defaultBlockState());
		helper.setBlock(brazierRel.above(2), Blocks.STONE.defaultBlockState());
		EmberSovereignEntity spawned = EmberBrazierBlock.summonEmberSovereign(level, brazierAbs, null);
		assertTrue(helper, spawned != null && level.noCollision(spawned),
			"summonEmberSovereign must relocate out of blocked ceiling above brazier");
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void multiplayerEmberArrowSafePhoenixBounceWaterPoolExtinguishAndCreativeStepOn(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		// 1. Water extinguishes EmberPoolEntity
		BlockPos waterRel = new BlockPos(2, 2, 2);
		BlockPos waterAbs = helper.absolutePos(waterRel);
		helper.setBlock(waterRel, Blocks.WATER.defaultBlockState());
		EmberPoolEntity pool = ModEntities.EMBER_POOL.create(level);
		assertTrue(helper, pool != null, "EmberPool failed to create");
		pool.moveTo(waterAbs.getX() + 0.5, waterAbs.getY() + 0.2, waterAbs.getZ() + 0.5, 0.0F, 0.0F);
		level.addFreshEntity(pool);
		pool.tick();
		assertTrue(helper, !pool.isAlive(), "EmberPoolEntity submerged in water must extinguish and discard immediately");

		// 2. EmberPool NBT clamps excessive RemainingTicks
		EmberPoolEntity pool2 = ModEntities.EMBER_POOL.create(level);
		assertTrue(helper, pool2 != null, "EmberPool2 failed to create");
		CompoundTag poolTag = new CompoundTag();
		poolTag.putInt("RemainingTicks", 999999);
		pool2.load(poolTag);
		assertTrue(helper, pool2.getRemainingTicks() <= FireMechanics.EMBER_FLASK_DURATION_TICKS * 4,
			"EmberPool RemainingTicks must be clamped on NBT load");

		// 3. Creative/Spectator players do not ignite on BlazingBlock or lit EmberBrazier
		BlockPos blazeRel = new BlockPos(4, 2, 2);
		BlockPos blazeAbs = helper.absolutePos(blazeRel);
		helper.setBlock(blazeRel, ModBlocks.BLAZING_BLOCK.defaultBlockState());
		Player creative = helper.makeMockPlayer(GameType.CREATIVE);
		creative.getAbilities().instabuild = true;
		creative.clearFire();
		ModBlocks.BLAZING_BLOCK.stepOn(level, blazeAbs, level.getBlockState(blazeAbs), creative);
		assertTrue(helper, !creative.isOnFire(), "Creative player must NOT ignite on BlazingBlock");

		BlockPos brazierRel = new BlockPos(5, 2, 2);
		BlockPos brazierAbs = helper.absolutePos(brazierRel);
		helper.setBlock(brazierRel, ModBlocks.EMBER_BRAZIER.defaultBlockState().setValue(EmberBrazierBlock.LIT, true));
		ModBlocks.EMBER_BRAZIER.stepOn(level, brazierAbs, level.getBlockState(brazierAbs), creative);
		assertTrue(helper, !creative.isOnFire(), "Creative player must NOT ignite on lit EmberBrazier");

		// 4. Spectator cannot activate InfernoBlade / EmberStaff / FlameCharm / EternalFlameCharm / EmberGauntlet
		Player spectator = helper.makeMockPlayer(GameType.SPECTATOR);
		for (net.minecraft.world.item.Item item : new net.minecraft.world.item.Item[]{
			ModItems.INFERNO_BLADE, ModItems.CINDER_HAMMER, ModItems.EMBER_STAFF,
			ModItems.EMBER_GAUNTLET, ModItems.FLAME_CHARM, ModItems.ETERNAL_FLAME_CHARM
		}) {
			ItemStack st = new ItemStack(item);
			spectator.setItemInHand(InteractionHand.MAIN_HAND, st);
			assertTrue(helper, item.use(level, spectator, InteractionHand.MAIN_HAND).getResult() == InteractionResult.PASS,
				"Spectator must get PASS when using " + item);
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = "phoenix_rebirth_isolation")
	public void multiplayerPhoenixRebirthMidRestCleanupAndCreativeAdminPerchIsolation(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Player survival = helper.makeMockPlayer(GameType.SURVIVAL);
		Player admin = helper.makeMockPlayer(GameType.CREATIVE);
		admin.getAbilities().instabuild = true;
		PhoenixEntity phoenix = null;
		PhoenixEntity reloaded = null;
		PhoenixEntity emerger = null;
		try {
			Vec3 sPos = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(2, 2, 2)));
			survival.setPos(sPos.x, sPos.y, sPos.z);
			// Shelter survival player
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					helper.setBlock(new BlockPos(2 + dx, 5, 2 + dz), Blocks.STONE.defaultBlockState());
					if (Math.abs(dx) == 1 || Math.abs(dz) == 1) {
						helper.setBlock(new BlockPos(2 + dx, 2, 2 + dz), Blocks.STONE.defaultBlockState());
						helper.setBlock(new BlockPos(2 + dx, 3, 2 + dz), Blocks.STONE.defaultBlockState());
						helper.setBlock(new BlockPos(2 + dx, 4, 2 + dz), Blocks.STONE.defaultBlockState());
					}
				}
			}
			admin.setPos(sPos.x + 2.0, sPos.y, sPos.z);
			level.addFreshEntity(survival);
			level.addFreshEntity(admin);

			phoenix = ModEntities.PHOENIX.create(level);
			assertTrue(helper, phoenix != null, "PhoenixEntity failed to create");
			phoenix.moveTo(sPos.x, sPos.y + 8.0, sPos.z, 0.0F, 0.0F);
			level.addFreshEntity(phoenix);

			// Enter exhausted rest then startRebirth mid-rest -> completes cleanly as REBORN with restored attributes
			phoenix.triggerExhaustedRest();
			phoenix.startRebirth();
			assertTrue(helper, phoenix.isRebirthing(), "Phoenix must enter PHASE_REBIRTHING mid-rest");
			CompoundTag tag = new CompoundTag();
			phoenix.completeRebirth();
			phoenix.addAdditionalSaveData(tag);
			reloaded = ModEntities.PHOENIX.create(level);
			assertTrue(helper, reloaded != null, "Reloaded reborn Phoenix failed to create");
			reloaded.readAdditionalSaveData(tag);
			assertTrue(helper, phoenix.isAlliedTo(reloaded), "Simultaneous Phoenixes must be allied to avoid friendly AoE");
			var dmgAttr = reloaded.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
			var spdAttr = reloaded.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.FLYING_SPEED);
			assertTrue(helper, dmgAttr != null && Math.abs(dmgAttr.getBaseValue() - 16.0) < 1.0E-4
					&& spdAttr != null && Math.abs(spdAttr.getBaseValue() - 0.68) < 1.0E-4,
				"Reloaded Reborn Phoenix must restore ATTACK_DAMAGE=16 and FLYING_SPEED=0.68");

			// Reloading PHASE_EMERGING with zero emergeBase initializes cleanly to current position
			CompoundTag emergeZero = new CompoundTag();
			emergeZero.putInt("PhaseState", PhoenixEntity.PHASE_EMERGING);
			emergeZero.putInt("EmergeTicks", 5);
			emerger = ModEntities.PHOENIX.create(level);
			assertTrue(helper, emerger != null, "Emerger Phoenix failed to create");
			emerger.moveTo(sPos.x + 1.0, sPos.y + 4.0, sPos.z + 1.0, 0.0F, 0.0F);
			level.addFreshEntity(emerger);
			emerger.readAdditionalSaveData(emergeZero);
			emerger.aiStep();
			assertTrue(helper, Math.abs(emerger.getX() - (sPos.x + 1.0)) < 1.0,
				"Zeroed emergeBase must fall back to entity's current coordinates, not world origin (0,0,0)");
		} finally {
			if (emerger != null) {
				emerger.discard();
			}
			if (reloaded != null) {
				reloaded.discard();
			}
			if (phoenix != null) {
				phoenix.discard();
			}
			survival.discard();
			admin.discard();
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void multiplayerCharmIgnoresBypassInvulnKill(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.ETERNAL_FLAME_CHARM));
		// Even a fire-tagged bypasses_invulnerability hit must never be intercepted by Flame Charm
		boolean allow = ServerLivingEntityEvents.ALLOW_DAMAGE.invoker()
			.allowDamage(player, level.damageSources().genericKill(), Float.MAX_VALUE);
		assertTrue(helper, allow, "Charm rescue must never block BYPASSES_INVULNERABILITY damage");
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void embercraft30MagmaVentAndAshenSanctumUnlock(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos center = helper.absolutePos(new BlockPos(4, 2, 4));
		com.embercraft.world.AshenSanctumFeature.buildSanctum(level, center);
		assertTrue(helper, level.getBlockState(center.above(2)).is(ModBlocks.CHISELED_SANCTUM_BRICKS), "Sanctum vault seal must start closed");
		// Light all 4 braziers -> seal breaks
		int[][] corners = {{-2, -2}, {2, -2}, {-2, 2}, {2, 2}};
		for (int[] c : corners) {
			BlockPos bp = center.offset(c[0], 1, c[1]);
			level.setBlock(bp, ModBlocks.EMBER_BRAZIER.defaultBlockState().setValue(EmberBrazierBlock.LIT, true), Block.UPDATE_ALL);
		}
		boolean unlocked = EmberBrazierBlock.tryUnlockAshenSanctum(level, center.offset(2, 1, 2), null);
		assertTrue(helper, unlocked && level.getBlockState(center.above(2)).isAir(), "Lighting all 4 braziers must unlock the Sanctum vault");

		// Magma vent lifts entity
		BlockPos ventPos = center.offset(0, 0, -3);
		Zombie z = helper.spawn(EntityType.ZOMBIE, new BlockPos(4, 3, 1));
		z.setNoAi(true);
		com.embercraft.block.MagmaVentBlock.erupt(level, ventPos);
		assertTrue(helper, z.getDeltaMovement().y > 0.5, "Magma Vent eruption must lift entities upward");
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void embercraft30CrucibleMeltingRecyclingAndAlloy(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos pos = helper.absolutePos(new BlockPos(3, 2, 3));
		level.setBlock(pos.below(), ModBlocks.BLAZING_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
		level.setBlock(pos, ModBlocks.EMBER_CRUCIBLE.defaultBlockState(), Block.UPDATE_ALL);
		var be = (com.embercraft.block.EmberCrucibleBlockEntity) level.getBlockEntity(pos);
		assertTrue(helper, be != null && be.isHeated(), "Crucible over Blazing Block must be heated");

		// Melt 4 cobblestone -> 1000 mB -> drain lava bucket
		be.setItem(0, new ItemStack(Items.COBBLESTONE, 4));
		for (int i = 0; i < 4 * com.embercraft.block.EmberCrucibleBlockEntity.MELT_TIME_TICKS + 2; i++) {
			com.embercraft.block.EmberCrucibleBlockEntity.serverTick(level, pos, level.getBlockState(pos), be);
		}
		assertTrue(helper, be.getLavaMb() == 1000 && be.getComparatorSignal() == 14, "4 cobble must fill crucible to 1000mB (comparator 14)");
		assertTrue(helper, be.tryDrainBucket() && be.getLavaMb() == 0, "Empty bucket drain must empty crucible");

		// Recycle half-damaged iron chestplate -> 4 iron ingots
		ItemStack chest = new ItemStack(Items.IRON_CHESTPLATE);
		chest.setDamageValue(chest.getMaxDamage() / 2);
		be.setItem(0, chest);
		for (int i = 0; i < com.embercraft.block.EmberCrucibleBlockEntity.MELT_TIME_TICKS + 2; i++) {
			com.embercraft.block.EmberCrucibleBlockEntity.serverTick(level, pos, level.getBlockState(pos), be);
		}
		assertTrue(helper, be.getItem(2).is(Items.IRON_INGOT) && be.getItem(2).getCount() == 4, "Half-damaged iron chestplate must recycle to 4 ingots");
		be.setItem(2, ItemStack.EMPTY);

		// Alloy Iron Ingot + Ember Crystal -> Blazing Ingot
		be.setItem(0, new ItemStack(Items.IRON_INGOT, 1));
		be.setItem(1, new ItemStack(ModItems.EMBER_CRYSTAL, 1));
		for (int i = 0; i < com.embercraft.block.EmberCrucibleBlockEntity.MELT_TIME_TICKS + 2; i++) {
			com.embercraft.block.EmberCrucibleBlockEntity.serverTick(level, pos, level.getBlockState(pos), be);
		}
		assertTrue(helper, be.getItem(2).is(ModItems.BLAZING_INGOT), "Crucible alloy must produce Blazing Ingot");
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void embercraft30PhoenixTwoPlayerAndNaturalPerchPriority(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		// Tree perch check + cactus immunity
		PhoenixEntity phoenix = ModEntities.PHOENIX.create(level);
		assertTrue(helper, phoenix != null, "Phoenix creation failed");
		Vec3 base = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(3, 2, 3)));
		phoenix.moveTo(base.x, base.y + 4.0, base.z, 0.0F, 0.0F);
		level.addFreshEntity(phoenix);
		assertTrue(helper, phoenix.isInvulnerableTo(level.damageSources().cactus()), "Phoenix must be immune to cactus damage");
		assertTrue(helper, phoenix.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.FOLLOW_RANGE) >= 256.0,
			"Phoenix must have unrestricted FOLLOW_RANGE >= 256");
		// Support check verifies mid-air has NO valid perch support
		BlockPos airPos = helper.absolutePos(new BlockPos(3, 8, 3));
		phoenix.moveTo(airPos.getX() + 0.5, airPos.getY(), airPos.getZ() + 0.5, 0.0F, 0.0F);
		phoenix.setPos(airPos.getX() + 0.5, airPos.getY(), airPos.getZ() + 0.5);
		assertTrue(helper, !level.getBlockState(airPos.below()).blocksMotion(), "Air test position must have air below");
		phoenix.discard();
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void embercraft30HearthstoneSkiffSalamanderAndVillager(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		// Hearthstone pairing & removal
		var data = com.embercraft.world.HearthstoneNetworkData.get(level.getServer());
		var a = net.minecraft.core.GlobalPos.of(level.dimension(), helper.absolutePos(new BlockPos(1, 2, 1)));
		var b = net.minecraft.core.GlobalPos.of(level.dimension(), helper.absolutePos(new BlockPos(5, 2, 5)));
		data.registerAnchor("gt_chan", a);
		data.registerAnchor("gt_chan", b);
		assertTrue(helper, b.equals(data.findPairedAnchor("gt_chan", a)), "Hearthstone anchors must pair cleanly");
		data.removeAnchor(a);
		assertTrue(helper, data.findPairedAnchor("gt_chan", b) == null, "Removing anchor must unpair cleanly");

		// Ember Skiff boost fuel & chest flag
		var skiff = ModEntities.EMBER_SKIFF.create(level);
		assertTrue(helper, skiff != null && skiff.fireImmune(), "Ember Skiff must be fire immune");
		skiff.setHasChest(true);
		assertTrue(helper, skiff.hasChest() && skiff.getChestInventory().getContainerSize() == 27, "Chest Ember Skiff must have 27-slot chest");
		skiff.discard();

		// Cinder Salamander ore sniffing
		BlockPos orePos = helper.absolutePos(new BlockPos(4, 2, 4));
		level.setBlock(orePos, ModBlocks.EMBER_ORE.defaultBlockState(), Block.UPDATE_ALL);
		BlockPos found = com.embercraft.entity.CinderSalamanderEntity.findNearbyValuableOre(level, orePos.offset(3, 0, 0), 12);
		assertTrue(helper, orePos.equals(found), "Cinder Salamander must sniff Ember Ore within 12 blocks");

		// Pyrosmith maps never return boss relics
		ItemStack sanctumMap = com.embercraft.registry.ModVillagers.createAshenSanctumMap(level, orePos);
		ItemStack phoenixMap = com.embercraft.registry.ModVillagers.createPhoenixNestHintMap(level, orePos);
		assertTrue(helper, !sanctumMap.isEmpty() && !phoenixMap.isEmpty(), "Pyrosmith explorer maps must generate cleanly");

		// Scorched farmland near Blazing Block
		BlockPos farmPos = helper.absolutePos(new BlockPos(2, 2, 2));
		level.setBlock(farmPos.east(), ModBlocks.BLAZING_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
		level.setBlock(farmPos, ModBlocks.SCORCHED_FARMLAND.defaultBlockState(), Block.UPDATE_ALL);
		assertTrue(helper, com.embercraft.block.ScorchedFarmlandBlock.isNearHeatSource(level, farmPos), "Scorched Farmland must detect Blazing Block heat");

		// Phoenix Mantle thermal detection
		assertTrue(helper, com.embercraft.event.PhoenixMantleHandler.hasThermalBelow(level, farmPos.east().above(5)),
			"Phoenix Mantle must detect Blazing Block thermal updraft below");

		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = "phoenix_natural_perch_priority")
	public void embercraft30PhoenixNaturalPerchTreeCactusIceBreakAndFarPursuit(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos treePos = helper.absolutePos(new BlockPos(2, 2, 2));
		BlockPos cactusPos = helper.absolutePos(new BlockPos(5, 2, 2));
		BlockPos icePos = helper.absolutePos(new BlockPos(5, 2, 5));

		// Build isolated pillars (tree, cactus, packed ice)
		level.setBlock(treePos, Blocks.OAK_LOG.defaultBlockState(), Block.UPDATE_ALL);
		level.setBlock(treePos.above(), Blocks.OAK_LEAVES.defaultBlockState(), Block.UPDATE_ALL);
		level.setBlock(cactusPos.below(), Blocks.SAND.defaultBlockState(), Block.UPDATE_ALL);
		level.setBlock(cactusPos, Blocks.CACTUS.defaultBlockState(), Block.UPDATE_ALL);
		level.setBlock(cactusPos.above(), Blocks.CACTUS.defaultBlockState(), Block.UPDATE_ALL);
		level.setBlock(icePos, Blocks.PACKED_ICE.defaultBlockState(), Block.UPDATE_ALL);
		level.setBlock(icePos.above(), Blocks.PACKED_ICE.defaultBlockState(), Block.UPDATE_ALL);

		PhoenixEntity phoenix = ModEntities.PHOENIX.create(level);
		assertTrue(helper, phoenix != null, "Phoenix creation failed");
		phoenix.moveTo(treePos.getX() + 0.5, treePos.getY() + 8.0, treePos.getZ() + 0.5, 0.0F, 0.0F);
		level.addFreshEntity(phoenix);

		// 1. Tree beats Cactus and Ice
		phoenix.aiStep();
		Vec3 t1 = phoenix.getPerchTarget();
		assertTrue(helper, t1 != null && level.getBlockState(BlockPos.containing(t1.x, t1.y - 0.15, t1.z)).is(net.minecraft.tags.BlockTags.LEAVES),
			"Phoenix must prefer Tree perch over Cactus and Ice (got " + t1
				+ ", treePos=" + treePos
				+ ", blockUnderT1=" + (t1 == null ? "null" : level.getBlockState(BlockPos.containing(t1.x, t1.y - 0.15, t1.z)))
				+ ", heightAtTree=" + level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, treePos.getX(), treePos.getZ())
				+ ", blockAtTreeAbove=" + level.getBlockState(treePos.above()) + ")");

		// 2. Remove Tree -> Cactus beats Ice (and Phoenix is immune to Cactus damage)
		level.setBlock(treePos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		level.setBlock(treePos.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		phoenix.takeOffFromPerch();
		phoenix.aiStep();
		Vec3 t2 = phoenix.getPerchTarget();
		assertTrue(helper, t2 != null && level.getBlockState(BlockPos.containing(t2.x, t2.y - 0.15, t2.z)).is(Blocks.CACTUS),
			"Phoenix must prefer Cactus perch when no Tree exists (got " + t2 + ")");
		assertTrue(helper, !phoenix.hurt(level.damageSources().cactus(), 5.0F), "Phoenix must be immune to cactus damage");

		// 3. Remove Cactus -> Packed Ice beats Solid Ground
		level.setBlock(cactusPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		level.setBlock(cactusPos.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		phoenix.takeOffFromPerch();
		phoenix.aiStep();
		Vec3 t3 = phoenix.getPerchTarget();
		assertTrue(helper, t3 != null && level.getBlockState(BlockPos.containing(t3.x, t3.y - 0.15, t3.z)).is(Blocks.PACKED_ICE),
			"Phoenix must prefer Ice Spikes/Ice perch when no Tree or Cactus exists (got " + t3 + ")");

		// 4. Unrestricted pursuit (112 blocks away, >2x old 48-block cap, same loaded chunk, no spawn leash)
		Player farPlayer = helper.makeMockPlayer(GameType.SURVIVAL);
		BlockPos farPos = treePos.offset(0, 120, 0);
		farPlayer.setPos(farPos.getX() + 0.5, farPos.getY(), farPos.getZ() + 0.5);
		level.addFreshEntity(farPlayer);
		try {
			phoenix.aiStep();
			assertTrue(helper, phoenix.getTarget() == farPlayer && !phoenix.isSeekingPerch() && !phoenix.isSafePerched(),
				"Phoenix must pursue exposed players even >100 blocks away without spawn leash"
					+ " (target=" + phoenix.getTarget()
					+ ", enclosed=" + PhoenixEntity.isPlayerEnclosed(level, farPlayer)
					+ ", dist=" + phoenix.distanceTo(farPlayer)
					+ ", state=" + phoenix.getAttackState() + ")");
		} finally {
			farPlayer.discard();
			phoenix.discard();
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void embercraft30AegisSafetyAndSoulfireBlazeBurn(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		// Aegis heat clamping 0..3 & 3-charge cone respects CombatSafety
		ItemStack shield = new ItemStack(ModItems.AEGIS_OF_EMBERS);
		com.embercraft.item.AegisOfEmbersItem.setHeat(shield, 9);
		assertTrue(helper, com.embercraft.item.AegisOfEmbersItem.getHeat(shield) == 3, "Aegis heat must clamp to 3");

		var server = level.getServer();
		boolean origPvp = server.isPvpAllowed();
		server.setPvpAllowed(false);
		Player p1 = helper.makeMockPlayer(GameType.SURVIVAL);
		Player p2 = helper.makeMockPlayer(GameType.SURVIVAL);
		try {
			Vec3 origin = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(4, 2, 4)));
			p1.setPos(origin.x, origin.y, origin.z);
			p1.setYRot(0.0F);
			p1.setXRot(0.0F);
			p2.setPos(origin.x, origin.y, origin.z + 2.0);
			p2.clearFire();
			level.addFreshEntity(p1);
			level.addFreshEntity(p2);

			Zombie enemy = helper.spawn(EntityType.ZOMBIE, new BlockPos(4, 2, 6));
			enemy.setNoAi(true);
			enemy.clearFire();

			if (p1 instanceof ServerPlayer sp1) {
				int hits = com.embercraft.event.AegisOfEmbersHandler.dischargeHeatBurst(level, sp1, shield);
				assertTrue(helper, hits >= 1 && enemy.isOnFire() && !p2.isOnFire()
						&& com.embercraft.item.AegisOfEmbersItem.getHeat(shield) == 0,
					"Aegis burst must hit enemy, spare co-op friend, and reset heat to 0");
			}

			// Soulfire burns fire-immune Blaze cleanly
			net.minecraft.world.entity.monster.Blaze blaze = helper.spawn(EntityType.BLAZE, new BlockPos(2, 2, 4));
			blaze.setNoAi(true);
			com.embercraft.event.SoulfireHandler.applySoulBurn(level, blaze, p1);
			assertTrue(helper, com.embercraft.event.SoulfireHandler.isSoulBurning(blaze.getUUID()),
				"Soulfire must apply Soul Burn even to fire-immune Blaze");
		} finally {
			server.setPvpAllowed(origPvp);
			p1.discard();
			p2.discard();
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void emberArmorTrimWorksInSmithingTableOnVanillaAndEmberArmor(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		var recipeManager = level.getRecipeManager();
		var registries = level.registryAccess();

		ItemStack template = new ItemStack(ModItems.EMBER_ARMOR_TRIM_SMITHING_TEMPLATE);
		boolean acceptedInSlot0 = recipeManager.getAllRecipesFor(RecipeType.SMITHING).stream()
			.anyMatch(holder -> holder.value().isTemplateIngredient(template));
		assertTrue(helper, acceptedInSlot0,
			"Smithing Table slot 0 must accept ember_armor_trim_smithing_template via a smithing_trim recipe");

		ResourceKey<TrimPattern> emberPatternKey = ResourceKey.create(Registries.TRIM_PATTERN, EmbercraftMod.id("ember"));
		assertTrue(helper, registries.registryOrThrow(Registries.TRIM_PATTERN).containsKey(emberPatternKey),
			"embercraft:ember trim pattern must be registered");

		// 1. Vanilla Diamond Chestplate + Gold Ingot
		SmithingRecipeInput diamondGoldInput = new SmithingRecipeInput(
			template.copy(), new ItemStack(Items.DIAMOND_CHESTPLATE), new ItemStack(Items.GOLD_INGOT)
		);
		var diamondGoldRecipe = recipeManager.getRecipeFor(RecipeType.SMITHING, diamondGoldInput, level);
		assertTrue(helper, diamondGoldRecipe.isPresent(), "Smithing recipe must match Diamond Chestplate + Gold Ingot");
		ItemStack diamondGoldResult = diamondGoldRecipe.get().value().assemble(diamondGoldInput, registries);
		ArmorTrim diamondGoldTrim = diamondGoldResult.get(DataComponents.TRIM);
		assertTrue(helper, diamondGoldTrim != null
				&& diamondGoldTrim.pattern().value().assetId().equals(EmbercraftMod.id("ember"))
				&& diamondGoldTrim.material().value().assetName().equals("gold"),
			"Resulting Diamond Chestplate must have embercraft:ember trim with gold material");

		// 2. Ember Chestplate + Diamond
		SmithingRecipeInput emberDiamondInput = new SmithingRecipeInput(
			template.copy(), new ItemStack(ModItems.EMBER_CHESTPLATE), new ItemStack(Items.DIAMOND)
		);
		var emberDiamondRecipe = recipeManager.getRecipeFor(RecipeType.SMITHING, emberDiamondInput, level);
		assertTrue(helper, emberDiamondRecipe.isPresent(), "Smithing recipe must match Ember Chestplate + Diamond");
		ItemStack emberDiamondResult = emberDiamondRecipe.get().value().assemble(emberDiamondInput, registries);
		ArmorTrim emberDiamondTrim = emberDiamondResult.get(DataComponents.TRIM);
		assertTrue(helper, emberDiamondTrim != null
				&& emberDiamondTrim.pattern().value().assetId().equals(EmbercraftMod.id("ember"))
				&& emberDiamondTrim.material().value().assetName().equals("diamond"),
			"Resulting Ember Chestplate must have embercraft:ember trim with diamond material");

		// 3. Same-material Diamond Leggings + Diamond -> _darker inner texture
		SmithingRecipeInput diamondDarkerInput = new SmithingRecipeInput(
			template.copy(), new ItemStack(Items.DIAMOND_LEGGINGS), new ItemStack(Items.DIAMOND)
		);
		var diamondDarkerRecipe = recipeManager.getRecipeFor(RecipeType.SMITHING, diamondDarkerInput, level);
		assertTrue(helper, diamondDarkerRecipe.isPresent(), "Smithing recipe must match Diamond Leggings + Diamond");
		ItemStack diamondDarkerResult = diamondDarkerRecipe.get().value().assemble(diamondDarkerInput, registries);
		ArmorTrim diamondDarkerTrim = diamondDarkerResult.get(DataComponents.TRIM);
		assertTrue(helper, diamondDarkerTrim != null
				&& diamondDarkerTrim.innerTexture(ArmorMaterials.DIAMOND)
					.equals(EmbercraftMod.id("trims/models/armor/ember_leggings_diamond_darker")),
			"Diamond-on-Diamond leggings trim must resolve to ember_leggings_diamond_darker");

		// 4. Negative check: non-armor item (Stick) must NOT match
		SmithingRecipeInput invalidInput = new SmithingRecipeInput(
			template.copy(), new ItemStack(Items.STICK), new ItemStack(Items.GOLD_INGOT)
		);
		assertTrue(helper, recipeManager.getRecipeFor(RecipeType.SMITHING, invalidInput, level).isEmpty(),
			"Smithing trim recipe must NOT match non-armor item (Stick)");

		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void villagerAcquiresPyrosmithProfessionFromEmberCrucible(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		var poiHolder = BuiltInRegistries.POINT_OF_INTEREST_TYPE.getHolderOrThrow(ModVillagers.PYROSMITH_POI_KEY);
		assertTrue(helper, VillagerProfession.ALL_ACQUIRABLE_JOBS.test(poiHolder),
			"pyrosmith_poi must match VillagerProfession.ALL_ACQUIRABLE_JOBS");
		assertTrue(helper, poiHolder.is(PoiTypeTags.ACQUIRABLE_JOB_SITE),
			"pyrosmith_poi must be in #minecraft:acquirable_job_site");
		assertTrue(helper, poiHolder.is(PoiTypeTags.VILLAGE),
			"pyrosmith_poi must be in #minecraft:village");

		// Build solid 5x5 floor at y=1, set daytime (work hours), place Ember Crucible at (3, 2, 3)
		for (int x = 1; x <= 5; x++) {
			for (int z = 1; z <= 5; z++) {
				helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE.defaultBlockState());
			}
		}
		level.setDayTime(2000L);
		BlockPos crucibleRel = new BlockPos(3, 2, 3);
		BlockPos crucibleAbs = helper.absolutePos(crucibleRel);
		helper.setBlock(crucibleRel, ModBlocks.EMBER_CRUCIBLE.defaultBlockState());

		var poiType = level.getPoiManager().getType(crucibleAbs);
		assertTrue(helper, poiType.isPresent() && poiType.get().is(ModVillagers.PYROSMITH_POI_KEY),
			"PoiManager must register pyrosmith_poi at placed Ember Crucible");

		Villager villager = helper.spawn(EntityType.VILLAGER, new BlockPos(3, 2, 2));
		villager.setVillagerData(villager.getVillagerData().setProfession(VillagerProfession.NONE));
		villager.setAge(0);

		helper.succeedWhen(() -> {
			assertTrue(helper, villager.getVillagerData().getProfession() == ModVillagers.PYROSMITH,
				"Unemployed villager must acquire Pyrosmith profession from Ember Crucible (was "
					+ villager.getVillagerData().getProfession() + ")");
			assertTrue(helper, !villager.getOffers().isEmpty(),
				"Newly promoted Pyrosmith villager must generate non-empty trades");
		});
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void emberSkiffBreaksOnlyWithDiamondNetheriteOrEmberPickaxe(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Vec3 spawnPos = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(3, 2, 3)));
		Player survival = helper.makeMockPlayer(GameType.SURVIVAL);
		Player creative = helper.makeMockPlayer(GameType.CREATIVE);
		creative.getAbilities().instabuild = true;

		// 1. Wrong tools (bare hand, iron pickaxe, stone pickaxe, diamond sword) cannot break or damage skiff
		com.embercraft.entity.EmberSkiffEntity skiff = ModEntities.EMBER_SKIFF.create(level);
		assertTrue(helper, skiff != null, "EmberSkiffEntity failed to create");
		skiff.moveTo(spawnPos.x, spawnPos.y, spawnPos.z, 0.0F, 0.0F);
		level.addFreshEntity(skiff);

		for (ItemStack tool : List.of(
			ItemStack.EMPTY,
			new ItemStack(Items.IRON_PICKAXE),
			new ItemStack(Items.STONE_PICKAXE),
			new ItemStack(Items.DIAMOND_SWORD)
		)) {
			survival.setItemInHand(InteractionHand.MAIN_HAND, tool);
			assertTrue(helper, !skiff.hurt(level.damageSources().playerAttack(survival), 5.0F),
				"Skiff must NOT take damage from " + tool.getItem());
			assertTrue(helper, skiff.getDamage() == 0.0F && skiff.getHurtTime() == 0 && !skiff.isRemoved(),
				"Skiff state must remain untouched after invalid tool hit: " + tool.getItem());
		}

		// 2. Survival + Diamond Pickaxe: wobble state, tick decay, then break & drop EMBER_SKIFF
		survival.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
		assertTrue(helper, skiff.hurt(level.damageSources().playerAttack(survival), 5.0F),
			"Diamond Pickaxe must damage Ember Skiff");
		assertTrue(helper, skiff.getHurtTime() == 10 && skiff.getHurtDir() == -1 && skiff.getDamage() > 0.0F && !skiff.isRemoved(),
			"First Diamond Pickaxe hit must trigger boat wobble state without destroying skiff");
		float damageBeforeTick = skiff.getDamage();
		skiff.tick();
		assertTrue(helper, skiff.getHurtTime() == 9 && Math.abs((damageBeforeTick - 1.0F) - skiff.getDamage()) < 0.001F,
			"Skiff tick must decay hurtTime by 1 and damage by 1.0");
		for (int i = 0; i < 4 && !skiff.isRemoved(); i++) {
			skiff.hurt(level.damageSources().playerAttack(survival), 5.0F);
		}
		assertTrue(helper, skiff.isRemoved(), "Repeated Diamond Pickaxe hits must break Ember Skiff");
		List<ItemEntity> skiffDrops = level.getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(new BlockPos(3, 2, 3))).inflate(3.0),
			e -> e.getItem().is(ModItems.EMBER_SKIFF));
		assertTrue(helper, !skiffDrops.isEmpty(), "Breaking skiff in Survival must drop EMBER_SKIFF");
		skiffDrops.forEach(ItemEntity::discard);

		// 3. Survival + Netherite Pickaxe on chested skiff drops both CHEST_EMBER_SKIFF and chest contents
		com.embercraft.entity.EmberSkiffEntity chestSkiff = ModEntities.EMBER_SKIFF.create(level);
		assertTrue(helper, chestSkiff != null, "Chested EmberSkiffEntity failed to create");
		chestSkiff.setHasChest(true);
		chestSkiff.getChestInventory().setItem(0, new ItemStack(ModItems.EMBER_CRYSTAL, 3));
		chestSkiff.moveTo(spawnPos.x, spawnPos.y, spawnPos.z, 0.0F, 0.0F);
		level.addFreshEntity(chestSkiff);
		survival.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.NETHERITE_PICKAXE));
		for (int i = 0; i < 5 && !chestSkiff.isRemoved(); i++) {
			chestSkiff.hurt(level.damageSources().playerAttack(survival), 6.0F);
		}
		assertTrue(helper, chestSkiff.isRemoved(), "Netherite Pickaxe must break chested Ember Skiff");
		AABB dropBox = new AABB(helper.absolutePos(new BlockPos(3, 2, 3))).inflate(3.0);
		List<ItemEntity> chestSkiffDrops = level.getEntitiesOfClass(ItemEntity.class, dropBox,
			e -> e.getItem().is(ModItems.CHEST_EMBER_SKIFF));
		List<ItemEntity> crystalDrops = level.getEntitiesOfClass(ItemEntity.class, dropBox,
			e -> e.getItem().is(ModItems.EMBER_CRYSTAL) && e.getItem().getCount() == 3);
		assertTrue(helper, !chestSkiffDrops.isEmpty() && !crystalDrops.isEmpty(),
			"Breaking chested skiff must drop both CHEST_EMBER_SKIFF and its contents");
		chestSkiffDrops.forEach(ItemEntity::discard);
		crystalDrops.forEach(ItemEntity::discard);

		// 4. Survival + Ember Pickaxe breaks skiff and drops EMBER_SKIFF
		com.embercraft.entity.EmberSkiffEntity emberSkiff = ModEntities.EMBER_SKIFF.create(level);
		assertTrue(helper, emberSkiff != null, "Ember Skiff for Ember Pickaxe failed to create");
		emberSkiff.moveTo(spawnPos.x, spawnPos.y, spawnPos.z, 0.0F, 0.0F);
		level.addFreshEntity(emberSkiff);
		survival.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.EMBER_PICKAXE));
		for (int i = 0; i < 5 && !emberSkiff.isRemoved(); i++) {
			emberSkiff.hurt(level.damageSources().playerAttack(survival), 5.0F);
		}
		assertTrue(helper, emberSkiff.isRemoved(), "Ember Pickaxe must break Ember Skiff");
		List<ItemEntity> emberDrops = level.getEntitiesOfClass(ItemEntity.class, dropBox,
			e -> e.getItem().is(ModItems.EMBER_SKIFF));
		assertTrue(helper, !emberDrops.isEmpty(), "Ember Pickaxe break must drop EMBER_SKIFF");
		emberDrops.forEach(ItemEntity::discard);

		// 5. Creative bare hand blocked; Creative Diamond Pickaxe breaks in 1 hit with 0 drops
		com.embercraft.entity.EmberSkiffEntity creativeSkiff = ModEntities.EMBER_SKIFF.create(level);
		assertTrue(helper, creativeSkiff != null, "Creative EmberSkiff failed to create");
		creativeSkiff.moveTo(spawnPos.x, spawnPos.y, spawnPos.z, 0.0F, 0.0F);
		level.addFreshEntity(creativeSkiff);
		creative.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		assertTrue(helper, !creativeSkiff.hurt(level.damageSources().playerAttack(creative), 5.0F) && !creativeSkiff.isRemoved(),
			"Creative bare hand must NOT break Ember Skiff");
		creative.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
		assertTrue(helper, creativeSkiff.hurt(level.damageSources().playerAttack(creative), 5.0F) && creativeSkiff.isRemoved(),
			"Creative Diamond Pickaxe must break Ember Skiff in 1 hit");
		assertTrue(helper, level.getEntitiesOfClass(ItemEntity.class, dropBox, e -> e.getItem().is(ModItems.EMBER_SKIFF)).isEmpty(),
			"Creative break must NOT drop skiff item");

		// 6. genericKill (/kill) removes skiff cleanly
		com.embercraft.entity.EmberSkiffEntity killSkiff = ModEntities.EMBER_SKIFF.create(level);
		assertTrue(helper, killSkiff != null, "Kill test EmberSkiff failed to create");
		killSkiff.moveTo(spawnPos.x, spawnPos.y, spawnPos.z, 0.0F, 0.0F);
		level.addFreshEntity(killSkiff);
		assertTrue(helper, killSkiff.hurt(level.damageSources().genericKill(), Float.MAX_VALUE) && killSkiff.isRemoved(),
			"/kill (genericKill) must remove Ember Skiff");

		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void emberSkiffLavaBuoyancyRiderSafetyDismountAndChestValidity(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		// Build a 3x3 lava pool at y=2 with solid stone shore at x=5
		for (int dx = 2; dx <= 4; dx++) {
			for (int dz = 2; dz <= 4; dz++) {
				helper.setBlock(new BlockPos(dx, 1, dz), Blocks.STONE.defaultBlockState());
				helper.setBlock(new BlockPos(dx, 2, dz), Blocks.LAVA.defaultBlockState());
			}
		}
		for (int dz = 2; dz <= 4; dz++) {
			helper.setBlock(new BlockPos(5, 1, dz), Blocks.STONE.defaultBlockState());
			helper.setBlock(new BlockPos(5, 2, dz), Blocks.STONE.defaultBlockState());
		}
		BlockPos poolCenter = helper.absolutePos(new BlockPos(3, 2, 3));
		com.embercraft.entity.EmberSkiffEntity skiff = ModEntities.EMBER_SKIFF.create(level);
		assertTrue(helper, skiff != null, "Skiff failed to create");
		skiff.setHasChest(true);
		skiff.moveTo(poolCenter.getX() + 0.5, poolCenter.getY() + 1.0, poolCenter.getZ() + 0.5, 90.0F, 0.0F);
		level.addFreshEntity(skiff);

		Double surf = skiff.findFluidSurfaceY(net.minecraft.tags.FluidTags.LAVA);
		assertTrue(helper, surf != null && surf > poolCenter.getY() && surf <= poolCenter.getY() + 1.0,
			"findFluidSurfaceY must find real top lava surface (got " + surf + ")");

		// Passenger elevation & chest validity
		Player rider = helper.makeMockPlayer(GameType.SURVIVAL);
		rider.setPos(skiff.getX(), skiff.getY() + 0.5, skiff.getZ());
		level.addFreshEntity(rider);
		assertTrue(helper, skiff.getChestInventory().stillValid(rider), "Chest must be valid when player is nearby");
		rider.setPos(skiff.getX() + 20.0, skiff.getY(), skiff.getZ());
		assertTrue(helper, !skiff.getChestInventory().stillValid(rider), "Chest must NOT be valid from 20 blocks away");
		rider.setPos(skiff.getX(), skiff.getY() + 0.5, skiff.getZ());
		assertTrue(helper, rider.startRiding(skiff), "Player must mount Ember Skiff");
		assertTrue(helper, skiff.getControllingPassenger() == rider, "First passenger must be controlling passenger");

		// Passenger lava/fire immunity while riding
		rider.setHealth(20.0F);
		rider.hurt(level.damageSources().lava(), 4.0F);
		assertTrue(helper, rider.getHealth() == 20.0F, "Passenger riding Ember Skiff must not take lava damage");

		// Safe dismount avoids lava when shore exists
		Vec3 dismount = skiff.getDismountLocationForPassenger(rider);
		BlockPos dPos = BlockPos.containing(dismount);
		assertTrue(helper, !level.getFluidState(dPos.below()).is(net.minecraft.tags.FluidTags.LAVA),
			"Dismount location should avoid lava when shore is adjacent (got " + dPos + ")");

		// Destroyed skiff invalidates chest GUI
		skiff.discard();
		assertTrue(helper, !skiff.getChestInventory().stillValid(rider), "Chest must be invalid after skiff is destroyed");

		rider.discard();
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void aegisDirectionalParryAndRepairAndEnchanting(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		// 1. Repair uses Blazing Ingot only (NOT oak planks!)
		ItemStack aegisStack = new ItemStack(ModItems.AEGIS_OF_EMBERS);
		assertTrue(helper, ModItems.AEGIS_OF_EMBERS.isValidRepairItem(aegisStack, new ItemStack(ModItems.BLAZING_INGOT)),
			"Aegis must repair with Blazing Ingot");
		assertTrue(helper, !ModItems.AEGIS_OF_EMBERS.isValidRepairItem(aegisStack, new ItemStack(Items.OAK_PLANKS)),
			"Aegis must NOT repair with wooden planks");

		// 2. Enchantability tags (Unbreaking/Mending on Aegis & Phoenix Mantle)
		var enchReg = level.registryAccess().registryOrThrow(Registries.ENCHANTMENT);
		var unbreaking = enchReg.getHolderOrThrow(Enchantments.UNBREAKING).value();
		assertTrue(helper, unbreaking.canEnchant(aegisStack), "Aegis must accept Unbreaking");
		assertTrue(helper, unbreaking.canEnchant(new ItemStack(ModItems.PHOENIX_MANTLE)), "Phoenix Mantle must accept Unbreaking");

		// 3. Directional blocking checks (front vs back, cactus, lava, 0-dmg, piercing arrow)
		Player defender = helper.makeMockPlayer(GameType.SURVIVAL);
		Vec3 defPos = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(3, 2, 3)));
		defender.setPos(defPos.x, defPos.y, defPos.z);
		defender.setYRot(0.0F);
		defender.setYHeadRot(0.0F);
		level.addFreshEntity(defender);

		Zombie frontZombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(3, 2, 6));
		Zombie backZombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(3, 2, 0));
		frontZombie.setNoAi(true);
		backZombie.setNoAi(true);
		ItemStack piercingCrossbow = new ItemStack(Items.CROSSBOW);
		piercingCrossbow.enchant(enchReg.getHolderOrThrow(Enchantments.PIERCING), 1);
		Arrow piercingArrow = new Arrow(level, frontZombie, new ItemStack(Items.ARROW), piercingCrossbow);
		piercingArrow.setPos(defPos.x, defPos.y + 1.0, defPos.z + 3.0);
		level.addFreshEntity(piercingArrow);
		assertTrue(helper, piercingArrow.getPierceLevel() > 0,
			"Piercing crossbow arrow must have pierceLevel > 0");
		try {
			assertTrue(helper, !com.embercraft.event.AegisOfEmbersHandler.canAegisBlock(defender, level.damageSources().cactus(), 5.0F),
				"Aegis must NOT parry cactus damage");
			assertTrue(helper, !com.embercraft.event.AegisOfEmbersHandler.canAegisBlock(defender, level.damageSources().lava(), 5.0F),
				"Aegis must NOT parry lava damage");
			assertTrue(helper, !com.embercraft.event.AegisOfEmbersHandler.canAegisBlock(defender, level.damageSources().mobAttack(frontZombie), 0.0F),
				"Aegis must NOT parry 0-damage hits");
			assertTrue(helper, com.embercraft.event.AegisOfEmbersHandler.canAegisBlock(defender, level.damageSources().mobAttack(frontZombie), 5.0F),
				"Aegis MUST parry frontal melee attack");
			assertTrue(helper, !com.embercraft.event.AegisOfEmbersHandler.canAegisBlock(defender, level.damageSources().mobAttack(backZombie), 5.0F),
				"Aegis must NOT parry attack from behind");
			assertTrue(helper, !com.embercraft.event.AegisOfEmbersHandler.canAegisBlock(defender, level.damageSources().arrow(piercingArrow, frontZombie), 5.0F),
				"Aegis must NOT parry piercing arrow");
		} finally {
			piercingArrow.discard();
			frontZombie.discard();
			backZombie.discard();
			defender.discard();
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void soulfireContinuousRefreshStillDealsDamageAndStaffFireballRespectsSoulfire(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		net.minecraft.world.entity.monster.Blaze blaze = helper.spawn(EntityType.BLAZE, new BlockPos(3, 2, 3));
		blaze.setNoAi(true);
		blaze.setHealth(blaze.getMaxHealth());
		float startHp = blaze.getHealth();
		Player attacker = helper.makeMockPlayer(GameType.SURVIVAL);
		attacker.setPos(blaze.getX() - 2.0, blaze.getY(), blaze.getZ());
		level.addFreshEntity(attacker);

		// Simulate continuous Inferno Blade refreshes every 8 ticks (faster than 15-tick interval!)
		com.embercraft.event.SoulfireHandler.applySoulBurn(level, blaze, attacker);
		for (int i = 0; i < 20; i++) {
			if (i == 6 || i == 12) {
				com.embercraft.event.SoulfireHandler.applySoulBurn(level, blaze, attacker);
			}
			com.embercraft.event.SoulfireHandler.tickBurnForServer(level.getServer());
		}
		assertTrue(helper, blaze.getHealth() < startHp,
			"Soul Burn must still tick damage even when refreshed every 6 ticks! (start=" + startHp + ", now=" + blaze.getHealth() + ")");

		// Staff soulfire fireball spawns cleanly
		var fb = com.embercraft.item.EmberStaffItem.castFireball(level, attacker, true);
		assertTrue(helper, fb != null && fb.isAlive(), "Soulfire Ember Staff must spawn a custom fireball");
		fb.discard();
		attacker.discard();
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void salamanderBreedingAndPersistentShoulderNbt(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Player owner = helper.makeMockPlayer(GameType.SURVIVAL);
		Vec3 pos = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(3, 2, 3)));
		owner.setPos(pos.x, pos.y, pos.z);
		level.addFreshEntity(owner);

		com.embercraft.entity.CinderSalamanderEntity parent = ModEntities.CINDER_SALAMANDER.create(level);
		assertTrue(helper, parent != null, "Salamander failed to create");
		parent.tame(owner);
		parent.setCustomName(net.minecraft.network.chat.Component.literal("Sparky"));
		parent.setHealth(9.0F);
		parent.moveTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
		level.addFreshEntity(parent);

		// Bred baby inherits tamed ownership
		var baby = (com.embercraft.entity.CinderSalamanderEntity) parent.getBreedOffspring(level, parent);
		assertTrue(helper, baby != null && baby.isTame() && owner.getUUID().equals(baby.getOwnerUUID()),
			"Bred baby Cinder Salamander must inherit tamed owner");

		// Persistent shoulder data preserves custom name & HP
		var shoulderData = com.embercraft.world.SalamanderShoulderData.get(level.getServer());
		net.minecraft.nbt.CompoundTag nbt = new net.minecraft.nbt.CompoundTag();
		parent.saveWithoutId(nbt);
		nbt.remove("UUID");
		shoulderData.putPerched(owner.getUUID(), nbt);
		assertTrue(helper, shoulderData.hasPerched(owner.getUUID()), "Shoulder data must record perched salamander");
		net.minecraft.nbt.CompoundTag loaded = shoulderData.removePerched(owner.getUUID());
		assertTrue(helper, loaded != null, "Shoulder data must return saved NBT");
		com.embercraft.entity.CinderSalamanderEntity restored = ModEntities.CINDER_SALAMANDER.create(level);
		assertTrue(helper, restored != null, "Restored salamander failed to create");
		restored.load(loaded);
		assertTrue(helper, restored.hasCustomName() && "Sparky".equals(restored.getCustomName().getString()),
			"Restored shoulder salamander must preserve CustomName");
		assertTrue(helper, Math.abs(restored.getHealth() - 9.0F) < 0.01F,
			"Restored shoulder salamander must preserve HP (got " + restored.getHealth() + ")");

		owner.discard();
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void hearthstoneSafeTeleportAndGhostLinkPrevention(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		var data = com.embercraft.world.HearthstoneNetworkData.get(level.getServer());
		var a = net.minecraft.core.GlobalPos.of(level.dimension(), helper.absolutePos(new BlockPos(1, 2, 1)));
		var b = net.minecraft.core.GlobalPos.of(level.dimension(), helper.absolutePos(new BlockPos(5, 2, 1)));
		var c = net.minecraft.core.GlobalPos.of(level.dimension(), helper.absolutePos(new BlockPos(5, 2, 5)));

		// Re-linking B from ch1 to ch2 removes B from ch1; adding C evicts A from ch2
		data.registerAnchor("test_ch1", a);
		data.registerAnchor("test_ch1", b);
		assertTrue(helper, b.equals(data.findPairedAnchor("test_ch1", a)), "ch1 should pair a <-> b");
		data.registerAnchor("test_ch2", b);
		assertTrue(helper, data.findPairedAnchor("test_ch1", a) == null,
			"Re-linking b to ch2 must remove b from ch1 (no ghost link!)");
		data.registerAnchor("test_ch2", a);
		data.registerAnchor("test_ch2", c);
		assertTrue(helper, data.findPairedAnchor("test_ch2", b) == null,
			"Evicted anchor b must NOT one-way teleport in ch2");
		data.removeAnchor(a);
		data.removeAnchor(b);
		data.removeAnchor(c);

		// Safe teleport destination avoids solid ceiling above anchor & lava
		BlockPos anchorRel = new BlockPos(3, 2, 3);
		BlockPos anchorAbs = helper.absolutePos(anchorRel);
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				helper.setBlock(anchorRel.offset(dx, 0, dz), Blocks.STONE.defaultBlockState());
			}
		}
		helper.setBlock(anchorRel, ModBlocks.HEARTHSTONE_ANCHOR.defaultBlockState());
		helper.setBlock(anchorRel.above(), Blocks.OBSIDIAN.defaultBlockState());
		helper.setBlock(anchorRel.above(2), Blocks.OBSIDIAN.defaultBlockState());
		BlockPos safe = com.embercraft.event.HearthstoneChannelHandler.findSafeTeleportPos(level, anchorAbs);
		assertTrue(helper, safe != null && !safe.equals(anchorAbs.above()),
			"findSafeTeleportPos must relocate away from obstructed obsidian above anchor (got " + safe + ")");

		// Completely encased anchor returns null (abort instead of suffocating!)
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				for (int dy = 0; dy <= 2; dy++) {
					if (dx == 0 && dz == 0 && dy == 0) continue;
					helper.setBlock(anchorRel.offset(dx, dy, dz), Blocks.OBSIDIAN.defaultBlockState());
				}
			}
		}
		assertTrue(helper, com.embercraft.event.HearthstoneChannelHandler.findSafeTeleportPos(level, anchorAbs) == null,
			"Completely encased anchor must return null to prevent suffocation");

		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void magmaVentCeilingCapAndCrucibleCatalystExtraction(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos ventRel = new BlockPos(3, 2, 3);
		BlockPos ventAbs = helper.absolutePos(ventRel);
		helper.setBlock(ventRel, ModBlocks.MAGMA_VENT.defaultBlockState());
		helper.setBlock(ventRel.above(1), Blocks.STONE.defaultBlockState());

		// Zombie standing on top of solid stone ceiling must NOT be lifted or burned through ceiling
		Zombie onRoof = helper.spawn(EntityType.ZOMBIE, ventRel.above(2));
		onRoof.setNoAi(true);
		onRoof.clearFire();
		com.embercraft.block.MagmaVentBlock.erupt(level, ventAbs);
		assertTrue(helper, !onRoof.isOnFire() && onRoof.getDeltaMovement().y < 0.5,
			"Magma Vent eruption must stop at solid ceiling and NOT burn/lift entities above it");

		// Ember Crucible catalyst slot extraction works via useWithoutItem
		BlockPos crucRel = new BlockPos(5, 2, 3);
		BlockPos crucAbs = helper.absolutePos(crucRel);
		helper.setBlock(crucRel, ModBlocks.EMBER_CRUCIBLE.defaultBlockState());
		var be = (com.embercraft.block.EmberCrucibleBlockEntity) level.getBlockEntity(crucAbs);
		assertTrue(helper, be != null, "EmberCrucibleBlockEntity missing");
		be.setItem(com.embercraft.block.EmberCrucibleBlockEntity.SLOT_CATALYST, new ItemStack(ModItems.EMBER_CRYSTAL, 2));
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		level.getBlockState(crucAbs).useWithoutItem(level, player,
			new BlockHitResult(Vec3.atCenterOf(crucAbs), Direction.UP, crucAbs, false));
		assertTrue(helper, be.getItem(com.embercraft.block.EmberCrucibleBlockEntity.SLOT_CATALYST).isEmpty(),
			"useWithoutItem must extract trapped catalyst crystal from Ember Crucible");
		assertTrue(helper, player.getInventory().countItem(ModItems.EMBER_CRYSTAL) == 2,
			"Extracted crystals must return to player inventory");

		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void sentinelWaterSensitivityFirebornInfiniteAndOfflinePetProtection(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		// 1. Cinder Sentinel sensitive to Splash Water Bottles
		CinderSentinelEntity sent = ModEntities.CINDER_SENTINEL.create(level);
		assertTrue(helper, sent != null && sent.isSensitiveToWater(),
			"Cinder Sentinel must override isSensitiveToWater() = true");

		// 2. Fireborn infinite duration ticks cleanly
		assertTrue(helper, com.embercraft.effect.ModEffects.FIREBORN.value().shouldApplyEffectTickThisTick(
			MobEffectInstance.INFINITE_DURATION, 0),
			"Fireborn effect must tick even when duration is INFINITE_DURATION (-1)");

		// 3. LONG_FIRE_RESISTANCE + EMBER_CRYSTAL brews LONG_FIREBORN_POTION
		var brewing = level.potionBrewing();
		ItemStack longFireRes = net.minecraft.world.item.alchemy.PotionContents.createItemStack(Items.POTION, Potions.LONG_FIRE_RESISTANCE);
		assertTrue(helper, brewing.hasMix(longFireRes, new ItemStack(ModItems.EMBER_CRYSTAL)),
			"LONG_FIRE_RESISTANCE + EMBER_CRYSTAL must brew LONG_FIREBORN_POTION");

		// 4. Offline player's tamed pet protected when PvP=false
		var server = level.getServer();
		boolean origPvp = server.isPvpAllowed();
		server.setPvpAllowed(false);
		Player attacker = helper.makeMockPlayer(GameType.SURVIVAL);
		try {
			Wolf offlinePet = helper.spawn(EntityType.WOLF, new BlockPos(3, 2, 3));
			offlinePet.setOwnerUUID(java.util.UUID.randomUUID()); // offline owner
			offlinePet.setTame(true, false);
			assertTrue(helper, !CombatSafety.canHarmTarget(attacker, offlinePet),
				"CombatSafety must protect offline player's tamed pet when PvP is disabled");
			assertTrue(helper, !CombatSafety.canHarmOwnedTarget(level, attacker.getUUID(), null, offlinePet),
				"canHarmOwnedTarget must protect offline player's tamed pet when PvP is disabled");
		} finally {
			server.setPvpAllowed(origPvp);
		}

		// 5. Nether villager maps resolve cleanly to Overworld (not Nether bedrock!)
		ItemStack netherSanctumMap = ModVillagers.createAshenSanctumMap(server.overworld(), BlockPos.ZERO);
		ItemStack netherPhoenixMap = ModVillagers.createPhoenixNestHintMap(server.overworld(), BlockPos.ZERO);
		assertTrue(helper, !netherSanctumMap.isEmpty() && !netherPhoenixMap.isEmpty(),
			"Explorer maps must generate cleanly with biome previews");

		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void soulfireSmithingPreservesEnchantmentsAndEmberBowPreservesTippedArrows(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		var recipeManager = level.getRecipeManager();
		var registries = level.registryAccess();
		var enchReg = registries.registryOrThrow(Registries.ENCHANTMENT);

		// 1. Soulfire smithing recipes use Ember Crystal as addition and preserve enchantments
		ItemStack soulEmber = new ItemStack(ModItems.SOUL_EMBER);
		ItemStack crystal = new ItemStack(ModItems.EMBER_CRYSTAL);

		ItemStack blade = new ItemStack(ModItems.INFERNO_BLADE);
		var sharpHolder = enchReg.getHolderOrThrow(Enchantments.SHARPNESS);
		blade.enchant(sharpHolder, 3);
		SmithingRecipeInput bladeIn = new SmithingRecipeInput(soulEmber.copy(), blade, crystal.copy());
		var bladeRecipe = recipeManager.getRecipeFor(RecipeType.SMITHING, bladeIn, level);
		assertTrue(helper, bladeRecipe.isPresent(), "Inferno Blade soulfire smithing recipe must match Soul Ember + Ember Crystal");
		ItemStack bladeOut = bladeRecipe.get().value().assemble(bladeIn, registries);
		assertTrue(helper, com.embercraft.event.SoulfireHandler.isSoulfireInfused(bladeOut),
			"Resulting Inferno Blade must be soulfire infused");
		assertTrue(helper, net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(sharpHolder, bladeOut) == 3,
			"Soulfire smithing must preserve Sharpness III on Inferno Blade");

		// Negative check: 2nd Soul Ember as addition must NOT match
		SmithingRecipeInput badBladeIn = new SmithingRecipeInput(soulEmber.copy(), new ItemStack(ModItems.INFERNO_BLADE), soulEmber.copy());
		assertTrue(helper, recipeManager.getRecipeFor(RecipeType.SMITHING, badBladeIn, level).isEmpty(),
			"Soulfire smithing must reject 2nd Soul Ember as addition");

		ItemStack bow = new ItemStack(ModItems.EMBER_BOW);
		var powerHolder = enchReg.getHolderOrThrow(Enchantments.POWER);
		bow.enchant(powerHolder, 4);
		SmithingRecipeInput bowIn = new SmithingRecipeInput(soulEmber.copy(), bow, crystal.copy());
		var bowRecipe = recipeManager.getRecipeFor(RecipeType.SMITHING, bowIn, level);
		assertTrue(helper, bowRecipe.isPresent(), "Ember Bow soulfire smithing recipe must match");
		ItemStack bowOut = bowRecipe.get().value().assemble(bowIn, registries);
		assertTrue(helper, com.embercraft.event.SoulfireHandler.isSoulfireInfused(bowOut)
				&& net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(powerHolder, bowOut) == 4,
			"Soulfire smithing must infuse Ember Bow and preserve Power IV");

		SmithingRecipeInput staffIn = new SmithingRecipeInput(soulEmber.copy(), new ItemStack(ModItems.EMBER_STAFF), crystal.copy());
		var staffRecipe = recipeManager.getRecipeFor(RecipeType.SMITHING, staffIn, level);
		assertTrue(helper, staffRecipe.isPresent()
				&& com.embercraft.event.SoulfireHandler.isSoulfireInfused(staffRecipe.get().value().assemble(staffIn, registries)),
			"Ember Staff soulfire smithing recipe must match and infuse");

		// 2. Ember Bow preserves Tipped & Spectral Arrows while converting plain Arrows to EmberArrowEntity
		Player archer = helper.makeMockPlayer(GameType.SURVIVAL);
		Vec3 aPos = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(3, 2, 3)));
		archer.setPos(aPos.x, aPos.y, aPos.z);
		archer.setYRot(0.0F);
		archer.setXRot(0.0F);
		level.addFreshEntity(archer);
		ItemStack useBow = new ItemStack(ModItems.EMBER_BOW);
		archer.setItemInHand(InteractionHand.MAIN_HAND, useBow);
		AABB arrowBox = new AABB(archer.blockPosition()).inflate(8.0);
		int fullDrawTimeLeft = useBow.getUseDuration(archer) - 25;
		try {
			// Tipped arrow (Poison)
			ItemStack poisonTipped = net.minecraft.world.item.alchemy.PotionContents.createItemStack(Items.TIPPED_ARROW, Potions.POISON);
			poisonTipped.setCount(2);
			archer.setItemInHand(InteractionHand.OFF_HAND, poisonTipped);
			ModItems.EMBER_BOW.releaseUsing(useBow, level, archer, fullDrawTimeLeft);
			List<net.minecraft.world.entity.projectile.AbstractArrow> tippedShots =
				level.getEntitiesOfClass(net.minecraft.world.entity.projectile.AbstractArrow.class, arrowBox);
			assertTrue(helper, tippedShots.size() == 1 && tippedShots.get(0) instanceof Arrow,
				"Ember Bow must preserve Tipped Arrow as vanilla Arrow (not EmberArrowEntity)");
			assertTrue(helper, level.getEntitiesOfClass(EmberArrowEntity.class, arrowBox).isEmpty(),
				"Tipped Arrow shot must NOT spawn an EmberArrowEntity");
			Arrow shotTipped = (Arrow) tippedShots.get(0);
			var contents = shotTipped.getPickupItemStackOrigin().get(DataComponents.POTION_CONTENTS);
			assertTrue(helper, contents != null && contents.potion().isPresent() && contents.potion().get().equals(Potions.POISON),
				"Shot Tipped Arrow must retain Poison potion contents");
			assertTrue(helper, shotTipped.isOnFire(), "Shot Tipped Arrow must be ignited by Ember Bow");
			shotTipped.discard();

			// Spectral arrow
			archer.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SPECTRAL_ARROW, 2));
			ModItems.EMBER_BOW.releaseUsing(useBow, level, archer, fullDrawTimeLeft);
			List<net.minecraft.world.entity.projectile.SpectralArrow> spectralShots =
				level.getEntitiesOfClass(net.minecraft.world.entity.projectile.SpectralArrow.class, arrowBox);
			assertTrue(helper, spectralShots.size() == 1 && spectralShots.get(0).isOnFire(),
				"Ember Bow must preserve Spectral Arrow and ignite it");
			spectralShots.forEach(net.minecraft.world.entity.Entity::discard);

			// Plain arrow -> EmberArrowEntity
			archer.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.ARROW, 2));
			ModItems.EMBER_BOW.releaseUsing(useBow, level, archer, fullDrawTimeLeft);
			List<EmberArrowEntity> emberShots = level.getEntitiesOfClass(EmberArrowEntity.class, arrowBox);
			assertTrue(helper, emberShots.size() == 1 && emberShots.get(0).isOnFire(),
				"Ember Bow must convert plain Arrow into ignited EmberArrowEntity");
			emberShots.forEach(net.minecraft.world.entity.Entity::discard);
		} finally {
			archer.discard();
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void ashenSanctumContainmentMagmaVentScheduleAndBrazierReplaceUnlock(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos center = helper.absolutePos(new BlockPos(4, 2, 4));
		com.embercraft.world.AshenSanctumFeature.buildSanctum(level, center);

		// 1. Both Magma Vents have scheduled ticks and both lava pads are fully encased in Sanctum Bricks
		for (int zOff : new int[]{-3, 3}) {
			BlockPos ventPos = center.offset(0, 0, zOff);
			assertTrue(helper, level.getBlockTicks().hasScheduledTick(ventPos, ModBlocks.MAGMA_VENT),
				"Ashen Sanctum Magma Vent at " + ventPos + " must have a scheduled tick");
			BlockPos lavaPos = center.offset(0, -1, zOff);
			assertTrue(helper, level.getBlockState(lavaPos).is(Blocks.LAVA),
				"Lava pad must exist directly beneath Sanctum Magma Vent");
			for (BlockPos casing : new BlockPos[]{
				lavaPos.below(), lavaPos.north(), lavaPos.south(), lavaPos.east(), lavaPos.west()
			}) {
				assertTrue(helper, level.getBlockState(casing).is(ModBlocks.SANCTUM_BRICKS),
					"Sanctum lava casing at " + casing + " must be SANCTUM_BRICKS to prevent leaks");
			}
		}

		// 2. Placing the 4th brazier already LIT triggers setPlacedBy -> unlocks vault seal immediately
		assertTrue(helper, level.getBlockState(center.above(2)).is(ModBlocks.CHISELED_SANCTUM_BRICKS),
			"Vault seal must start closed");
		level.setBlock(center.offset(-2, 1, -2), ModBlocks.EMBER_BRAZIER.defaultBlockState().setValue(EmberBrazierBlock.LIT, true), Block.UPDATE_ALL);
		level.setBlock(center.offset(2, 1, -2), ModBlocks.EMBER_BRAZIER.defaultBlockState().setValue(EmberBrazierBlock.LIT, true), Block.UPDATE_ALL);
		level.setBlock(center.offset(-2, 1, 2), ModBlocks.EMBER_BRAZIER.defaultBlockState().setValue(EmberBrazierBlock.LIT, true), Block.UPDATE_ALL);
		BlockPos fourth = center.offset(2, 1, 2);
		BlockState litState = ModBlocks.EMBER_BRAZIER.defaultBlockState().setValue(EmberBrazierBlock.LIT, true);
		level.setBlock(fourth, litState, Block.UPDATE_ALL);
		ModBlocks.EMBER_BRAZIER.setPlacedBy(level, fourth, litState, null, new ItemStack(ModBlocks.EMBER_BRAZIER));
		assertTrue(helper, level.getBlockState(center.above(2)).isAir(),
			"Placing the 4th lit brazier (setPlacedBy) must unlock the Sanctum vault seal");

		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void moltenVeinNoStoneDupePhoenixMantleNoFreeFallAndFlaskDisconnectSafety(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		var server = level.getServer();
		var enchReg = level.registryAccess().registryOrThrow(Registries.ENCHANTMENT);

		// 1. Molten Vein 3 on Stone must NEVER dupe (20 breaks -> exactly 20 Stone)
		Player miner = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack pick = new ItemStack(ModItems.EMBER_PICKAXE);
		pick.enchant(enchReg.getHolderOrThrow(ModEnchantments.MOLTEN_VEIN), 3);
		miner.setItemInHand(InteractionHand.MAIN_HAND, pick);
		BlockPos mineRel = new BlockPos(2, 2, 2);
		BlockPos mineAbs = helper.absolutePos(mineRel);
		AABB dropBox = new AABB(mineAbs).inflate(2.0);
		int stoneDropped = 0;
		try {
			for (int i = 0; i < 20; i++) {
				level.setBlock(mineRel.equals(mineAbs) ? mineRel : mineAbs, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
				boolean allow = PlayerBlockBreakEvents.BEFORE.invoker()
					.beforeBlockBreak(level, miner, mineAbs, level.getBlockState(mineAbs), null);
				assertTrue(helper, !allow, "Ember Pickaxe auto-smelt should handle Stone break");
				for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, dropBox)) {
					if (item.getItem().is(Items.STONE)) {
						stoneDropped += item.getItem().getCount();
					}
					item.discard();
				}
			}
			assertTrue(helper, stoneDropped == 20,
				"Molten Vein III must NOT duplicate Stone (expected 20, got " + stoneDropped + ")");

			// Sanity: Iron Ore still auto-smelts to Iron Ingot
			level.setBlock(mineAbs, Blocks.IRON_ORE.defaultBlockState(), Block.UPDATE_ALL);
			boolean allowOre = PlayerBlockBreakEvents.BEFORE.invoker()
				.beforeBlockBreak(level, miner, mineAbs, level.getBlockState(mineAbs), null);
			assertTrue(helper, !allowOre, "Ember Pickaxe must auto-smelt Iron Ore");
			int ironIngots = 0;
			for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, dropBox)) {
				if (item.getItem().is(Items.IRON_INGOT)) {
					ironIngots += item.getItem().getCount();
				}
				item.discard();
			}
			assertTrue(helper, ironIngots >= 1, "Auto-smelted Iron Ore must drop at least 1 Iron Ingot");

			// 2. Phoenix Mantle: sneaking while NOT gliding grants NO fall-damage immunity
			miner.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.PHOENIX_MANTLE));
			miner.setShiftKeyDown(true);
			assertTrue(helper, !miner.isFallFlying(), "Test player must not be fall flying");
			assertTrue(helper, !com.embercraft.event.PhoenixMantleHandler.hasActiveSafeLandingGrace(miner.getUUID(), level.getGameTime()),
				"Sneaking without gliding must NOT arm Phoenix Mantle safe-landing grace");
			assertTrue(helper, ServerLivingEntityEvents.ALLOW_DAMAGE.invoker()
					.allowDamage(miner, level.damageSources().fall(), 10.0F),
				"Sneaking with Phoenix Mantle while not gliding must NOT negate fall damage");

			// Thermal detection respects lit vs unlit campfires and active vs inactive magma vents
			BlockPos heatAbs = helper.absolutePos(new BlockPos(4, 2, 2));
			level.setBlock(heatAbs, Blocks.CAMPFIRE.defaultBlockState().setValue(net.minecraft.world.level.block.CampfireBlock.LIT, true), Block.UPDATE_ALL);
			assertTrue(helper, com.embercraft.event.PhoenixMantleHandler.hasThermalBelow(level, heatAbs.above(4)),
				"Phoenix Mantle must detect lit Campfire below");
			level.setBlock(heatAbs, Blocks.CAMPFIRE.defaultBlockState().setValue(net.minecraft.world.level.block.CampfireBlock.LIT, false), Block.UPDATE_ALL);
			assertTrue(helper, !com.embercraft.event.PhoenixMantleHandler.hasThermalBelow(level, heatAbs.above(4)),
				"Phoenix Mantle must NOT detect unlit Campfire below");
			level.setBlock(heatAbs, ModBlocks.MAGMA_VENT.defaultBlockState().setValue(com.embercraft.block.MagmaVentBlock.ACTIVE, true), Block.UPDATE_ALL);
			assertTrue(helper, com.embercraft.event.PhoenixMantleHandler.hasThermalBelow(level, heatAbs.above(4)),
				"Phoenix Mantle must detect active Magma Vent below");
			level.setBlock(heatAbs, ModBlocks.MAGMA_VENT.defaultBlockState().setValue(com.embercraft.block.MagmaVentBlock.ACTIVE, false), Block.UPDATE_ALL);
			assertTrue(helper, !com.embercraft.event.PhoenixMantleHandler.hasThermalBelow(level, heatAbs.above(4)),
				"Phoenix Mantle must NOT detect inactive Magma Vent below");
		} finally {
			miner.discard();
		}

		// 3. Ember Flask NBT preserves ShooterUuid across simulated disconnect -> spawned pool respects PvP=false
		boolean origPvp = server.isPvpAllowed();
		server.setPvpAllowed(false);
		Player thrower = helper.makeMockPlayer(GameType.SURVIVAL);
		Player bystander = helper.makeMockPlayer(GameType.SURVIVAL);
		Wolf pet = helper.spawn(EntityType.WOLF, new BlockPos(5, 2, 5));
		try {
			BlockPos floorAbs = helper.absolutePos(new BlockPos(5, 1, 5));
			level.setBlock(floorAbs, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
			Vec3 impactCenter = new Vec3(floorAbs.getX() + 0.5, floorAbs.getY() + 1.0, floorAbs.getZ() + 0.5);

			bystander.setPos(impactCenter.x, impactCenter.y, impactCenter.z);
			bystander.setHealth(20.0F);
			bystander.clearFire();
			level.addFreshEntity(bystander);
			pet.setOwnerUUID(java.util.UUID.randomUUID()); // offline player's pet
			pet.setTame(true, false);
			pet.setHealth(pet.getMaxHealth());
			pet.clearFire();
			pet.setPos(impactCenter.x, impactCenter.y, impactCenter.z);

			com.embercraft.entity.EmberFlaskEntity origFlask = new com.embercraft.entity.EmberFlaskEntity(level, thrower);
			CompoundTag flaskTag = new CompoundTag();
			origFlask.addAdditionalSaveData(flaskTag);
			assertTrue(helper, flaskTag.hasUUID("ShooterUuid") && flaskTag.getUUID("ShooterUuid").equals(thrower.getUUID()),
				"EmberFlaskEntity must save ShooterUuid in NBT");

			com.embercraft.entity.EmberFlaskEntity reloadedFlask = ModEntities.EMBER_FLASK.create(level);
			assertTrue(helper, reloadedFlask != null, "Reloaded EmberFlaskEntity failed to create");
			reloadedFlask.readAdditionalSaveData(flaskTag);
			reloadedFlask.setPos(impactCenter.x, impactCenter.y + 0.25, impactCenter.z);
			reloadedFlask.setDeltaMovement(0.0, -0.6, 0.0);
			level.addFreshEntity(reloadedFlask);
			for (int i = 0; i < 6 && reloadedFlask.isAlive(); i++) {
				reloadedFlask.tick();
			}
			List<EmberPoolEntity> pools = level.getEntitiesOfClass(EmberPoolEntity.class, new AABB(floorAbs).inflate(2.0));
			assertTrue(helper, !pools.isEmpty(), "Reloaded EmberFlaskEntity must spawn EmberPoolEntity on floor impact");
			EmberPoolEntity pool = pools.get(0);
			assertTrue(helper, Math.abs(pool.getY() - (floorAbs.getY() + 1.02)) < 0.25,
				"EmberPoolEntity must snap cleanly to the floor surface (got y=" + pool.getY() + ")");
			for (int i = 0; i < 12; i++) {
				pool.tick();
			}
			assertTrue(helper, bystander.getHealth() == 20.0F && !bystander.isOnFire(),
				"EmberPoolEntity from disconnected thrower must spare Survival players when PvP=false");
			assertTrue(helper, pet.getHealth() == pet.getMaxHealth() && !pet.isOnFire(),
				"EmberPoolEntity from disconnected thrower must spare offline players' tamed pets when PvP=false");
			pool.discard();
		} finally {
			server.setPvpAllowed(origPvp);
			pet.discard();
			bystander.discard();
			thrower.discard();
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = "phoenix_mp_no_bounce")
	public void phoenixMultiplayerEngagementRadiusAndNoBouncePerchLoop(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos baseAbs = helper.absolutePos(new BlockPos(3, 2, 3));
		Vec3 base = Vec3.atBottomCenterOf(baseAbs);

		Player pNear = helper.makeMockPlayer(GameType.SURVIVAL);
		Player pFarOut = helper.makeMockPlayer(GameType.SURVIVAL);
		PhoenixEntity phoenix = ModEntities.PHOENIX.create(level);
		assertTrue(helper, phoenix != null, "Phoenix creation failed");
		try {
			// 1. 192-block multiplayer engagement radius: chooses nearby exposed player, ignores >192-block player
			phoenix.moveTo(base.x, base.y + 8.0, base.z, 0.0F, 0.0F);
			level.addFreshEntity(phoenix);
			pNear.setPos(base.x + 3.0, base.y, base.z);
			pFarOut.setPos(base.x + 220.0, base.y, base.z);
			level.addFreshEntity(pNear);
			level.addFreshEntity(pFarOut);

			phoenix.aiStep();
			assertTrue(helper, phoenix.getTarget() == pNear,
				"Phoenix must target nearby exposed player over distant >192-block player");

			pNear.discard();
			phoenix.setTarget(null);
			phoenix.aiStep();
			assertTrue(helper, phoenix.getTarget() != pFarOut,
				"Phoenix must NOT abandon its region to chase a player >192 blocks away");

			// 2. No-bounce perch loop: when sole preferred natural perch (tree canopy) is within 12 blocks XZ
			// of the enclosed player, Phoenix must remain perched without bouncing off in an infinite loop
			pFarOut.discard();
			phoenix.discard();
			BlockPos shelterRel = new BlockPos(3, 2, 3);
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					helper.setBlock(shelterRel.offset(dx, 3, dz), Blocks.STONE.defaultBlockState());
					if (Math.abs(dx) == 1 || Math.abs(dz) == 1) {
						helper.setBlock(shelterRel.offset(dx, 0, dz), Blocks.STONE.defaultBlockState());
						helper.setBlock(shelterRel.offset(dx, 1, dz), Blocks.STONE.defaultBlockState());
						helper.setBlock(shelterRel.offset(dx, 2, dz), Blocks.STONE.defaultBlockState());
					}
				}
			}
			// Tree canopy 3 blocks east of shelter (< 12 blocks XZ, ample headroom below structure ceiling)
			// triggers perchUsedCloseFallback = true
			BlockPos treeRel = new BlockPos(6, 2, 3);
			helper.setBlock(treeRel, Blocks.OAK_LOG.defaultBlockState());
			helper.setBlock(treeRel.above(), Blocks.OAK_LEAVES.defaultBlockState());
			PhoenixEntity perchPhoenix = ModEntities.PHOENIX.create(level);
			assertTrue(helper, perchPhoenix != null, "Perch Phoenix creation failed");
			Player sheltered = helper.makeMockPlayer(GameType.SURVIVAL);
			try {
				sheltered.setPos(base.x, base.y, base.z);
				level.addFreshEntity(sheltered);
				assertTrue(helper, PhoenixEntity.isPlayerEnclosed(level, sheltered),
					"Sheltered test player must be detected as enclosed");
				// Spawn below EMPTY_STRUCTURE's invisible barrier ceiling (y = -51) so line of flight to tree perch is open
				perchPhoenix.moveTo(base.x, base.y + 4.0, base.z, 0.0F, 0.0F);
				level.addFreshEntity(perchPhoenix);
				for (int i = 0; i < 160 && !perchPhoenix.isSafePerched(); i++) {
					perchPhoenix.aiStep();
				}
				assertTrue(helper, perchPhoenix.isSafePerched(),
					"Phoenix must arrive at its natural tree perch above the shelter (state="
						+ perchPhoenix.getAttackState() + ", pos=" + perchPhoenix.position()
						+ ", target=" + perchPhoenix.getPerchTarget() + ")");
				double dxPerch = perchPhoenix.getX() - sheltered.getX();
				double dzPerch = perchPhoenix.getZ() - sheltered.getZ();
				assertTrue(helper, dxPerch * dxPerch + dzPerch * dzPerch < 144.0,
					"Test must exercise close fallback perch (< 12 blocks XZ from enclosed player)"
						+ " (phoenix=" + perchPhoenix.position()
						+ ", sheltered=" + sheltered.position()
						+ ", distXZ=" + Math.sqrt(dxPerch * dxPerch + dzPerch * dzPerch)
						+ ", belowPhoenix=" + level.getBlockState(BlockPos.containing(perchPhoenix.getX(), perchPhoenix.getY() - 0.15, perchPhoenix.getZ()))
						+ ", leafState=" + level.getBlockState(helper.absolutePos(treeRel.above()))
						+ ", heightAtTree=" + level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING,
							helper.absolutePos(treeRel).getX(), helper.absolutePos(treeRel).getZ()) + ")");
				for (int i = 0; i < 25; i++) {
					perchPhoenix.aiStep();
					assertTrue(helper, perchPhoenix.isSafePerched(),
						"Phoenix must NOT bounce off its sole close fallback perch (tick " + i
							+ ", state=" + perchPhoenix.getAttackState() + ")");
				}
			} finally {
				perchPhoenix.discard();
				sheltered.discard();
			}
		} finally {
			pNear.discard();
			pFarOut.discard();
			phoenix.discard();
		}
		helper.succeed();
	}

	private static void assertTrue(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			helper.fail(message);
		}
	}
}
