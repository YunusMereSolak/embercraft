package com.embercraft.client.renderer;

import com.embercraft.EmbercraftMod;
import com.embercraft.client.ModModelLayers;
import com.embercraft.client.model.PhoenixModel;
import com.embercraft.entity.PhoenixEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;

public class PhoenixRenderer extends MobRenderer<PhoenixEntity, PhoenixModel> {
	private static final ResourceLocation TEXTURE_NORMAL = EmbercraftMod.id("textures/entity/phoenix.png");
	private static final ResourceLocation TEXTURE_ASH = EmbercraftMod.id("textures/entity/phoenix_ash.png");
	private static final ResourceLocation TEXTURE_REBORN = EmbercraftMod.id("textures/entity/phoenix_reborn.png");
	private static final RenderType GLOW_TYPE = RenderType.eyes(EmbercraftMod.id("textures/entity/phoenix_glow.png"));
	private static final RenderType REBORN_GLOW_TYPE = RenderType.eyes(EmbercraftMod.id("textures/entity/phoenix_reborn_glow.png"));

	public PhoenixRenderer(EntityRendererProvider.Context context) {
		super(context, new PhoenixModel(context.bakeLayer(ModModelLayers.PHOENIX)), 1.2F);
		this.addLayer(new EyesLayer<>(this) {
			@Override
			public void render(
				PoseStack poseStack,
				MultiBufferSource buffer,
				int packedLight,
				PhoenixEntity entity,
				float limbSwing,
				float limbSwingAmount,
				float partialTicks,
				float ageInTicks,
				float netHeadYaw,
				float headPitch
			) {
				if (entity.isRebirthing() && entity.getRebirthTicks() >= 6 && entity.getRebirthTicks() < 35) {
					return;
				}
				boolean useRebornGlow = entity.isReborn() || (entity.isRebirthing() && entity.getRebirthTicks() >= 48);
				if (useRebornGlow) {
					return;
				}
				super.render(poseStack, buffer, packedLight, entity, limbSwing, limbSwingAmount, partialTicks, ageInTicks, netHeadYaw, headPitch);
			}

			@Override
			public RenderType renderType() {
				return GLOW_TYPE;
			}
		});
		this.addLayer(new EyesLayer<>(this) {
			@Override
			public void render(
				PoseStack poseStack,
				MultiBufferSource buffer,
				int packedLight,
				PhoenixEntity entity,
				float limbSwing,
				float limbSwingAmount,
				float partialTicks,
				float ageInTicks,
				float netHeadYaw,
				float headPitch
			) {
				boolean useRebornGlow = entity.isReborn() || (entity.isRebirthing() && entity.getRebirthTicks() >= 48);
				if (!useRebornGlow) {
					return;
				}
				super.render(poseStack, buffer, packedLight, entity, limbSwing, limbSwingAmount, partialTicks, ageInTicks, netHeadYaw, headPitch);
			}

			@Override
			public RenderType renderType() {
				return REBORN_GLOW_TYPE;
			}
		});
	}

	@Override
	public void render(
		PhoenixEntity entity,
		float entityYaw,
		float partialTicks,
		PoseStack poseStack,
		MultiBufferSource buffer,
		int packedLight
	) {
		this.shadowRadius = (entity.isEmerging() && entity.getEmergeTicks() < 55) ? 0.0F : 1.2F;
		try {
			super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
		} finally {
			this.shadowRadius = 1.2F;
		}
	}

	@Override
	public ResourceLocation getTextureLocation(PhoenixEntity entity) {
		if (entity.isRebirthing()) {
			int t = entity.getRebirthTicks();
			if (t >= 6 && t < 48) {
				return TEXTURE_ASH;
			}
			if (t >= 48) {
				return TEXTURE_REBORN;
			}
		}
		return entity.isReborn() ? TEXTURE_REBORN : TEXTURE_NORMAL;
	}
}
