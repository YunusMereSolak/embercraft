package com.embercraft.client.renderer;

import com.embercraft.EmbercraftMod;
import com.embercraft.entity.EmberArrowEntity;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class EmberArrowRenderer extends ArrowRenderer<EmberArrowEntity> {
	private static final ResourceLocation TEXTURE = EmbercraftMod.id("textures/entity/ember_arrow.png");

	public EmberArrowRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	public ResourceLocation getTextureLocation(EmberArrowEntity entity) {
		return TEXTURE;
	}
}
