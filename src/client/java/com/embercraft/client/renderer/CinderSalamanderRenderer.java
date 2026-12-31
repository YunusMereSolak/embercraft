package com.embercraft.client.renderer;

import com.embercraft.EmbercraftMod;
import com.embercraft.client.ModModelLayers;
import com.embercraft.client.model.CinderSalamanderModel;
import com.embercraft.entity.CinderSalamanderEntity;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;

public class CinderSalamanderRenderer extends MobRenderer<CinderSalamanderEntity, CinderSalamanderModel> {
	private static final ResourceLocation TEXTURE = EmbercraftMod.id("textures/entity/cinder_salamander.png");
	private static final RenderType GLOW = RenderType.eyes(EmbercraftMod.id("textures/entity/cinder_salamander_glow.png"));

	public CinderSalamanderRenderer(EntityRendererProvider.Context context) {
		super(context, new CinderSalamanderModel(context.bakeLayer(ModModelLayers.CINDER_SALAMANDER)), 0.35F);
		this.addLayer(new EyesLayer<>(this) {
			@Override
			public RenderType renderType() {
				return GLOW;
			}
		});
	}

	@Override
	public ResourceLocation getTextureLocation(CinderSalamanderEntity entity) {
		return TEXTURE;
	}
}
