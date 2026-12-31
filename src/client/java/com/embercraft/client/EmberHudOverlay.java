package com.embercraft.client;

import com.embercraft.item.EmberGauntletItem;
import com.embercraft.item.ModItems;
import com.embercraft.mechanics.FireMechanics;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class EmberHudOverlay {
	private EmberHudOverlay() {
	}

	public static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
		Minecraft mc = Minecraft.getInstance();
		Player player = mc.player;
		if (player == null || mc.options.hideGui) {
			return;
		}

		int width = graphics.guiWidth();
		int height = graphics.guiHeight();
		float partialTick = deltaTracker.getGameTimeDeltaPartialTick(false);

		renderPhoenixFlash(graphics, width, height, partialTick);
		renderCharmRescueAnimation(graphics, width, height, partialTick);
		renderCrosshairCooldownAndCharge(graphics, mc, player, width, height, partialTick);
	}

	private static void renderPhoenixFlash(GuiGraphics graphics, int width, int height, float partialTick) {
		if (ClientAnimationState.phoenixFlashTicks <= 0 || ClientAnimationState.phoenixFlashMaxTicks <= 0) {
			return;
		}
		float progress = (ClientAnimationState.phoenixFlashTicks - partialTick) / ClientAnimationState.phoenixFlashMaxTicks;
		float clamped = Mth.clamp(progress, 0.0F, 1.0F);
		int alpha = (int) (clamped * (ClientAnimationState.phoenixFlashStage == 1 ? 115 : 70));
		if (alpha <= 0) {
			return;
		}
		int rgb = ClientAnimationState.phoenixFlashStage == 1 ? 0xFFAE22 : 0x2B1A16;
		graphics.fill(0, 0, width, height, (alpha << 24) | rgb);
	}

	private static void renderCharmRescueAnimation(GuiGraphics graphics, int width, int height, float partialTick) {
		if (ClientAnimationState.charmRescueTicks <= 0 || ClientAnimationState.charmRescueMaxTicks <= 0) {
			return;
		}
		float elapsed = Mth.clamp(
			(ClientAnimationState.charmRescueMaxTicks - ClientAnimationState.charmRescueTicks + partialTick)
				/ ClientAnimationState.charmRescueMaxTicks,
			0.0F,
			1.0F
		);
		float scale = (float) Math.sin(elapsed * Math.PI) * 5.0F + 0.6F;
		int alpha = Mth.clamp((int) ((1.0F - elapsed) * 90), 0, 255);
		if (alpha > 0) {
			int glowColor = (alpha << 24) | (ClientAnimationState.charmRescueEternal ? 0xD966FF : 0xFF7711);
			graphics.fill(0, 0, width, height, glowColor);
		}

		ItemStack charmStack = new ItemStack(
			ClientAnimationState.charmRescueEternal ? ModItems.ETERNAL_FLAME_CHARM : ModItems.FLAME_CHARM
		);
		PoseStack pose = graphics.pose();
		pose.pushPose();
		pose.translate(width / 2.0F, height / 2.0F - 10.0F + Mth.sin(elapsed * Mth.PI * 2.0F) * -12.0F, 200.0F);
		pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(elapsed * Mth.PI * 5.0F) * 18.0F * (1.0F - elapsed)));
		pose.scale(scale, scale, 1.0F);
		graphics.renderItem(charmStack, -8, -8);
		pose.popPose();
	}

	private static void renderCrosshairCooldownAndCharge(GuiGraphics graphics, Minecraft mc, Player player, int width, int height, float partialTick) {
		if (player.isSpectator()) {
			return;
		}
		ItemStack main = player.getMainHandItem();
		ItemStack off = player.getOffhandItem();
		ItemStack active = isEmberHudItem(main) ? main : (isEmberHudItem(off) ? off : ItemStack.EMPTY);
		Item item = active.getItem();
		int cx = width / 2;
		int cy = height / 2 + 12;

		// Auto-smelt sneak indicator for Ember Pickaxe
		if (main.getItem() == ModItems.EMBER_PICKAXE && player.isShiftKeyDown()) {
			Component label = Component.translatable("hud.embercraft.autosmelt_off");
			int tw = mc.font.width(label);
			graphics.drawString(mc.font, label, cx - tw / 2, cy + 4, 0xFFAA44, true);
			return;
		}

		if (active.isEmpty()) {
			return;
		}

		// Ember Gauntlet charge bar (supports main hand or offhand)
		if (item == ModItems.EMBER_GAUNTLET) {
			int charge = EmberGauntletItem.getCharge(active);
			int barW = 48;
			int filled = Math.round(barW * (charge / (float) FireMechanics.GAUNTLET_MAX_CHARGE));
			graphics.fill(cx - barW / 2 - 1, cy - 1, cx + barW / 2 + 1, cy + 4, 0xAA1A0B05);
			graphics.fill(cx - barW / 2, cy, cx - barW / 2 + filled, cy + 3, charge > 0 ? 0xFFFF6A00 : 0xFF552211);
			return;
		}

		// Ability cooldown indicator for fiery active weapons
		if (item == ModItems.INFERNO_BLADE || item == ModItems.EMBER_STAFF || item == ModItems.CINDER_HAMMER) {
			float cd = player.getCooldowns().getCooldownPercent(item, partialTick);
			if (cd > 0.01F) {
				int barW = 36;
				int filled = Math.round(barW * (1.0F - cd));
				graphics.fill(cx - barW / 2 - 1, cy - 1, cx + barW / 2 + 1, cy + 3, 0xAA1A0B05);
				graphics.fill(cx - barW / 2, cy, cx - barW / 2 + filled, cy + 2, 0xFFFF8811);
			}
		}
	}

	private static boolean isEmberHudItem(ItemStack stack) {
		Item item = stack.getItem();
		return item == ModItems.EMBER_GAUNTLET
			|| item == ModItems.INFERNO_BLADE
			|| item == ModItems.EMBER_STAFF
			|| item == ModItems.CINDER_HAMMER;
	}
}
