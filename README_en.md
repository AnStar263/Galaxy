<div align="center">

<img src="preview.png" alt="Galaxy Mod Preview" width="480"/>

# Galaxy (星系)

**Native Java Mod for Mindustry v8.0 (`v160.8`)**

[简体中文](README.md) | **English** | [更新日志 (中文)](CHANGELOG_zh_CN.md) | [Changelog (EN)](CHANGELOG.md)

</div>

---

## Overview

**Galaxy (星系)** is a complete **native Java rewrite** of the classic Mindustry v5 mod (`星系-1.7.9`), built for both **PC and Android** (bundled with `classes.dex`) and tailored for **Mindustry v8.0 (`v160.8`)**.

Experience an interstellar campaign blending **grounded real-world physics & chemistry** with **fantastical alien mechanics**:
- **Realistic Industrial Chains**: In-situ lunar ilmenite reduction (ISRU) yielding water, iron, and titanium; catalytic crude refining into ethylene and refined fuel; polymer compression for plastanium, plastic, and polyethylene insulation plates; multi-node wafer lithography; and planetary environmental simulation including day-night thermal swings, gravity, and atmospheric pressure.
- **Planet-Unlocked Arcane Powers**: Conquer planet by planet—clearing every campaign sector on a planet unlocks a signature arcane ability native to that world (such as **Psionic Energy** on **Moon / Taiyin**).
- **Cross-Planetary Megaprojects**: Coordinate persistent interplanetary logistics via **Interplanetary Launch & Landing Pads**, and build **Starships** (planned) to voyage between planets.

---

## Key Features & Implemented Content

### New Planet & Environmental Simulation: Moon (`太阴星`)
- **92 Explorable Sectors**: A natural satellite orbiting Serpulo featuring 10 custom lunar terrain/wall tiles and 4 lunar ore veins (Iron, Aluminum, Tin, and Ilmenite).
- **3 Campaign Sectors**: **Crash Landing** → **Lunar Rift** → **Far Side Citadel**.
- **Day-Night Cycle & Live Temperature**: An 8-minute cycle (`160% → 0%` light, `-175°C ~ +135°C`) that dynamically scales Water Extractor efficiency (`15% ~ 185%`), paired with dry regolith (`1%` base extraction) and rich Lunar Ice (`185%`).
- **Planetary Physics Framework**: Underlying **Gravity** (`1/6g` on Moon), **Atmospheric Pressure** (`3e-15 atm`), and radiation frameworks ready for deeper gameplay integration in upcoming updates.

### Realistic Chemistry, Semiconductors & ISRU
- **Moon Signature Mineral Processing**: **Ilmenite Reducer** processes lunar ilmenite into water, iron, and titanium; all vanilla sand recipes accept both Sand and **Moon Sand**.
- **Petrochemical & Downstream Lines**: **Catalytic Refinery** → **Polymer Compressor**.
- **Biochemical Line**: **Biochemical Plant** produces **Bio-Gel** from ethylene and spore pods alongside Plant Fiber, Thread, and Paper recipes.
- **Semiconductor Line**: **Wafer Slicer** + upgradable-node **Lithography Machine**, plus multi-recipe Smelters and Stamping Presses.

### Interplanetary Logistics, Wireless Distribution & Thermal Network
- **Interplanetary Logistics**: 5×5 **Interplanetary Launch Pad** and **Interplanetary Landing Pad** (universal across planets) with persistent transit buffers and continuous shipping routes (not yet implemented).
- **Wireless Liquid Distribution Tower**: 3×3 wireless interactive distributor (`18`-tile radius, up to `16` targets, `180/s` total throughput).
- **Undirected Copper Heat Pipe**: Compatible with Erekir heat producers/consumers, featuring clickable 4-way link toggling.
- **Power & Interactive Blocks**: Click-to-charge **Hand-Crank Generator**, **Ultimate Solar Panel** (combined solar generation + 40,000 power storage), Fuel Generator, and Psionic Reactor.

### Psionic Series, New Turrets & New Units
- **20 Custom Turrets**: From early Arc Mk1/Mk2 and Particle Lancers to cascading **Prism Towers**, liquid-fueled flamethrower **Cinder** (burning ground patches), **Thunder** pulse lightning cannon, and **Cluster Laser Cannon**.
- **Specialty Walls**: **Adaptive Armor Wall** (dynamic damage reduction + deployable energy shield), **Psionic Shield Wall** with progressive **Psionic Wall Upgrader**, and Lightning Counter Wall.
- **11 Original & Psionic-Enhanced Units**: **Heavy Steel Mech**, standalone Mechs/Airships, a 5-tier aerial Reconstructor line (`Laser Drone → Striker → Artillery Airship → Spreader → Eradicator`), and Psionic-infused variants (`+50% ~ +150%` stats) of **Psionic Dagger / Psionic Fortress / Psionic Reign**.

### Quality of Life & Localization
- **Core Recipe Database**: Built-in recipe & item browser integrated into the build menu with per-planet category filters and cross-planet lookup.
- **In-Game Changelog Block**: Inspect full version history directly inside any map.
- **Full Bilingual Localization**: Complete English (`bundle.properties`) and Simplified Chinese (`bundle_zh_CN.properties`) support across items, blocks, tech tree, and UI.

---

## Installation

1. Make sure you are running **Mindustry v8.0 (`Build v160.8` or newer)**.
2. Download the latest `Galaxy_Vx.x.x.jar` from [Releases](https://github.com/AnStar263/Galaxy/releases).
3. Install and restart the game:
   - **PC**: Place the JAR into `<Mindustry>/saves/mods/` (or open `Mods → Open Mod Folder` in-game).
   - **Android**: Open `Mods → Import Mod → Select Local File` in-game.

---

## Roadmap

- **Starship Construction & Interstellar Travel**: Build custom starships and voyage across planets for cross-system operations
- **More Planets & Signature Arcane Abilities**: Unique planetary physics and campaign-clear unlocks for each world
- **Deep Environmental Survival & Thermal Expansion**: Deeper gameplay mechanics for gravity, atmosphere, radiation, and insulated heat pipes (thermal loss & insulation upgrades)
- **More Interplanetary Logistics**: Mixed-item transport conduits and additional cross-planet mechanics

---

## Credits & Contact

- **Author**: 黯 (An)
- **Sprites**: more_rainbow, BXLEXF, 2356, 画盒豆腐, 我酸了
- **Original v5 JS**: 画盒豆腐, 老贼
- **Tech Tree (v5)**: 2356
- **Technical Support**: Community Members

For bug reports, balance feedback, or discussion:
- **QQ Group**: `953341609`
- **Author QQ**: `2631444979`
- **Email**: `2631444979@qq.com`
