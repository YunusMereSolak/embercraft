package com.embercraft.client.renderer;

import com.embercraft.EmbercraftMod;
import com.embercraft.client.ModModelLayers;
import com.embercraft.client.model.EmberSkiffModel;
import com.embercraft.entity.EmberSkiffEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class EmberSkiffRenderer extends EntityRenderer<EmberSkiffEntity> {
	private static final ResourceLocation TEXTURE = EmbercraftMod.id("textures/entity/ember_skiff.png");
	private static final ResourceLocation GLOW = EmbercraftMod.id("textures/entity/ember_skiff_glow.png");
	private final EmberSkiffModel model;

	public EmberSkiffRenderer(EntityRendererProvider.Context context) {
		super(context);
		this.shadowRadius = 0.75F;
		this.model = new EmberSkiffModel(context.bakeLayer(ModModelLayers.EMBER_SKIFF));
	}

	@Override
	public void render(EmberSkiffEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int packedLight) {
		poseStack.pushPose();
		poseStack.translate(0.0, 0.35, 0.0);
		poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot())));
		float hurtTime = (float) entity.getHurtTime() - partialTick;
		float damage = entity.getDamage() - partialTick;
		if (damage < 0.0F) {
			damage = 0.0F;
		}
		if (hurtTime > 0.0F) {
			poseStack.mulPose(Axis.XP.rotationDegrees(Mth.sin(hurtTime) * hurtTime * damage / 10.0F * (float) entity.getHurtDir()));
		}
		float bob = Mth.sin((entity.tickCount + partialTick) * 0.1F) * 0.03F;
		poseStack.translate(0.0, bob, 0.0);
		poseStack.scale(-1.0F, -1.0F, 1.0F);
		this.model.setupAnim(entity, 0.0F, 0.0F, entity.tickCount + partialTick, 0.0F, 0.0F);
		VertexConsumer vc = buffers.getBuffer(this.model.renderType(TEXTURE));
		this.model.renderToBuffer(poseStack, vc, packedLight, OverlayTexture.NO_OVERLAY);
		VertexConsumer glowVc = buffers.getBuffer(RenderType.eyes(GLOW));
		this.model.renderToBuffer(poseStack, glowVc, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
		poseStack.popPose();
		super.render(entity, entityYaw, partialTick, poseStack, buffers, packedLight);
	}

	@Override
	public ResourceLocation getTextureLocation(EmberSkiffEntity entity) {
		return TEXTURE;
	}
}
