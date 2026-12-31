package com.embercraft.client.renderer;

import com.embercraft.EmbercraftMod;
import com.embercraft.client.ModModelLayers;
import com.embercraft.client.model.EmberSovereignModel;
import com.embercraft.entity.EmberSovereignEntity;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;

public class EmberSovereignRenderer extends MobRenderer<EmberSovereignEntity, EmberSovereignModel> {
	private static final ResourceLocation TEXTURE = EmbercraftMod.id("textures/entity/ember_sovereign.png");
	private static final RenderType GLOW_TYPE = RenderType.eyes(EmbercraftMod.id("textures/entity/ember_sovereign_glow.png"));

	public EmberSovereignRenderer(EntityRendererProvider.Context context) {
		super(context, new EmberSovereignModel(context.bakeLayer(ModModelLayers.EMBER_SOVEREIGN)), 0.85F);
		this.addLayer(new EyesLayer<>(this) {
			@Override
			public RenderType renderType() {
				return GLOW_TYPE;
			}
		});
	}

	@Override
	public ResourceLocation getTextureLocation(EmberSovereignEntity entity) {
		return TEXTURE;
	}
}
