package com.embercraft;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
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
	void entityLootEnchantmentsAdvancementsAndExtraTexturesExist() throws IOException {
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

		// Advancement background must NOT be an animated .mcmeta strip
		JsonObject rootAdv = JsonParser.parseString(Files.readString(DATA.resolve("advancement/root.json"))).getAsJsonObject();
		String bg = rootAdv.getAsJsonObject("display").get("background").getAsString();
		String bgRel = bg.substring("embercraft:".length());
		assertFalse(Files.exists(ASSETS.resolve(bgRel + ".mcmeta")), "Advancement background must be static, not animated: " + bg);

		// Phoenix Heart must use embercraft:dim override (never inverted lit: 0.0)
		JsonObject heartModel = JsonParser.parseString(Files.readString(ASSETS.resolve("models/item/phoenix_heart.json"))).getAsJsonObject();
		var overridePred = heartModel.getAsJsonArray("overrides").get(0).getAsJsonObject().getAsJsonObject("predicate");
		assertTrue(overridePred.has("embercraft:dim"), "phoenix_heart.json must use embercraft:dim predicate");
		assertFalse(overridePred.has("embercraft:lit"), "phoenix_heart.json must not use inverted embercraft:lit predicate");

		// 1.21.1 enchantable tags must exist
		Path mcTags = RESOURCES.resolve("data/minecraft/tags/item/enchantable");
		assertTrue(Files.exists(mcTags.resolve("bow.json")), "Missing enchantable/bow.json");
		assertTrue(Files.exists(mcTags.resolve("durability.json")), "Missing enchantable/durability.json");
		assertTrue(Files.exists(mcTags.resolve("weapon.json")), "Missing enchantable/weapon.json");
		assertTrue(Files.exists(mcTags.resolve("sharp_weapon.json")), "Missing enchantable/sharp_weapon.json");
		assertTrue(Files.exists(mcTags.resolve("fire_aspect.json")), "Missing enchantable/fire_aspect.json");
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
					byte[] bytes = Files.readAllBytes(texPath);
					assertTrue(bytes.length > 8, "Texture PNG too small: " + texPath);
					assertEquals((byte) 0x89, bytes[0], "Invalid PNG magic header: " + texPath);
					assertEquals((byte) 'P', bytes[1], "Invalid PNG magic header: " + texPath);
					assertEquals((byte) 'N', bytes[2], "Invalid PNG magic header: " + texPath);
					assertEquals((byte) 'G', bytes[3], "Invalid PNG magic header: " + texPath);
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
