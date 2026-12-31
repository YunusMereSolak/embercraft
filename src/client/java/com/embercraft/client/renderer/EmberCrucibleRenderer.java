package com.embercraft.client.renderer;

import com.embercraft.block.EmberCrucibleBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;

/**
 * Renders animated bubbling lava level & slowly rotating molten input item inside the Ember Crucible.
 */
public class EmberCrucibleRenderer implements BlockEntityRenderer<EmberCrucibleBlockEntity> {
	private static final ResourceLocation LAVA_STILL = ResourceLocation.withDefaultNamespace("block/lava_still");

	public EmberCrucibleRenderer(BlockEntityRendererProvider.Context context) {
	}

	@Override
	public void render(EmberCrucibleBlockEntity be, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int packedLight, int packedOverlay) {
		int lavaMb = be.getLavaMb();
		if (lavaMb > 0) {
			float level = 0.25F + 0.55F * (lavaMb / (float) EmberCrucibleBlockEntity.MAX_LAVA_MB);
			TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(LAVA_STILL);
			VertexConsumer vc = buffers.getBuffer(RenderType.solid());
			Matrix4f mat = poseStack.last().pose();
			float min = 0.14F, max = 0.86F;
			vc.addVertex(mat, min, level, min).setColor(255, 255, 255, 255).setUv(sprite.getU0(), sprite.getV0()).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0.0F, 1.0F, 0.0F);
			vc.addVertex(mat, min, level, max).setColor(255, 255, 255, 255).setUv(sprite.getU0(), sprite.getV1()).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0.0F, 1.0F, 0.0F);
			vc.addVertex(mat, max, level, max).setColor(255, 255, 255, 255).setUv(sprite.getU1(), sprite.getV1()).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0.0F, 1.0F, 0.0F);
			vc.addVertex(mat, max, level, min).setColor(255, 255, 255, 255).setUv(sprite.getU1(), sprite.getV0()).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0.0F, 1.0F, 0.0F);
		}

		ItemStack display = be.getDisplayItem();
		if (!display.isEmpty() && be.getLevel() != null) {
			poseStack.pushPose();
			float bob = (float) Math.sin((be.getLevel().getGameTime() + partialTick) * 0.12F) * 0.03F;
			poseStack.translate(0.5, 0.92 + bob, 0.5);
			poseStack.mulPose(Axis.YP.rotationDegrees((be.getLevel().getGameTime() + partialTick) * 2.5F));
			poseStack.scale(0.45F, 0.45F, 0.45F);
			Minecraft.getInstance().getItemRenderer().renderStatic(display, ItemDisplayContext.FIXED, packedLight, packedOverlay, poseStack, buffers, be.getLevel(), 0);
			poseStack.popPose();
		}
	}
}
