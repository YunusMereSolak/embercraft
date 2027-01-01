package com.embercraft.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.Level;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class ClientAnimationState {
	public static int charmRescueTicks;
	public static int charmRescueMaxTicks = 40;
	public static boolean charmRescueEternal;

	public static int phoenixFlashTicks;
	public static int phoenixFlashMaxTicks = 30;
	public static int phoenixFlashStage;

	public static int aegisParryTicks;
	public static int aegisParryHeat;
	public static int hearthstoneTicks;
	public static int hearthstoneMaxTicks = 60;
	private static int hearthstoneStaleTicks;
	public static int skiffBoostSendCooldown;
	private static Level lastClientLevel;

	public static final Set<UUID> SALAMANDER_SHOULDER_PLAYERS = new HashSet<>();

	private ClientAnimationState() {
	}

	public static void setHearthstoneProgress(int ticks, int maxTicks) {
		hearthstoneTicks = ticks;
		hearthstoneMaxTicks = Math.max(1, maxTicks);
		hearthstoneStaleTicks = 0;
	}

	public static void triggerCharmRescue(boolean eternal) {
		charmRescueTicks = charmRescueMaxTicks;
		charmRescueEternal = eternal;

		Minecraft mc = Minecraft.getInstance();
		if (mc.level != null && mc.player != null) {
			for (int i = 0; i < 24; i++) {
				double a = (Math.PI * 2.0 * i) / 24.0;
				mc.level.addParticle(
					eternal ? ParticleTypes.END_ROD : ParticleTypes.FLAME,
					mc.player.getX() + Math.cos(a) * 0.8,
					mc.player.getY() + 1.0,
					mc.player.getZ() + Math.sin(a) * 0.8,
					Math.cos(a) * 0.12, 0.08, Math.sin(a) * 0.12
				);
			}
		}
	}

	public static void triggerPhoenixRebirth(double x, double y, double z, int stage) {
		phoenixFlashStage = stage;
		phoenixFlashMaxTicks = stage == 1 ? 36 : 24;
		phoenixFlashTicks = phoenixFlashMaxTicks;

		Minecraft mc = Minecraft.getInstance();
		if (mc.level != null) {
			int count = stage == 1 ? 45 : 28;
			for (int i = 0; i < count; i++) {
				double angle = (Math.PI * 2.0 * i) / count;
				double r = stage == 1 ? 1.8 : 1.2;
				mc.level.addParticle(
					stage == 1 ? ParticleTypes.FLAME : ParticleTypes.ASH,
					x + Math.cos(angle) * r,
					y + (i % 3) * 0.4,
					z + Math.sin(angle) * r,
					Math.cos(angle) * (stage == 1 ? 0.25 : -0.06),
					stage == 1 ? 0.18 : 0.04,
					Math.sin(angle) * (stage == 1 ? 0.25 : -0.06)
				);
			}
		}
	}

	public static void tick() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level != lastClientLevel) {
			lastClientLevel = mc.level;
			hearthstoneTicks = 0;
			hearthstoneStaleTicks = 0;
			aegisParryTicks = 0;
			charmRescueTicks = 0;
			phoenixFlashTicks = 0;
		}
		if (mc.isPaused()) {
			return;
		}
		if (mc.player != null && !mc.player.isAlive()) {
			hearthstoneTicks = 0;
			hearthstoneStaleTicks = 0;
		}
		if (charmRescueTicks > 0) {
			charmRescueTicks--;
		}
		if (phoenixFlashTicks > 0) {
			phoenixFlashTicks--;
		}
		if (aegisParryTicks > 0) {
			aegisParryTicks--;
		}
		if (skiffBoostSendCooldown > 0) {
			skiffBoostSendCooldown--;
		}
		if (hearthstoneTicks > 0) {
			hearthstoneStaleTicks++;
			if (hearthstoneStaleTicks > 15) {
				hearthstoneTicks = 0;
				hearthstoneStaleTicks = 0;
			}
		}
	}

	public static void reset() {
		charmRescueTicks = 0;
		charmRescueEternal = false;
		phoenixFlashTicks = 0;
		phoenixFlashStage = 0;
		aegisParryTicks = 0;
		aegisParryHeat = 0;
		hearthstoneTicks = 0;
		hearthstoneStaleTicks = 0;
		skiffBoostSendCooldown = 0;
		lastClientLevel = null;
		SALAMANDER_SHOULDER_PLAYERS.clear();
	}
}
