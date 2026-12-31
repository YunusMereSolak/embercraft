package com.embercraft.mechanics;

import net.minecraft.world.phys.Vec3;

/**
 * Pure, deterministic fire combat and geometry calculations for Embercraft.
 * Separated for clean reuse and direct unit testing.
 */
public final class FireMechanics {
	public static final float INFERNO_BLADE_IGNITE_SECONDS = 5.0F;
	public static final float BURNING_SYNERGY_BONUS_DAMAGE = 2.5F;

	public static final double FLAME_WAVE_RANGE = 6.0;
	public static final double FLAME_WAVE_MIN_DOT = 0.65;
	public static final float FLAME_WAVE_DAMAGE = 4.0F;
	public static final float FLAME_WAVE_IGNITE_SECONDS = 4.0F;
	public static final int FLAME_WAVE_COOLDOWN_TICKS = 100;

	public static final double RING_OF_FIRE_RADIUS = 5.0;
	public static final float RING_OF_FIRE_DAMAGE = 3.0F;
	public static final float RING_OF_FIRE_IGNITE_SECONDS = 5.0F;
	public static final double RING_OF_FIRE_KNOCKBACK = 0.75;
	public static final int RING_OF_FIRE_COOLDOWN_TICKS = 120;
	public static final int FIREBALL_COOLDOWN_TICKS = 30;

	public static final double BRAZIER_FLARE_RADIUS = 8.0;
	public static final float BRAZIER_FLARE_DAMAGE = 4.0F;
	public static final float BRAZIER_FLARE_IGNITE_SECONDS = 6.0F;
	public static final int BRAZIER_FIRE_RESIST_TICKS = 200;
	public static final int BRAZIER_REGEN_TICKS = 60;

	public static final double BRAZIER_RADIANT_RADIUS = 9.0;
	public static final float BRAZIER_RADIANT_UNDEAD_DAMAGE = 6.0F;
	public static final double BRAZIER_SOUL_RADIUS = 8.0;
	public static final float BRAZIER_SOUL_DAMAGE = 3.5F;
	public static final double BRAZIER_AURA_RADIUS = 7.0;

	public static final int FLAME_CHARM_FIRE_RESIST_TICKS = 600;
	public static final int FLAME_CHARM_ABSORPTION_TICKS = 400;
	public static final int FLAME_CHARM_COOLDOWN_TICKS = 400;

	public static final int ETERNAL_CHARM_FIRE_RESIST_TICKS = 1200;
	public static final int ETERNAL_CHARM_ABSORPTION_TICKS = 500;
	public static final int ETERNAL_CHARM_REGEN_TICKS = 120;
	public static final int ETERNAL_CHARM_COOLDOWN_TICKS = 200;

	// Ember Armor
	public static final float EMBER_ARMOR_FIRE_REDUCTION_PER_PIECE = 0.15F;
	public static final float EMBER_ARMOR_MIN_MULTIPLIER = 0.40F;

	// Ember Gauntlet
	public static final int GAUNTLET_MAX_CHARGE = 16;
	public static final int GAUNTLET_RECHARGE_AMOUNT = 4;
	public static final double GAUNTLET_DASH_SPEED = 1.35;
	public static final double GAUNTLET_DASH_LIFT = 0.38;
	public static final int GAUNTLET_COOLDOWN_TICKS = 25;
	public static final int GAUNTLET_TRAIL_TICKS = 22;
	public static final int GAUNTLET_TRAIL_NODE_LIFETIME_TICKS = 50;
	public static final float GAUNTLET_DASH_IMPACT_DAMAGE = 4.0F;
	public static final float GAUNTLET_TRAIL_DAMAGE = 2.0F;

	// Cinder Hammer & Ember Bow
	public static final double HAMMER_SHOCKWAVE_RADIUS = 4.5;
	public static final float HAMMER_SHOCKWAVE_DAMAGE = 6.0F;
	public static final float HAMMER_SHOCKWAVE_IGNITE_SECONDS = 4.0F;
	public static final int HAMMER_COOLDOWN_TICKS = 120;

	public static final double EMBER_ARROW_BURST_RADIUS = 1.8;
	public static final float EMBER_ARROW_IGNITE_SECONDS = 4.0F;
	public static final double EMBER_ARROW_BRAZIER_SPARK_RADIUS = 4.5;

	// Ember Flask
	public static final double EMBER_FLASK_RADIUS = 3.2;
	public static final int EMBER_FLASK_DURATION_TICKS = 120;
	public static final float EMBER_FLASK_TICK_DAMAGE = 2.0F;

	// Bosses & Entities
	public static final float PHOENIX_MAX_HEALTH = 360.0F;
	public static final int PHOENIX_EMERGE_DURATION_TICKS = 100;
	public static final int PHOENIX_REBIRTH_DURATION_TICKS = 80;
	public static final int PHOENIX_FLIGHT_STAMINA_TICKS = 280;
	public static final int PHOENIX_REBORN_FLIGHT_STAMINA_TICKS = 320;
	public static final int PHOENIX_REST_DURATION_TICKS = 90;
	public static final float PHOENIX_REST_WAKE_DAMAGE_THRESHOLD = 70.0F;
	public static final double PHOENIX_SAFE_PERCH_MIN_DIST = 20.0;
	public static final int PHOENIX_PERCH_SCAN_RADIUS = 48;
	public static final int ASHEN_SANCTUM_REGION_CHUNKS = 24;
	public static final int ASHEN_SANCTUM_REGION_PADDING = 3;
	public static final float SOVEREIGN_MAX_HEALTH = 180.0F;
	public static final float SENTINEL_MAX_HEALTH = 45.0F;
	public static final float SENTINEL_QUENCHED_DAMAGE_MULTIPLIER = 1.5F;

	public enum PhoenixPerchKind {
		TREE,
		CACTUS,
		ICE_SPIKE,
		SOLID_GROUND
	}

	public static final int SURFACE_LEVEL_TOLERANCE = 6;
	public static final int PHOENIX_HEART_MIN_SKY_LIGHT = 6;

	// Ultra-rare Phoenix Egg spacing: 62x62 chunks = 992x992 blocks (~1000x1000)
	public static final int PHOENIX_EGG_REGION_CHUNKS = 62;
	public static final int PHOENIX_EGG_REGION_PADDING = 4;

	private FireMechanics() {
	}

	/**
	 * Computes bonus damage dealt by the Inferno Blade when hitting a target.
	 */
	public static float computeInfernoBonusDamage(boolean targetAlreadyOnFire) {
		return targetAlreadyOnFire ? BURNING_SYNERGY_BONUS_DAMAGE : 0.0F;
	}

	/**
	 * Computes fire damage multiplier based on worn Ember Armor pieces (0..4).
	 */
	public static float computeEmberArmorDamageMultiplier(int piecesWorn) {
		int clamped = Math.max(0, Math.min(4, piecesWorn));
		return Math.max(EMBER_ARMOR_MIN_MULTIPLIER, 1.0F - clamped * EMBER_ARMOR_FIRE_REDUCTION_PER_PIECE);
	}

	/**
	 * Computes Cinder Burst enchantment explosion radius.
	 */
	public static double computeCinderBurstRadius(int level) {
		if (level <= 0) {
			return 0.0;
		}
		return 3.0 + level;
	}

	/**
	 * Computes Cinder Burst enchantment damage.
	 */
	public static float computeCinderBurstDamage(int level) {
		if (level <= 0) {
			return 0.0F;
		}
		return 2.5F * level;
	}

	/**
	 * Computes Heat Siphon enchantment proc chance (0.0..1.0).
	 */
	public static float computeHeatSiphonChance(int level) {
		if (level <= 0) {
			return 0.0F;
		}
		return Math.min(1.0F, 0.25F * level);
	}

	/**
	 * Computes Molten Vein enchantment bonus drop chance (0.0..1.0).
	 */
	public static float computeMoltenVeinBonusChance(int level) {
		if (level <= 0) {
			return 0.0F;
		}
		return Math.min(1.0F, 0.15F * level);
	}

	/**
	 * Returns whether lava at this position counts as valid surface Overworld lava
	 * for awakening the Phoenix from a Phoenix Egg.
	 */
	public static boolean isSurfaceLavaValid(boolean isOverworld, boolean canSeeSky, int posY, int seaLevel) {
		return isOverworld && canSeeSky && posY >= (seaLevel - SURFACE_LEVEL_TOLERANCE);
	}

	/**
	 * Returns whether the Phoenix Heart is allowed to radiate dynamic torch light
	 * (must be in the Overworld above underground depths with sky access/light).
	 */
	public static boolean canPhoenixHeartIlluminate(boolean isOverworld, boolean canSeeSky, int skyLight, int posY, int seaLevel) {
		return isOverworld && posY >= (seaLevel - SURFACE_LEVEL_TOLERANCE)
			&& (canSeeSky || skyLight >= PHOENIX_HEART_MIN_SKY_LIGHT);
	}

	/**
	 * Deterministic SplitMix64 mixing selecting exactly ONE target chunk per ~1000x1000 block
	 * region (62x62 chunks = 992x992 blocks) for natural Phoenix Egg generation.
	 */
	public static int[] computePhoenixEggRegionChunk(long worldSeed, int regionX, int regionZ) {
		long z = worldSeed ^ (regionX * 0x9E3779B97F4A7C15L) ^ (regionZ * 0xBF58476D1CE4E5B9L);
		z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
		z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
		z = z ^ (z >>> 31);

		long z2 = z ^ 0xD6E8FEB86659FD93L;
		z2 = (z2 ^ (z2 >>> 30)) * 0xBF58476D1CE4E5B9L;
		z2 = (z2 ^ (z2 >>> 27)) * 0x94D049BB133111EBL;
		z2 = z2 ^ (z2 >>> 31);

		int span = PHOENIX_EGG_REGION_CHUNKS - PHOENIX_EGG_REGION_PADDING * 2;
		int localX = PHOENIX_EGG_REGION_PADDING + (int) Math.floorMod(z, span);
		int localZ = PHOENIX_EGG_REGION_PADDING + (int) Math.floorMod(z2, span);
		return new int[] {
			regionX * PHOENIX_EGG_REGION_CHUNKS + localX,
			regionZ * PHOENIX_EGG_REGION_CHUNKS + localZ
		};
	}

	/**
	 * Returns true ONLY for the single chosen chunk inside its 62x62-chunk (~1000x1000 block) region.
	 */
	public static boolean isPhoenixEggTargetChunk(long worldSeed, int chunkX, int chunkZ) {
		int regionX = Math.floorDiv(chunkX, PHOENIX_EGG_REGION_CHUNKS);
		int regionZ = Math.floorDiv(chunkZ, PHOENIX_EGG_REGION_CHUNKS);
		int[] target = computePhoenixEggRegionChunk(worldSeed, regionX, regionZ);
		return chunkX == target[0] && chunkZ == target[1];
	}

	/**
	 * Determines whether a player is sheltered/enclosed inside a building or cave
	 * where the aerial Phoenix cannot reach them cleanly.
	 */
	public static boolean isPlayerEnclosed(boolean canSeeSky, boolean hasRoofOverhead, int skyLight, int enclosedHorizontalSides) {
		if (hasRoofOverhead) {
			return true;
		}
		if (canSeeSky) {
			return false;
		}
		return skyLight <= 7 || enclosedHorizontalSides >= 2;
	}

	/**
	 * Checks whether a 3x3 lava grid centered at [1][1] contains at least one full 2x2 lava pool.
	 * Returns the {offsetX, offsetZ} of the pool's min corner relative to the center, or null if none.
	 */
	public static int[] findTwoByTwoLavaOffset(boolean[][] lavaGrid3x3) {
		int[][] candidates = {{0, 0}, {-1, 0}, {0, -1}, {-1, -1}};
		for (int[] off : candidates) {
			int ox = off[0];
			int oz = off[1];
			if (lavaGrid3x3[ox + 1][oz + 1]
				&& lavaGrid3x3[ox + 2][oz + 1]
				&& lavaGrid3x3[ox + 1][oz + 2]
				&& lavaGrid3x3[ox + 2][oz + 2]) {
				return new int[]{ox, oz};
			}
		}
		return null;
	}

	/**
	 * Returns true if the 3x3 lava grid centered at [1][1] contains a valid 2x2 lava pool.
	 */
	public static boolean hasTwoByTwoLavaFootprint(boolean[][] lavaGrid3x3) {
		return findTwoByTwoLavaOffset(lavaGrid3x3) != null;
	}

	/**
	 * Determines whether a perch position is safely elevated or distant enough
	 * to keep the Phoenix out of easy reach while waiting.
	 */
	public static boolean isPerchUnreachable(double perchY, double referenceY, double horizontalDist) {
		double dy = perchY - referenceY;
		return dy >= 8.0 || (dy >= 4.0 && horizontalDist >= 14.0) || horizontalDist >= PHOENIX_SAFE_PERCH_MIN_DIST;
	}

	/**
	 * Determines whether a target point lies inside a forward-facing flame wave cone.
	 */
	public static boolean isWithinFlameCone(Vec3 origin, Vec3 lookDirection, Vec3 targetPoint, double maxRange, double minDot) {
		Vec3 toTarget = targetPoint.subtract(origin);
		double distanceSq = toTarget.lengthSqr();
		if (distanceSq < 1.0E-6 || distanceSq > maxRange * maxRange) {
			return false;
		}
		double lookLenSq = lookDirection.lengthSqr();
		if (lookLenSq < 1.0E-6) {
			return false;
		}
		Vec3 normalizedLook = lookDirection.normalize();
		Vec3 normalizedToTarget = toTarget.normalize();
		return normalizedLook.dot(normalizedToTarget) >= minDot;
	}

	/**
	 * Computes horizontal knockback vector pushing a target away from an origin.
	 */
	public static Vec3 computeRadialKnockback(Vec3 origin, Vec3 target, double strength) {
		Vec3 horizontal = new Vec3(target.x - origin.x, 0.0, target.z - origin.z);
		if (horizontal.lengthSqr() < 1.0E-6) {
			return new Vec3(0.0, 0.25, 0.0);
		}
		Vec3 dir = horizontal.normalize();
		return new Vec3(dir.x * strength, 0.25, dir.z * strength);
	}

	/**
	 * Computes light level for the Ember Brazier based on its lit state.
	 */
	public static int computeBrazierLightLevel(boolean lit) {
		return lit ? 15 : 0;
	}

	/**
	 * Converts fractional smelting XP into an integer drop count matching vanilla furnace rounding.
	 */
	public static int computeSmeltExperience(float totalXp, float randomRoll) {
		if (totalXp <= 0.0F) {
			return 0;
		}
		int whole = (int) Math.floor(totalXp);
		float frac = totalXp - whole;
		if (frac > 0.0F && randomRoll < frac) {
			whole++;
		}
		return whole;
	}

	/**
	 * Selects the highest-priority natural perch kind available (Tree -> Cactus -> Ice Spikes -> Solid Ground).
	 * Returns null only if no solid perch candidate exists (never mid-air).
	 */
	public static PhoenixPerchKind choosePhoenixPerchKind(boolean hasTree, boolean hasCactus, boolean hasIceSpike, boolean hasSolidGround) {
		if (hasTree) {
			return PhoenixPerchKind.TREE;
		}
		if (hasCactus) {
			return PhoenixPerchKind.CACTUS;
		}
		if (hasIceSpike) {
			return PhoenixPerchKind.ICE_SPIKE;
		}
		if (hasSolidGround) {
			return PhoenixPerchKind.SOLID_GROUND;
		}
		return null;
	}

	/**
	 * Deterministic SplitMix64 mixing selecting ONE Ashen Sanctum target chunk per 24x24-chunk region.
	 */
	public static int[] computeAshenSanctumRegionChunk(long worldSeed, int regionX, int regionZ) {
		long z = (worldSeed ^ 0xA5A5F0F012345678L) ^ (regionX * 0x9E3779B97F4A7C15L) ^ (regionZ * 0xBF58476D1CE4E5B9L);
		z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
		z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
		z = z ^ (z >>> 31);

		long z2 = z ^ 0x517CC1B727220A95L;
		z2 = (z2 ^ (z2 >>> 30)) * 0xBF58476D1CE4E5B9L;
		z2 = (z2 ^ (z2 >>> 27)) * 0x94D049BB133111EBL;
		z2 = z2 ^ (z2 >>> 31);

		int span = ASHEN_SANCTUM_REGION_CHUNKS - ASHEN_SANCTUM_REGION_PADDING * 2;
		int localX = ASHEN_SANCTUM_REGION_PADDING + (int) Math.floorMod(z, span);
		int localZ = ASHEN_SANCTUM_REGION_PADDING + (int) Math.floorMod(z2, span);
		return new int[] {
			regionX * ASHEN_SANCTUM_REGION_CHUNKS + localX,
			regionZ * ASHEN_SANCTUM_REGION_CHUNKS + localZ
		};
	}

	public static boolean isAshenSanctumTargetChunk(long worldSeed, int chunkX, int chunkZ) {
		int regionX = Math.floorDiv(chunkX, ASHEN_SANCTUM_REGION_CHUNKS);
		int regionZ = Math.floorDiv(chunkZ, ASHEN_SANCTUM_REGION_CHUNKS);
		int[] target = computeAshenSanctumRegionChunk(worldSeed, regionX, regionZ);
		return chunkX == target[0] && chunkZ == target[1];
	}

	/**
	 * Computes recycled ingot/nugget return count proportional to remaining durability.
	 */
	public static int computeRecycleOutput(int baseYield, int damage, int maxDamage) {
		if (baseYield <= 0) {
			return 0;
		}
		if (maxDamage <= 0) {
			return baseYield;
		}
		float ratio = Math.max(0.0F, Math.min(1.0F, (maxDamage - Math.max(0, damage)) / (float) maxDamage));
		return Math.max(1, Math.round(baseYield * ratio));
	}

	/**
	 * Computes Hearthstone Anchor link validity & comparator level for Ember Crucible.
	 */
	public static int computeCrucibleComparatorSignal(int lavaMb, boolean hasOutput) {
		int lavaLevel = Math.max(0, Math.min(14, Math.round((lavaMb / 1000.0F) * 14.0F)));
		return Math.min(15, lavaLevel + (hasOutput ? 1 : 0));
	}

	/**
	 * Computes Aegis of Embers parry check (raised within 5 ticks = 0.25s).
	 */
	public static boolean isPerfectParryWindow(int blockingTicks) {
		return blockingTicks >= 0 && blockingTicks <= 5;
	}
}
