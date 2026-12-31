package com.embercraft.client.renderer;

import com.embercraft.EmbercraftMod;
import com.embercraft.client.ModModelLayers;
import com.embercraft.client.model.CinderSentinelModel;
import com.embercraft.entity.CinderSentinelEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;

public class CinderSentinelRenderer extends MobRenderer<CinderSentinelEntity, CinderSentinelModel> {
	private static final ResourceLocation TEXTURE = EmbercraftMod.id("textures/entity/cinder_sentinel.png");
	private static final RenderType GLOW_TYPE = RenderType.eyes(EmbercraftMod.id("textures/entity/cinder_sentinel_glow.png"));

	public CinderSentinelRenderer(EntityRendererProvider.Context context) {
		super(context, new CinderSentinelModel(context.bakeLayer(ModModelLayers.CINDER_SENTINEL)), 0.55F);
		this.addLayer(new EyesLayer<>(this) {
			@Override
			public void render(
				PoseStack poseStack,
				MultiBufferSource buffer,
				int packedLight,
				CinderSentinelEntity entity,
				float limbSwing,
				float limbSwingAmount,
				float partialTicks,
				float ageInTicks,
				float netHeadYaw,
				float headPitch
			) {
				if (entity.isQuenched()) {
					return;
				}
				super.render(poseStack, buffer, packedLight, entity, limbSwing, limbSwingAmount, partialTicks, ageInTicks, netHeadYaw, headPitch);
			}

			@Override
			public RenderType renderType() {
				return GLOW_TYPE;
			}
		});
	}

	@Override
	public ResourceLocation getTextureLocation(CinderSentinelEntity entity) {
		return TEXTURE;
	}
}
