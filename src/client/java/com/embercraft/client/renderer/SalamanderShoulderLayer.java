package com.embercraft.client.renderer;

import com.embercraft.EmbercraftMod;
import com.embercraft.client.ClientAnimationState;
import com.embercraft.client.ModModelLayers;
import com.embercraft.client.model.CinderSalamanderModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * Renders a perched Cinder Salamander curled on a player's shoulder.
 */
public class SalamanderShoulderLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
	private static final ResourceLocation TEX = EmbercraftMod.id("textures/entity/cinder_salamander.png");
	private static final ResourceLocation GLOW = EmbercraftMod.id("textures/entity/cinder_salamander_glow.png");
	private final CinderSalamanderModel model;

	public SalamanderShoulderLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, EntityModelSet modelSet) {
		super(parent);
		this.model = new CinderSalamanderModel(modelSet.bakeLayer(ModModelLayers.CINDER_SALAMANDER));
	}

	@Override
	public void render(PoseStack poseStack, MultiBufferSource buffers, int packedLight, AbstractClientPlayer player, float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
		if (!ClientAnimationState.SALAMANDER_SHOULDER_PLAYERS.contains(player.getId())) {
			return;
		}
		poseStack.pushPose();
		poseStack.translate(-0.4, player.isCrouching() ? -1.1 : -1.3, 0.0);
		poseStack.scale(0.8F, 0.8F, 0.8F);
		VertexConsumer vc = buffers.getBuffer(this.model.renderType(TEX));
		this.model.renderToBuffer(poseStack, vc, packedLight, OverlayTexture.NO_OVERLAY);
		VertexConsumer glowVc = buffers.getBuffer(RenderType.eyes(GLOW));
		this.model.renderToBuffer(poseStack, glowVc, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
		poseStack.popPose();
	}
}
