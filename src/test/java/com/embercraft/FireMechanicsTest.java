package com.embercraft;

import com.embercraft.mechanics.FireMechanics;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FireMechanicsTest {

	@Test
	void infernoBonusDamageAppliesOnlyToBurningTargets() {
		assertEquals(0.0F, FireMechanics.computeInfernoBonusDamage(false));
		assertEquals(FireMechanics.BURNING_SYNERGY_BONUS_DAMAGE, FireMechanics.computeInfernoBonusDamage(true));
		assertTrue(FireMechanics.computeInfernoBonusDamage(true) > 0.0F);
	}

	@Test
	void emberArmorReducesFireDamagePerPiece() {
		assertEquals(1.0F, FireMechanics.computeEmberArmorDamageMultiplier(0), 1.0E-5F);
		assertEquals(0.85F, FireMechanics.computeEmberArmorDamageMultiplier(1), 1.0E-5F);
		assertEquals(0.70F, FireMechanics.computeEmberArmorDamageMultiplier(2), 1.0E-5F);
		assertEquals(0.55F, FireMechanics.computeEmberArmorDamageMultiplier(3), 1.0E-5F);
		assertEquals(0.40F, FireMechanics.computeEmberArmorDamageMultiplier(4), 1.0E-5F);
		assertEquals(0.40F, FireMechanics.computeEmberArmorDamageMultiplier(6), 1.0E-5F);
		assertEquals(1.0F, FireMechanics.computeEmberArmorDamageMultiplier(-1), 1.0E-5F);
	}

	@Test
	void enchantmentFormulasScaleWithLevel() {
		assertEquals(0.0, FireMechanics.computeCinderBurstRadius(0));
		assertEquals(4.0, FireMechanics.computeCinderBurstRadius(1));
		assertEquals(5.0, FireMechanics.computeCinderBurstRadius(2));
		assertEquals(2.5F, FireMechanics.computeCinderBurstDamage(1));
		assertEquals(5.0F, FireMechanics.computeCinderBurstDamage(2));
		assertEquals(0.25F, FireMechanics.computeHeatSiphonChance(1));
		assertEquals(0.50F, FireMechanics.computeHeatSiphonChance(2));
		assertEquals(0.15F, FireMechanics.computeMoltenVeinBonusChance(1));
		assertEquals(0.30F, FireMechanics.computeMoltenVeinBonusChance(2));
	}

	@Test
	void surfaceLavaValidationRestrictsToOpenOverworldSurface() {
		assertTrue(FireMechanics.isSurfaceLavaValid(true, true, 64, 63));
		assertTrue(FireMechanics.isSurfaceLavaValid(true, true, 58, 63));
		assertFalse(FireMechanics.isSurfaceLavaValid(true, false, 64, 63));
		assertFalse(FireMechanics.isSurfaceLavaValid(true, true, 20, 63));
		assertFalse(FireMechanics.isSurfaceLavaValid(false, true, 64, 63));
	}

	@Test
	void phoenixHeartOnlyIlluminatesAboveGroundInOverworld() {
		assertTrue(FireMechanics.canPhoenixHeartIlluminate(true, true, 15, 64, 63));
		assertTrue(FireMechanics.canPhoenixHeartIlluminate(true, false, 10, 65, 63));
		assertFalse(FireMechanics.canPhoenixHeartIlluminate(true, false, 0, 64, 63));
		assertFalse(FireMechanics.canPhoenixHeartIlluminate(true, true, 15, 30, 63));
		assertFalse(FireMechanics.canPhoenixHeartIlluminate(false, true, 15, 70, 63));
	}

	@Test
	void flameConeDetectsTargetsInFrontWithinRange() {
		Vec3 origin = new Vec3(0.0, 64.0, 0.0);
		Vec3 look = new Vec3(0.0, 0.0, 1.0);

		assertTrue(FireMechanics.isWithinFlameCone(origin, look, new Vec3(0.0, 64.0, 3.0), 6.0, 0.65));
		assertTrue(FireMechanics.isWithinFlameCone(origin, look, new Vec3(1.5, 64.0, 4.0), 6.0, 0.65));

		assertFalse(FireMechanics.isWithinFlameCone(origin, look, new Vec3(0.0, 64.0, 7.5), 6.0, 0.65));
		assertFalse(FireMechanics.isWithinFlameCone(origin, look, new Vec3(0.0, 64.0, -2.0), 6.0, 0.65));
		assertFalse(FireMechanics.isWithinFlameCone(origin, look, new Vec3(3.0, 64.0, 0.5), 6.0, 0.65));
		assertFalse(FireMechanics.isWithinFlameCone(origin, look, origin, 6.0, 0.65));
	}

	@Test
	void radialKnockbackPushesOutwardWithUpwardLift() {
		Vec3 origin = new Vec3(10.0, 64.0, 10.0);
		Vec3 target = new Vec3(13.0, 64.0, 14.0);

		Vec3 push = FireMechanics.computeRadialKnockback(origin, target, 1.0);
		assertEquals(0.6, push.x, 1.0E-5);
		assertEquals(0.25, push.y, 1.0E-5);
		assertEquals(0.8, push.z, 1.0E-5);

		Vec3 sameSpot = FireMechanics.computeRadialKnockback(origin, origin, 1.0);
		assertEquals(0.0, sameSpot.x, 1.0E-5);
		assertEquals(0.25, sameSpot.y, 1.0E-5);
		assertEquals(0.0, sameSpot.z, 1.0E-5);
	}

	@Test
	void brazierLightLevelMatchesLitState() {
		assertEquals(15, FireMechanics.computeBrazierLightLevel(true));
		assertEquals(0, FireMechanics.computeBrazierLightLevel(false));
	}

	@Test
	void phoenixEggSpawnsAtMostOncePerThousandBlockRegion() {
		long seed = 42424242L;
		int regionSize = FireMechanics.PHOENIX_EGG_REGION_CHUNKS;
		assertTrue(regionSize * 16 >= 960 && regionSize * 16 <= 1040, "Region should be ~1000x1000 blocks");

		int hits = 0;
		for (int cx = 0; cx < regionSize; cx++) {
			for (int cz = 0; cz < regionSize; cz++) {
				if (FireMechanics.isPhoenixEggTargetChunk(seed, cx, cz)) {
					hits++;
				}
			}
		}
		assertEquals(1, hits, "Exactly 1 chunk per ~1000x1000 region must be chosen for Phoenix Egg");

		// Deterministic and works for negative region coordinates too
		int negHits = 0;
		for (int cx = -regionSize; cx < 0; cx++) {
			for (int cz = -regionSize; cz < 0; cz++) {
				if (FireMechanics.isPhoenixEggTargetChunk(seed, cx, cz)) {
					negHits++;
				}
			}
		}
		assertEquals(1, negHits, "Negative region (-1, -1) must also choose exactly 1 chunk");

		int[] a = FireMechanics.computePhoenixEggRegionChunk(seed, 0, 0);
		int[] b = FireMechanics.computePhoenixEggRegionChunk(seed, 1, 0);
		assertNotEquals(a[0], b[0]);
	}

	@Test
	void phoenixEnclosedAndPerchChecksBehaveCorrectly() {
		assertFalse(FireMechanics.isPlayerEnclosed(true, false, 15, 0));
		assertTrue(FireMechanics.isPlayerEnclosed(false, true, 12, 0));
		assertTrue(FireMechanics.isPlayerEnclosed(false, false, 4, 0));
		assertTrue(FireMechanics.isPlayerEnclosed(false, false, 10, 3));

		assertTrue(FireMechanics.isPerchUnreachable(80.0, 64.0, 5.0));
		assertTrue(FireMechanics.isPerchUnreachable(70.0, 64.0, 16.0));
		assertFalse(FireMechanics.isPerchUnreachable(66.0, 64.0, 5.0));
	}

	@Test
	void emberCrystalFuelSupportsSixteenSmelts() {
		assertEquals(16, FireMechanics.computeSmeltableItems(EmbercraftMod.EMBER_CRYSTAL_BURN_TIME));
		assertEquals(0, FireMechanics.computeSmeltableItems(0));
		assertEquals(0, FireMechanics.computeSmeltableItems(-200));
	}
}
