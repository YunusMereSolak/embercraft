package com.embercraft.client.renderer;

import com.embercraft.EmbercraftMod;
import com.embercraft.client.ModModelLayers;
import com.embercraft.client.model.EmberSovereignModel;
import com.embercraft.entity.EmberSovereignEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class EmberSovereignRenderer extends MobRenderer<EmberSovereignEntity, EmberSovereignModel> {
	private static final ResourceLocation TEXTURE = EmbercraftMod.id("textures/entity/ember_sovereign.png");

	public EmberSovereignRenderer(EntityRendererProvider.Context context) {
		super(context, new EmberSovereignModel(context.bakeLayer(ModModelLayers.EMBER_SOVEREIGN)), 0.85F);
	}

	@Override
	public ResourceLocation getTextureLocation(EmberSovereignEntity entity) {
		return TEXTURE;
	}
}
