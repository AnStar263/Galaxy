# Changelog — Galaxy Mod

[简体中文](CHANGELOG_zh_CN.md) | **English**

All notable changes to **Galaxy Mod** (native Java rewrite for Mindustry v8.0 / build `160.8`) are documented in this file.
Versioning follows `V2.x` for major updates and `V2.x.y` for minor fixes/updates.

---

## [V2.1.0] - 2026-12-10

### Added
- **New Planet — Taiyin (`moon`)**:
  - Natural lunar satellite orbiting Serpulo (`sectorSize = 2`, 92 sectors matching Erekir's grid scale, `solarMultiplier = 1.4x`, vacuum environment with no weather).
- **7 Lunar Environment Tile Families (23 new 32×32 sprites)**:
  - `lunar-basalt` (4 variants), `dark-regolith` (4 variants, drops `sand`), `lunar-ice` (4 variants, `water` attribute), `psionic-pool` (3 variants, liquid `psionic-fluid`), `moon-stone-wall` (3 variants), `lunar-basalt-wall` (3 variants), and `moon-boulder` (2 variants).
- **3 Sharply Contrasting, Vanilla-Scale Lunar Campaign Sectors (`.msav` maps) with Progressive Ore Tiers**:
  - `crash-landing` (`300×300`, Survival 12 waves): Bright silver-white lunar highland crescent valley; **Tier 1 ores only** (`copper`, `lead`, `coal`, `iron`, `aluminum`, `tin` + light `sand` / `lunar-ice`).
  - `lunar-rift` (`360×360`, Survival 24 waves): Pitch-dark basalt highlands sliced by a dramatic S-shaped frozen `lunar-ice` rille canyon with tight chokepoints; **Tier 2 ores** (adds `titanium`, `diamond`, abundant `lunar-ice`, and `psionic-pool` springs).
  - `far-side-citadel` (`420×420`, Attack Mode): Colossal concentric complex impact crater with a jagged central peak ringed by a glowing purple `psionic-pool` moat and fortified northern enemy citadel; **Tier 3 complete resources** (adds `thorium` and abundant `psionic-pool` lakes — all ores unlocked).
  - Features organic non-square natural mountain borders and irregular ore veins.
- **Procedural Sector Generator (`MoonPlanetGenerator`)**:
  - Generates `~344×344`–`418×418` non-square lunar sectors with impact craters, valleys, starter resources, and waves for all procedural numbered sectors on Taiyin.
- **Dedicated Taiyin Tech Tree**:
  - Migrated the Galaxy Mod tech tree onto Taiyin (`Planets.moon`), including the 3 progressive campaign sector nodes, essential Serpulo infrastructure, and vanilla reconstructors.
- **Bilingual Localization**:
  - Added Chinese (`太阴`) and English (`Moon`) names/descriptions for the planet, 7 environment blocks, and 3 campaign sectors.

### Fixed
- **Serpulo Save Compatibility**: Kept Galaxy blocks, items, liquids, and units buildable on Serpulo saves and custom maps (`shownPlanets` includes both `moon` and `serpulo`), while keeping Taiyin campaign sectors exclusive to Taiyin.

---

## [V2.0.4] - 2026-12-10

### Changed
- **Ultimate Injector (`ultimate-injector`) Craft Cycle & Animation**:
  - Adjusted `craftTime` to `210` ticks (`3.5` seconds).
  - Expanded the sprite animation from `18` frames to `54` smooth frames with interpolated glow/lightning and 1px-stepped mechanical arm motion.
  - Added progress-synced playback with start/end idle gaps (`startPad = 0.20f`, `endPad = 0.05f`) via `DrawFrameSequence.synced()`.

---

## [V2.0.3] - 2026-12-10

### Added
- **Dynamic Per-Unit Reconstructor Recipes (`DynamicReconstructorConsume`)**:
  - Vanilla T2–T5 reconstructors (`additive-reconstructor`, `multiplicative-reconstructor`, `exponential-reconstructor`, `tetrative-reconstructor`) now dynamically switch item consumption recipes based on the incoming unit payload, keeping vanilla recipes intact for vanilla units while applying Galaxy recipes for Galaxy units (`laser-drone` → `artillery-airship` → `spreader` → `striker` → `eradicator`).

### Fixed
- **Paper Mill (`paper-mill`) Shadow Bug**: Changed block `size` from `3` to `2` to match its `64×64` sprite and eliminate the surrounding dark shadow border.
- **Frame-Sequence Block Preview**: Implemented `drawPlan()` in `DrawFrameSequence` so `ultimate-injector`, `steel-compressor`, and `tin-compressor` render proper placement previews.

---

## [V2.0.2] - 2026-12-10

### Changed
- **Drone Factory (`drone-factory`) Size & Sprites**:
  - Resized `drone-factory` from `4×4` to `3×3` with matching `96×96` palette-snapped sprites (`drone-factory.png`, `drone-factory-top.png`, `drone-factory-out.png`, `drone-factory-in.png`).

---

## [V2.0.1] - 2026-12-10

### Changed
- **Unit Upgrade Chain**: Converted `drone-factory` to produce only the T1 `laser-drone` (`3×3` / base unit factory), and moved T2–T5 units (`artillery-airship`, `spreader`, `striker`, `eradicator`) onto vanilla reconstructors.

### Fixed
- **Missing Status Icons**: Added `32×32` icons for `plasma-burn` and `electro-shock` status effects.
- **Drone Factory `oh no` Texture Bug**: Added missing `drone-factory-out.png` and `drone-factory-in.png` sprites for payload output rendering.

---

## [V2.0] - 2026-12-09

### Added
- **Complete Java Rewrite for Mindustry v160.8 (v8.0)**:
  - Rewrote the legacy Mindustry v5 mod (`星系-1.7.9`) into a native Java mod (`galaxy.GalaxyMod`) with cross-platform PC + Android (`classes.dex`) packaging (`Galaxy_V2.0.jar`).
  - **26 Items** (`iron`, `steel`, `steel-plate`, `dense-steel-plate`, `aluminum`, `aluminum-can`, `oxygen-tank`, `tin`, `tin-plate`, `bronze`, `bronze-plate`, `diamond`, `primary-wafer`, `advanced-wafer`, `iron-rod`, `iron-blade`, `iron-rotor`, `thread`, `steel-cable`, `plant-fiber`, `paper`, `composite-fabric`, `silicon-battery-empty`, `silicon-battery`, `psionic-module`, `moon-sand`).
  - **2 Liquids** (`fuel`, `psionic-fluid`).
  - **7 Base Environment & Ore Blocks** (`moon-stone`, `moon-crater`, `moon-sand-floor`, `ore-iron`, `ore-aluminum`, `ore-tin`, `ore-diamond`).
  - **25 Production & Extraction Blocks** (including multi-frame animated factories and drills).
  - **7 Logistics & Power Blocks** (including interactive `hand-generator`, `fuel-generator`, `ultimate-solar-panel`, `psionic-reactor`).
  - **12 Defense & Utility Blocks** (including `psionic-shield-wall` with `psionic-wall-upgrader`, `item-sharing-vault`, `heavy-steel-core`, and `changelog-database`).
  - **18 Turrets** (energy/arc and kinetic/ballistic lines).
  - **8 Units & Mechs** (`heavy-steel-mech`, `taianer-mech`, `prasko-airship`, `laser-drone`, `artillery-airship`, `spreader`, `striker`, `eradicator`).
  - **Bilingual Bundles**: Full Simplified Chinese (`bundle_zh_CN.properties`) and English (`bundle.properties`) localization.
