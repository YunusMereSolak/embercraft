# Embercraft 3.0

A fire- and phoenix-themed **Minecraft 1.21.1 (Fabric)** mod featuring authentic **16×16 Jappa-era animated textures**, **40 custom synthesized Ogg Vorbis sounds** (18 core + 22 new in 3.0), an interactive **20-page Embercraft Codex** recipe book, custom armor/weapons, data-driven enchantments, brazier rituals, alchemy, two custom bosses, an ultra-rare 2×2×2 Phoenix Egg, and 10 major 3.0 content & multiplayer systems.

## Downloads

- **Mod JAR:** [`releases/embercraft-1.0.0.jar`](releases/embercraft-1.0.0.jar) (975,851 bytes, also attached to [GitHub Releases](../../releases))
- **Newest Features Guide (3.0 PDF, English):** [`docs/Embercraft_3.0_Features_Guide_EN.pdf`](docs/Embercraft_3.0_Features_Guide_EN.pdf) (8-page illustrated handbook covering all 10 new 3.0 features, crafting & smithing recipes, 40 custom sounds, multiplayer safety, and bugfixes)
- **Core Features Guide (2.1 PDF, English):** [`docs/Embercraft_Guide_EN.pdf`](docs/Embercraft_Guide_EN.pdf) (8-page handbook covering base gear, rituals, alchemy, and boss mechanics)

## What's New in Embercraft 3.0

- **Ashen Sanctum, Magma Vents & Ember Armor Trim** — Deterministic vault structure (1 per 24×24 chunk region, Overworld `Y = -24` & Nether Basalt Deltas `Y = 42`) with a 4-brazier puzzle, encased lava pads, ceiling-capped `Magma Vents`, `Blazebloom` chest loot, and Smithing Table `Ember Armor Trim` (with proper `*_darker` atlas permutations).
- **Phoenix Mantle & Phoenix AI Overhaul** — Smithing upgrade (`Phoenix Heart + Elytra + Blazing Ingot`) with thermal updrafts, glide-only sneak-brake safe landing, and `Phoenix Feather` repair. The Phoenix now perches strictly on `Tree → Cactus → Ice Spikes → Solid Ground` (never hovering mid-air), roams freely with a 192-block multiplayer engagement radius, and prevents close-fallback bounce loops.
- **Cinder Salamander Companion** — Nether companion tamed/healed with `Ember Crystal` or `Magma Cream`, breeds (babies inherit tamed owner at 0.55× scale), sniffs `Ember Ore` / `Ancient Debris` within 12 blocks, boosts nearby furnaces while sitting, and persists on your shoulder across logout/dimension changes via `SalamanderShoulderData`.
- **Aegis of Embers** — Directional timed parry shield (`≤ 5` ticks / `0.25s`) with real projectile reflection, `0–3` Heat Charges for a 6-block blazing cone burst, `Blazing Ingot` repair, `Unbreaking`/`Mending`, axe-disable cooldown, and proper blocking item models.
- **Ember Crucible** — Hollow 3D cauldron workstation that melts 4 stone/cobblestone into 1000 mB lava, recycles damaged gear proportionally to durability, alloys `Iron Ingot + Ember Crystal → Blazing Ingot`, supports Hoppers/Comparators (`0–15`), and extracts trapped catalysts safely.
- **Soulfire Infusion** — Perform a `Soul Sand`/`Soul Soil` Brazier ritual for a `Soul Ember`, then smith `Soul Ember + Blade/Bow/Staff + Ember Crystal` (preserving enchantments). Applies `Soul Burn` magic DoT bypassing Nether fire immunity and water without refresh starvation; `Ember Bow` preserves Tipped & Spectral Arrows.
- **Ash Flora & Volcanic Farming** — `Scorched Farmland` (shovel-mineable, heat-hydrated), `Ashberry Bush` (age-scaled drops), `Blazebloom` (Sanctum chests, Level 2 Pyrosmith, bonemealable, `1 → 2` pollen crafting), blast-resistant `Ashen Glass` (×8), and fireproof `Ember Lanterns` (×2).
- **Hearthstone Anchor Fast Travel** — Link two anchors across dimensions with an `Ember Seal` (Anvil-renamed or auto-UUID channel). 3s channeled teleport consuming 1 unnamed `Ember Crystal`, with ghost-link prevention, suffocation-safe `findSafeTeleportPos`, damage/movement cancel, and full MP cleanup.
- **Pyrosmith Villager & Explorer Maps** — Tied to the `Ember Crucible` (`#minecraft:acquirable_job_site`), with custom 64×64 villager & zombie villager skins, Level 2 `Blazebloom` trade, Level 3 `Ashen Sanctum Explorer Map`, Level 4 mod enchant books, and Level 5 `Phoenix Nest Region Map` (Overworld-scaled, skipping oceans/rivers).
- **Ember Skiff & Chest Ember Skiff** — Fireproof lava boats (2 riders or 1 rider + 27-slot chest) with real lava buoyancy, rider fire/lava immunity, shore-seeking dismount, `Ember Crystal` jump-boost, `lerpTo` multiplayer interpolation, and **Diamond/Netherite/Ember Pickaxe-only breaking** (even in Creative) with vanilla boat wobble animation.

## Core Features (Embercraft 2.1)

- **Ember Armor Set** — 4-piece fire-resistant armor (-15% fire/lava damage per piece, up to 60% pre-damage), safe walking on `Blazing Block` / lit `Ember Brazier`, and full-set melee ignition + lava swim boost.
- **Cinder Sentinel & Ember Sovereign** — Water-sensitive Nether sentinel (`isSensitiveToWater() = true`) and 2-phase ritual mini-boss summoned with an `Ember Core` on a lit `Ember Brazier` (drops `Undying Ember Heart` for the unbreakable **Eternal Flame Charm**).
- **Ember Gauntlet, Cinder Hammer, Ember Bow & Enchantments** — 16-charge dashing gauntlet, 3×3 warhammer with cooldown-gated shockwave, spark-bursting bow, and data-driven enchantments (`Cinder Burst`, `Heat Siphon`, ore-only `Molten Vein`).
- **Ember Brazier Rituals & Fire Alchemy** — Warmth aura, furnace boost, 4 catalysts, Comparator output, griefing-free **Ember Flask** (with disconnect-safe owner persistence), and **Fireborn** potion (including extended `LONG_FIREBORN_POTION` & infinite-duration support).
- **2×2×2 Phoenix Egg, Final Boss Phoenix & Phoenix Heart** — Ultra-rare (~1 per 62×62 chunks) surface egg, 2-life flying boss with an 80-tick Rebirth animation, and dynamic light-emitting **Phoenix Heart**.

## Installation

1. Install **Minecraft 1.21.1** with **Fabric Loader >= 0.16.0** (tested on `0.20.1`) and **Fabric API** (`0.116.19+1.21.1`).
2. Download `embercraft-1.0.0.jar` from [Releases](../../releases) or [`releases/embercraft-1.0.0.jar`](releases/embercraft-1.0.0.jar).
3. Place the JAR into your `mods` folder (both client and server for multiplayer).

## Building & Testing

```bash
./gradlew test runGameTest runClientGameTest build
```

Requires Java 21+. Verified on Minecraft 1.21.1 with Fabric API `0.116.19+1.21.1`:
- **JUnit (`:test`):** 33/33 passing (16×16 textures, 40 OGG sounds, EN/TR parity, dedicated-server isolation, recipes & tags)
- **Server GameTests (`:runGameTest`):** 64/64 passing (live multiplayer, combat safety, entities, worldgen & edge cases)
- **Client GameTest (`:runClientGameTest`):** passing (renderers, models, 20-page Codex, HUD overlays & live Phoenix states)

## Owners

1. YunusMereSolak
2. Gemini
3. Ehmas

## License

MIT — see [`LICENSE`](LICENSE).
