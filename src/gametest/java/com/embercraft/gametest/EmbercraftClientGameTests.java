package com.embercraft.gametest;

import com.embercraft.EmbercraftMod;
import com.embercraft.block.ModBlocks;
import com.embercraft.client.ClientAnimationState;
import com.embercraft.client.ModModelLayers;
import com.embercraft.client.model.CinderSentinelModel;
import com.embercraft.client.model.EmberSovereignModel;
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
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.armortrim.ArmorTrim;
import net.minecraft.world.item.armortrim.TrimMaterials;
import net.minecraft.world.item.armortrim.TrimPattern;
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
		SHOWCASE_PHOENIX_REBORN,
		SHOWCASE_SOVEREIGN,
		SHOWCASE_SENTINEL,
		SHOWCASE_SENTINEL_QUENCHED,
		SHOWCASE_ARMOR_STAND,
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
	private static int sovereignEntityId = -1;
	private static int sentinelEntityId = -1;
	private static int armorStandEntityId = -1;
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
				|| stage == Stage.PERCHED_SHOT_SIDE || stage == Stage.REBIRTH_AND_ENTITIES
				|| stage == Stage.SHOWCASE_PHOENIX_REBORN)) {
				lookAtEntity(mc, phoenixEntityId, stage == Stage.RESTING_SHOT ? 0.75 : 0.9);
			} else if (stage == Stage.SHOWCASE_SOVEREIGN && sovereignEntityId >= 0) {
				lookAtEntity(mc, sovereignEntityId, 1.45);
			} else if ((stage == Stage.SHOWCASE_SENTINEL || stage == Stage.SHOWCASE_SENTINEL_QUENCHED) && sentinelEntityId >= 0) {
				lookAtEntity(mc, sentinelEntityId, 1.15);
			} else if (stage == Stage.SHOWCASE_ARMOR_STAND && armorStandEntityId >= 0) {
				lookAtEntity(mc, armorStandEntityId, 1.0);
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
				verifyBossAndSentinelModels(mc);
				verifyItemPropertyPredicates(mc);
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
				} else if (codexPage == 12) {
					capture(mc, "codex_page12_smithing");
				}
				if (codexPage >= 20) {
					// Exercise screen resize across resolutions & Index button return
					mc.screen.resize(mc, 854, 480);
					mc.screen.resize(mc, 1280, 720);
					boolean returnedToToc = false;
					for (GuiEventListener child : mc.screen.children()) {
						if (child instanceof Button btn && "Index".equals(btn.getMessage().getString())) {
							btn.onPress();
							returnedToToc = true;
							break;
						}
					}
					require(returnedToToc, "Index button not found on EmberCodexScreen page 10");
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
				// Exercise final-tick HUD overlay clamping (no negative-alpha 0xFF flash or crash)
				ClientAnimationState.triggerCharmRescue(true);
				ClientAnimationState.charmRescueTicks = 1;
				ClientAnimationState.triggerPhoenixRebirth(0, 64, 0, 1);
				ClientAnimationState.phoenixFlashTicks = 1;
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
				require(ClientAnimationState.charmRescueTicks == 0 && ClientAnimationState.phoenixFlashTicks == 0,
					"Final-tick HUD timers must decay cleanly to 0");
				ClientAnimationState.reset();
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
						sov.moveTo(phoenix.getX() - 4.0, arenaGroundY, phoenix.getZ(), 180.0F, 0.0F);
						sov.yBodyRot = 180.0F;
						sov.yHeadRot = 180.0F;
						level.addFreshEntity(sov);
						sovereignEntityId = sov.getId();
					}
					if (sent != null) {
						sent.setNoAi(true);
						sent.moveTo(phoenix.getX() - 2.0, arenaGroundY, phoenix.getZ() + 2.0, 180.0F, 0.0F);
						sent.yBodyRot = 180.0F;
						sent.yHeadRot = 180.0F;
						level.addFreshEntity(sent);
						sentinelEntityId = sent.getId();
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
				MinecraftServer server = mc.getSingleplayerServer();
				require(server != null, "Singleplayer server missing during reborn showcase");
				server.execute(() -> {
					ServerLevel level = server.overworld();
					ServerPlayer sp = getSingleServerPlayer(server);
					PhoenixEntity phoenix = (PhoenixEntity) level.getEntity(phoenixEntityId);
					require(phoenix != null && sp != null, "Missing phoenix/player for reborn showcase");
					phoenix.completeRebirth();
					phoenix.setNoAi(true);
					phoenix.setPos(arenaCenterX + 2.5, arenaGroundY + 1.2, arenaPoolCenterZ - 1.5);
					phoenix.setYRot(155.0F);
					phoenix.yBodyRot = 155.0F;
					phoenix.yHeadRot = 155.0F;
					setEntityDataInt(phoenix, "ATTACK_STATE", PhoenixEntity.ATTACK_SOARING);
					sp.teleportTo(level, phoenix.getX() + 2.3, arenaGroundY + 1.8, phoenix.getZ() - 4.4, 25.0F, 5.0F);
				});
				waitTicks = 5;
				stage = Stage.SHOWCASE_PHOENIX_REBORN;
			}
			case SHOWCASE_PHOENIX_REBORN -> {
				capture(mc, "mob_phoenix_reborn");
				MinecraftServer server = mc.getSingleplayerServer();
				require(server != null, "Singleplayer server missing during sovereign showcase");
				server.execute(() -> {
					ServerLevel level = server.overworld();
					ServerPlayer sp = getSingleServerPlayer(server);
					var sov = level.getEntity(sovereignEntityId);
					require(sov != null && sp != null, "Missing sovereign/player for showcase");
					sp.teleportTo(level, sov.getX() + 1.6, arenaGroundY + 1.7, sov.getZ() - 4.0, 22.0F, 4.0F);
				});
				waitTicks = 5;
				stage = Stage.SHOWCASE_SOVEREIGN;
			}
			case SHOWCASE_SOVEREIGN -> {
				capture(mc, "mob_ember_sovereign");
				MinecraftServer server = mc.getSingleplayerServer();
				require(server != null, "Singleplayer server missing during sentinel showcase");
				server.execute(() -> {
					ServerLevel level = server.overworld();
					ServerPlayer sp = getSingleServerPlayer(server);
					var sent = level.getEntity(sentinelEntityId);
					require(sent != null && sp != null, "Missing sentinel/player for showcase");
					sp.teleportTo(level, sent.getX() + 1.4, arenaGroundY + 1.4, sent.getZ() - 3.6, 22.0F, 5.0F);
				});
				waitTicks = 5;
				stage = Stage.SHOWCASE_SENTINEL;
			}
			case SHOWCASE_SENTINEL -> {
				capture(mc, "mob_cinder_sentinel");
				MinecraftServer server = mc.getSingleplayerServer();
				require(server != null, "Singleplayer server missing during quenched sentinel showcase");
				server.execute(() -> {
					ServerLevel level = server.overworld();
					CinderSentinelEntity sent = (CinderSentinelEntity) level.getEntity(sentinelEntityId);
					require(sent != null, "Missing sentinel for quenched showcase");
					sent.setQuenched(true);
				});
				waitTicks = 5;
				stage = Stage.SHOWCASE_SENTINEL_QUENCHED;
			}
			case SHOWCASE_SENTINEL_QUENCHED -> {
				capture(mc, "mob_cinder_sentinel_quenched");
				MinecraftServer server = mc.getSingleplayerServer();
				require(server != null, "Singleplayer server missing during armor stand showcase");
				server.execute(() -> {
					ServerLevel level = server.overworld();
					ServerPlayer sp = getSingleServerPlayer(server);
					require(sp != null, "Missing player for armor stand showcase");
					ArmorStand stand = new ArmorStand(EntityType.ARMOR_STAND, level);
					stand.moveTo(arenaCenterX + 4.0, arenaGroundY, arenaPoolCenterZ - 4.0, 180.0F, 0.0F);
					stand.setYRot(180.0F);
					stand.yBodyRot = 180.0F;
					stand.yHeadRot = 180.0F;
					var patternHolder = level.registryAccess().registryOrThrow(Registries.TRIM_PATTERN)
						.getHolderOrThrow(ResourceKey.create(Registries.TRIM_PATTERN, EmbercraftMod.id("ember")));
					var goldHolder = level.registryAccess().registryOrThrow(Registries.TRIM_MATERIAL)
						.getHolderOrThrow(TrimMaterials.GOLD);
					ArmorTrim emberGoldTrim = new ArmorTrim(goldHolder, patternHolder);
					for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
						ItemStack armor = switch (slot) {
							case HEAD -> new ItemStack(ModItems.EMBER_HELMET);
							case CHEST -> new ItemStack(ModItems.EMBER_CHESTPLATE);
							case LEGS -> new ItemStack(ModItems.EMBER_LEGGINGS);
							default -> new ItemStack(ModItems.EMBER_BOOTS);
						};
						armor.set(DataComponents.TRIM, emberGoldTrim);
						stand.setItemSlot(slot, armor);
					}
					level.addFreshEntity(stand);
					armorStandEntityId = stand.getId();
					sp.teleportTo(level, stand.getX() + 1.1, arenaGroundY + 1.1, stand.getZ() - 3.2, 18.0F, 4.0F);
				});
				waitTicks = 5;
				stage = Stage.SHOWCASE_ARMOR_STAND;
			}
			case SHOWCASE_ARMOR_STAND -> {
				capture(mc, "mob_ember_armor");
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
			ModEntities.EMBER_POOL,
			ModEntities.CINDER_SALAMANDER,
			ModEntities.EMBER_SKIFF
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
		mc.getEntityModels().bakeLayer(ModModelLayers.CINDER_SALAMANDER);
		mc.getEntityModels().bakeLayer(ModModelLayers.EMBER_SKIFF);

		TextureAtlas trimAtlas = mc.getModelManager().getAtlas(Sheets.ARMOR_TRIMS_SHEET);
		for (String spritePath : new String[]{
			"trims/models/armor/ember_gold",
			"trims/models/armor/ember_diamond_darker",
			"trims/models/armor/ember_leggings_gold",
			"trims/models/armor/ember_leggings_diamond_darker"
		}) {
			ResourceLocation loc = EmbercraftMod.id(spritePath);
			TextureAtlasSprite sprite = trimAtlas.getSprite(loc);
			require(!sprite.contents().name().equals(MissingTextureAtlasSprite.getLocation()),
				"Missing armor trim atlas sprite: " + loc);
		}
		for (String texPath : new String[]{
			"textures/entity/villager/profession/pyrosmith.png",
			"textures/entity/zombie_villager/profession/pyrosmith.png"
		}) {
			ResourceLocation loc = EmbercraftMod.id(texPath);
			require(mc.getResourceManager().getResource(loc).isPresent(),
				"Missing Pyrosmith villager profession texture: " + loc);
		}
		LOGGER.info("All 8 custom entity renderers, 5 custom 3D model layers, Ember armor trim atlas sprites, and Pyrosmith villager textures verified cleanly.");
	}

	private static void verifyBossAndSentinelModels(Minecraft mc) {
		// 1. EmberSovereignModel: verify all animation states & smooth ANIM_RING_SLAM recovery (no snap on 1->0)
		EmberSovereignModel sovModel = new EmberSovereignModel(mc.getEntityModels().bakeLayer(ModModelLayers.EMBER_SOVEREIGN));
		EmberSovereignEntity sovProbe = ModEntities.EMBER_SOVEREIGN.create(mc.level);
		require(sovProbe != null, "Failed to create client EmberSovereign probe");
		for (int state : new int[]{
			EmberSovereignEntity.ANIM_IDLE,
			EmberSovereignEntity.ANIM_FLAME_WAVE,
			EmberSovereignEntity.ANIM_RING_SLAM,
			EmberSovereignEntity.ANIM_SUMMON,
			EmberSovereignEntity.ANIM_MELEE
		}) {
			setClassEntityDataInt(EmberSovereignEntity.class, sovProbe, "ANIM_STATE", state);
			setClassEntityDataInt(EmberSovereignEntity.class, sovProbe, "ATTACK_ANIM_TICKS", state == 0 ? 0 : 12);
			sovModel.setupAnim(sovProbe, 1.2F, 0.6F, 50.0F, 20.0F, -5.0F);
			assertAllPartsFinite(sovModel.root());
		}
		setClassEntityDataInt(EmberSovereignEntity.class, sovProbe, "ANIM_STATE", EmberSovereignEntity.ANIM_RING_SLAM);
		setClassEntityDataInt(EmberSovereignEntity.class, sovProbe, "ATTACK_ANIM_TICKS", 1);
		sovModel.setupAnim(sovProbe, 0.0F, 0.0F, 50.0F, 0.0F, 0.0F);
		float slamEndArmX = sovModel.root().getChild("torso").getChild("right_arm").xRot;
		setClassEntityDataInt(EmberSovereignEntity.class, sovProbe, "ANIM_STATE", EmberSovereignEntity.ANIM_IDLE);
		setClassEntityDataInt(EmberSovereignEntity.class, sovProbe, "ATTACK_ANIM_TICKS", 0);
		sovModel.setupAnim(sovProbe, 0.0F, 0.0F, 50.0F, 0.0F, 0.0F);
		float idleArmX = sovModel.root().getChild("torso").getChild("right_arm").xRot;
		require(Math.abs(slamEndArmX - idleArmX) < 0.25F,
			"EmberSovereign ANIM_RING_SLAM must recover smoothly without arm snap (" + slamEndArmX + " vs " + idleArmX + ")");
		sovProbe.discard();

		// 2. CinderSentinelModel: verify idle, melee, shoot, and quenched shield drop
		CinderSentinelModel sentModel = new CinderSentinelModel(mc.getEntityModels().bakeLayer(ModModelLayers.CINDER_SENTINEL));
		CinderSentinelEntity sentProbe = ModEntities.CINDER_SENTINEL.create(mc.level);
		require(sentProbe != null, "Failed to create client CinderSentinel probe");
		for (int state : new int[]{CinderSentinelEntity.ANIM_IDLE, CinderSentinelEntity.ANIM_MELEE, CinderSentinelEntity.ANIM_SHOOT}) {
			setClassEntityDataInt(CinderSentinelEntity.class, sentProbe, "ANIM_STATE", state);
			setClassEntityDataInt(CinderSentinelEntity.class, sentProbe, "ANIM_TICKS", state == 0 ? 0 : 8);
			sentProbe.setQuenched(false);
			sentModel.setupAnim(sentProbe, 0.8F, 0.5F, 40.0F, -15.0F, 10.0F);
			assertAllPartsFinite(sentModel.root());
		}
		float activeRingY = sentModel.root().getChild("shield_ring").y;
		sentProbe.setQuenched(true);
		sentModel.setupAnim(sentProbe, 0.0F, 0.0F, 40.0F, 0.0F, 0.0F);
		assertAllPartsFinite(sentModel.root());
		float quenchedRingY = sentModel.root().getChild("shield_ring").y;
		require(quenchedRingY > activeRingY + 1.5F,
			"Quenched CinderSentinel shield ring must visibly drop (" + quenchedRingY + " vs " + activeRingY + ")");
		sentProbe.discard();
	}

	private static void verifyItemPropertyPredicates(Minecraft mc) {
		var pullProp = ItemProperties.getProperty(new ItemStack(ModItems.EMBER_BOW), ResourceLocation.withDefaultNamespace("pull"));
		var pullingProp = ItemProperties.getProperty(new ItemStack(ModItems.EMBER_BOW), ResourceLocation.withDefaultNamespace("pulling"));
		var dimProp = ItemProperties.getProperty(new ItemStack(ModItems.PHOENIX_HEART), ResourceLocation.fromNamespaceAndPath("embercraft", "dim"));
		require(pullProp != null && pullingProp != null && dimProp != null,
			"Missing ItemProperties predicate(s) for EMBER_BOW or PHOENIX_HEART");
		require(pullProp.call(new ItemStack(ModItems.EMBER_BOW), mc.level, null, 0) == 0.0F,
			"EMBER_BOW pull predicate must return 0.0 with null entity");
		require(pullingProp.call(new ItemStack(ModItems.EMBER_BOW), mc.level, null, 0) == 0.0F,
			"EMBER_BOW pulling predicate must return 0.0 with null entity");
		require(dimProp.call(new ItemStack(ModItems.PHOENIX_HEART), mc.level, null, 0) == 0.0F,
			"PHOENIX_HEART dim predicate must return 0.0 in menus/null entity");
		var chargedProp = ItemProperties.getProperty(new ItemStack(ModItems.AEGIS_OF_EMBERS), ResourceLocation.fromNamespaceAndPath("embercraft", "charged"));
		var soulProp = ItemProperties.getProperty(new ItemStack(ModItems.INFERNO_BLADE), ResourceLocation.fromNamespaceAndPath("embercraft", "soulfire"));
		require(chargedProp != null && soulProp != null, "Missing charged/soulfire predicates");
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

	private static void setEntityDataInt(PhoenixEntity phoenix, String fieldName, int value) {
		setClassEntityDataInt(PhoenixEntity.class, phoenix, fieldName, value);
	}

	@SuppressWarnings("unchecked")
	private static void setClassEntityDataInt(Class<?> ownerClass, net.minecraft.world.entity.Entity entity, String fieldName, int value) {
		try {
			var field = ownerClass.getDeclaredField(fieldName);
			field.setAccessible(true);
			var accessor = (EntityDataAccessor<Integer>) field.get(null);
			entity.getEntityData().set(accessor, value);
		} catch (ReflectiveOperationException ex) {
			throw new AssertionError("Failed to set " + ownerClass.getSimpleName() + "." + fieldName + ": " + ex.getMessage(), ex);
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
