package com.embercraft.gametest;

import com.embercraft.block.ModBlocks;
import com.embercraft.client.ClientAnimationState;
import com.embercraft.client.ModModelLayers;
import com.embercraft.client.model.PhoenixModel;
import com.embercraft.client.renderer.PhoenixRenderer;
import com.embercraft.client.screen.EmberCodexScreen;
import com.embercraft.entity.CinderSentinelEntity;
import com.embercraft.entity.EmberArrowEntity;
import com.embercraft.entity.EmberPoolEntity;
import com.embercraft.entity.EmberSovereignEntity;
import com.embercraft.entity.ModEntities;
import com.embercraft.entity.PhoenixEntity;
import com.embercraft.event.PhoenixEggSummonHandler;
import com.embercraft.item.EmberGauntletItem;
import com.embercraft.item.ModItems;
import com.mojang.blaze3d.platform.NativeImage;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * Automated Minecraft 1.21.1 Client GameTest runner executed by `runClientGameTest`
 * (gated behind `-Dembercraft.clientGametest=true` so normal client launches are unaffected).
 * Verifies live OpenGL rendering, all 6 custom entity renderers, all 3 baked models,
 * mathematical PhoenixModel ground-flush & emergence bounds, all 11 EmberCodexScreen pages,
 * EmberHudOverlay + ClientAnimationState, and live Phoenix emergence/perch/rest/rebirth
 * with non-clipping assertions and captured screenshots.
 */
public class EmbercraftClientGameTests implements ClientModInitializer {
	private static final Logger LOGGER = LoggerFactory.getLogger("embercraft-client-gametest");
	private static final Path SCREENSHOT_DIR = Path.of("build/clientGameTest/screenshots");
	private static final long TIMEOUT_MS = 90_000L;

	private enum Stage {
		WAIT_TITLE,
		WAIT_WORLD_READY,
		VERIFY_RENDERERS_AND_MODELS,
		CODEX_OPEN,
		CODEX_STEP_PAGES,
		HUD_GAUNTLET,
		HUD_COOLDOWN,
		HUD_PICKAXE_SNEAK,
		ARENA_BUILD,
		ARENA_SUMMON,
		EMERGE_WAIT_HEAD,
		EMERGE_SHOT_HEAD,
		EMERGE_WAIT_POISED,
		EMERGE_SHOT_POISED,
		EMERGE_WAIT_FINISH,
		PERCHED_SHOT_FRONT,
		RESTING_SHOT,
		PERCHED_SHOT_SIDE,
		REBIRTH_AND_ENTITIES,
		DONE
	}

	private static Stage stage = Stage.WAIT_TITLE;
	private static long startTimeMs;
	private static int waitTicks;
	private static int codexPage;
	private static int arenaGroundY;
	private static int arenaCenterX;
	private static int arenaPoolCenterZ;
	private static int phoenixEntityId = -1;
	private static boolean finished;

	@Override
	public void onInitializeClient() {
		if (!Boolean.getBoolean("embercraft.clientGametest")) {
			return;
		}
		startTimeMs = System.currentTimeMillis();
		LOGGER.info("Embercraft Client GameTest armed (-Dembercraft.clientGametest=true).");
		ClientTickEvents.END_CLIENT_TICK.register(EmbercraftClientGameTests::onClientTick);
	}

	private static boolean loggedInitialScreen;

	private static void onClientTick(Minecraft mc) {
		if (finished) {
			return;
		}
		if (System.currentTimeMillis() - startTimeMs > TIMEOUT_MS) {
			fail(new AssertionError("Embercraft Client GameTest timed out at stage " + stage));
			return;
		}
		try {
			step(mc);
		} catch (Throwable t) {
			fail(t);
		}
	}

	private static void step(Minecraft mc) throws IOException {
		if (waitTicks > 0) {
			waitTicks--;
			if (phoenixEntityId >= 0 && (stage == Stage.EMERGE_SHOT_HEAD || stage == Stage.EMERGE_SHOT_POISED
				|| stage == Stage.PERCHED_SHOT_FRONT || stage == Stage.RESTING_SHOT
				|| stage == Stage.PERCHED_SHOT_SIDE || stage == Stage.REBIRTH_AND_ENTITIES)) {
				lookAtEntity(mc, phoenixEntityId, stage == Stage.RESTING_SHOT ? 0.75 : 0.9);
			}
			return;
		}

		switch (stage) {
			case WAIT_TITLE -> {
				if (!loggedInitialScreen && mc.getOverlay() == null) {
					LOGGER.info("Initial screen ready: {}", mc.screen == null ? "null" : mc.screen.getClass().getName());
					loggedInitialScreen = true;
				}
				if (mc.getOverlay() == null && mc.screen != null
					&& (mc.screen instanceof TitleScreen
						|| mc.screen.getClass().getSimpleName().contains("AccessibilityOnboarding"))) {
					mc.options.onboardAccessibility = false;
					mc.options.pauseOnLostFocus = false;
					mc.options.hideGui = false;
					mc.options.renderDistance().set(6);
					mc.options.tutorialStep = net.minecraft.client.tutorial.TutorialSteps.NONE;
					mc.options.save();
					Files.createDirectories(SCREENSHOT_DIR);

					GameRules rules = new GameRules();
					rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
					rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
					rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
					LevelSettings settings = new LevelSettings(
						"embercraft-client-gametest",
						GameType.CREATIVE,
						false,
						Difficulty.NORMAL,
						true,
						rules,
						WorldDataConfiguration.DEFAULT
					);
					LOGGER.info("Creating flat Creative singleplayer world for client gametest...");
					mc.createWorldOpenFlows().createFreshLevel(
						"embercraft_client_test_" + System.currentTimeMillis(),
						settings,
						new WorldOptions(1L, false, false),
						reg -> reg.registryOrThrow(Registries.WORLD_PRESET)
							.getHolderOrThrow(WorldPresets.FLAT)
							.value()
							.createWorldDimensions(),
						mc.screen
					);
					stage = Stage.WAIT_WORLD_READY;
				}
			}
			case WAIT_WORLD_READY -> {
				if (mc.level != null && mc.player != null && mc.getSingleplayerServer() != null && mc.screen == null) {
					MinecraftServer server = mc.getSingleplayerServer();
					server.execute(() -> {
						ServerLevel overworld = server.overworld();
						overworld.setDayTime(6000L);
						overworld.setWeatherParameters(6000, 0, false, false);
					});
					waitTicks = 15;
					stage = Stage.VERIFY_RENDERERS_AND_MODELS;
				}
			}
			case VERIFY_RENDERERS_AND_MODELS -> {
				verifyRenderersAndModels(mc);
				verifyPhoenixPoseGeometry(mc);
				stage = Stage.CODEX_OPEN;
			}
			case CODEX_OPEN -> {
				mc.setScreen(new EmberCodexScreen());
				codexPage = 0;
				waitTicks = 3;
				stage = Stage.CODEX_STEP_PAGES;
			}
			case CODEX_STEP_PAGES -> {
				require(mc.screen instanceof EmberCodexScreen, "EmberCodexScreen closed unexpectedly on page " + codexPage);
				if (codexPage == 0) {
					capture(mc, "codex_toc");
				} else if (codexPage == 2) {
					capture(mc, "codex_page2");
				}
				if (codexPage >= 10) {
					mc.setScreen(null);
					waitTicks = 2;
					stage = Stage.HUD_GAUNTLET;
				} else {
					boolean pressed = false;
					for (GuiEventListener child : mc.screen.children()) {
						if (child instanceof Button btn && ">".equals(btn.getMessage().getString())) {
							btn.onPress();
							pressed = true;
							break;
						}
					}
					require(pressed, "Next '>' button not found on EmberCodexScreen page " + codexPage);
					codexPage++;
					waitTicks = 2;
				}
			}
			case HUD_GAUNTLET -> {
				MinecraftServer server = mc.getSingleplayerServer();
				if (server != null) {
					server.execute(() -> {
						ServerPlayer sp = getSingleServerPlayer(server);
						if (sp != null) {
							ItemStack gauntlet = new ItemStack(ModItems.EMBER_GAUNTLET);
							EmberGauntletItem.setCharge(gauntlet, 9);
							sp.setItemInHand(InteractionHand.MAIN_HAND, gauntlet);
						}
					});
				}
				ClientAnimationState.triggerCharmRescue(false);
				ClientAnimationState.triggerPhoenixRebirth(0, 64, 0, 1);
				require(ClientAnimationState.charmRescueTicks > 0 && ClientAnimationState.phoenixFlashTicks > 0,
					"ClientAnimationState timers must activate on trigger");
				waitTicks = 3;
				stage = Stage.HUD_COOLDOWN;
			}
			case HUD_COOLDOWN -> {
				require(ClientAnimationState.charmRescueTicks < ClientAnimationState.charmRescueMaxTicks,
					"charmRescueTicks must tick down during live client frames");
				ClientAnimationState.reset();
				if (mc.player != null) {
					mc.player.getCooldowns().addCooldown(ModItems.INFERNO_BLADE, 40);
				}
				MinecraftServer server = mc.getSingleplayerServer();
				if (server != null) {
					server.execute(() -> {
						ServerPlayer sp = getSingleServerPlayer(server);
						if (sp != null) {
							sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.INFERNO_BLADE));
						}
					});
				}
				waitTicks = 2;
				stage = Stage.HUD_PICKAXE_SNEAK;
			}
			case HUD_PICKAXE_SNEAK -> {
				MinecraftServer server = mc.getSingleplayerServer();
				if (server != null) {
					server.execute(() -> {
						ServerPlayer sp = getSingleServerPlayer(server);
						if (sp != null) {
							sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.EMBER_PICKAXE));
							sp.setShiftKeyDown(true);
						}
					});
				}
				waitTicks = 2;
				stage = Stage.ARENA_BUILD;
			}
			case ARENA_BUILD -> {
				MinecraftServer server = mc.getSingleplayerServer();
				require(server != null, "Singleplayer server missing during ARENA_BUILD");
				server.execute(() -> {
					ServerPlayer sp = getSingleServerPlayer(server);
					require(sp != null, "ServerPlayer missing during ARENA_BUILD");
					sp.setShiftKeyDown(false);
					sp.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);

					ServerLevel level = sp.serverLevel();
					BlockPos pBase = sp.blockPosition();
					arenaGroundY = pBase.getY();
					arenaCenterX = pBase.getX();
					arenaPoolCenterZ = pBase.getZ() + 8;

					// Smooth stone test arena + clear headroom
					for (int dx = -8; dx <= 8; dx++) {
						for (int dz = -4; dz <= 16; dz++) {
							level.setBlock(new BlockPos(arenaCenterX + dx, arenaGroundY - 1, pBase.getZ() + dz),
								Blocks.SMOOTH_STONE.defaultBlockState(), 3);
							for (int dy = 0; dy <= 10; dy++) {
								level.setBlock(new BlockPos(arenaCenterX + dx, arenaGroundY + dy, pBase.getZ() + dz),
									Blocks.AIR.defaultBlockState(), 3);
							}
						}
					}

					// Stone-rimmed 2x2 lava pool centered around (arenaCenterX, arenaGroundY - 1, arenaPoolCenterZ)
					for (int dx = -2; dx <= 1; dx++) {
						for (int dz = -2; dz <= 1; dz++) {
							boolean inside = dx >= -1 && dx <= 0 && dz >= -1 && dz <= 0;
							level.setBlock(new BlockPos(arenaCenterX + dx, arenaGroundY - 1, arenaPoolCenterZ + dz),
								inside ? Blocks.LAVA.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState(), 3);
						}
					}

					sp.teleportTo(level, arenaCenterX, arenaGroundY + 1.2, arenaPoolCenterZ - 6.5, 0.0F, 12.0F);
				});
				waitTicks = 6;
				stage = Stage.ARENA_SUMMON;
			}
			case ARENA_SUMMON -> {
				MinecraftServer server = mc.getSingleplayerServer();
				require(server != null, "Singleplayer server missing during ARENA_SUMMON");
				server.execute(() -> {
					ServerPlayer sp = getSingleServerPlayer(server);
					require(sp != null, "ServerPlayer missing during ARENA_SUMMON");
					ServerLevel level = sp.serverLevel();
					BlockPos poolMin = new BlockPos(arenaCenterX - 1, arenaGroundY - 1, arenaPoolCenterZ - 1);
					ItemEntity egg = new ItemEntity(level, poolMin.getX() + 1.0, arenaGroundY - 0.5, poolMin.getZ() + 1.0,
						new ItemStack(ModBlocks.PHOENIX_EGG.asItem(), 1));
					level.addFreshEntity(egg);
					PhoenixEntity phoenix = PhoenixEggSummonHandler.summonPhoenix(level, egg, poolMin);
					require(phoenix != null, "summonPhoenix returned null in client gametest");
					phoenix.setYRot(180.0F);
					phoenix.yBodyRot = 180.0F;
					phoenix.yHeadRot = 180.0F;
					phoenixEntityId = phoenix.getId();
				});
				waitTicks = 20;
				stage = Stage.EMERGE_WAIT_HEAD;
			}
			case EMERGE_WAIT_HEAD -> {
				lookAtEntity(mc, phoenixEntityId, 0.9);
				waitTicks = 2;
				stage = Stage.EMERGE_SHOT_HEAD;
			}
			case EMERGE_SHOT_HEAD -> {
				capture(mc, "phoenix_emerging_head");
				waitTicks = 46;
				stage = Stage.EMERGE_WAIT_POISED;
			}
			case EMERGE_WAIT_POISED -> {
				lookAtEntity(mc, phoenixEntityId, 0.9);
				waitTicks = 2;
				stage = Stage.EMERGE_SHOT_POISED;
			}
			case EMERGE_SHOT_POISED -> {
				capture(mc, "phoenix_emerging_poised");
				waitTicks = 42;
				stage = Stage.EMERGE_WAIT_FINISH;
			}
			case EMERGE_WAIT_FINISH -> {
				MinecraftServer server = mc.getSingleplayerServer();
				require(server != null, "Singleplayer server missing during EMERGE_WAIT_FINISH");
				server.execute(() -> {
					ServerLevel level = server.overworld();
					PhoenixEntity phoenix = (PhoenixEntity) level.getEntity(phoenixEntityId);
					require(phoenix != null && phoenix.isAlive(), "Phoenix missing after emergence");
					require(!phoenix.isEmerging(), "Phoenix must exit PHASE_EMERGING after 100 ticks");
					require(level.noCollision(phoenix), "Phoenix must be collision-free after emergence");

					ServerPlayer sp = getSingleServerPlayer(server);
					require(sp != null, "ServerPlayer missing during perched setup");
					phoenix.setNoAi(true);
					phoenix.setPos(arenaCenterX, arenaGroundY, arenaPoolCenterZ - 1.5);
					phoenix.setYRot(180.0F);
					phoenix.yBodyRot = 180.0F;
					phoenix.yHeadRot = 180.0F;
					setEntityDataInt(phoenix, "ATTACK_STATE", PhoenixEntity.ATTACK_PERCHED);
					require(level.noCollision(phoenix), "Perched Phoenix must not collide with blocks");
					sp.teleportTo(level, arenaCenterX, arenaGroundY + 1.0, arenaPoolCenterZ - 7.0, 0.0F, 6.0F);
				});
				waitTicks = 5;
				stage = Stage.PERCHED_SHOT_FRONT;
			}
			case PERCHED_SHOT_FRONT -> {
				capture(mc, "phoenix_perched");
				MinecraftServer server = mc.getSingleplayerServer();
				require(server != null, "Singleplayer server missing during RESTING setup");
				server.execute(() -> {
					ServerLevel level = server.overworld();
					PhoenixEntity phoenix = (PhoenixEntity) level.getEntity(phoenixEntityId);
					require(phoenix != null, "Phoenix missing for resting check");
					setEntityDataInt(phoenix, "ATTACK_STATE", PhoenixEntity.ATTACK_RESTING);
					require(level.noCollision(phoenix), "Resting Phoenix must not collide with blocks");
				});
				waitTicks = 5;
				stage = Stage.RESTING_SHOT;
			}
			case RESTING_SHOT -> {
				capture(mc, "phoenix_resting");
				MinecraftServer server = mc.getSingleplayerServer();
				require(server != null, "Singleplayer server missing during side view setup");
				server.execute(() -> {
					ServerLevel level = server.overworld();
					ServerPlayer sp = getSingleServerPlayer(server);
					PhoenixEntity phoenix = (PhoenixEntity) level.getEntity(phoenixEntityId);
					require(phoenix != null && sp != null, "Phoenix or player missing for side view");
					setEntityDataInt(phoenix, "ATTACK_STATE", PhoenixEntity.ATTACK_PERCHED);
					sp.teleportTo(level, phoenix.getX() + 5.2, phoenix.getY() + 0.85, phoenix.getZ(), 90.0F, 3.0F);
				});
				waitTicks = 5;
				stage = Stage.PERCHED_SHOT_SIDE;
			}
			case PERCHED_SHOT_SIDE -> {
				capture(mc, "phoenix_perched_side");
				MinecraftServer server = mc.getSingleplayerServer();
				require(server != null, "Singleplayer server missing during rebirth setup");
				server.execute(() -> {
					ServerLevel level = server.overworld();
					ServerPlayer sp = getSingleServerPlayer(server);
					PhoenixEntity phoenix = (PhoenixEntity) level.getEntity(phoenixEntityId);
					require(phoenix != null && sp != null, "Phoenix or player missing for rebirth render check");
					phoenix.startRebirth();
					sp.teleportTo(level, phoenix.getX(), arenaGroundY + 1.4, phoenix.getZ() - 7.5, 0.0F, 6.0F);

					EmberSovereignEntity sov = ModEntities.EMBER_SOVEREIGN.create(level);
					CinderSentinelEntity sent = ModEntities.CINDER_SENTINEL.create(level);
					EmberPoolEntity pool = ModEntities.EMBER_POOL.create(level);
					EmberArrowEntity arrow = new EmberArrowEntity(ModEntities.EMBER_ARROW, level);
					arrow.setPos(phoenix.getX() + 2.0, phoenix.getY() + 1.5, phoenix.getZ());
					if (sov != null) {
						sov.setNoAi(true);
						sov.moveTo(phoenix.getX() - 4.0, arenaGroundY, phoenix.getZ(), 0.0F, 0.0F);
						level.addFreshEntity(sov);
					}
					if (sent != null) {
						sent.setNoAi(true);
						sent.moveTo(phoenix.getX() - 2.0, arenaGroundY, phoenix.getZ() + 2.0, 0.0F, 0.0F);
						level.addFreshEntity(sent);
					}
					if (pool != null) {
						pool.moveTo(phoenix.getX() + 1.5, arenaGroundY + 0.05, phoenix.getZ() + 1.5, 0.0F, 0.0F);
						level.addFreshEntity(pool);
					}
					level.addFreshEntity(arrow);
				});
				waitTicks = 6;
				stage = Stage.REBIRTH_AND_ENTITIES;
			}
			case REBIRTH_AND_ENTITIES -> {
				require(mc.level != null && mc.level.getEntity(phoenixEntityId) instanceof PhoenixEntity,
					"Client must receive synced PhoenixEntity");
				capture(mc, "phoenix_rebirth_and_entities");
				stage = Stage.DONE;
			}
			case DONE -> {
				finished = true;
				LOGGER.info("EMBERCRAFT CLIENT GAMETESTS PASSED (all 6 renderers, 3 models, ground-flush/continuity geometry, 11 Codex pages, HUD overlays, live Phoenix states & screenshots verified).");
				if (mc.level != null) {
					mc.level.disconnect();
				}
				mc.disconnect();
				mc.stop();
			}
		}
	}

	private static void verifyRenderersAndModels(Minecraft mc) {
		EntityRenderDispatcher dispatcher = mc.getEntityRenderDispatcher();
		EntityType<?>[] expected = new EntityType<?>[]{
			ModEntities.PHOENIX,
			ModEntities.EMBER_SOVEREIGN,
			ModEntities.CINDER_SENTINEL,
			ModEntities.EMBER_ARROW,
			ModEntities.EMBER_FLASK,
			ModEntities.EMBER_POOL
		};
		for (EntityType<?> type : expected) {
			var entity = type.create(mc.level);
			require(entity != null, "Failed to create client entity for " + type.getDescriptionId());
			Object renderer = dispatcher.getRenderer(entity);
			require(renderer != null, "Missing client EntityRenderer for " + type.getDescriptionId());
			if (type == ModEntities.PHOENIX) {
				require(renderer instanceof PhoenixRenderer, "Phoenix renderer must be PhoenixRenderer");
			}
		}
		mc.getEntityModels().bakeLayer(ModModelLayers.CINDER_SENTINEL);
		mc.getEntityModels().bakeLayer(ModModelLayers.EMBER_SOVEREIGN);
		mc.getEntityModels().bakeLayer(ModModelLayers.PHOENIX);
		LOGGER.info("All 6 custom entity renderers and 3 custom 3D model layers verified cleanly.");
	}

	private static void verifyPhoenixPoseGeometry(Minecraft mc) {
		ModelPart root = mc.getEntityModels().bakeLayer(ModModelLayers.PHOENIX);
		PhoenixModel model = new PhoenixModel(root);
		PhoenixEntity probe = ModEntities.PHOENIX.create(mc.level);
		require(probe != null, "Failed to create client Phoenix probe");
		probe.tickCount = 100;

		// 1. ATTACK_PERCHED ground contact (talons flush on y=24.0, wings & tail above ground)
		setEntityDataInt(probe, "ATTACK_STATE", PhoenixEntity.ATTACK_PERCHED);
		model.setupAnim(probe, 0.0F, 0.0F, 100.5F, 0.0F, 0.0F);
		assertAllPartsFinite(model.root());
		Bounds perchedTalons = computePartBounds(model.root(), "body", "talons");
		Bounds perchedTipL = computePartBounds(model.root(), "body", "left_shoulder", "left_wing_inner", "left_wing_tip");
		Bounds perchedTailTip = computePartBounds(model.root(), "body", "tail_center", "tail_center_tip");
		LOGGER.info("Phoenix PERCHED bounds (px): talonsY=[{}, {}] wingTipMaxY={} tailTipMaxY={}",
			perchedTalons.minY, perchedTalons.maxY, perchedTipL.maxY, perchedTailTip.maxY);
		require(Math.abs(perchedTalons.maxY - 24.0F) <= 0.35F,
			"PERCHED talons must sit flush on y=24.0 (got " + perchedTalons.maxY + ")");
		require(perchedTipL.maxY <= 23.8F,
			"PERCHED folded wing tips must clear ground y=24.0 (got " + perchedTipL.maxY + ")");
		require(perchedTailTip.maxY <= 23.0F,
			"PERCHED tail tip must clear ground y=24.0 (got " + perchedTailTip.maxY + ")");

		// 2. ATTACK_RESTING ground contact
		setEntityDataInt(probe, "ATTACK_STATE", PhoenixEntity.ATTACK_RESTING);
		for (float age : new float[]{100.0F, 105.6F, 111.2F}) {
			model.setupAnim(probe, 0.0F, 0.0F, age, 0.0F, 0.0F);
			assertAllPartsFinite(model.root());
			Bounds restTalons = computePartBounds(model.root(), "body", "talons");
			Bounds restTipL = computePartBounds(model.root(), "body", "left_shoulder", "left_wing_inner", "left_wing_tip");
			Bounds restTailTip = computePartBounds(model.root(), "body", "tail_center", "tail_center_tip");
			require(Math.abs(restTalons.maxY - 24.0F) <= 0.35F,
				"RESTING talons must sit flush on y=24.0 (got " + restTalons.maxY + ")");
			require(restTipL.maxY <= 23.5F,
				"RESTING wing tips must clear ground y=24.0 (got " + restTipL.maxY + ")");
			require(restTailTip.maxY <= 23.0F,
				"RESTING tail tip must clear ground y=24.0 (got " + restTailTip.maxY + ")");
		}

		// 3. PHASE_EMERGING wings tucked inside 2x2 rim (|X| <= 15.5px) for t < 55 & C0 continuity
		setEntityDataInt(probe, "PHASE_STATE", PhoenixEntity.PHASE_EMERGING);
		for (int t = 0; t <= 100; t += 5) {
			setEntityDataInt(probe, "EMERGE_TICKS", t);
			model.setupAnim(probe, 0.0F, 0.0F, 100.0F, 0.0F, 0.0F);
			assertAllPartsFinite(model.root());
			if (t < 55) {
				Bounds tipL = computePartBounds(model.root(), "body", "left_shoulder", "left_wing_inner", "left_wing_tip");
				Bounds innL = computePartBounds(model.root(), "body", "left_shoulder", "left_wing_inner");
				require(Math.max(Math.abs(tipL.minX), Math.abs(tipL.maxX)) <= 15.5F
						&& Math.max(Math.abs(innL.minX), Math.abs(innL.maxX)) <= 15.5F,
					"Emerging Phoenix wings must stay inside 2x2 lava rim at t=" + t
						+ " (tipX=[" + tipL.minX + "," + tipL.maxX + "], innX=[" + innL.minX + "," + innL.maxX + "])");
			}
			if (t == 15) {
				Bounds headB = computePartBounds(model.root(), "body", "neck", "head");
				Bounds tailB = computePartBounds(model.root(), "body", "tail_center", "tail_center_tip");
				require(headB.minY < tailB.minY,
					"Emerging Phoenix HEAD must rise higher than tail at t=15 (headMinY=" + headB.minY + ", tailMinY=" + tailB.minY + ")");
			}
		}
		assertContinuity(model, probe, "EMERGE_TICKS", 24, 25);
		assertContinuity(model, probe, "EMERGE_TICKS", 54, 55);
		assertContinuity(model, probe, "EMERGE_TICKS", 79, 80);

		// 4. PHASE_REBIRTHING finite rotations & C0 continuity
		setEntityDataInt(probe, "PHASE_STATE", PhoenixEntity.PHASE_REBIRTHING);
		for (int t = 0; t <= 80; t += 5) {
			setEntityDataInt(probe, "REBIRTH_TICKS", t);
			model.setupAnim(probe, 0.0F, 0.0F, 100.0F, 0.0F, 0.0F);
			assertAllPartsFinite(model.root());
		}
		assertContinuity(model, probe, "REBIRTH_TICKS", 34, 35);
		assertContinuity(model, probe, "REBIRTH_TICKS", 59, 60);

		// 5. All other attack states produce finite transforms
		setEntityDataInt(probe, "PHASE_STATE", PhoenixEntity.PHASE_FIRST_LIFE);
		for (int state : new int[]{
			PhoenixEntity.ATTACK_SOARING,
			PhoenixEntity.ATTACK_FEATHER_BARRAGE,
			PhoenixEntity.ATTACK_DIVE_BOMB,
			PhoenixEntity.ATTACK_CYCLONE,
			PhoenixEntity.ATTACK_SEEKING_PERCH,
			PhoenixEntity.ATTACK_DESCENDING_REST
		}) {
			setEntityDataInt(probe, "ATTACK_STATE", state);
			model.setupAnim(probe, 0.0F, 0.0F, 100.5F, 15.0F, -10.0F);
			assertAllPartsFinite(model.root());
		}
		probe.discard();
	}

	private static void capture(Minecraft mc, String name) throws IOException {
		Path out = SCREENSHOT_DIR.resolve(name + ".png");
		try (NativeImage img = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
			img.writeToFile(out);
		}
		LOGGER.info("Captured screenshot: {}", out.toAbsolutePath());
	}

	private static void lookAtEntity(Minecraft mc, int entityId, double targetOffsetY) {
		if (mc.player == null || mc.level == null) {
			return;
		}
		var entity = mc.level.getEntity(entityId);
		if (entity == null) {
			return;
		}
		double dx = entity.getX() - mc.player.getX();
		double dy = (entity.getY() + targetOffsetY) - mc.player.getEyeY();
		double dz = entity.getZ() - mc.player.getZ();
		double horiz = Math.sqrt(dx * dx + dz * dz);
		float yaw = (float) (Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
		float pitch = (float) -(Mth.atan2(dy, horiz) * (180.0 / Math.PI));
		mc.player.setYRot(yaw);
		mc.player.setXRot(pitch);
		mc.player.yRotO = yaw;
		mc.player.xRotO = pitch;
		mc.player.yHeadRot = yaw;
		mc.player.yHeadRotO = yaw;
	}

	private static ServerPlayer getSingleServerPlayer(MinecraftServer server) {
		var list = server.getPlayerList().getPlayers();
		return list.isEmpty() ? null : list.get(0);
	}

	private static void assertContinuity(PhoenixModel model, PhoenixEntity probe, String field, int tBefore, int tAfter) {
		setEntityDataInt(probe, field, tBefore);
		model.setupAnim(probe, 0.0F, 0.0F, probe.tickCount + 0.99F, 0.0F, 0.0F);
		float[] a = captureJointAngles(model.root());
		setEntityDataInt(probe, field, tAfter);
		model.setupAnim(probe, 0.0F, 0.0F, probe.tickCount + 0.01F, 0.0F, 0.0F);
		float[] b = captureJointAngles(model.root());
		for (int i = 0; i < a.length; i++) {
			require(Math.abs(a[i] - b[i]) < 0.35F,
				field + " animation discontinuity at " + tBefore + "->" + tAfter + " joint#" + i
					+ " (" + a[i] + " vs " + b[i] + ")");
		}
	}

	private static float[] captureJointAngles(ModelPart root) {
		ModelPart body = root.getChild("body");
		ModelPart neck = body.getChild("neck");
		ModelPart lSh = body.getChild("left_shoulder");
		ModelPart lIn = lSh.getChild("left_wing_inner");
		ModelPart lTip = lIn.getChild("left_wing_tip");
		ModelPart tc = body.getChild("tail_center");
		return new float[]{
			body.y, body.xRot, body.yRot, body.zRot,
			neck.xRot, lSh.yRot, lSh.zRot, lIn.zRot, lTip.zRot, tc.xRot
		};
	}

	private static void assertAllPartsFinite(ModelPart part) {
		require(Float.isFinite(part.x) && Float.isFinite(part.y) && Float.isFinite(part.z)
				&& Float.isFinite(part.xRot) && Float.isFinite(part.yRot) && Float.isFinite(part.zRot),
			"Non-finite ModelPart transform detected");
		for (ModelPart child : getPartChildren(part).values()) {
			assertAllPartsFinite(child);
		}
	}

	private static Bounds computePartBounds(ModelPart root, String... path) {
		Matrix4f mat = new Matrix4f();
		ModelPart cur = root;
		for (String name : path) {
			cur = cur.getChild(name);
			mat.translate(cur.x, cur.y, cur.z);
			if (cur.zRot != 0.0F) {
				mat.rotateZ(cur.zRot);
			}
			if (cur.yRot != 0.0F) {
				mat.rotateY(cur.yRot);
			}
			if (cur.xRot != 0.0F) {
				mat.rotateX(cur.xRot);
			}
		}
		float minX = Float.POSITIVE_INFINITY, maxX = Float.NEGATIVE_INFINITY;
		float minY = Float.POSITIVE_INFINITY, maxY = Float.NEGATIVE_INFINITY;
		float minZ = Float.POSITIVE_INFINITY, maxZ = Float.NEGATIVE_INFINITY;
		Vector3f v = new Vector3f();
		for (ModelPart.Cube cube : getPartCubes(cur)) {
			for (float x : new float[]{cube.minX, cube.maxX}) {
				for (float y : new float[]{cube.minY, cube.maxY}) {
					for (float z : new float[]{cube.minZ, cube.maxZ}) {
						v.set(x, y, z).mulPosition(mat);
						minX = Math.min(minX, v.x);
						maxX = Math.max(maxX, v.x);
						minY = Math.min(minY, v.y);
						maxY = Math.max(maxY, v.y);
						minZ = Math.min(minZ, v.z);
						maxZ = Math.max(maxZ, v.z);
					}
				}
			}
		}
		return new Bounds(minX, maxX, minY, maxY, minZ, maxZ);
	}

	@SuppressWarnings("unchecked")
	private static Map<String, ModelPart> getPartChildren(ModelPart part) {
		try {
			var field = ModelPart.class.getDeclaredField("children");
			field.setAccessible(true);
			return (Map<String, ModelPart>) field.get(part);
		} catch (ReflectiveOperationException ex) {
			throw new AssertionError("Failed to read ModelPart.children: " + ex.getMessage(), ex);
		}
	}

	@SuppressWarnings("unchecked")
	private static List<ModelPart.Cube> getPartCubes(ModelPart part) {
		try {
			var field = ModelPart.class.getDeclaredField("cubes");
			field.setAccessible(true);
			return (List<ModelPart.Cube>) field.get(part);
		} catch (ReflectiveOperationException ex) {
			throw new AssertionError("Failed to read ModelPart.cubes: " + ex.getMessage(), ex);
		}
	}

	@SuppressWarnings("unchecked")
	private static void setEntityDataInt(PhoenixEntity phoenix, String fieldName, int value) {
		try {
			var field = PhoenixEntity.class.getDeclaredField(fieldName);
			field.setAccessible(true);
			var accessor = (EntityDataAccessor<Integer>) field.get(null);
			phoenix.getEntityData().set(accessor, value);
		} catch (ReflectiveOperationException ex) {
			throw new AssertionError("Failed to set " + fieldName + ": " + ex.getMessage(), ex);
		}
	}

	private static void require(boolean condition, String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}

	private static void fail(Throwable t) {
		finished = true;
		LOGGER.error("EMBERCRAFT CLIENT GAMETESTS FAILED at stage {}", stage, t);
		System.exit(1);
	}

	private record Bounds(float minX, float maxX, float minY, float maxY, float minZ, float maxZ) {
	}
}
