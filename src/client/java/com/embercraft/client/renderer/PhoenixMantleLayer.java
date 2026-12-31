package com.embercraft.client.renderer;

import com.embercraft.EmbercraftMod;
import com.embercraft.item.ModItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.ElytraModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Renders glowing Phoenix Mantle wings on players wearing the Phoenix Mantle.
 */
public class PhoenixMantleLayer<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {
	private static final ResourceLocation TEX = EmbercraftMod.id("textures/entity/phoenix_mantle.png");
	private static final ResourceLocation GLOW = EmbercraftMod.id("textures/entity/phoenix_mantle_glow.png");
	private final ElytraModel<T> elytraModel;

	public PhoenixMantleLayer(RenderLayerParent<T, M> parent, EntityModelSet modelSet) {
		super(parent);
		this.elytraModel = new ElytraModel<>(modelSet.bakeLayer(ModelLayers.ELYTRA));
	}

	@Override
	public void render(PoseStack poseStack, MultiBufferSource buffers, int packedLight, T entity, float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
		ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
		if (!chest.is(ModItems.PHOENIX_MANTLE)) {
			return;
		}
		poseStack.pushPose();
		poseStack.translate(0.0, 0.0, 0.125);
		this.getParentModel().copyPropertiesTo(this.elytraModel);
		this.elytraModel.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
		VertexConsumer vc = ItemRenderer.getArmorFoilBuffer(buffers, RenderType.armorCutoutNoCull(TEX), chest.hasFoil());
		this.elytraModel.renderToBuffer(poseStack, vc, packedLight, OverlayTexture.NO_OVERLAY);
		VertexConsumer glowVc = buffers.getBuffer(RenderType.eyes(GLOW));
		this.elytraModel.renderToBuffer(poseStack, glowVc, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
		poseStack.popPose();
	}
}
