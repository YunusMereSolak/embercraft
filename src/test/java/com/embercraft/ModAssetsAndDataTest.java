package com.embercraft;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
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
		"phoenix_egg"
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
		"phoenix_spawn_egg"
	);

	private static final List<String> ENTITY_LOOT_IDS = List.of(
		"cinder_sentinel",
		"ember_sovereign",
		"phoenix"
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
		"slay_phoenix"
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
		assertEquals(18, sounds.size(), "Expected 18 custom synthesized sound events");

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

			Path itemModelPath = ASSETS.resolve("models/item/" + blockId + ".json");
			assertTrue(Files.exists(itemModelPath), "Missing item model for block " + blockId);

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
			"textures/entity/ember_sovereign.png",
			"textures/entity/phoenix.png",
			"textures/entity/phoenix_ash.png",
			"textures/entity/phoenix_reborn.png",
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
