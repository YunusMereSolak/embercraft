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
		assertEquals(0.0, FireMechanics.computeCinderBurstRadius(-2));
		assertEquals(4.0, FireMechanics.computeCinderBurstRadius(1));
		assertEquals(5.0, FireMechanics.computeCinderBurstRadius(2));
		assertEquals(0.0F, FireMechanics.computeCinderBurstDamage(0));
		assertEquals(0.0F, FireMechanics.computeCinderBurstDamage(-1));
		assertEquals(2.5F, FireMechanics.computeCinderBurstDamage(1));
		assertEquals(5.0F, FireMechanics.computeCinderBurstDamage(2));
		assertEquals(0.0F, FireMechanics.computeHeatSiphonChance(0));
		assertEquals(0.0F, FireMechanics.computeHeatSiphonChance(-3));
		assertEquals(0.25F, FireMechanics.computeHeatSiphonChance(1));
		assertEquals(0.50F, FireMechanics.computeHeatSiphonChance(2));
		assertEquals(1.0F, FireMechanics.computeHeatSiphonChance(10));
		assertEquals(0.0F, FireMechanics.computeMoltenVeinBonusChance(0));
		assertEquals(0.0F, FireMechanics.computeMoltenVeinBonusChance(-1));
		assertEquals(0.15F, FireMechanics.computeMoltenVeinBonusChance(1));
		assertEquals(0.30F, FireMechanics.computeMoltenVeinBonusChance(2));
		assertEquals(1.0F, FireMechanics.computeMoltenVeinBonusChance(20));
	}

	@Test
	void surfaceLavaValidationRestrictsToOpenOverworldSurface() {
		assertTrue(FireMechanics.isSurfaceLavaValid(true, true, 64, 63));
		assertTrue(FireMechanics.isSurfaceLavaValid(true, true, 57, 63)); // seaLevel - 6 exact boundary
		assertFalse(FireMechanics.isSurfaceLavaValid(true, true, 56, 63)); // seaLevel - 7 below boundary
		assertFalse(FireMechanics.isSurfaceLavaValid(true, false, 64, 63));
		assertFalse(FireMechanics.isSurfaceLavaValid(true, true, 20, 63));
		assertFalse(FireMechanics.isSurfaceLavaValid(false, true, 64, 63));
	}

	@Test
	void phoenixHeartOnlyIlluminatesAboveGroundInOverworld() {
		assertTrue(FireMechanics.canPhoenixHeartIlluminate(true, true, 15, 64, 63));
		assertTrue(FireMechanics.canPhoenixHeartIlluminate(true, true, 0, 64, 63)); // open sky at night
		assertTrue(FireMechanics.canPhoenixHeartIlluminate(true, false, 6, 64, 63)); // min sky light exact boundary
		assertFalse(FireMechanics.canPhoenixHeartIlluminate(true, false, 5, 64, 63)); // below min sky light
		assertTrue(FireMechanics.canPhoenixHeartIlluminate(true, true, 15, 57, 63)); // seaLevel - 6 exact boundary
		assertFalse(FireMechanics.canPhoenixHeartIlluminate(true, true, 15, 56, 63)); // seaLevel - 7 below boundary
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
		assertTrue(FireMechanics.isWithinFlameCone(origin, look, new Vec3(0.0, 64.0, 6.0), 6.0, 0.65)); // exact max range
		assertTrue(FireMechanics.isWithinFlameCone(origin, new Vec3(0.0, 0.0, 5.0), new Vec3(0.0, 64.0, 4.0), 6.0, 0.65)); // unnormalized look
		assertTrue(FireMechanics.isWithinFlameCone(origin, new Vec3(0.0, 1.0, 0.0), new Vec3(0.0, 68.0, 0.0), 6.0, 0.65)); // vertical aim

		// Exact dot boundary: cos(theta) = 0.65 -> x = sqrt(1 - 0.65^2)
		double sinBoundary = Math.sqrt(1.0 - 0.65 * 0.65);
		assertTrue(FireMechanics.isWithinFlameCone(origin, look, new Vec3(sinBoundary * 3.0 - 1.0E-4, 64.0, 0.65 * 3.0), 6.0, 0.65));
		assertFalse(FireMechanics.isWithinFlameCone(origin, look, new Vec3(sinBoundary * 3.0 + 1.0E-3, 64.0, 0.65 * 3.0), 6.0, 0.65));

		assertFalse(FireMechanics.isWithinFlameCone(origin, Vec3.ZERO, new Vec3(0.0, 64.0, 3.0), 6.0, 0.65)); // zero look vector
		assertFalse(FireMechanics.isWithinFlameCone(origin, look, new Vec3(0.0, 64.0, 6.01), 6.0, 0.65));
		assertFalse(FireMechanics.isWithinFlameCone(origin, look, new Vec3(0.0, 64.0, -2.0), 6.0, 0.65));
		assertFalse(FireMechanics.isWithinFlameCone(origin, look, new Vec3(3.0, 64.0, 0.5), 6.0, 0.65));
		assertFalse(FireMechanics.isWithinFlameCone(origin, look, origin, 6.0, 0.65));
	}

	@Test
	void radialKnockbackPushesOutwardWithUpwardLift() {
		Vec3 origin = new Vec3(10.0, 64.0, 10.0);
		Vec3 target = new Vec3(13.0, 72.0, 14.0); // Y offset must not distort horizontal direction

		Vec3 push = FireMechanics.computeRadialKnockback(origin, target, 1.0);
		assertEquals(0.6, push.x, 1.0E-5);
		assertEquals(0.25, push.y, 1.0E-5);
		assertEquals(0.8, push.z, 1.0E-5);

		Vec3 zeroStrength = FireMechanics.computeRadialKnockback(origin, target, 0.0);
		assertEquals(0.0, zeroStrength.x, 1.0E-5);
		assertEquals(0.25, zeroStrength.y, 1.0E-5);
		assertEquals(0.0, zeroStrength.z, 1.0E-5);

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

		// Verify region padding bounds across multiple seeds and negative/positive regions
		int pad = FireMechanics.PHOENIX_EGG_REGION_PADDING;
		for (long s : new long[]{0L, 1L, -987654321L, 42424242L, Long.MAX_VALUE}) {
			for (int rx = -2; rx <= 2; rx++) {
				for (int rz = -2; rz <= 2; rz++) {
					int[] chunk = FireMechanics.computePhoenixEggRegionChunk(s, rx, rz);
					int localX = chunk[0] - rx * regionSize;
					int localZ = chunk[1] - rz * regionSize;
					assertTrue(localX >= pad && localX < regionSize - pad, "localX out of padded bounds: " + localX);
					assertTrue(localZ >= pad && localZ < regionSize - pad, "localZ out of padded bounds: " + localZ);
					assertTrue(FireMechanics.isPhoenixEggTargetChunk(s, chunk[0], chunk[1]));
				}
			}
		}
	}

	@Test
	void phoenixEnclosedAndPerchChecksBehaveCorrectly() {
		assertFalse(FireMechanics.isPlayerEnclosed(true, false, 15, 0));
		assertFalse(FireMechanics.isPlayerEnclosed(false, false, 8, 1));
		assertTrue(FireMechanics.isPlayerEnclosed(false, true, 12, 0));
		assertTrue(FireMechanics.isPlayerEnclosed(false, false, 7, 0)); // exact skyLight boundary
		assertTrue(FireMechanics.isPlayerEnclosed(false, false, 10, 2)); // exact enclosed sides boundary

		assertTrue(FireMechanics.isPerchUnreachable(72.0, 64.0, 0.0)); // exact dy == 8 boundary
		assertFalse(FireMechanics.isPerchUnreachable(71.9, 64.0, 13.9));
		assertTrue(FireMechanics.isPerchUnreachable(68.0, 64.0, 14.0)); // exact dy == 4 & dist == 14 boundary
		assertFalse(FireMechanics.isPerchUnreachable(67.9, 64.0, 14.0));
		assertFalse(FireMechanics.isPerchUnreachable(66.0, 64.0, 5.0));
		assertTrue(FireMechanics.isPerchUnreachable(64.0, 64.0, 20.0)); // distant flat-ground perch
		assertFalse(FireMechanics.isPerchUnreachable(64.0, 64.0, 19.9));
	}

	@Test
	void twoByTwoLavaPoolDetectionValidatesAllFourQuadrantsAndRejectsSmallerPools() {
		// 1x1 lava rejected
		boolean[][] single = new boolean[3][3];
		single[1][1] = true;
		assertFalse(FireMechanics.hasTwoByTwoLavaFootprint(single));
		assertNull(FireMechanics.findTwoByTwoLavaOffset(single));

		// 1x3 and 3x1 lines rejected
		boolean[][] row = new boolean[3][3];
		row[0][1] = row[1][1] = row[2][1] = true;
		assertFalse(FireMechanics.hasTwoByTwoLavaFootprint(row));

		boolean[][] col = new boolean[3][3];
		col[1][0] = col[1][1] = col[1][2] = true;
		assertFalse(FireMechanics.hasTwoByTwoLavaFootprint(col));

		// L-shape (3 blocks) rejected
		boolean[][] lShape = new boolean[3][3];
		lShape[1][1] = lShape[2][1] = lShape[1][2] = true;
		assertFalse(FireMechanics.hasTwoByTwoLavaFootprint(lShape));

		// Diagonal 2 blocks rejected
		boolean[][] diag = new boolean[3][3];
		diag[1][1] = diag[2][2] = true;
		assertFalse(FireMechanics.hasTwoByTwoLavaFootprint(diag));

		// All 4 valid 2x2 quadrants around center [1][1]
		int[][] expectedOffsets = {{0, 0}, {-1, 0}, {0, -1}, {-1, -1}};
		for (int[] off : expectedOffsets) {
			boolean[][] g = new boolean[3][3];
			g[off[0] + 1][off[1] + 1] = true;
			g[off[0] + 2][off[1] + 1] = true;
			g[off[0] + 1][off[1] + 2] = true;
			g[off[0] + 2][off[1] + 2] = true;
			assertTrue(FireMechanics.hasTwoByTwoLavaFootprint(g));
			assertArrayEquals(off, FireMechanics.findTwoByTwoLavaOffset(g));
		}

		// Full 3x3 pool accepted
		boolean[][] full = {
			{true, true, true},
			{true, true, true},
			{true, true, true}
		};
		assertTrue(FireMechanics.hasTwoByTwoLavaFootprint(full));
	}

	@Test
	void smeltExperienceMatchesVanillaFractionalExpectedValue() {
		assertEquals(0, FireMechanics.computeSmeltExperience(0.0F, 0.0F));
		assertEquals(0, FireMechanics.computeSmeltExperience(-1.5F, 0.0F));
		assertEquals(1, FireMechanics.computeSmeltExperience(0.1F, 0.05F));
		assertEquals(0, FireMechanics.computeSmeltExperience(0.1F, 0.15F));
		assertEquals(1, FireMechanics.computeSmeltExperience(1.0F, 0.99F));
		assertEquals(2, FireMechanics.computeSmeltExperience(1.75F, 0.74F));
		assertEquals(1, FireMechanics.computeSmeltExperience(1.75F, 0.76F));
	}

	@Test
	void phoenixPerchPriorityFollowsTreeCactusIceGround() {
		assertEquals(FireMechanics.PhoenixPerchKind.TREE, FireMechanics.choosePhoenixPerchKind(true, true, true, true));
		assertEquals(FireMechanics.PhoenixPerchKind.CACTUS, FireMechanics.choosePhoenixPerchKind(false, true, true, true));
		assertEquals(FireMechanics.PhoenixPerchKind.ICE_SPIKE, FireMechanics.choosePhoenixPerchKind(false, false, true, true));
		assertEquals(FireMechanics.PhoenixPerchKind.SOLID_GROUND, FireMechanics.choosePhoenixPerchKind(false, false, false, true));
		assertNull(FireMechanics.choosePhoenixPerchKind(false, false, false, false));
	}

	@Test
	void ashenSanctumRegionDeterministicallySelectsOneChunkPerRegion() {
		long seed = 424242L;
		int[] target = FireMechanics.computeAshenSanctumRegionChunk(seed, 0, 0);
		assertTrue(FireMechanics.isAshenSanctumTargetChunk(seed, target[0], target[1]));
		int hits = 0;
		for (int cx = 0; cx < FireMechanics.ASHEN_SANCTUM_REGION_CHUNKS; cx++) {
			for (int cz = 0; cz < FireMechanics.ASHEN_SANCTUM_REGION_CHUNKS; cz++) {
				if (FireMechanics.isAshenSanctumTargetChunk(seed, cx, cz)) {
					hits++;
				}
			}
		}
		assertEquals(1, hits);
	}

	@Test
	void crucibleRecycleComparatorAndParryHelpers() {
		assertEquals(8, FireMechanics.computeRecycleOutput(8, 0, 240));
		assertEquals(4, FireMechanics.computeRecycleOutput(8, 120, 240));
		assertEquals(1, FireMechanics.computeRecycleOutput(8, 239, 240));
		assertEquals(0, FireMechanics.computeCrucibleComparatorSignal(0, false));
		assertEquals(1, FireMechanics.computeCrucibleComparatorSignal(0, true));
		assertEquals(14, FireMechanics.computeCrucibleComparatorSignal(1000, false));
		assertEquals(15, FireMechanics.computeCrucibleComparatorSignal(1000, true));
		assertTrue(FireMechanics.isPerfectParryWindow(0));
		assertTrue(FireMechanics.isPerfectParryWindow(5));
		assertFalse(FireMechanics.isPerfectParryWindow(6));
	}
}
