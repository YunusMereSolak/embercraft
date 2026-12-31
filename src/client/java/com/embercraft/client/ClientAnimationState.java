package com.embercraft.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;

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
	public static final java.util.Set<Integer> SALAMANDER_SHOULDER_PLAYERS = new java.util.HashSet<>();

	private ClientAnimationState() {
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
		if (Minecraft.getInstance().isPaused()) {
			return;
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
	}

	public static void reset() {
		charmRescueTicks = 0;
		charmRescueEternal = false;
		phoenixFlashTicks = 0;
		phoenixFlashStage = 0;
		aegisParryTicks = 0;
		aegisParryHeat = 0;
		hearthstoneTicks = 0;
		SALAMANDER_SHOULDER_PLAYERS.clear();
	}
}
