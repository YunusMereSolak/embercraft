package com.embercraft.client;

import com.embercraft.EmbercraftMod;
import com.embercraft.client.model.CinderSentinelModel;
import com.embercraft.client.model.EmberSovereignModel;
import com.embercraft.client.model.PhoenixModel;
import com.embercraft.client.renderer.CinderSentinelRenderer;
import com.embercraft.client.renderer.EmberArrowRenderer;
import com.embercraft.client.renderer.EmberPoolRenderer;
import com.embercraft.client.renderer.EmberSovereignRenderer;
import com.embercraft.client.renderer.PhoenixRenderer;
import com.embercraft.client.screen.EmberCodexScreen;
import com.embercraft.entity.ModEntities;
import com.embercraft.item.EmberCodexItem;
import com.embercraft.item.ModItems;
import com.embercraft.mechanics.FireMechanics;
import com.embercraft.network.ModNetworking;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;

public class EmbercraftClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		// Custom 3D entity model layers
		EntityModelLayerRegistry.registerModelLayer(ModModelLayers.CINDER_SENTINEL, CinderSentinelModel::createBodyLayer);
		EntityModelLayerRegistry.registerModelLayer(ModModelLayers.EMBER_SOVEREIGN, EmberSovereignModel::createBodyLayer);
		EntityModelLayerRegistry.registerModelLayer(ModModelLayers.PHOENIX, PhoenixModel::createBodyLayer);

		// Entity renderers
		EntityRendererRegistry.register(ModEntities.CINDER_SENTINEL, CinderSentinelRenderer::new);
		EntityRendererRegistry.register(ModEntities.EMBER_SOVEREIGN, EmberSovereignRenderer::new);
		EntityRendererRegistry.register(ModEntities.PHOENIX, PhoenixRenderer::new);
		EntityRendererRegistry.register(ModEntities.EMBER_ARROW, EmberArrowRenderer::new);
		EntityRendererRegistry.register(ModEntities.EMBER_FLASK, ThrownItemRenderer::new);
		EntityRendererRegistry.register(ModEntities.EMBER_POOL, EmberPoolRenderer::new);

		// S2C visual animation packets
		ClientPlayNetworking.registerGlobalReceiver(ModNetworking.CharmRescuePayload.TYPE, (payload, context) ->
			context.client().execute(() -> ClientAnimationState.triggerCharmRescue(payload.eternal()))
		);
		ClientPlayNetworking.registerGlobalReceiver(ModNetworking.PhoenixRebirthPayload.TYPE, (payload, context) ->
			context.client().execute(() -> ClientAnimationState.triggerPhoenixRebirth(payload.x(), payload.y(), payload.z(), payload.stage()))
		);

		// Embercraft Codex client screen opener (dedicated-server safe)
		EmberCodexItem.CLIENT_OPEN_CODEX = player -> {
			net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
			if (player == mc.player) {
				mc.setScreen(new EmberCodexScreen());
			}
		};

		// Client animation tick, disconnect reset & HUD overlay
		ClientTickEvents.END_CLIENT_TICK.register(client -> ClientAnimationState.tick());
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientAnimationState.reset());
		HudRenderCallback.EVENT.register(EmberHudOverlay::render);

		// Ember Bow pulling animation predicates
		ItemProperties.register(ModItems.EMBER_BOW, ResourceLocation.withDefaultNamespace("pull"), (stack, level, entity, seed) -> {
			if (entity == null) {
				return 0.0F;
			}
			return entity.getUseItem() != stack ? 0.0F : (stack.getUseDuration(entity) - entity.getUseItemRemainingTicks()) / 20.0F;
		});
		ItemProperties.register(ModItems.EMBER_BOW, ResourceLocation.withDefaultNamespace("pulling"), (stack, level, entity, seed) ->
			entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1.0F : 0.0F
		);

		// Phoenix Heart dynamic dim predicate (0.0 = bright above ground/menus, 1.0 = dimmed underground/other dims)
		ItemProperties.register(ModItems.PHOENIX_HEART, EmbercraftMod.id("dim"), (stack, level, entity, seed) -> {
			if (level == null || entity == null) {
				return 0.0F;
			}
			BlockPos pos = BlockPos.containing(entity.getEyePosition());
			boolean isOverworld = level.dimension() == Level.OVERWORLD;
			boolean canSeeSky = level.canSeeSky(pos) || level.canSeeSky(entity.blockPosition().above());
			int skyLight = Math.max(level.getBrightness(LightLayer.SKY, pos), level.getBrightness(LightLayer.SKY, entity.blockPosition().above()));
			return FireMechanics.canPhoenixHeartIlluminate(isOverworld, canSeeSky, skyLight, entity.blockPosition().getY(), level.getSeaLevel()) ? 0.0F : 1.0F;
		});

		EmbercraftMod.LOGGER.info("Embercraft 2.1 client initialized with custom models, animations & HUD.");
	}
}
