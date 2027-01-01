package com.embercraft;

import com.embercraft.advancement.ModCriteria;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.io.IOException;
import javax.imageio.ImageIO;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class ModAssetsAndDataTest {
	private static final Path RESOURCES = Path.of("src/main/resources");
	private static final Path ASSETS = RESOURCES.resolve("assets/embercraft");
	private static final Path DATA = RESOURCES.resolve("data/embercraft");

	private static final List<String> BLOCK_IDS = List.of(
		"ember_ore",
		"deepslate_ember_ore",
		"blazing_block",
		"ember_brazier",
		"phoenix_egg",
		"sanctum_bricks",
		"chiseled_sanctum_bricks",
		"magma_vent",
		"ember_crucible",
		"scorched_farmland",
		"ashberry_bush",
		"blazebloom",
		"ashen_glass",
		"ember_lantern",
		"hearthstone_anchor"
	);

	private static final List<String> ITEM_IDS = List.of(
		"ember_codex",
		"ember_crystal",
		"blazing_ingot",
		"ember_core",
		"undying_ember_heart",
		"phoenix_heart",
		"inferno_blade",
		"ember_pickaxe",
		"cinder_hammer",
		"ember_bow",
		"ember_staff",
		"ember_gauntlet",
		"cinder_apple",
		"ember_flask",
		"flame_charm",
		"eternal_flame_charm",
		"ember_helmet",
		"ember_chestplate",
		"ember_leggings",
		"ember_boots",
		"cinder_sentinel_spawn_egg",
		"ember_sovereign_spawn_egg",
		"phoenix_spawn_egg",
		"ember_armor_trim_smithing_template",
		"phoenix_feather",
		"phoenix_mantle",
		"cinder_salamander_spawn_egg",
		"aegis_of_embers",
		"soul_ember",
		"ashberry",
		"blazebloom_pollen",
		"ember_seal",
		"ember_skiff",
		"chest_ember_skiff"
	);

	private static final List<String> ENTITY_LOOT_IDS = List.of(
		"cinder_sentinel",
		"ember_sovereign",
		"phoenix",
		"cinder_salamander"
	);

	private static final List<String> ENCHANTMENT_IDS = List.of(
		"cinder_burst",
		"heat_siphon",
		"molten_vein"
	);

	private static final List<String> ADVANCEMENT_IDS = List.of(
		"root",
		"blazing_ingot",
		"ember_armor",
		"hot_mining",
		"solar_flare",
		"charm_rescue",
		"slay_sovereign",
		"find_phoenix_egg",
		"phoenix_rebirth",
		"slay_phoenix",
		"ashen_sanctum",
		"phoenix_mantle",
		"tame_salamander",
		"perfect_parry",
		"ember_crucible",
		"soulfire_infusion",
		"volcanic_harvest",
		"hearthstone_travel",
		"ember_skiff"
	);

	@Test
	void allJsonFilesParseCleanly() throws IOException {
		try (Stream<Path> paths = Files.walk(RESOURCES)) {
			List<Path> jsonFiles = paths.filter(p -> p.toString().endsWith(".json") || p.toString().endsWith(".mcmeta")).toList();
			assertFalse(jsonFiles.isEmpty(), "Expected resource JSON/mcmeta files");

			for (Path jsonFile : jsonFiles) {
				String content = Files.readString(jsonFile);
				assertDoesNotThrow(() -> JsonParser.parseString(content), "Invalid JSON in " + jsonFile);
			}
		}
	}

	@Test
	void everyBlockAndItemTextureIsStrictly16x16PerFrame() throws IOException {
		for (String sub : List.of("textures/block", "textures/item")) {
			Path dir = ASSETS.resolve(sub);
			try (Stream<Path> paths = Files.walk(dir)) {
				List<Path> pngs = paths.filter(p -> p.toString().endsWith(".png")).toList();
				assertFalse(pngs.isEmpty(), "Expected PNG files in " + dir);
				for (Path png : pngs) {
					int[] dims = readPngDimensions(png);
					assertEquals(16, dims[0], "Texture width must be 16px: " + png + " (was " + dims[0] + ")");
					boolean hasMcmeta = Files.exists(Path.of(png.toString() + ".mcmeta"));
					if (hasMcmeta) {
						assertTrue(dims[1] >= 16 && dims[1] % 16 == 0,
							"Animated texture height must be multiple of 16px: " + png + " (was " + dims[1] + ")");
					} else {
						assertEquals(16, dims[1], "Static texture height must be 16px: " + png + " (was " + dims[1] + ")");
					}
				}
			}
		}
	}

	@Test
	void customSynthesizedSoundsAreValidOggVorbisWithSubtitles() throws IOException {
		Path soundsJsonPath = ASSETS.resolve("sounds.json");
		assertTrue(Files.exists(soundsJsonPath), "Missing sounds.json");
		JsonObject sounds = JsonParser.parseString(Files.readString(soundsJsonPath)).getAsJsonObject();
		assertEquals(40, sounds.size(), "Expected 40 custom synthesized sound events");

		JsonObject en = JsonParser.parseString(Files.readString(ASSETS.resolve("lang/en_us.json"))).getAsJsonObject();
		JsonObject tr = JsonParser.parseString(Files.readString(ASSETS.resolve("lang/tr_tr.json"))).getAsJsonObject();

		for (Map.Entry<String, JsonElement> entry : sounds.entrySet()) {
			JsonObject obj = entry.getValue().getAsJsonObject();
			String subtitle = obj.get("subtitle").getAsString();
			assertTrue(en.has(subtitle), "Missing EN subtitle for " + subtitle);
			assertTrue(tr.has(subtitle), "Missing TR subtitle for " + subtitle);

			for (JsonElement sEl : obj.getAsJsonArray("sounds")) {
				String ref = sEl.getAsString();
				assertTrue(ref.startsWith("embercraft:"), "Sound must belong to embercraft namespace: " + ref);
				String rel = ref.substring("embercraft:".length());
				Path ogg = ASSETS.resolve("sounds/" + rel + ".ogg");
				assertTrue(Files.exists(ogg), "Missing Ogg Vorbis file: " + ogg);
				byte[] bytes = Files.readAllBytes(ogg);
				assertTrue(bytes.length > 1024, "Ogg file suspiciously small: " + ogg);
				String header = new String(bytes, 0, 4, StandardCharsets.ISO_8859_1);
				assertEquals("OggS", header, "Invalid Ogg container header: " + ogg);
				String prefix = new String(bytes, 0, Math.min(bytes.length, 64), StandardCharsets.ISO_8859_1);
				assertTrue(prefix.contains("\u0001vorbis"), "Ogg file must be Vorbis encoded: " + ogg);
			}
		}
	}

	@Test
	void mainSourceSetContainsZeroClientImportsForDedicatedServerSafety() throws IOException {
		Path mainSrc = Path.of("src/main/java");
		try (Stream<Path> paths = Files.walk(mainSrc)) {
			List<Path> javaFiles = paths.filter(p -> p.toString().endsWith(".java")).toList();
			assertFalse(javaFiles.isEmpty());
			for (Path file : javaFiles) {
				String text = Files.readString(file);
				assertFalse(text.contains("net.minecraft.client."), "Dedicated-server unsafe client import in " + file);
				assertFalse(text.contains("com.embercraft.client."), "Dedicated-server unsafe client class ref in " + file);
				assertFalse(text.contains("EnvType.CLIENT"), "Dedicated-server unsafe EnvType.CLIENT in " + file);
				assertFalse(text.contains("Minecraft.getInstance"), "Dedicated-server unsafe Minecraft.getInstance in " + file);
			}
		}
	}

	@Test
	void everyBlockHasBlockstateModelsTexturesAndLootTable() throws IOException {
		for (String blockId : BLOCK_IDS) {
			Path blockstatePath = ASSETS.resolve("blockstates/" + blockId + ".json");
			assertTrue(Files.exists(blockstatePath), "Missing blockstate for " + blockId);

			JsonObject blockstate = JsonParser.parseString(Files.readString(blockstatePath)).getAsJsonObject();
			JsonObject variants = blockstate.getAsJsonObject("variants");
			assertNotNull(variants, "Missing variants in " + blockstatePath);

			for (Map.Entry<String, JsonElement> entry : variants.entrySet()) {
				String modelRef = entry.getValue().getAsJsonObject().get("model").getAsString();
				assertModelAndTexturesExist(modelRef);
			}

			if (!blockId.equals("ashberry_bush")) {
				Path itemModelPath = ASSETS.resolve("models/item/" + blockId + ".json");
				assertTrue(Files.exists(itemModelPath), "Missing item model for block " + blockId);
			}

			Path lootTablePath = DATA.resolve("loot_table/blocks/" + blockId + ".json");
			assertTrue(Files.exists(lootTablePath), "Missing loot table for block " + blockId);
		}
	}

	@Test
	void everyItemHasModelAndTexture() throws IOException {
		for (String itemId : ITEM_IDS) {
			assertModelAndTexturesExist("embercraft:item/" + itemId);
		}
	}

	@Test
	void entityLootEnchantmentsAdvancementsRecipeUnlocksAndExtraTexturesExist() throws IOException {
		for (String entityId : ENTITY_LOOT_IDS) {
			assertTrue(Files.exists(DATA.resolve("loot_table/entities/" + entityId + ".json")),
				"Missing entity loot table for " + entityId);
		}
		for (String enchId : ENCHANTMENT_IDS) {
			assertTrue(Files.exists(DATA.resolve("enchantment/" + enchId + ".json")),
				"Missing enchantment JSON for " + enchId);
		}
		for (String advId : ADVANCEMENT_IDS) {
			assertTrue(Files.exists(DATA.resolve("advancement/" + advId + ".json")),
				"Missing advancement JSON for " + advId);
		}
		assertTrue(Files.exists(DATA.resolve("recipe/ember_codex.json")), "Missing ember_codex recipe");
		assertTrue(Files.exists(DATA.resolve("advancement/recipes/from_ember_crystal.json")));
		assertTrue(Files.exists(DATA.resolve("advancement/recipes/from_blazing_ingot.json")));
		assertTrue(Files.exists(DATA.resolve("advancement/recipes/from_undying_heart.json")));

		List<String> extraPngs = List.of(
			"textures/models/armor/ember_layer_1.png",
			"textures/models/armor/ember_layer_2.png",
			"textures/entity/cinder_sentinel.png",
			"textures/entity/cinder_sentinel_glow.png",
			"textures/entity/ember_sovereign.png",
			"textures/entity/ember_sovereign_glow.png",
			"textures/entity/phoenix.png",
			"textures/entity/phoenix_ash.png",
			"textures/entity/phoenix_reborn.png",
			"textures/entity/phoenix_reborn_glow.png",
			"textures/entity/phoenix_glow.png",
			"textures/entity/ember_arrow.png",
			"textures/mob_effect/fireborn.png",
			"textures/gui/advancements/embercraft_bg.png"
		);
		for (String rel : extraPngs) {
			Path p = ASSETS.resolve(rel);
			assertTrue(Files.exists(p), "Missing texture PNG: " + p);
			byte[] bytes = Files.readAllBytes(p);
			assertTrue(bytes.length > 8, "Texture PNG too small: " + p);
			assertEquals((byte) 0x89, bytes[0], "Invalid PNG header: " + p);
		}

		JsonObject rootAdv = JsonParser.parseString(Files.readString(DATA.resolve("advancement/root.json"))).getAsJsonObject();
		String bg = rootAdv.getAsJsonObject("display").get("background").getAsString();
		String bgRel = bg.substring("embercraft:".length());
		assertFalse(Files.exists(ASSETS.resolve(bgRel + ".mcmeta")), "Advancement background must be static, not animated: " + bg);

		JsonObject heartModel = JsonParser.parseString(Files.readString(ASSETS.resolve("models/item/phoenix_heart.json"))).getAsJsonObject();
		var overridePred = heartModel.getAsJsonArray("overrides").get(0).getAsJsonObject().getAsJsonObject("predicate");
		assertTrue(overridePred.has("embercraft:dim"), "phoenix_heart.json must use embercraft:dim predicate");
		assertFalse(overridePred.has("embercraft:lit"), "phoenix_heart.json must not use inverted embercraft:lit predicate");

		Path mcTags = RESOURCES.resolve("data/minecraft/tags/item/enchantable");
		assertTrue(Files.exists(mcTags.resolve("bow.json")));
		assertTrue(Files.exists(mcTags.resolve("durability.json")));
		assertTrue(Files.exists(mcTags.resolve("weapon.json")));
		assertTrue(Files.exists(mcTags.resolve("sharp_weapon.json")));
		assertTrue(Files.exists(mcTags.resolve("fire_aspect.json")));
	}

	@Test
	void englishAndTurkishTranslationsMatchAndCoverAllEntries() throws IOException {
		JsonObject en = JsonParser.parseString(Files.readString(ASSETS.resolve("lang/en_us.json"))).getAsJsonObject();
		JsonObject tr = JsonParser.parseString(Files.readString(ASSETS.resolve("lang/tr_tr.json"))).getAsJsonObject();

		Set<String> enKeys = en.keySet();
		Set<String> trKeys = tr.keySet();
		assertEquals(enKeys, trKeys, "en_us.json and tr_tr.json keys must match");

		for (String key : enKeys) {
			assertFalse(en.get(key).getAsString().isBlank(), "Blank English translation for " + key);
			assertFalse(tr.get(key).getAsString().isBlank(), "Blank Turkish translation for " + key);
		}

		for (String blockId : BLOCK_IDS) {
			assertTrue(en.has("block.embercraft." + blockId), "Missing translation for block " + blockId);
		}
		for (String itemId : ITEM_IDS) {
			assertTrue(en.has("item.embercraft." + itemId), "Missing translation for item " + itemId);
		}
		for (String enchId : ENCHANTMENT_IDS) {
			assertTrue(en.has("enchantment.embercraft." + enchId), "Missing translation for enchantment " + enchId);
		}
		assertTrue(en.has("itemGroup.embercraft"));
		assertTrue(en.has("effect.embercraft.fireborn"));
	}

	@Test
	void fabricModJsonAndIconAreValid() throws IOException {
		Path modJsonPath = RESOURCES.resolve("fabric.mod.json");
		assertTrue(Files.exists(modJsonPath));
		JsonObject modJson = JsonParser.parseString(Files.readString(modJsonPath)).getAsJsonObject();

		assertEquals("embercraft", modJson.get("id").getAsString());
		String iconRelPath = modJson.get("icon").getAsString();
		Path iconPath = RESOURCES.resolve(iconRelPath);
		assertTrue(Files.exists(iconPath), "Missing icon at " + iconPath);
		assertTrue(Files.size(iconPath) > 0, "Empty icon file");
	}

	@Test
	void recipeUnlockAdvancementsReferenceExistingRecipesAndValidParentsAndEvents() throws IOException {
		Set<String> validEvents = Set.of(
			ModCriteria.EVENT_AUTO_SMELT,
			ModCriteria.EVENT_SOLAR_FLARE,
			ModCriteria.EVENT_CHARM_RESCUE,
			ModCriteria.EVENT_PHOENIX_REBIRTH,
			ModCriteria.EVENT_SLAY_SOVEREIGN,
			ModCriteria.EVENT_SLAY_PHOENIX,
			ModCriteria.EVENT_ASHEN_SANCTUM,
			ModCriteria.EVENT_PARRY_AEGIS,
			ModCriteria.EVENT_SOULFIRE_INFUSE,
			ModCriteria.EVENT_HEARTHSTONE_TP
		);

		Path advRecipesDir = DATA.resolve("advancement/recipes");
		try (Stream<Path> paths = Files.list(advRecipesDir)) {
			List<Path> files = paths.filter(p -> p.toString().endsWith(".json")).toList();
			assertFalse(files.isEmpty());
			for (Path file : files) {
				JsonObject obj = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
				for (JsonElement recipeEl : obj.getAsJsonObject("rewards").getAsJsonArray("recipes")) {
					String id = recipeEl.getAsString();
					assertTrue(id.startsWith("embercraft:"), "Unexpected recipe namespace: " + id);
					String name = id.substring("embercraft:".length());
					assertTrue(Files.exists(DATA.resolve("recipe/" + name + ".json")),
						"Advancement " + file + " references missing recipe " + id);
				}
			}
		}

		for (String advId : ADVANCEMENT_IDS) {
			JsonObject obj = JsonParser.parseString(Files.readString(DATA.resolve("advancement/" + advId + ".json"))).getAsJsonObject();
			if (obj.has("parent")) {
				String parent = obj.get("parent").getAsString();
				if (parent.startsWith("embercraft:")) {
					String parentName = parent.substring("embercraft:".length());
					assertTrue(Files.exists(DATA.resolve("advancement/" + parentName + ".json")),
						"Advancement " + advId + " references missing parent " + parent);
				}
			}
			for (Map.Entry<String, JsonElement> entry : obj.getAsJsonObject("criteria").entrySet()) {
				JsonObject criterion = entry.getValue().getAsJsonObject();
				if ("embercraft:ember_event".equals(criterion.get("trigger").getAsString())) {
					String ev = criterion.getAsJsonObject("conditions").get("event").getAsString();
					assertTrue(validEvents.contains(ev), "Advancement " + advId + " uses unknown event: " + ev);
				}
			}
		}
	}

	@Test
	void minecraftTagsReferenceOnlyKnownEmbercraftIds() throws IOException {
		Set<String> validIds = new HashSet<>();
		validIds.addAll(BLOCK_IDS);
		validIds.addAll(ITEM_IDS);
		validIds.addAll(ENCHANTMENT_IDS);
		validIds.add("pyrosmith_poi");

		Path mcTags = RESOURCES.resolve("data/minecraft/tags");
		try (Stream<Path> paths = Files.walk(mcTags)) {
			List<Path> files = paths.filter(p -> p.toString().endsWith(".json")).toList();
			assertFalse(files.isEmpty());
			for (Path file : files) {
				JsonObject obj = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
				for (JsonElement val : obj.getAsJsonArray("values")) {
					String ref = val.getAsString();
					if (ref.startsWith("embercraft:")) {
						String name = ref.substring("embercraft:".length());
						assertTrue(validIds.contains(name), "Tag " + file + " references unknown id: " + ref);
					}
				}
			}
		}
	}

	@Test
	void codexScreenIsSafeOn121AndRecipesMatchDataJson() throws IOException {
		Path codexFile = Path.of("src/client/java/com/embercraft/client/screen/EmberCodexScreen.java");
		String source = Files.readString(codexFile);

		// Regression guard: calling this.renderBackground inside render() crashes Minecraft 1.21.1 with Can only blur once per frame
		int renderIdx = source.indexOf("public void render(");
		assertTrue(renderIdx >= 0, "Could not locate render() in EmberCodexScreen");
		String renderBody = source.substring(renderIdx, source.indexOf("private void drawSlot("));
		assertFalse(renderBody.contains("this.renderBackground("), "EmberCodexScreen.render() must not call this.renderBackground()");
		assertTrue(source.contains("public void renderBackground("), "EmberCodexScreen should override renderBackground()");

		// Verify fixed recipe displays and translations match actual recipe JSONs
		assertTrue(source.contains("Items.IRON_INGOT") && source.contains("Items.COAL"),
			"Codex page 1 must show Iron Ingot and Coal for Blazing Ingot");
		assertTrue(source.contains("new ItemStack[]{e, ing, e, cry, ing, cry, e, s(Items.STICK), e}"),
			"Codex page 2 must match inferno_blade.json");
		assertTrue(source.contains("new ItemStack[]{ing, blk, ing, ing, rod, ing, e, rod, e}"),
			"Codex page 3 must match cinder_hammer.json");

		JsonObject en = JsonParser.parseString(Files.readString(ASSETS.resolve("lang/en_us.json"))).getAsJsonObject();
		JsonObject tr = JsonParser.parseString(Files.readString(ASSETS.resolve("lang/tr_tr.json"))).getAsJsonObject();
		assertTrue(en.get("codex.embercraft.p1.body").getAsString().contains("Iron Ingot"));
		assertFalse(en.get("codex.embercraft.p1.body").getAsString().contains("Gold Ingot"));
		assertTrue(tr.get("codex.embercraft.p1.body").getAsString().contains("Demir Külçesi"));
		assertFalse(tr.get("codex.embercraft.p1.body").getAsString().contains("Altın"));
	}

	@Test
	void bossAndEggLootTablesGuaranteeExpectedDrops() throws IOException {
		String phoenixLoot = Files.readString(DATA.resolve("loot_table/entities/phoenix.json"));
		assertTrue(phoenixLoot.contains("embercraft:phoenix_heart"));
		assertTrue(phoenixLoot.contains("embercraft:undying_ember_heart"));

		String sovereignLoot = Files.readString(DATA.resolve("loot_table/entities/ember_sovereign.json"));
		assertTrue(sovereignLoot.contains("embercraft:undying_ember_heart"));

		JsonObject eggLoot = JsonParser.parseString(Files.readString(DATA.resolve("loot_table/blocks/phoenix_egg.json"))).getAsJsonObject();
		String eggConds = eggLoot.getAsJsonArray("pools").get(0).getAsJsonObject().getAsJsonArray("conditions").toString();
		assertTrue(eggConds.contains("minecraft:block_state_property"));
		assertTrue(eggConds.contains("\"part_x\":\"0\""));
		assertTrue(eggConds.contains("\"part_y\":\"0\""));
		assertTrue(eggConds.contains("\"part_z\":\"0\""));
	}

	@Test
	void moltenVeinEnchantmentTargetsOnlyEmberPickaxe() throws IOException {
		JsonObject moltenVein = JsonParser.parseString(
			Files.readString(DATA.resolve("enchantment/molten_vein.json"))
		).getAsJsonObject();
		assertEquals("embercraft:ember_pickaxe", moltenVein.get("supported_items").getAsString(),
			"Molten Vein must only support embercraft:ember_pickaxe");
	}

	@Test
	void phoenixEggNotGatedBehindNeedsIronToolTag() throws IOException {
		String needsIron = Files.readString(RESOURCES.resolve("data/minecraft/tags/block/needs_iron_tool.json"));
		assertFalse(needsIron.contains("embercraft:phoenix_egg"),
			"phoenix_egg has no requiresCorrectToolForDrops and must not be in needs_iron_tool.json (origin/non-origin drop consistency)");
	}

	@Test
	void emberArmorTrimRecipePatternAtlasAndPaletteAreValid() throws IOException {
		Path recipePath = DATA.resolve("recipe/ember_armor_trim_smithing_template_smithing_trim.json");
		assertTrue(Files.exists(recipePath), "Missing smithing_trim recipe for ember_armor_trim_smithing_template");
		JsonObject recipe = JsonParser.parseString(Files.readString(recipePath)).getAsJsonObject();
		assertEquals("minecraft:smithing_trim", recipe.get("type").getAsString());
		assertEquals("embercraft:ember_armor_trim_smithing_template", recipe.getAsJsonObject("template").get("item").getAsString());
		assertEquals("minecraft:trimmable_armor", recipe.getAsJsonObject("base").get("tag").getAsString());
		assertEquals("minecraft:trim_materials", recipe.getAsJsonObject("addition").get("tag").getAsString());

		Path patternPath = DATA.resolve("trim_pattern/ember.json");
		assertTrue(Files.exists(patternPath), "Missing trim_pattern/ember.json");
		JsonObject pattern = JsonParser.parseString(Files.readString(patternPath)).getAsJsonObject();
		assertEquals("embercraft:ember", pattern.get("asset_id").getAsString());
		assertEquals("embercraft:ember_armor_trim_smithing_template", pattern.get("template_item").getAsString());
		assertTrue(pattern.has("decal"), "trim_pattern/ember.json must declare decal");
		assertFalse(pattern.get("decal").getAsBoolean(), "trim_pattern/ember.json decal must be false");

		Path atlasPath = RESOURCES.resolve("assets/minecraft/atlases/armor_trims.json");
		assertTrue(Files.exists(atlasPath), "Missing assets/minecraft/atlases/armor_trims.json");
		JsonObject source = JsonParser.parseString(Files.readString(atlasPath)).getAsJsonObject()
			.getAsJsonArray("sources").get(0).getAsJsonObject();
		List<String> textures = source.getAsJsonArray("textures").asList().stream()
			.map(JsonElement::getAsString).toList();
		assertTrue(textures.contains("embercraft:trims/models/armor/ember"), "Atlas missing ember texture");
		assertTrue(textures.contains("embercraft:trims/models/armor/ember_leggings"), "Atlas missing ember_leggings texture");

		JsonObject perms = source.getAsJsonObject("permutations");
		for (String mat : List.of(
			"quartz", "iron", "gold", "diamond", "netherite", "redstone", "copper", "emerald", "lapis", "amethyst",
			"iron_darker", "gold_darker", "diamond_darker", "netherite_darker"
		)) {
			assertTrue(perms.has(mat), "Atlas armor_trims.json missing permutation: " + mat);
		}

		for (String texRel : List.of(
			"textures/trims/models/armor/ember.png",
			"textures/trims/models/armor/ember_leggings.png"
		)) {
			Path texPath = ASSETS.resolve(texRel);
			assertTrue(Files.exists(texPath), "Missing trim texture: " + texPath);
			BufferedImage img = ImageIO.read(texPath.toFile());
			assertNotNull(img, "Failed to read trim PNG: " + texPath);
			assertEquals(64, img.getWidth(), "Trim texture width must be 64: " + texPath);
			assertEquals(32, img.getHeight(), "Trim texture height must be 32: " + texPath);
			int opaqueCount = 0;
			for (int y = 0; y < img.getHeight(); y++) {
				for (int x = 0; x < img.getWidth(); x++) {
					int argb = img.getRGB(x, y);
					int a = (argb >>> 24) & 0xFF;
					if (a == 0) {
						continue;
					}
					opaqueCount++;
					int r = (argb >>> 16) & 0xFF;
					int g = (argb >>> 8) & 0xFF;
					int b = argb & 0xFF;
					assertEquals(255, a, "Non-transparent trim pixel must have alpha 255 at (" + x + "," + y + ") in " + texPath);
					assertTrue(r == g && g == b && r <= 224 && r % 32 == 0,
						"Trim pixel (" + x + "," + y + ") RGBA(" + r + "," + g + "," + b + "," + a + ") not in trim_palette.png in " + texPath);
				}
			}
			assertTrue(opaqueCount > 0, "Trim texture must have non-transparent pixels: " + texPath);
		}
	}

	@Test
	void pyrosmithPoiTagAndProfessionTexturesExist() throws IOException {
		Path tagPath = RESOURCES.resolve("data/minecraft/tags/point_of_interest_type/acquirable_job_site.json");
		assertTrue(Files.exists(tagPath), "Missing acquirable_job_site.json POI tag");
		JsonObject tagObj = JsonParser.parseString(Files.readString(tagPath)).getAsJsonObject();
		List<String> values = tagObj.getAsJsonArray("values").asList().stream()
			.map(JsonElement::getAsString).toList();
		assertTrue(values.contains("embercraft:pyrosmith_poi"),
			"acquirable_job_site.json must contain embercraft:pyrosmith_poi");

		for (String rel : List.of(
			"textures/entity/villager/profession/pyrosmith.png",
			"textures/entity/zombie_villager/profession/pyrosmith.png"
		)) {
			Path texPath = ASSETS.resolve(rel);
			assertTrue(Files.exists(texPath), "Missing Pyrosmith texture: " + texPath);
			int[] dims = readPngDimensions(texPath);
			assertEquals(64, dims[0], "Pyrosmith texture width must be 64px: " + texPath);
			assertEquals(64, dims[1], "Pyrosmith texture height must be 64px: " + texPath);
		}
	}

	@Test
	void survivalObtainabilityEnchantTagsHollowCrucibleAegisAndSoulfireRecipesAreValid() throws IOException {
		// 1. Blazebloom obtainable in Ashen Sanctum chest loot + craftable to pollen + no pollen dupe on break
		String sanctumLoot = Files.readString(DATA.resolve("loot_table/chests/ashen_sanctum.json"));
		assertTrue(sanctumLoot.contains("embercraft:blazebloom"), "ashen_sanctum chest loot must include blazebloom");
		String blazebloomLoot = Files.readString(DATA.resolve("loot_table/blocks/blazebloom.json"));
		assertTrue(blazebloomLoot.contains("embercraft:blazebloom"));
		assertFalse(blazebloomLoot.contains("embercraft:blazebloom_pollen"),
			"blazebloom block loot must NOT drop pollen unconditionally (prevents infinite instabreak dupe)");
		assertTrue(Files.exists(DATA.resolve("recipe/blazebloom_pollen.json")), "Missing blazebloom_pollen recipe");

		// 2. Enchantability & mineable tags
		String durability = Files.readString(RESOURCES.resolve("data/minecraft/tags/item/enchantable/durability.json"));
		assertTrue(durability.contains("embercraft:phoenix_mantle"));
		assertTrue(durability.contains("embercraft:aegis_of_embers"));
		String equippable = Files.readString(RESOURCES.resolve("data/minecraft/tags/item/enchantable/equippable.json"));
		assertTrue(equippable.contains("embercraft:phoenix_mantle"));
		String shovel = Files.readString(RESOURCES.resolve("data/minecraft/tags/block/mineable/shovel.json"));
		assertTrue(shovel.contains("embercraft:scorched_farmland"));

		// 3. Ember Crucible must be hollow multi-element model (not opaque cube_bottom_top)
		JsonObject crucibleModel = JsonParser.parseString(
			Files.readString(ASSETS.resolve("models/block/ember_crucible.json"))
		).getAsJsonObject();
		assertTrue(crucibleModel.has("elements"), "ember_crucible.json must define hollow multi-element geometry");
		assertNotEquals("minecraft:block/cube_bottom_top",
			crucibleModel.has("parent") ? crucibleModel.get("parent").getAsString() : "");

		// 4. Aegis of Embers model has display transforms and blocking + charged+blocking overrides
		JsonObject aegis = JsonParser.parseString(
			Files.readString(ASSETS.resolve("models/item/aegis_of_embers.json"))
		).getAsJsonObject();
		assertTrue(aegis.has("display"), "aegis_of_embers.json must define display transforms");
		String ovStr = aegis.getAsJsonArray("overrides").toString();
		assertTrue(ovStr.contains("aegis_of_embers_blocking"));
		assertTrue(ovStr.contains("aegis_of_embers_charged_blocking"));
		assertTrue(Files.exists(ASSETS.resolve("models/item/aegis_of_embers_blocking.json")));
		assertTrue(Files.exists(ASSETS.resolve("models/item/aegis_of_embers_charged_blocking.json")));

		// 5. Soulfire smithing recipes use Soul Ember (template) + Ember Crystal (addition), NOT 2x Soul Ember
		for (String rName : List.of(
			"inferno_blade_soulfire_smithing.json",
			"ember_bow_soulfire_smithing.json",
			"ember_staff_soulfire_smithing.json"
		)) {
			JsonObject rec = JsonParser.parseString(Files.readString(DATA.resolve("recipe/" + rName))).getAsJsonObject();
			assertEquals("embercraft:soul_ember", rec.getAsJsonObject("template").get("item").getAsString());
			assertEquals("embercraft:ember_crystal", rec.getAsJsonObject("addition").get("item").getAsString());
		}
	}

	private static int[] readPngDimensions(Path pngPath) throws IOException {
		byte[] bytes = Files.readAllBytes(pngPath);
		assertTrue(bytes.length > 24, "PNG too small: " + pngPath);
		assertEquals((byte) 0x89, bytes[0], "Invalid PNG magic header: " + pngPath);
		assertEquals((byte) 'P', bytes[1]);
		assertEquals((byte) 'N', bytes[2]);
		assertEquals((byte) 'G', bytes[3]);
		int w = ByteBuffer.wrap(bytes, 16, 4).getInt();
		int h = ByteBuffer.wrap(bytes, 20, 4).getInt();
		return new int[] {w, h};
	}

	private void assertModelAndTexturesExist(String modelRef) throws IOException {
		assertTrue(modelRef.startsWith("embercraft:"), "Unexpected model namespace: " + modelRef);
		String rel = modelRef.substring("embercraft:".length());
		Path modelPath = ASSETS.resolve("models/" + rel + ".json");
		assertTrue(Files.exists(modelPath), "Missing model file: " + modelPath);

		JsonObject model = JsonParser.parseString(Files.readString(modelPath)).getAsJsonObject();
		if (model.has("textures")) {
			JsonObject textures = model.getAsJsonObject("textures");
			for (Map.Entry<String, JsonElement> entry : textures.entrySet()) {
				String texRef = entry.getValue().getAsString();
				if (texRef.startsWith("embercraft:")) {
					String texRel = texRef.substring("embercraft:".length());
					Path texPath = ASSETS.resolve("textures/" + texRel + ".png");
					assertTrue(Files.exists(texPath), "Missing texture PNG: " + texPath);
					readPngDimensions(texPath);
				}
			}
		}
		if (model.has("overrides")) {
			for (JsonElement ov : model.getAsJsonArray("overrides")) {
				String ovModel = ov.getAsJsonObject().get("model").getAsString();
				if (ovModel.startsWith("embercraft:")) {
					assertModelAndTexturesExist(ovModel);
				}
			}
		}
	}
}
