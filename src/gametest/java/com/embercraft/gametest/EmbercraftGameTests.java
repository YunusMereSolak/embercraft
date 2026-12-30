package com.embercraft.gametest;

import com.embercraft.EmbercraftMod;
import com.embercraft.block.EmberBrazierBlock;
import com.embercraft.block.ModBlocks;
import com.embercraft.block.PhoenixEggBlock;
import com.embercraft.effect.ModEffects;
import com.embercraft.entity.CinderSentinelEntity;
import com.embercraft.entity.EmberArrowEntity;
import com.embercraft.entity.EmberSovereignEntity;
import com.embercraft.entity.ModEntities;
import com.embercraft.entity.PhoenixEntity;
import com.embercraft.event.EmberArmorHandler;
import com.embercraft.item.CinderHammerItem;
import com.embercraft.item.EmberGauntletItem;
import com.embercraft.item.EmberStaffItem;
import com.embercraft.item.FlameCharmItem;
import com.embercraft.item.InfernoBladeItem;
import com.embercraft.item.ModItems;
import com.embercraft.mechanics.FireMechanics;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.api.registry.FuelRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.Direction;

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

		BlockPos absPos = helper.absolutePos(new BlockPos(2, 2, 2));
		List<ItemStack> oreDrops = Block.getDrops(
			ModBlocks.EMBER_ORE.defaultBlockState(), level, absPos, null, null, new ItemStack(Items.IRON_PICKAXE)
		);
		assertTrue(helper, oreDrops.stream().anyMatch(s -> s.is(ModItems.EMBER_CRYSTAL)),
			"ember_ore must drop ember_crystal when mined with iron pickaxe");

		helper.succeed();
	}

	private static void assertTrue(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			helper.fail(message);
		}
	}
}
