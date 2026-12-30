package com.embercraft.client.renderer;

import com.embercraft.EmbercraftMod;
import com.embercraft.client.ModModelLayers;
import com.embercraft.client.model.CinderSentinelModel;
import com.embercraft.entity.CinderSentinelEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class CinderSentinelRenderer extends MobRenderer<CinderSentinelEntity, CinderSentinelModel> {
	private static final ResourceLocation TEXTURE = EmbercraftMod.id("textures/entity/cinder_sentinel.png");

	public CinderSentinelRenderer(EntityRendererProvider.Context context) {
		super(context, new CinderSentinelModel(context.bakeLayer(ModModelLayers.CINDER_SENTINEL)), 0.55F);
	}

	@Override
	public ResourceLocation getTextureLocation(CinderSentinelEntity entity) {
		return TEXTURE;
	}
}
