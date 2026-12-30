package com.embercraft.client.renderer;

import com.embercraft.entity.EmberPoolEntity;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;

public class EmberPoolRenderer extends EntityRenderer<EmberPoolEntity> {
	public EmberPoolRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	public ResourceLocation getTextureLocation(EmberPoolEntity entity) {
		return InventoryMenu.BLOCK_ATLAS;
	}
}
