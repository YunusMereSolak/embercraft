# Embercraft 2.0

A fire- and phoenix-themed **Minecraft 1.21.1 (Fabric)** mod featuring custom armor, weapons, data-driven enchantments, brazier rituals, alchemy, two custom bosses, a naturally generated 2×2×2 Phoenix Egg, HD 32×32+ animated textures, and custom 3D & HUD animations.

## Downloads

- **Mod JAR:** [`releases/embercraft-1.0.0.jar`](releases/embercraft-1.0.0.jar) (also attached to [GitHub Releases](../../releases))
- **Complete English Guide (PDF):** [`docs/Embercraft_Guide_EN.pdf`](docs/Embercraft_Guide_EN.pdf) (8-page illustrated handbook with crafting recipes, stats, and mechanics)

## Key Features

- **Ember Armor Set** — 4-piece fire-resistant armor reducing incoming fire/lava damage by 15% per piece (up to 60% pre-damage), safe walking on `Blazing Block` / lit `Ember Brazier`, and a full-set bonus that ignites melee attackers and boosts lava swimming.
- **Cinder Sentinel & Ember Sovereign** — Armored Nether sentinel weakened by water/rain/snowballs (1.5× damage), and a 2-phase ritual mini-boss summoned by using an `Ember Core` on a lit `Ember Brazier`. Drops the `Undying Ember Heart` to craft the unbreakable **Eternal Flame Charm**.
- **Ember Gauntlet** — Data-component charged (16 max) dashing gauntlet leaving a 2.5s blazing trail. Recharge with `Sneak + Right-Click` using an `Ember Crystal`.
- **Data-Driven Enchantments (1.21.1)** — `Cinder Burst`, `Heat Siphon`, and `Molten Vein`, integrated with enchanting tables, villager trades, and 1.21.1 `enchantable/*` item tags.
- **Cinder Hammer & Ember Bow** — 3×3 area-mining warhammer with fiery shockwave slam, and a 3-stage animated bow shooting spark-bursting `Ember Arrows` that can ignite or trigger `Ember Braziers` from afar.
- **Ember Brazier Rituals & Automation** — Passive warmth aura (thaws players, melts snow, accelerates actively smelting furnaces by ~33%), 4 catalysts (`Ember Crystal`, `Glowstone Dust`, `Soul Sand/Soil`, `Ember Core`), Comparator signal (`15`/`0`), and Dispenser support.
- **Fire Alchemy** — Griefing-free throwable **Ember Flask** (6s burning zone) and brewable **Fireborn** potion (Strength + Haste when interacting with fire/lava/hot blocks).
- **2×2×2 Natural Phoenix Egg, Final Boss Phoenix & Phoenix Heart**
  - Giant sculpted 2×2×2 egg generated on the Overworld surface (blast-resistant, never underwater, always drops 1 item when broken).
  - Drop the egg into **surface Overworld lava under the open sky** to awaken the **Phoenix** (360 HP × 2 lives).
  - On its first fatal blow, the Phoenix performs an **80-tick Rebirth from the Ashes** animation and rises stronger (`Reborn Phoenix`). Defeating it a second time guarantees the **Phoenix Heart**.
  - Holding the **Phoenix Heart** radiates torch-like dynamic light (`level 15`) and Fire Resistance above ground; it dims and goes dormant underground or outside the Overworld.
- **Advancements, HD Art & Custom Animations** — 10-node advancement tree, 32×32/128×128 animated `.mcmeta` textures, Totem-style charm rescue screen animation, Phoenix rebirth flash, and crosshair cooldown/charge bars.

## Installation

1. Install **Minecraft 1.21.1** with **Fabric Loader >= 0.16.0** and **Fabric API**.
2. Download `embercraft-1.0.0.jar` from [Releases](../../releases) or [`releases/embercraft-1.0.0.jar`](releases/embercraft-1.0.0.jar).
3. Place the JAR into your `mods` folder and launch the game.

## Building & Testing

```bash
./gradlew test build runGametest
```

Requires Java 21+. Tested on Minecraft 1.21.1 with Fabric API `0.116.19+1.21.1` (all JUnit, asset/data validation, and 9/9 Fabric GameTests passing).

## Owners

1. YunusMereSolak
2. Gemini
3. Ehmas

## License

MIT — see [`LICENSE`](LICENSE).
