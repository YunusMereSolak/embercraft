package com.embercraft.client;

import com.embercraft.EmbercraftMod;
import com.embercraft.block.ModBlockEntities;
import com.embercraft.block.ModBlocks;
import com.embercraft.client.model.CinderSalamanderModel;
import com.embercraft.client.model.CinderSentinelModel;
import com.embercraft.client.model.EmberSkiffModel;
import com.embercraft.client.model.EmberSovereignModel;
import com.embercraft.client.model.PhoenixModel;
import com.embercraft.client.renderer.CinderSalamanderRenderer;
import com.embercraft.client.renderer.CinderSentinelRenderer;
import com.embercraft.client.renderer.EmberArrowRenderer;
import com.embercraft.client.renderer.EmberCrucibleRenderer;
import com.embercraft.client.renderer.EmberPoolRenderer;
import com.embercraft.client.renderer.EmberSkiffRenderer;
import com.embercraft.client.renderer.EmberSovereignRenderer;
import com.embercraft.client.renderer.PhoenixMantleLayer;
import com.embercraft.client.renderer.PhoenixRenderer;
import com.embercraft.client.renderer.SalamanderShoulderLayer;
import com.embercraft.client.screen.EmberCodexScreen;
import com.embercraft.entity.ModEntities;
import com.embercraft.event.SoulfireHandler;
import com.embercraft.item.AegisOfEmbersItem;
import com.embercraft.item.EmberCodexItem;
import com.embercraft.item.ModItems;
import com.embercraft.mechanics.FireMechanics;
import com.embercraft.network.ModNetworking;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.entity.ArmorStandRenderer;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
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
		EntityModelLayerRegistry.registerModelLayer(ModModelLayers.CINDER_SALAMANDER, CinderSalamanderModel::createBodyLayer);
		EntityModelLayerRegistry.registerModelLayer(ModModelLayers.EMBER_SKIFF, EmberSkiffModel::createBodyLayer);

		// Entity renderers
		EntityRendererRegistry.register(ModEntities.CINDER_SENTINEL, CinderSentinelRenderer::new);
		EntityRendererRegistry.register(ModEntities.EMBER_SOVEREIGN, EmberSovereignRenderer::new);
		EntityRendererRegistry.register(ModEntities.PHOENIX, PhoenixRenderer::new);
		EntityRendererRegistry.register(ModEntities.EMBER_ARROW, EmberArrowRenderer::new);
		EntityRendererRegistry.register(ModEntities.EMBER_FLASK, ThrownItemRenderer::new);
		EntityRendererRegistry.register(ModEntities.EMBER_POOL, EmberPoolRenderer::new);
		EntityRendererRegistry.register(ModEntities.CINDER_SALAMANDER, CinderSalamanderRenderer::new);
		EntityRendererRegistry.register(ModEntities.EMBER_SKIFF, EmberSkiffRenderer::new);

		// Block entity renderers & cutout/translucent layers
		BlockEntityRenderers.register(ModBlockEntities.EMBER_CRUCIBLE, EmberCrucibleRenderer::new);
		BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.EMBER_CRUCIBLE, RenderType.cutout());
		BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.ASHBERRY_BUSH, RenderType.cutout());
		BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.BLAZEBLOOM, RenderType.cutout());
		BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.EMBER_LANTERN, RenderType.cutout());
		BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.ASHEN_GLASS, RenderType.translucent());

		// Feature layers (Phoenix Mantle wings on players/armor stands/humanoid mobs & perched Cinder Salamander on players)
		LivingEntityFeatureRendererRegistrationCallback.EVENT.register((entityType, renderer, registrationHelper, context) -> {
			if (renderer instanceof PlayerRenderer playerRenderer) {
				registrationHelper.register(new PhoenixMantleLayer<>(playerRenderer, context.getModelSet()));
				registrationHelper.register(new SalamanderShoulderLayer(playerRenderer, context.getModelSet()));
			} else if (renderer instanceof ArmorStandRenderer armorStandRenderer) {
				registrationHelper.register(new PhoenixMantleLayer<>(armorStandRenderer, context.getModelSet()));
			} else if (renderer instanceof HumanoidMobRenderer<?, ?> humanoidRenderer) {
				registerMantleOnHumanoid(humanoidRenderer, registrationHelper, context.getModelSet());
			}
		});
		// Hide player cape while wearing Phoenix Mantle so it doesn't clip through wings
		LivingEntityFeatureRenderEvents.ALLOW_CAPE_RENDER.register(player ->
			!player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).is(ModItems.PHOENIX_MANTLE)
		);

		// S2C visual animation packets
		ClientPlayNetworking.registerGlobalReceiver(ModNetworking.CharmRescuePayload.TYPE, (payload, context) ->
			context.client().execute(() -> ClientAnimationState.triggerCharmRescue(payload.eternal()))
		);
		ClientPlayNetworking.registerGlobalReceiver(ModNetworking.PhoenixRebirthPayload.TYPE, (payload, context) ->
			context.client().execute(() -> ClientAnimationState.triggerPhoenixRebirth(payload.x(), payload.y(), payload.z(), payload.stage()))
		);
		ClientPlayNetworking.registerGlobalReceiver(ModNetworking.AegisParryPayload.TYPE, (payload, context) ->
			context.client().execute(() -> {
				ClientAnimationState.aegisParryTicks = 18;
				ClientAnimationState.aegisParryHeat = payload.heat();
			})
		);
		ClientPlayNetworking.registerGlobalReceiver(ModNetworking.HearthstoneChannelPayload.TYPE, (payload, context) ->
			context.client().execute(() -> ClientAnimationState.setHearthstoneProgress(payload.ticks(), payload.maxTicks()))
		);
		ClientPlayNetworking.registerGlobalReceiver(ModNetworking.SalamanderShoulderPayload.TYPE, (payload, context) ->
			context.client().execute(() -> {
				if (payload.perched()) {
					ClientAnimationState.SALAMANDER_SHOULDER_PLAYERS.add(payload.playerUuid());
				} else {
					ClientAnimationState.SALAMANDER_SHOULDER_PLAYERS.remove(payload.playerUuid());
				}
			})
		);

		// Embercraft Codex client screen opener (dedicated-server safe)
		EmberCodexItem.CLIENT_OPEN_CODEX = player -> {
			net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
			if (player == mc.player) {
				mc.setScreen(new EmberCodexScreen());
			}
		};

		// Client animation tick, Skiff boost C2S input (driver-only + debounced), disconnect reset & HUD overlay
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			ClientAnimationState.tick();
			if (client.player != null && client.screen == null
				&& ClientAnimationState.skiffBoostSendCooldown == 0
				&& client.options.keyJump.isDown()
				&& client.player.getVehicle() instanceof com.embercraft.entity.EmberSkiffEntity skiff
				&& skiff.getControllingPassenger() == client.player
				&& skiff.getBoostFuel() > 0 && skiff.getBoostTicks() == 0 && skiff.isOnOrInLava()) {
				ClientPlayNetworking.send(new ModNetworking.SkiffBoostPayload());
				ClientAnimationState.skiffBoostSendCooldown = 10;
			}
		});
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

		// Aegis of Embers blocking & charged predicates
		ItemProperties.register(ModItems.AEGIS_OF_EMBERS, ResourceLocation.withDefaultNamespace("blocking"), (stack, level, entity, seed) ->
			entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1.0F : 0.0F
		);
		ItemProperties.register(ModItems.AEGIS_OF_EMBERS, EmbercraftMod.id("charged"), (stack, level, entity, seed) ->
			AegisOfEmbersItem.getHeat(stack) >= AegisOfEmbersItem.MAX_HEAT ? 1.0F : 0.0F
		);

		// Soulfire infusion predicates for sidegrade weapons
		for (var weapon : new net.minecraft.world.item.Item[]{ModItems.INFERNO_BLADE, ModItems.EMBER_BOW, ModItems.EMBER_STAFF}) {
			ItemProperties.register(weapon, EmbercraftMod.id("soulfire"), (stack, level, entity, seed) ->
				SoulfireHandler.isSoulfireInfused(stack) ? 1.0F : 0.0F
			);
		}

		EmbercraftMod.LOGGER.info("Embercraft 3.0 client initialized with custom models, animations & HUD.");
	}

	private static <T extends net.minecraft.world.entity.Mob, M extends net.minecraft.client.model.HumanoidModel<T>> void registerMantleOnHumanoid(
		HumanoidMobRenderer<T, M> renderer,
		LivingEntityFeatureRendererRegistrationCallback.RegistrationHelper helper,
		net.minecraft.client.model.geom.EntityModelSet modelSet
	) {
		helper.register(new PhoenixMantleLayer<>(renderer, modelSet));
	}
}
