# Changelog — Galaxy Mod

[简体中文](CHANGELOG_zh_CN.md) | **English**

All notable changes to **Galaxy Mod** (native Java rewrite for Mindustry v8.0 / build `160.8`) are documented in this file.
Versioning follows `V2.x` for major updates and `V2.x.y` for minor fixes/updates.

---

## [V2.1.17] - 2026-12-21

### 1. Taiyin Narrative & 8-Sector Campaign Story Rewrite
- **Rewrote Moon's overview (`planet.galaxy-moon.description`) and all 8 Taiyin campaign sector descriptions strictly in the refactored multi-branch hardcore interplanetary order**: adopted vanilla Mindustry's austere automated-survey tone paired with `[lightgray]` tactical directives, weaving a continuous narrative thread starting from Serpulo's Planetary Launch Terminal departure through `tranquil-landing` → 3 wings (West `ilmenite-foundry-yard`, Center `shattered-watchtower`, East `frost-ridge-outpost`) → tri-branch convergence `psionic-abyss` → far-side fork (`thorium-caldera` & `ringwall-bastion`) → the hidden far-side precursor fuel synthesis complex at `taiyin-apex-citadel` (the 4 retired sectors and 3 earlier legacy sectors remain isolated in `legacyArchive`).

### 2. Core Database Lore Entries (`.details`) & Timeline Harmonization
- **Authored and harmonized 32 bilingual Core Database archive notes** (removing all legacy contradictions with the Serpulo-first campaign and retired sectors):
  - **Planet (1)**: `planet.galaxy-moon.details`.
  - **Psionic Fuel Network (9)**: `psionic-fluid`, `psionic-module`, `psionic-pool`, `psionic-crystal-tree`, `psionic-extractor`, `ultimate-injector`, `psionic-reactor`, `adaptive-armor-wall`, `psionic-shield-wall` — framing psionic fluid as a synthetic deep-space propellant mass-produced in Taiyin's vacuum, low gravity, and extreme cold.
  - **Lunar Geology & ISRU (10)**: `moon-sand`, `ilmenite`, `polyethylene-insulation-plate`, `high-end-processor`, `bio-gel` (reframed to Serpulo ethylene + spore polymerization), `thermite-fuel`, `lithography-machine` (`4.2x` vacuum yield), `ilmenite-reducer` (`2.2x` hydrogen boost), `regolith-smelter` (coal-free MRE silicon), `lunar-atmospheric-concentrator`.
  - **DIY Spacecraft & Launch Platform (7)**: `spacecraft-dockyard`, `rocket-launch-pad`, `spacecraft-command-t1/t2/t3` (T2 aligned with Planetary Launch Terminal telemetry; T3 tied to Taiyin Apex Citadel), `spacecraft-chem-thruster`, `spacecraft-psionic-thruster`.
  - **Heavy Core & Psionic/Low-Gravity Mechs (5)**: `heavy-steel-core` (aligned with late-Serpulo origin + far-side expedition role), `psionic-dagger`, `psionic-fortress`, `psionic-reign`, `magneto-howl`.

### 3. Core Database "Last Updated" Stat
- **Added `GalaxyContentMeta` & `stat.galaxy-last-updated`**: updated `ItemRecipeInfoDialog` to inject a **Last Updated** stat under General for all **193** active Galaxy Mod Core Database entries (26 items, 4 liquids, 117 blocks/turrets/environment/spacecraft/dev blocks, 12 units, 4 status effects, 2 planets, 15 campaign sectors, and 13 recipe unlock nodes), displaying each entry's actual latest update date and version from mod history (e.g., `2026-12-21 (V2.1.17)`). Strictly scoped to Galaxy Mod content without touching vanilla or third-party mods.

### 4. Lithography Machine Env Efficiency, Optional Materials & Tech-Tree Process Unlocks
- **Pressure & Gravity Efficiency Function (`LithographyMachine.computeEnvEfficiencyMultiplier`)**: wired `PlanetaryAtmosphereSystem` and `PlanetaryGravitySystem` (`hasActiveEffect()` now returns `true`) using `clamp(4.2 / ((1 + 2.5 * P) * (1 + 1.2 * max(0, g - 1/6))), 0.15, 4.2)`. Serpulo (`1 atm`, `1g`) evaluates to exactly `0.60x` (`-40%`) and Taiyin/Moon (`3e-15 atm`, `1/6g`) hits the `4.20x` (`+320%`) maximum, surfaced across placement preview text, inspect overlay, progress bars, and Core Database stats.
- **Migrated Process-Node Upgrades to Serpulo Tech Tree Recipe Research (`GalaxyRecipes.litho10nm` / `litho1nm`)**: removed per-building core-item upgrades; `100nm` (Circuit Board) stays unlocked by default, while `10nm` (`recipe-litho-10nm`: `250` Wafer, `200` Circuit Board, `150` Dense Steel Plate) and `1nm` (`recipe-litho-1nm`: `400` Wafer, `250` Microchip, `200` Composite Fabric) unlock globally under Serpulo's Recipe Research branch in campaign mode (all unlocked in custom/sandbox). Extended `RecipeUnlock` to display target Lithography Machine process stats, wired Core Database lock badges, enabled blueprint and eyedropper config copying for both unlocked tiers and optional Multilayer Insulation Plates (clamping locked tiers to `100nm`), and bumped serialization to `v3` with full `v0–v2` save compatibility.
- **Reusable Optional Materials Framework (`OptionalBuildMaterials`) & Build Panel Selector (`GalaxyPlacementFragment`)**: added a collapsible **Optional Materials** list below mandatory build costs in the bottom-right placement panel, propagating selection via `nextConfig()` / eyedropper pick, plus in-place retrofit installation from the building config UI. Consumed in `placeEnded()` (after `overwrote()`) and refunded once on genuine deconstruction with anti-duplication guards.
- **Lithography Machine Optional Material — Multilayer Insulation Plate (`polyethylene-insulation-plate` ×20)**: enables all-day operation regardless of ambient heat; uninsulated units shut down cleanly (zero power/water/item draw, `BlockStatus.noInput`) whenever ambient temperature exceeds `30°C` (including hot lunar daylight and `Env.scorching` worlds). Upgraded save revision to `2` (legacy revision `1` defaults to uninsulated).
- **Scientific Naming Alignment (Save-Compatible)**: renamed *Polyethylene Insulation Plate* and *Polyethylene Heat Shield* to **Multilayer Insulation Plate** (aluminized polyimide MLI, `-260°C ~ +400°C`) and **Ceramic Thermal Heat Shield** while preserving internal IDs (`polyethylene-insulation-plate`, `spacecraft-heat-shield`) and sprites for full backward compatibility.
- **Fixed Custom/Sandbox Taiyin Map Planet Resolution (`PlanetaryEnvironment`)**: vanilla `Vars.state.getPlanet()` defaults to `Planets.serpulo` outside Campaign when a map's rules omit `"planet"` (causing Taiyin maps in Custom/Sandbox to show `-40%` lithography efficiency and miss lunar gravity/pressure/day-night/vacuum mechanics). Added `PlanetaryEnvironment.getActivePlanet()` resolving campaign sector → explicit non-default planet override → built-in 12 lunar map IDs → lunar terrain sampling (`>= 25%`), wired into all planetary systems without affecting vanilla Serpulo or Erekir maps.

### 5. Serpulo Iron, Tin & Aluminum Integration
- **Serpulo-Tier Ore Hardness & Default Ore Parameters (`GalaxyItems` / `GalaxyBlocks`)**: aligned `iron` (`hardness = 1`, Copper tier), `tin` (`hardness = 3`, Titanium tier), and `aluminum` (`hardness = 4`, Thorium tier), setting matching `oreDefault = true`, `oreThreshold`, and `oreScale` on `ore-iron`, `ore-tin`, and `ore-aluminum`.
- **Serpulo Companion Ore Generation (`SerpuloOreIntegration`)**:
  - Extended `SerpuloPlanetGenerator` (preserving 100% of vanilla terrain RNG), wrapped all built-in Serpulo `SectorPreset` `FileMapGenerator` instances, and added an idempotent `WorldLoadEndEvent` (running before `FloorRenderer`/`MinimapRenderer`/`BlockIndexer` and working when loading from main menu/planet map) plus `RulesLoadEvent` fallback backfill for existing Serpulo saves and custom Serpulo maps, with a global open-ground cluster fallback for densely built legacy sectors.
  - Generates independent organic veins strictly on empty buildable surface tiles paired by tier (Copper → Iron, Titanium → Tin, Thorium → Aluminum) without overwriting vanilla ores, walls, core/spawn safe zones, or buildings, and automatically refreshes sector resource lists. Strictly isolated from Taiyin, Erekir, and Map Editor.
- **Serpulo Tech Tree & Core Database (`GalaxyTechTree`)**: mounted Iron (→ Steel → Steel Plate → Dense Steel Plate) under Copper, Tin (→ Tin Plate / Bronze → Bronze Plate) under Titanium, Aluminum under Thorium, and `steel-smelter`, `stamping-press`, `high-speed-stamping-press`, `steel-drill`, and matching `RecipeUnlock` nodes under `silicon-smelter` / `pneumatic-drill`, registering them into `Items.serpuloItems` and Serpulo's Core Database tab while keeping vanilla recipes and Taiyin's tech tree intact.
- **Developer Mode Serpulo Unlock (`GalaxyDevTools`)**: added **Unlock All Serpulo Sectors & Tech Tree** (`unlockAllSerpuloTech()` + `captureAllSerpuloSectors()`) in the Galaxy Mod developer settings tab, unlocking every node on `Planets.serpulo.techTree` (including all non-psionic Galaxy tech and spacecraft nodes integrated into Serpulo) plus all Serpulo presets and capturing all `272` Serpulo sectors (preserving existing player builds and automatically clearing waves, enemy bases, and stray enemy units on entry via `RulesLoadEvent` / `finalizeDevCapturedSector`, without affecting Erekir or Taiyin-exclusive progress).

### 6. Non-Psionic Galaxy Tech Migrated to Serpulo Tech Tree
- **Full Migration into `Planets.serpulo.techTree` (`GalaxyTechTree.integrateSerpuloNonPsionicTech`)**: moved all non-psionic Galaxy technologies (**109** nodes total, also wiring previously unmounted `power-heater` and `large-power-heater`) cleanly under matching vanilla Serpulo branches, registering them into Serpulo's Core Database tab and `Items.serpuloItems` (with cross-planet build visibility applied post-`Vars.content.init()` inside `GalaxyMod.init()` so Serpulo, Taiyin, and Erekir Core Database tabs stay strictly clean while remaining buildable across planets):
  - **Resources (25)**: all 22 non-psionic items and 3 non-psionic liquids (Iron → Steel/Wafer/Lithography/Batteries under Copper; Tin/Bronze under Titanium; Aluminum under Thorium; Fuel/Ethylene/Plastic/Insulation/Bio-Gel under Oil; Thread/Steel Cable/Paper/Composite Fabric under Spore Pod).
  - **Drills, Power & Thermal (10)**: `steel-drill`, `heavy-steel-drill`, `hand-generator`, `fuel-generator`, `ultimate-solar-panel`, `heavy-steel-battery`, plus `copper-heat-pipe` → `power-heater` → `large-power-heater`.
  - **Industry & Standalone Recipe Research Branch (28)**: Smelter/Stamping/Battery/Alloy Recombiner, Wafer Slicer & Lithography Machine, Biochemical Plant & Steel Cable, Composite Fabric Weaver, and Catalytic Refinery/Polymer Compressor/Electrolyzer/Coal Liquefaction Crucible/Atmospheric Concentrator/Energetic Fuel Blender; all 10 `RecipeUnlock` nodes (including `recipe-litho-10nm` and `recipe-litho-1nm`) live in a dedicated standalone **Recipe Research** (`recipe-branch-root`) branch off Serpulo's root.
  - **Logistics, Cores, Projectors & T1–T2 Spacecraft (15)**: Heavy Steel Conveyor/Bridge, Liquid Distribution Tower, Heavy Steel Vault, `heavy-steel-core` (its native core unit `heavy-steel-mech` is no longer listed on the tech tree, matching vanilla Alpha/Beta/Gamma — auto-unlocked with Heavy Steel Core and automatically spawned on respawn), Advanced Mend/Force Projectors, and T1–T2 DIY spacecraft modules (including `spacecraft-command-t2`).
  - **Defense & Turrets (23)**: `steel-wall` → `large-heavy-steel-wall` → `lightning-counter-wall` and all **20** Galaxy turrets mounted under Arc, Lancer, Ripple, and Scorch branches (removed `alwaysUnlocked = true` from `charge-beam-small`).
  - **Non-Psionic Units & Factories (9)**: `magneto-howl` under Ground Factory, plus `drone-factory` → `taianer-pad`/`taianer-mech`, `prasko-pad`/`prasko-airship`, and `laser-drone` → `artillery-airship` → `spreader` under Air Factory.
- **Categorized 7-Trunk Taiyin Tech Tree (`GalaxyTechTree.buildTaiyinTechTree`)**: reorganized Taiyin's tech tree into 7 dedicated Serpulo-style functional trunks — upper half (4 trunks): **Defense** (`adaptive-armor-wall` → left `psionic-shield-wall` → `psionic-wall-upgrader`, right `harmonic` → `resonance-breaker`), **Industry & Power** (`ilmenite-reducer` → `regolith-smelter` → `ambient-thermal-generator` / `psionic-extractor` → `ultimate-injector` → `psionic-reactor` / `psionic-crystal-harvester`), **Interstellar Spacecraft** (`spacecraft-psionic-thruster` → `spacecraft-command-t3`), and a standalone **Taiyin Recipe Research** trunk (`taiyin-recipe-branch-root` → `recipe-resonant-crystal`, with locked lunar recipe tips routed to Taiyin's tree via `galaxy.recipe.locked-tip-moon`); lower half (3 trunks): **Units** (`psionic-dagger` → `psionic-fortress` → `psionic-reign` / `striker` → `eradicator`), **Campaign Sectors** (8-sector multi-branch DAG), and **Materials** (`ilmenite` → `moon-sand` / `psionic-fluid` → `psionic-module` & `resonant-crystal`).

### 7. New Block "Undirected Mixed Pipe (`mixed-item-pipe`)" & Tassel-Stream Flow VFX
- **1×1 Powered Undirected Mixed-Item Conduit (`UndirectedMixedItemPipe`)**: not yet added to the campaign Tech Tree (available in custom/sandbox/editor modes; `4` Metaglass, `2` Steel Plate, `2` Bronze Plate, `1` Wafer; `180 HP`, `3 power/s`, `60 items/s`, `12 tiles/s`, `10`-item per-tile buffer; buildable on both Serpulo and Taiyin and registered in `GalaxyContentMeta`).
  - **Undirected Auto-Tiling, Per-Side Toggle & Clean Visuals**: no rotation arrows, automatically adapts across 6 topologies (isolated, dead-end, straight, corner, T-junction, cross) with a click-to-toggle directional switch (saved in maps and schematics), and hides the per-tile bottom-right block status indicator (`enableDrawStatus = false`) for cleaner pipe runs.
  - **Electric Drive & Automatic Adjacent Conduction (`conductsTo`)**: throughput and tassel speed scale smoothly with power efficiency, rejecting new inputs and halting internal items when unpowered; adjacent pipes conduct power seamlessly to one another (energizing any single tile powers the entire contiguous cluster without spending extra power node links or accidentally bridging non-conductive adjacent factories/turrets).
  - **3-Tier Demand-Driven Routing & Anti-Clog Guards**: contiguous pipe networks share a cached reverse-BFS shortest-path table prioritizing **Tier 1 Consumers (crafters, turrets, generators, unit factories, projectors, launch pads) > Tier 2 Storage/Transport (cores, vaults, outward conveyors, bridges, routers) > Tier 3 Disposal (incinerators, item voids)**. Rejects external inputs with no reachable sink to eliminate mixed-line head-of-line blocking, prevents backflow into inbound conveyors or same-source unloaders, and stays 1:1 synced with `ItemModule` across saves/loads.
- **Erekir-Style Layered Sprites, Outer-Wall Electrophoresis Pulse & Stationary Elastic Bouncing**: redrew all 13 `32×32` layered sprites in authentic Erekir armored duct style (flush `32×32` heavy chamfered rails, `16px` wide dark-tinted glass viewing channel, symmetric steel-indigo bevel plates, zero seam dividers); upgraded rendering to welded Gouraud-shaded `Fill.quad` silk ribbons with owner-linked `FlowRibbon` locking and bumper-to-bumper queueing (eliminating seam gaps even during backed-up `0 items/s` stalls); added a periodic (`~2.6s`) three-band cyan-white electrophoretic charge wave sweeping outward from power feed points along the outer armor walls and induction collars on `Layer.blockAdditive` across all 6 shapes without obstructing inner silk streams; when trapped with no reachable sink, items turn into compact silk darts that zip back and forth across the pipe segment and elastically rebound off end-caps and each other with subtle collision pulses.

### 8. Balance Adjustments & Serpulo Tech Tree Pacing Overhaul
- **Steel Drill (`steel-drill`) Nerf**: reduced mining speed to `3/4` (`0.75×`) of the previous rate across all ore hardness tiers (`drillTime` `200 → 266.67`, `hardnessDrillMultiplier` `50 → 66.67`; base speed `1.20/s → 0.90/s`, Copper/Iron/Lead `0.96 → 0.72/s`, Coal `0.80 → 0.60/s`, Titanium/Tin `0.69 → 0.51/s`).
- **Lithography Machine (`lithography-machine`) Tin Input**: added Tin (`tin`) as a raw material matching real EUV tin-droplet plasma lithography — `100nm` adds `1` Tin (`2` Wafer + `1` Tin → Circuit Board), `10nm` adds `2` Tin (`3` Wafer + `2` Tin → Microchip), and `1nm` adds `3` Tin (`4` Wafer + `3` Tin → High-End Processor).
- **Fuel Generator (`fuel-generator`) Multi-Fuel Upgrade (`MultiFuelGenerator`)**: doubled base power output from `900/s` to `1,800/s` (`powerProduction = 30f`, unified `12/s` fuel draw, `liquidCapacity = 30`, keeping `2×2` footprint, build cost, tech-tree unlock, and full `ConsumeGenerator` save compatibility). Automatically accepts and scales efficiency by flammability across all 4 petrochemical fuels — `oil` (`60%`, `1,080/s`), `ethylene` (`70%`, `1,260/s`), `fuel` (`100%`, `1,800/s`), and `thermite-fuel` (`160%`, `2,880/s`) — while rejecting unrelated fluids and preventing in-tank cross-fuel mixing, with dynamic `DrawLiquidRegion()` coloration, fuel-tinted combustion glow/sparks, ambient sound, and an ordered Core Database efficiency breakdown.
- **Atmospheric Concentrator (`lunar-atmospheric-concentrator`) Serpulo Dual-Gas Output (`PlanetaryAtmosphericConcentrator`)**: upgraded Serpulo collection to simultaneously produce **Nitrogen (`16/s`)** and **Ozone (`4/s`)** via rotatable opposite-side outlets (relative sides `1` & `3`, matching Electrolyzer, with side gas icons on placement/hover, color-coded exhaust ports, split glass chamber visuals, dual gas particles, live dual liquid bars, and dynamic planet-aware Core Database output stats); continues running while either gas buffer has space. Erekir remains `16/s` Nitrogen (all sides), Taiyin remains vacuum (zero output), and vanilla Erekir's Atmospheric Concentrator is untouched.
- **Psionic Extractor (`psionic-extractor`) Taiyin-Only Restriction (`PsionicExtractor`)**: restricted operation to `100%` efficiency exclusively on Taiyin (campaign sectors and custom lunar maps) and `0%` efficiency everywhere else (Serpulo, Erekir, spacecraft space scene, and other worlds—zero fluid output and zero wasted power, even in sandbox/cheat mode), with red placement warnings, status bar messages, and Core Database planet-condition stats (100% save-compatible with `SolidPump`).
- **Psionic Fluid (`psionic-fluid`) Ozone-Contact Combustion (`PsionicOzoneSystem`) & Turret Coolant Removal**: added hypergolic ozone-contact combustion to Psionic Fluid — on planets whose natural atmosphere contains ozone (such as Serpulo, sourced directly from `PlanetaryAtmosphericConcentrator`), leaking Psionic Fluid from uncapped conduits or buildings/tanks destroyed at 0 HP spontaneously ignites with clean vanilla fire, fireball scatter, and spreading flames (normal manual deconstruction stays safe; vacuum/non-ozone worlds like Taiyin and Erekir remain inert unless directly contacted by `ozone`). Simultaneously removed Psionic Fluid's turret cooling boost across all vanilla and modded turrets (`coolant = false`, `heatCapacity = 0f`, `canExtinguish() = false`) and added an Ozone Reactivity Core Database stat.
- **Turret Sprite Refresh & Pixel-Exact Muzzle Alignment (`GalaxyTurrets`)**: replaced layered sprites for three turrets with redrawn artwork and realigned muzzle/part offsets — Cinder (`cinder`, 2 layers, verified `shootY = 10f`), Harmonic (`harmonic`, 6 layers, recalibrated twin-barrel spread to `ShootAlternate(9f)`), and Fracture (`resonance-breaker`, 6 layers, recalibrated `shootY = 10.25f` and wing warmup/recoil kinematics).
- **Serpulo Galaxy Tech Tree Pacing Overhaul (`GalaxyTechTree`)**:
  - Spread all migrated Serpulo Galaxy buildings evenly across **22+** valid Serpulo preset sectors (avoiding unassigned `sunkenPier`) at `1–4` buildings per map, enforcing **strict 1–2 sector upgrade gaps after vanilla counterparts** and **real ore availability matching build costs**.
  - **Resolved premature unlocks & artificial bottlenecks**: moved `copperHeatPipe` with `powerHeater` to `tarFields`; unblocked `lunarElectrolyzer` (`saltFlats`), `coalLiquefactionCrucible` (`tarFields`), and `lunarAtmosphericConcentrator` (`nuclearComplex`) from `catalyticRefinery`; pushed `advancedMendProjector` and `advancedForceProjector` to `navalFortress` (strictly after `impact0078`); moved `compositeFabricWeaver` to `desolateRift`, `heavySteelDrill` to `weatheredChannels`, endgame super-turrets to `mycelialBastion`, and `spacecraftDockyard` + T1/T2 spacecraft to capturing `planetaryTerminal`.
- **Temporarily Removed `item-sharing-vault` & `advanced-overdrive-projector`, Eliminated Tech Tree Fake Loop & Line Misalignments**: temporarily removed `item-sharing-vault` and `advanced-overdrive-projector` (sprites & bundle entries preserved); fixed `hand-generator` being pierced into a fake loop by `power-node`'s horizontal bar (reparented under `power-node`); reparented `advanced-launch-pad` (together with `landing-pad`, `interplanetary-accelerator`, and the `spacecraft-dockyard` T1/T2 DIY spacecraft branch) directly under `core-shard` as a dedicated aerospace trunk while keeping all unlock objectives and costs unchanged; and symmetrically balanced Serpulo resource, industry, repair, turret, and unit branches (`tin` under `lead`, `aluminum` under `titanium`, `bio-gel` under `spore-pod`, `lunar-electrolyzer` under `water-extractor`, `biochemical-plant` under `cultivator`, `advanced-mend-projector` under `repair-turret`, `polaris` under `particle-projector`, `cinder` under `wave`, `magneto-howl` under `dagger`, `prasko-pad` under `taianer-mech`, and centered `charge-beam-small` under `lancer`), achieving zero Galaxy-introduced line offsets or loops across Serpulo and Taiyin.
- **One-Time Automatic Progress Backup & Migration Notice (`SerpuloMigrationBackup`)**: on first launch with existing Serpulo progress (covering both pure-vanilla players and pre-overhaul Galaxy saves `<= V2.1.16`), automatically backs up `settings.bin`, `settings_backup.bin`, and top-level save files (skipping `saves/mods/`) into `<dataDirectory>/galaxy_backups/pre_serpulo_overhaul_<timestamp>/` and shows a main-menu notice with backup details and an **Open Backup Folder** shortcut on desktop.
- **Settings-Page Manual Backup & One-Click Restore (`GalaxyDevTools`)**: added a player-facing panel at the top of **Settings → Galaxy Mod** (always visible, independent of Developer Mode) displaying the latest backup's type, timestamp, file count, size, path, and note, with **Manual Backup Now** (`manual_<timestamp>`, optional 40-char custom note stored in `backup-info.txt`), configurable retention limit (`5 / 10 / 20 / Unlimited`, default `10`, pruning only older `manual_*`/`before_restore_*` while always protecting `pre_serpulo_overhaul_*`), Serpulo/Taiyin sector & tech snapshot summaries with live delta comparison against current progress, per-entry deletion, **Restore Backup** (blocks restore while in-game, auto-creates a `before_restore_<timestamp>` safety snapshot first, calls `Core.settings.clear()` + `load()` to prevent post-backup key resurrection, and offers an exit button for clean restart), and desktop **Open Backup Folder**.

### 9. Hardcore Taiyin Geology Overhaul & Lunar ISRU Expansion
- **Hardcore Lunar Geology (`GalaxyPlanets` / `MoonPlanetGenerator` / 8 `.msav` maps)**:
  - Removed `Env.groundOil` and `Env.spores` from Taiyin and purged **100% of Copper, Lead, Tin, Coal, native Titanium, Oil, Spores, and open liquid water** across all 92 procedural sectors and campaign maps. Native resources are strictly Moon Sand (`moon-sand`), primary Ilmenite (`ore-ilmenite`), highland Aluminum (`ore-aluminum`), sparse meteoric Iron (`ore-iron`), polar Lunar Ice (`lunar-ice`), far-side KREEP Thorium (`ore-thorium`), and exclusive Psionic pools (`psionic-pool`), creating genuine two-way interplanetary logistics dependence with Serpulo.
- **Multi-Branch 8-Sector Taiyin Campaign & Balanced Tech Unlock Pacing (`GalaxySectors` / `GalaxyTechTree`)**:
  - Restructured the lunar campaign into a rich `1 -> 3 -> 1 -> 2 -> 1` nonlinear DAG (`tranquil-landing` opening 3 wings: West `ilmenite-foundry-yard`, Center `shattered-watchtower`, East `frost-ridge-outpost` → tri-branch convergence `psionic-abyss` → far-side fork `thorium-caldera` & `ringwall-bastion` → endgame `taiyin-apex-citadel`), calibrated for post-Serpulo progression (difficulty `5`–`10`) with beachhead starter supplies and `MAP_PREVIEW_REV = "2.1.17-moon2"`.
  - Balanced all 15 Taiyin tech & unit unlocks smoothly across Stages 1–5 (zero single-map dumps): Stage 1 `ilmenite-reducer`; Stage 2 `regolith-smelter` (post-`tranquil-landing`) & `psionic-extractor` (post-`shattered-watchtower`); Stage 3 `adaptive-armor-wall`, `psionic-dagger`, `ultimate-injector` (on `psionic-abyss`); Stage 4 `psionic-shield-wall`, `psionic-fortress` (post-`psionic-abyss`), `psionic-reactor` (far-side thorium), `psionic-wall-upgrader` & T4 `striker` (post-`thorium-caldera`), plus `spacecraft-psionic-thruster` & T5 `psionic-reign`/`eradicator` (post-`ringwall-bastion`); Stage 5 capstone reward `spacecraft-command-t3` (post-`taiyin-apex-citadel`).
  - Safely archived the 4 retired sectors (`tin-crater-basin`, `mare-tar-flats`, `spore-biodome-ruins`, `titanium-gorge`) into the hidden `GalaxyPlanets.legacyArchive` planet (visible only if existing saves exist).
- **New 3×3 Heated Regolith Electrolytic Smelter (`regolith-smelter`), 3×3 Ambient Thermal Storage Generator (`ambient-thermal-generator`) & Hydrogen-Boosted Ilmenite Reduction (`GalaxyBlocks`)**:
  - Built `regolith-smelter` as a `HeatCrafter` with vanilla-compliant 96×96 D4 layered pixel sprites (`assets/sprites/blocks/production/regolith-smelter*.png`) plus aligned side heat-input (`-heat-input`) and electrode heat glow (`-heat`) overlays; refines `6` Moon Sand + `450/s` power + `12` heat (`overheatScale = 0.5`, up to `200%` overheat via `copper-heat-pipe` / `power-heater` / `large-power-heater`; requires `power-heater` research) into `2` Silicon every `2.0s` with zero Coal (no Slag byproduct, preventing Copper/Lead extraction on Taiyin via Separators), providing a coal-free lunar baseline without eclipsing imported-coal efficiency.
  - Added 3×3 zero-upkeep diurnal thermal-storage generator **`ambient-thermal-generator`** (`AmbientThermalGenerator`, unlocked by capturing Stage 2-West `ilmenite-foundry-yard` under `regolith-smelter`; `780 HP`, `960/s` peak output): absorbs ambient heat above `+25°C` during hot lunar day into its phase-change thermal core (~`72s` full charge at `+105°C`), then converts core-to-vacuum ΔT below `0°C` into steady electricity across the entire lunar night (`260s` full-load endurance, pairing with solar arrays while staying quietly in standby on constant-temperature worlds like Serpulo), complete with refined 96×96 D4 4-layer sprites (glossy dark core aperture, quad radiator grilles, corner thermal indicators, and `Layer.blockAdditive` core/bridge & fin glow passes), live thermal-storage HUD bar, and persistent `storedHeat` (`version 2`).
  - Upgraded `ilmenite-reducer` with optional `6/s` Hydrogen boost (`2.2x` speed), linking polar ice → electrolysis → hydrogen-accelerated ilmenite metallurgy.
- **Pure Rocket Launch Pad & 4-Way Rotatable Thrusters (`SpacecraftLaunchPadBlock` / `SpacecraftThrusterBlock`)**: removed pad-side item/liquid storage buffers and pad auto-shuttle loading so all cargo and fuel are loaded directly into containers/vaults and liquid tanks built inside each DIY spacecraft hull (preserving save compatibility across `revision 0/1/2`); enabled 4-way rotation (`rotate = true`, `quickRotate = true`, arrow pointing toward nozzle exhaust) on both `spacecraft-chem-thruster` and `spacecraft-psionic-thruster` with live 3-tile dashed nozzle-clearance previews on placement, directional `SpacecraftAssembler` clearance checks, and directional exhaust plumes, sparks, and sprites inside 2D Space View / `SpacecraftSpaceViewDialog`.

### 10. Taiyin Psionic Resonance Expansion (Resonant Crystal, Harvester, Harmonic & Fracture)
- **New Psionic Core Material — Resonant Crystal (`resonant-crystal`) & Dual Balanced Acquisition**:
  - `hardness = 5`, `charge = 1.2`, `cost = 2.0`, authored with a 32×32 3-spire amethyst crystal sprite; assigned as `itemDrop` on `psionic-crystal-tree` (`playerUnmineable = true`) and added to endgame build costs for `psionic-wall-upgrader` (×20), `spacecraft-psionic-thruster` (×18), and `spacecraft-command-t3` (×30) while keeping mid-game psionic blocks unchanged.
  - **Zero-Feedstock Natural Harvesting — 2×2 Psionic Crystal Harvester (`psionic-crystal-harvester`)**: custom `BeamDrill` subclass (`PsionicCrystalHarvester`) restricted strictly to `psionic-crystal-tree`, range `5` twin beams, `120/s` power, `0.40/s` per beam (`0.80/s` on two trees), optional `3.6/s` Cryofluid `1.5×` boost (`1.20/s`), complete with base/rotatable head/glow and redrawn violet/cyan layered beam sprites (`psionic-crystal-harvester-beam*.png`); added sparse natural crystal tree clusters along `psionic-pool` shores in `MoonPlanetGenerator` and indexed natural harvesting in `ItemRecipeDatabase`. Upgraded beam visuals with multi-layer psionic rendering (under-canopy penetrating twin shafts with traveling diamond energy pulses and palette-matched violet/cyan lunar night lighting, over-canopy resonance impact bloom with two phase-staggered expanding harmonic rings, and refined crystalline diamond motes & luminous slivers using smooth phase accumulators across Cryofluid boost transitions). Equipped with a dedicated deep focused working audio loop (`assets/sounds/loop-crystal-harvester.ogg`, 48 kHz mono 3.2s seamless loop concentrating on a warm 50–350 Hz low-end hum with zero harsh crystal overtones above 600 Hz): replaces the inherited fixed-pitch `BeamDrill` `loopMineBeam` with dynamic `Vars.control.sound.loop` playback scaling smoothly with warmup, power efficiency, and active beam count (1 beam ~`70%`, 2 beams `100%`, base volume `0.14`), gently lifting pitch (`0.992× → 1.055×`) and volume (`1.06×`) under Cryofluid boost for a smooth, non-fatiguing soundscape.
  - **Artificial Synthesis — 5×5 Ultimate Injector (`ultimate-injector`) upgraded to `MultiRecipeCrafter`**: preserves its 54-frame `DrawFrameSequence` animation and full legacy `revision 0` save compatibility; keeps `psionic-module` as Recipe 0 and adds campaign-unlockable Recipe 1 (`recipe-resonant-crystal`, mounted on Taiyin's standalone Recipe Research trunk requiring `ultimate-injector` research + `psionic-abyss` completion, open in custom/sandbox): `6` Moon Sand + `2` Microchip + `18/s` Psionic Fluid → `4` Resonant Crystal / `2.0s` (`2.0/s`, `1800/s` power) to supply tree-free far-side sectors (`thorium-caldera`, `ringwall-bastion`).
- **New Status Effect `field-dissonance` & Psionic Resonance Turret Duo ("Prime → Detonate")**:
  - `field-dissonance`: lightweight pure debuff (`0.75×` speed, `0.85×` damage) with crystalline resonance particles and 32×32 status icon.
  - **4×4 Heavy Twin-Rail Turret "Harmonic (`harmonic`)" (`HarmonicTurret` / `ConductivePulseBulletType`)**: `3,520 HP`, `37.5`-tile range, `reload = 6.5` alternating twin rails with pixel-aligned `ShootAlternate(9f)` spread & recoil, air & ground, full 128×128 redrawn dark-armored violet twin-rail turret + dual recoiling barrels + charge glow + heat sprites (supersedes the early 2×2 `resonant-pulse-turret` prototype); fires high-impact non-piercing bolts continuously at full rate even unpowered (deep Spectre-class cannon roar `Sounds.shootSpectre` tuned to volume `0.52`, pitch `0.80–0.88`, with conductive arc chain volume softened to `0.48 / 0.52` for clean rapid-fire layering), inflicting `field-dissonance`. When supplied with **optional `600/s` power** (`>= 50%` coverage), charges a Statikk-Shiv style conductive counter — every **4th** `resonant-crystal` shot (`17×27`, `145` dmg) triggers a `4`-hop (`9`-tile, `88` dmg, `85%`/hop) bold high-visibility yellow conductive lightning chain (with branching sparks and dynamic lighting), and every **3rd** `psionic-module` shot (`19×30`, `175` dmg + `36` splash) triggers a `6`-hop (`11`-tile, `115` dmg, `88%`/hop) chain (prioritizing enemy units, spreading `field-dissonance`, playing `Sounds.shootArc`, and discharging a `50%` solo overload burst with 6-fork yellow arcs when fighting lone bosses). Refined projectile visuals with shortened trails (`trailLength` `9 → 4` for `resonant-crystal`, `11 → 5` for `psionic-module`) and clean yellow bolts/trails for conductive-charged shots (removing in-flight diamond/square box overlays). Supports optional `21/s` Water (`+21%`) or Cryofluid (`+47.3%`) cooling via standard `consumeCoolant`.
  - **3×3 High-Arc Resonance Artillery "Fracture (`resonance-breaker`)" (`ResonanceBreakerTurret` / `ResonanceBreakerBulletType`)**: mounted under `harmonic` (unlocked after capturing `thorium-caldera` and producing `psionic-module`), reworked from an early charge-beam shield-breaker prototype into a Ripple-style **single-shot high-arc resonance artillery** turret (`2,250 HP`, `42.5`-tile range, `450/s` power, `115`-tick reload with no charge delay, air & ground, lightly homing, lobs over obstacles, normally interceptable by shields, standard `15/s` Water / Cryofluid `1.6×` cooling) with full 96×96 redrawn layered sprites (`-wing-l/r` animated by warmup + recoil, `-core` flaring on fire recoil, `-heat`, `-preview`); smart `unitSort` prioritizes `field-dissonance` targets then closest. **Ammo & Circular Forced Resonance Synergy**: `resonant-crystal` (`5.4` speed, `260` splash / `4.5`-tile radius, `3×` ammo) triggers a `9.5`-tile pure-circular outward-expanding **Forced Resonance** shockwave (`230` pierce damage + refreshed dissonance to all dissonant foes, `55` aftershock + brief dissonance to others); `psionic-module` (`5.8` speed, `1.1×` reload, `360` splash / `5.5`-tile radius, `4×` ammo) triggers an `11.5`-tile shockwave (`320` pierce / `80` aftershock). Both shockwaves also drop all caught enemies to **10% speed** (with instantaneous velocity damping) for **`0.12s`** (hidden status `resonance-stagger`). Removed dedicated shield-piercing/fracture mechanics, charge beam, octagonal blast outlines, and point-to-point links; amplified circular shockwave VFX and audio with a single thick hollow expanding ring that thins down to a non-zero residual width (~`1.1` tiles) while cooling/dimming from bright violet-cyan to deep muted violet before fading out (removing secondary echo rings, radial streaks, and solid disc fill), matching single target impact rings, camera shake, and `Sounds.explosionArtilleryShockBig`.
- **Taiyin 7-Trunk Tech Tree & Core Database Lore**: mounted `harmonic` → `resonance-breaker` (right) alongside `psionic-shield-wall` → `psionic-wall-upgrader` (left) under Defense, `psionic-crystal-harvester` (`SectorComplete(shattered-watchtower)`) under Industry & Power, `recipe-resonant-crystal` under Taiyin's standalone Recipe Research trunk (`taiyin-recipe-branch-root`), and `resonant-crystal` under Materials; added bilingual `.details` lore entries and updated `GalaxyContentMeta`.
- **Psionic Shield Wall & Psionic Shield Amplifier Rework (`PsionicShieldWall` / `PsionicWallUpgrader`)**:
  - **3×3 Psionic Shield Wall (`psionic-shield-wall`)**: removed the legacy invincible bullet-shield projectile (`PsionicShieldBulletType` / `GalaxyBullets.psionicShield`) in favor of a native `ExplosionShield` frontline capacitor bastion (`5,400` HP, `180/s` power, persistent `8`-tile / `2,400`-HP hexagonal force field regenerating at `120/s` with a `10s` shatter rebuild cooldown, intercepting both projectiles and explosions). Absorbing `900` shield damage unleashes a `15`-tile Resonance Dissonance Wave (`180` dmg + `5s` `field-dissonance`); shattering discharges remaining charge into an `18`-tile Overload Backlash Wave (`220–460` dmg + `7s` `field-dissonance` + `0.35s` stagger). Optionally accepts `psionic-fluid` (`4/s`) for `+50%` shield HP (`3,600`), `+60%` regen, and `+35%` rebuild speed (`version() = 2` with full legacy save compatibility).
  - **2×2 Psionic Shield Amplifier (`psionic-wall-upgrader`, renamed from Psionic Wall Upgrader)**: reworked from manual 1-to-1 linking dialogs into a `16`-tile range-passive relay tower (`300/s` power) with new 64×64 sprites (`psionic-wall-upgrader.png` + `-glow.png`). Automatically projects luminous energy tethers to all allied Psionic Shield Walls in range (non-stacking) for `+35%` shield HP, regen, charge gain, wave damage, and `+2`-tile wave radius (`version() = 1` with full legacy save compatibility).
- **Removed Environment Block Psionic Vent (`psionic-vent`) & Enriched Psionic Abyss Central Islands**: deleted block registration, sprites, and bundle entries, converted all `6,947` `space` void tiles in `psionic-abyss.msav` into walkable land blended seamlessly across all 4 former vent patches, and populated the central basin islands with layered lunar terrain (`psionic-stone`, `mare-basalt`, `lunar-regolith`, `moon-sand-floor`), sculpted rock outcrops, **+52** paired harvestable `psionic-crystal-tree` groves, **+149** boulders, Stage 3 mid-map ore veins (Ilmenite, Aluminum, sparse Iron), and 3 weathered derelict precursor pumping-station ruins (bumped `MAP_PREVIEW_REV = "2.1.17-moon5"`).

---

## [V2.1.16] - 2026-12-21

### 1. DIY Spacecraft, Rocket Launch Pad & Remote Oversight Rework
- **New 5×5 Rocket Launch Pad (`rocket-launch-pad`) & 6-Stage Transfer Animation (`SpacecraftAssemblyEffect`)**: completed vessels transfer from the Dockyard to an empty 5×5 Rocket Launch Pad via corner tethers, glowing lift compression, and airborne glide, displaying redrawn pad-sized vertical rockets (`112/136/152px` → `28/34/38f`); pads support **blueprint-style manual unloading** within a `28`-tile radius.
- **Campaign-Only Remote Oversight & Spacecraft Boarding**:
  - **Same-planet regular routes disabled** (deep-space rescue `isRescue = true` remains allowed), dedicating spacecraft to interplanetary travel.
  - Entering a planet where your mech is absent (or while your mech is aboard an in-transit ship) enters **Remote Oversight Mode**: blocks core mech spawning and direct unit control while preserving free camera pan/zoom, building inspection/config, command mode, and unmanned launches, with a live HUD indicator.
  - Toggle **Board Spacecraft (Bring Your Mech)** on the launch pad when your mech is present (anti-clone guarded); landing deploys your mech on the destination planet, and ambush destruction or scrapping triggers an **emergency escape pod** back to the origin planet to prevent soft-locks.
- **Full-Graph Hull Scan & Vanilla Storage Reuse (`SpacecraftAssembler` + `SpacecraftFleetSystem`)**:
  - **Removed** legacy `interplanetary-launch-pad` / `interplanetary-landing-pad` and `spacecraft-fuel-tank` / `spacecraft-cargo-bay` / `spacecraft-rcs-thruster`, directly reusing vanilla liquid containers/tanks and item containers/vaults (cryofluid and liquid turret ammo are isolated and never consumed as propellant).
  - Upgraded to full connectivity scanning, fixing isolated interior Command Pods and missed `BaseTurret` blocks (`parallax`, `segment`), repair points, illuminators, logic blocks, and psionic wall upgraders; saves and restores exact `PowerNode` relative links (`powerLinks`) across Space View and touchdown.
- **Flight Physics, Throttle Control & Active Ambush Waves (`OrbitalMechanics` + `SpacecraftSpaceSceneSystem`)**:
  - Launches keep full fuel and burn continuously across **3 real-time phases** (`0%–18%` ascent / `18%–80%` cruise / `80%–100%` braking) using double-precision `expm1` Tsiolkovsky steps synced live to onboard liquid containers.
  - Added `0%–100%` **engine throttle slider** (`0%` cuts engines and stops fuel burn); restored Space View engine audio with zoom-scaled volume (`0.10–1.00`).
  - Marked command modules with `BlockFlag.core` so raiders assault in `2–4` active waves; weakened built-in PDC to reward DIY hull defenses; removed emergency evasive burn and forward white braking plumes.
  - Automatically fills enclosed interior hull cavities with `metalFloor` decking inside Space View so multiply-connected ships render as clean simply-connected silhouettes.

### 2. New Buildings, Thermal Chemistry & Taiyin Environment
- **Power Heater (`power-heater`) & Large Power Heater (`large-power-heater`)**: 1×1 (`320 HP`, `48/s` power, `2` heat) and 3×3 (`960 HP`, `432/s` power, `18` heat) electric heat producers with glowing heat drawers and light emission.
- **Taiyin Electrolyzer (`lunar-electrolyzer`) & Atmospheric Concentrator (`lunar-atmospheric-concentrator`)**: non-Erekir-cost variants placed under Taiyin's `catalytic-refinery` branch while leaving vanilla Erekir originals untouched; the Atmospheric Concentrator outputs gas matching the active planet's atmosphere (vacuum outputs nothing on Taiyin; Nitrogen `16/s` on Serpulo/Erekir), with streamlined description.
- **13 New Taiyin Environment Blocks & 46 Sprites**: preserved existing ore textures and registered Mare Basalt, Lunar Regolith, Psionic Stone, matching walls/boulders, Lunar Ice Wall/Boulder, Psionic Crystal Tree, and Psionic Vent; updated `lunar-ice` and `moon-sand-floor` to `variants = 3`.

### 3. 12-Sector Taiyin Campaign, Legacy Archive & Tech Tree Cleanup
- **12 New Taiyin Campaign Sectors**: replaced the old 3-map campaign with a 12-sector nonlinear branching DAG (`tranquil-landing` → dual West/East branches → `taiyin-apex-citadel`), gated initially by `SpacecraftLandedObjective(GalaxyPlanets.moon)`.
- **Hidden Legacy Archive for Pre-V2.1.16 Saves (`GalaxyPlanets.legacyArchive`)**: preserved `crash-landing`, `lunar-rift`, and `far-side-citadel` on a standalone hidden planet (`legacy-archive`) completely detached from Taiyin's grid, tech tree, lunar mechanics, remote oversight, and dev tools; automatically becomes visible in the Planet Map only when an existing player has a legacy save (accessible via Sector List), and remains completely hidden for new players.
- **Taiyin Menu & Tech Tree Cleanup**: excluded Erekir-exclusive items, liquids, blocks, and units from Taiyin (keeping Serpulo, shared content, Galaxy, and third-party planet mods); kept `Items.copper` strictly in Serpulo's tech tree while remaining usable on Taiyin.
- **Developer Tools**: added **Recall Mech to Current Planet** under Galaxy Mod developer settings; resetting Taiyin progress resets any mech left on Taiyin back to Serpulo.

### 4. Visual Updates & Bug Fixes
- **Updated Heat Shield (`spacecraft-heat-shield`) sprite** and added `GalaxyContentEmojis` PUA font icon registration to fix missing item/liquid icons in landing banners.
- **Fixed `CopperHeatPipe` turning adjacent power wires white at max heat** by moving additive glow rendering to `Layer.blockAdditive`.
- **Fixed abnormal Space View liquid flow-rate display** (formerly `116235.3 /s`) and refreshed stale campaign map preview caches (`MAP_PREVIEW_REV = "2.1.17"`).

---

## [V2.1.15] - 2026-12-19

### 1. DIY Spacecraft, Space View & In-Transit Ambushes (Early WIP - Only Partially Implemented, Do Not Use)
- **Dockyard Assembly & Campaign-Only Mode**: added 12 modular spacecraft blocks (`spacecraft-dockyard`, `spacecraft-landing-beacon`, `spacecraft-command-t1/t2/t3`, `spacecraft-hull`, `spacecraft-heat-shield`, `spacecraft-fuel-tank`, `spacecraft-cargo-bay`, `spacecraft-chem-thruster`, `spacecraft-rcs-thruster`, `spacecraft-psionic-thruster`) under a scrollable **Rocketry** category tab on the build bar; ships launch vertically, land intact, and can be reused across Campaign missions.
- **Extended Flights & Live Space View**: increased flight durations (`120s` local / `240s` lunar / `480s` solar / `720s` deep-space, `150s` rescue); players can switch into a dedicated deep-space map view anytime to inspect active ships, drifting starfields, Meltdown-style plasma exhaust plumes, and forward braking jets.
- **Aerospace Physics & Rescue**: live dry/wet mass, TWR (`>= 1.15`), Tsiolkovsky delta-v, torque balance, and nozzle clearance across Oil, Hydrogen, Refined Fuel, Thermite Fuel, and Psionic Thrusters (`1420s` vac / `360s` atm); unshielded reentry ablates outer modules, low-fuel flights strand at `60%` progress awaiting rescue ships, and Tier-1 modules unlock under `advanced-launch-pad` to gate Taiyin landing.
- **In-Transit Enemy Ambushes**: normal flights (`22%–76%` progress) can trigger enemy interception raids, with risk decreasing as origin and destination planets are conquered (`55%` at `0%` control down to `0%` at `100%` capture); defend in Space View with auto and click-fired Command PDC lasers, monitor background raid defense, or spend `12%` fuel for an Emergency Evasive Burn to cut raid duration by `60%`.

### 2. New Units
- **Land Mech Magneto Howl (`magneto-howl`)**: `2,400 HP`, `12` armor, `0.50` speed, `18f` hitSize, targets air & ground; equipped with alternating cold-steel stride legs, hip base, and team-colored cell overlay.
- **Rotating Arm-Mounted Arc Railguns (`galaxy-magneto-howl-weapon`)**: mounted symmetrically on shoulder pads, firing alternating 2-shot bursts (`26f` reload, `168f` range) of icy-blue electric arcs (`55` direct arc dmg, `24` splash + `2× 18`-dmg forked sparks, applying `2s` `shocked` status).

  ![Magneto Howl mech firing high-voltage blue arc railgun bolts in combat](docs/releases/v2.1.15/01-magneto-howl-combat.jpg)

### 3. Production, Tech Tree & Developer Settings
- **Ground Factory & Ilmenite Reducer**: added `magneto-howl` plan to vanilla `ground-factory` (`35s`: `60` Silicon, `45` Steel Plate, `30` Bronze Plate, `20` Wafer); removed `60` Titanium and `30` Bronze Plate from `ilmenite-reducer` build cost (now `60` Silicon + `40` Metaglass + `45` Steel Plate).
- **Tech Tree Reorganization & Item Cleanup**: reorganized Taiyin's tech tree into **8 main trunks** (splitting Smelting & Fabrication from Mining & Power) and restructured Resources under `iron` into 4 authentic crafting chains; removed unused `plant-fiber` item and tech node.
- **In-Game "Galaxy Mod" Developer Settings**: added `galaxy-dev-mode`, live Campaign Sandbox Mode (`galaxy-dev-campaign-sandbox`), one-click unlock for all `150` Galaxy Mod entries, one-click capture for all `92` Taiyin sectors, and one-click Taiyin progress reset without affecting Serpulo or Erekir.

### 4. Taiyin Campaign Wave Rework (Full Serpulo + Erekir Endgame Tech Baseline)
- **Preserved all existing terrain, ore veins, and buildings**:
  - **Crash Landing (`crash-landing.msav`)**: `captureWave = 40`, `difficulty = 5`, dynamic pacing (`2` min W1–20, `1` min W21+), starter-only W1–10 escalating to Wave `40` multi-domain T5 finale.
  - **Lunar Rift (`lunar-rift.msav`)**: `captureWave = 35`, `difficulty = 8`, `70s` spacing; opens T3 + Magneto Howl, shifting into T5 bosses every 5 waves from W10 and culminating in `psionic-reign`.
  - **Far Side Citadel (`far-side-citadel.msav`)**: dual-spawn two-front survival (`captureWave = 40`, `difficulty = 10`, `65s` spacing) splitting flagship bosses across North/East spawns cleanly up to the Wave `40` `eradicator` + `striker` + `psionic-reign` finale.

---

## [V2.1.14] - 2026-12-17

### 1. New Buildings & Thermal Chemistry
- **2×2 Multi-Recipe Biochemical Plant (`biochemical-plant`)**: `210/s` power, switches between Bio-Gel (`24/s` Ethylene + `2` Spore Pod → `1` / `6.0s`), Thread (`3` Spore Pod → `2` / `1.0s`), and Paper (`2` Spore Pod + `15/s` Water → `2` / `1.33s`), with recipe-tinted diamond chamber and bioluminescent effects.

  ![2×2 Multi-Recipe Biochemical Plant showcasing all 3 production lines](docs/releases/v2.1.14/01-biochemical-plant.jpg)

- **1×1 Undirected Copper Heat Pipe (`copper-heat-pipe`, Distribution)**: no rotation required, auto-tiling across 6 undirected shapes, tap any node to toggle only its connected sides (saved in worlds/schematics), universally connects to vanilla and modded heat consumers/producers with lossless demand-based distribution across Moon, Serpulo, and Erekir.
- **3×3 Coal Liquefaction Crucible (`coal-liquefaction-crucible`, `HeatCrafter`)**: `12` heat (up to `200%` overheat) + `180/s` power, `4/s` Coal + `6/s` Hydrogen → `9/s` Oil, with vanilla-style directional side heat-input glow.

  ![Copper Heat Pipe feeding 3×3 Coal Liquefaction Crucible producing synthetic Oil](docs/releases/v2.1.14/02-coal-liquefaction-crucible.jpg)

- **3×3 Heated Multi-Recipe Energetic Fuel Blender (`energetic-fuel-blender`, `HeatMultiRecipeCrafter`)**: `8` heat (up to `200%` overheat) + `240/s` power, `2/s` Aluminum + `18/s` Refined Fuel → `18/s` Thermite Fuel, featuring a submerged dark-steel impeller, synchronized center & 4-corner glass working-state visuals, and directional side heat-input glow.

  ![Copper Heat Pipe feeding 3×3 Energetic Fuel Blender producing Thermite Fuel](docs/releases/v2.1.14/03-energetic-fuel-blender.jpg)

### 2. New Resources, Fluids & Units
- **Bio-Gel (`bio-gel`)**: boosts vanilla Cultivator (`cultivator`) efficiency by `+240%` for `10s` per unit while keeping full save/schematic compatibility.
- **Polyethylene Insulation Plate (`polyethylene-insulation-plate`)**: added as the 3rd recipe on Polymer Compressor (`12/s` Ethylene + `2` Coal + `2` Aluminum → `2` / `1.5s`).
- **Thermite Fuel (`thermite-fuel`)**: added as Cinder turret's upgraded ammo (~`+60%` over Refined Fuel: `22.5` direct dmg, `0.72` knockback, `12.8s` white-hot fire patch dealing `19.5`/`13` tick dmg + `9.6s` burning / `2.4s` melting).
- **3 Taiyin Psionic-Reinforced Mechs** (psionic cyan-blue recolor + custom projectile FX):
  - **Psionic Dagger (`psionic-dagger`)**: `300 HP`, `3` armor, `0.78` speed, `18` dmg (`228f` range), built in Ground Factory with `6/s` Psionic Fluid;
  - **Psionic Fortress (`psionic-fortress`)**: `1,980 HP`, `16` armor, `0.66` speed, `40+152` splash (`360f` range), upgraded via Multiplicative Reconstructor (`3` Psionic Modules);
  - **Psionic Reign (`psionic-reign`)**: `57,600 HP`, `54` armor, `0.62` speed, `168` main dmg splitting into `5×36` frags (`297f` range), upgraded via Tetrative Reconstructor (`120` Psionic Modules).

  ![Psionic Reign firing piercing cyan-blue bolts and splitting fragments in combat](docs/releases/v2.1.14/04-psionic-reign-combat.jpg)

### 3. Tech Tree, UI & Planetary Integration
- **Tech Tree Recipe Branch (`Recipe Research`)**: added as the 7th trunk governing multi-recipe factories — campaign mode starts with basic starter recipes only while 8 advanced recipes unlock via tech research; custom & sandbox modes unlock all recipes by default.
- **Build Menu Per-Planet Filter Bar & Cross-Planet Moon Support**: added a left vertical planet filter bar (`GalaxyPlacementFragment`) and enabled all planet items, liquids, blocks, and units (including Erekir) on Taiyin maps.
- **In-Game Changelog Mobile Wrap Fix**: disabled horizontal overflow in `ChangelogBlock` and bound text column widths dynamically so mobile screens wrap cleanly without clipping text or icons.

### 4. Visuals & Removed
- **Redrew 3×3 Ilmenite Reducer (`ilmenite-reducer`)**: reworked hull, 4-blade impeller (`-rotator`), and pixel-art dual-tone glow (`-glow`) to official Mindustry Wiki & vanilla 96×96 factory standards.
- **Removed**: removed Web Weaver (`web-weaver`), Paper Mill (`paper-mill`), and Oxygen Generator (`oxygen-generator`), and temporarily removed Aluminum Can Factory (`aluminum-can-factory`), Aluminum Can (`aluminum-can`), and Oxygen Tank (`oxygen-tank`) (all sprite assets preserved).

---

## [V2.1.13] - 2026-12-15

### 1. New Blocks & Turrets
- **3×3 Wireless Liquid Distribution Tower (`liquid-distribution-tower`)**
  - Power `210/s`, capacity `600`, wirelessly balances liquid across up to `16` targets within an `18`-tile radius (`180/s` total output, `60/s` per target);
  - Tap-to-toggle connections (auto-links all on first placement, double-tap to link/clear all; automatically filters out conduits, bridges, and tanks).
- **5×5 Catalytic Oil Refinery (`catalytic-refinery`)**
  - Power `480/s`, inputs `36/s` Oil + `24/s` Water, outputs `2/s` Coal + `24/s` Ethylene (gas) + `30/s` Refined Fuel;
  - 4-sided adjacent fluid outlets (rotatable: relative sides `0/1` output Ethylene, `2/3` output Refined Fuel), continuing operation while any output has space.
- **3×3 Multi-Recipe Polymer Compressor (`polymer-compressor`)**
  - Power `270/s`, tap to switch recipes:
    - `12/s` Ethylene + `2` Iron → `2` Plastanium (`1.0s`);
    - `12/s` Ethylene + `12/s` Water → `2` Plastic (`1.0s`).
- **3×3 Liquid Flamethrower Turret Cinder (`cinder`)**
  - Range `21.5` tiles (`172f`, slightly shorter than vanilla Tsunami `190f`), ground-only, `extinguish = false`;
  - Dual liquid ammo whose slow projectiles ignite the floor on hit or landing:
    - **Refined Fuel**: `14` direct damage, `0.45f` knockback, `8`-second floor fire patch (`12` enemy unit dmg / `8` enemy block dmg per `10 ticks` + burning/melting);
    - **Vanilla Slag**: `7` direct damage, `0.30f` knockback (slightly lighter), `4`-second floor fire patch, `3`-second burning status.

### 2. New & Updated Resources / Fluids
- **New Gas Ethylene (`ethylene`)**: pale-green gas (`gas = true`), flammable and mildly explosive.
- **New Item Plastic (`plastic`)**.
- **Renamed Fuel (`fuel`) to Refined Fuel with new `32×32` amber-orange sprite** (retains internal ID `fuel` for full save and Fuel Generator compatibility).

### 3. Core Systems & Tech Tree
- **Upgraded `MultiRecipeCrafter`**: supports per-recipe liquid/gas inputs and zero-item pure-fluid recipes, integrated with `ItemRecipeDatabase.java`.
- **Reorganized Taiyin Tech Tree (`GalaxyTechTree.java`)**: reordered the 6 main trunks, moved `adaptiveArmorWall` under `largeHeavySteelWall`, and linked `liquidDistributionTower`, `catalyticRefinery`, `polymerCompressor`, `cinder`, `ethylene`, and `plastic`.

### 4. Removed
- **Removed legacy 3×3 Oil Refinery (`oil-refinery`)** (retained original `oil-refinery*.png` sprite assets; Refined Fuel production is now handled by the 5×5 Catalytic Oil Refinery).

---

## [V2.1.12] - 2026-12-14

### Added
- **Added 3×3 Monochrome Phase-Wall Style Adaptive Armor Wall (`adaptive-armor-wall`, `6,500` HP)**:
  - Tracks hits within a 3-second (`180 ticks`) sliding window with a stricter peak threshold: starts at **10%** damage reduction and scales up to **75%** at **`32` hits / 3s**, decaying back to `10%` when attacks stop.
  - Requires continuous **Psionic Fluid** supply whose consumption scales with active damage reduction (`0.6/s` at 10% up to `6.0/s` peak at 75% DR; zero DR when dry).
  - Upon reaching **75% max DR**, projects a small `6.0`-tile hexagonal **force field** with **`900` shield capacity** consuming `270/s` power continuously: fades out `5s` after attacks cease, or enters an **`8s` cooldown** if depleted before it can deploy again.
  - Redrawn `96×96` `D4`-symmetric diagonal/octagonal monochrome 3-tone vanilla Phase-Wall style sprite (`#efe4ce/#eccb9c/#deaa7e`) eliminating boxy rectangular blocks, with subtle additive inner groove glow.
- **Vanilla-Style Sector Icons for All 3 Taiyin Campaign Maps**:
  - Added `sector-galaxy-crash-landing.png` (bright lunar highland ridges, regolith drift, and impact crater), `sector-galaxy-lunar-rift.png` (dark basalt plateaus cleft by an S-shaped frozen polar ice canyon), and `sector-galaxy-far-side-citadel.png` (complex crater with cyan psionic ring lake around central spire and northern crimson enemy citadel) under `assets/sprites/ui/`, replacing the placeholder terrain wireframe icons in the Core Database and Tech Tree.
- **Iron Ammo (`iron`) for Vanilla `Duo` and `Salvo`**:
  - Registered `GalaxyItems.iron` as ammo on vanilla `Blocks.duo` (`15` damage, `2×` ammo multiplier) and `Blocks.salvo` (`25` damage, `2×` ammo multiplier), inflicting `iron-impact` slow (`0.9×` target movement speed) on hit.

### Changed
- **Temporarily Removed Psionic Fluid (`psionic-fluid`) Flammability**: Removed `flammability` from `psionic-fluid` to prevent widespread accidental fires around psionic pools and defense lines; logged in `TODO.md` for future redesign.
- **Lithography Machine Center Rework & Cleanroom Region Color-Shift Effects**:
  - Replaced the generic spinning rotator and smelter smoke (`Fx.smeltsmoke`) with a cohesive vanilla-styled center (**5px dark octagonal trench + solid beveled central steel stage with a crisp 6×6 center optical lens eye** on the approved v6 outer housing), backed by 4 narrow optical channel masks (`-glow1`..`-glow4`).
  - Implemented **per-tier multi-stop gradients, slow-to-fast accelerating charge & craft impact discharge (`DrawLithoExposure`)**:
    - Dedicated 4-stop color ramps per process node: `100nm` deep teal -> emerald -> electric lime; `10nm` deep cobalt -> cyan -> ice white; `1nm` deep UV indigo -> EUV violet -> hot magenta.
    - While running, charge accelerates nonlinearly (`p^2.25`) from outer slits (`-glow1`) through the thin collar (`-glow2`) and trench ring (`-glow3`) into the `6×6` center optical lens (`-glow4`), culminating in an instantaneous multi-zone overdrive impact flash (`craftImpact`) and snappy `pow4Out` octagonal shockwave (`lithoCraftFx`).
- **Simplified Top-Left Lunar HUD Widget**:
  - Trimmed the Moon HUD overlay to display only lunar day/night time (phase + countdown + progress bar) and ambient temperature, removing the extra solar/water/gravity/pressure text rows (background simulation systems remain intact).
- **Balanced Thunder (`thunder`) Homing Arrow Count & Tracking Range**:
  - Increased arrow spawn interval from `10f` to `22f` (8 arrows per orb instead of 18) and reduced `thunderMissile` lifetime to `85f` with `15f` homing delay and `180f` (22.5 tiles) tracking range.

### Fixed
- **Fixed Thunder (`thunder`) Turret Sound Lacking Crispness**:
  - Switched turret firing sound from the 3.29s long-tail `arc-zap` loop (which muddied the 2.0s reload cycle) to crisp high-pitched `Sounds.shootSmite` (`pitch 1.12–1.26`).
  - Overrode `thunderMissile`'s inherited `Sounds.explosion` boom (from `MissileBulletType`, multiplied 18× per volley) with a crisp electric snap (`Sounds.shockBullet`, `volume 0.35`, `pitch 1.25 ± 0.15`, `despawnSound = Sounds.none`).
  - Added crisp electric arc impact (`Sounds.shootArc`, `volume 0.65`, `pitch 1.20 ± 0.12`) and electric discharge burst (`Sounds.blockExplodeElectric`) on `thunderMain`.

### Removed
- **Removed `Diamond` item (`diamond`) and `Diamond Ore` block (`ore-diamond`)**:
  - Removed item/block definitions, Moon tech tree wrapper, and Moon planet generator diamond veins while **retaining original sprite PNGs** (`diamond.png` and `ore-diamond*.png`). No crafting/turret/unit recipes used diamond (wafer synthesis was already consolidated to Silicon + Cryofluid in `V2.1.10`).
- **Temporarily Removed Iron Mechanical Parts Chain (Retaining All Sprites)**:
  - Removed items `iron-rod`, `iron-blade`, `iron-rotor` and factories `iron-roller`, `blade-manufacturer`, `rotor-assembler`, along with their tech tree nodes and bundle entries, while keeping all 11 original sprite PNGs untouched.
  - Updated build requirements: removed `iron-rod` from `heavy-steel-drill`, removed `iron-rotor` from `psionic-reactor`, and replaced `iron-rotor` on `charge-beam-small` with `30 Steel Plate + 45 Copper` (alongside `30 Wafer`).

---

## [V2.1.11] - 2026-12-13

### Fixed
- **Fixed vanilla sandbox blocks disappearing from the build menu on vanilla maps in custom sandbox mode**:
  - Previously `GalaxyTechTree` added `GalaxyPlanets.moon` to the `shownPlanets` set of vanilla `Blocks.itemSource`, `itemVoid`, `liquidSource`, `liquidVoid`, `powerSource`, `powerVoid`, `payloadSource`, and `payloadVoid`. Because their `shownPlanets` is intentionally empty to represent universal visibility across all planets, turning it into `{moon}` hid those blocks on Serpulo and Erekir maps.
  - Removed those 8 universal sandbox blocks from `allowVanillaOnMoon(...)` so `shownPlanets` stays empty and `isOnPlanet(...)` returns `true` across Serpulo, Erekir, Moon, and custom maps.

---

## [V2.1.10] - 2026-12-13

### Added
- **Upgradeable Process Facility — 3×3 Lithography Machine (`lithography-machine`) & 3 Microelectronic Items**:
  - Features redesigned vanilla-blending `96×96` `D4`-symmetric layered sprites (6-color Serpulo steel & optical titanium-indigo, 45° chamfered octagonal aperture, solid dark edge clamps, 4-quadrant segmented capacitor pods, rotating octagonal reticle, and process-colored nozzle glow overlay) alongside 3 chunky vanilla-style `32×32` 3D-extruded slab item sprites (Circuit Board, Microchip, High-End Processor).
  - Supports in-place tier upgrades using core resources and switching between unlocked process nodes (blueprints cannot copy unlocked upgrade tiers), all powered by **Wafer + Water**:
    - **`100nm` Node (Base)**: `2 Wafer + 12/s Water + 240/s Power -> 1 Circuit Board` (`1.5s`)
    - **`10nm` Node (Tier 1)**: `3 Wafer + 18/s Water + 420/s Power -> 1 Microchip` (`2.0s`)
    - **`1nm` Node (Tier 2)**: `4 Wafer + 24/s Water + 720/s Power -> 1 High-End Processor` (`2.5s`)
  - Fully integrated into `ItemRecipeDatabase` for Core Database Produced By / Consumed In inspection.
- **New 2×2 RA2-Inspired Defense Turret — Prism Tower (`prism-tower`)**:
  - Omnidirectional silver-white & cobalt `64×64` prism spire turret attached to the energy turret branch.
  - **Connected-Network Single-Attacker Arbitration & Multi-Hop Relay**: Uses full-component BFS so strictly one frontmost tower attacks across an entire connected Prism Tower network, while up to 8 friendly Prism Towers within 18 tiles form a multi-hop relay tree streaming energy beams & orbs (**+100% power** and expanded blast radius per link; back-line towers reliably relay even with no enemies in their own range, and trigger a synchronized chain flash on firing).
  - **Circular Target-Point AoE Detonation**: Fires a blinding white-cyan main beam that unleashes a clean expanding circular shockwave and energy blast clouds at the target coordinates (vanilla Hail/Surge-style blast visuals), dealing heavy AoE damage to ground and air targets.

### Changed
- **Ultimate Solar Generator Upgraded & Renamed to Ultimate Solar Battery Panel (`SolarBatteryPanel`)**:
  - Retains full `1080/s` solar generation while adding **`40,000` buffered battery capacity** (registers in both `PowerGraph.producers` and `PowerGraph.batteries`, showing separate live power output and stored charge bars).
- **Consolidated Wafer Production — Wafer Slicer (`wafer-slicer`) & Unified Wafer (`wafer`)**:
  - Merged `Primary Wafer` and `Advanced Wafer` into a single `Wafer` item and replaced both legacy wafer synthesizers with `Wafer Slicer` (reusing Advanced Wafer Synthesizer sprites; recipe: `3 Silicon + 6/s Cryofluid + 120/s Power -> 2 Wafer` in `1.5s`).
  - Replaced all references to `primary-wafer` and `advanced-wafer` across factories, turrets, unit plans/reconstructors, and upgrade costs with `Wafer`, and updated the Moon tech tree.
- **Thunder Turret (`thunder`) Attack Rework**:
  - Now fires a heavy piercing **Lightning Orb** with dual counter-rotating electric rings and corona effects.
  - While advancing, the orb continuously launches the original **Homing Electric Arrows (`thunderMissile`)** with its classic hex trails and arc lightning effects.

---

## [V2.1.9] - 2026-12-11

### Added
- **Core Database Item Recipe Lookup System (`ItemRecipeDatabase` & `ItemRecipeInfoDialog`)**:
  - When inspecting any item in the Core Database, automatically adds **Produced By** and **Consumed In** sections below Purpose and General.
  - Each recipe card directly displays the producing/consuming **factory/ore/generator/unit-factory sprite** alongside visual `[Inputs] -> [Outputs]` icons and craft duration.
  - Automatically indexes all vanilla and mod recipes across `MultiRecipeCrafter`, `MultiSandConsume`, standard crafters, separators, wall crafters, ore mining (with compatible drill icons), frackers, power generators, unit factories, and dynamic reconstructors.
  - Every factory, item, liquid, and unit icon inside recipe rows is clickable for instant cross-navigation within the Core Database.

---

## [V2.1.8] - 2026-12-11

### Added
- **Multi-Recipe Stamping Press (`stamping-press`) & High-Speed Stamping Press (`high-speed-stamping-press`)**:
  - Both built on `MultiRecipeCrafter` with the visual icon-based recipe selector, blueprint config copy, and automatic residue clearing:
  - **Stamping Press** (`2×2`, using the original 10-frame animated Steel Compressor sprites):
    - `2 Steel -> 1 Steel Plate` (`2.0s`)
    - `2 Tin -> 1 Tin Plate` (`1.5s`)
    - `2 Bronze -> 1 Bronze Plate` (`1.5s`)
  - **High-Speed Stamping Press** (`3×3`, using the original Steel Plate Compressor sprites):
    - `2 Steel Plate + 1 Surge Alloy -> 2 Dense Steel Plate` (`1.5s`)

### Changed
- **Steel Smelter Upgraded & Renamed to Multi-Recipe Smelter (`MultiRecipeCrafter`)**:
  - Keeps existing block ID for seamless save compatibility; clicking the block opens a visual icon-based recipe selector (`[Item A] + [Item B] -> [Item C]`) supporting blueprint config copy and automatic residue clearing:
    - `2 Iron -> 1 Steel` (`1.0s`)
    - `1 Iron + 1 Coal -> 2 Steel` (`1.0s`)
    - `3 Copper + 1 Tin -> 4 Bronze` (`1.5s`)
- **Consolidated Legacy Crafters**:
  - Removed `bronze-foundry`, `steel-compressor`, `steel-plate-compressor`, `tin-compressor`, and `bronze-compressor` registrations in favor of the new Smelter, Stamping Press, and High-Speed Stamping Press; re-linked downstream tech tree nodes cleanly while preserving original sprite assets.
- **Updated Campaign Map 3 (`far-side-citadel.msav`)**:
  - Replaced `Far Side Citadel` with the updated editor revision and bumped `MAP_PREVIEW_REV` to `2.1.8` to automatically refresh cached map previews in-game.
- **All Vanilla Sand Recipes Accept Both Sand & Moon Sand (`MultiSandConsume`)**:
  - Extended `MultiSandConsume` across every vanilla block that consumes `Sand` (**Silicon Smelter, Silicon Crucible, Silicon Arc Furnace, Kiln, Phase Weaver, Phase Synthesizer, Pyratite Mixer, Slag Centrifuge, Oil Extractor**), allowing seamless input of either standard Sand or Moon Sand with dual-recipe stat displays.
- **Polaris Turret Resized to `4×4` with Native `128×128` Sprites**:
  - Upgraded `polaris` from `2×2` to `4×4` and redrew native `128×128` `polaris.png` and aligned `polaris-heat.png` preserving its iconic icy-cyan twin-rail barrel, swept coil wings, hexagonal core, and blade fins.

---

## [V2.1.7] - 2026-12-10

### Added
- **Cross-Planet Logistics — 5×5 Interplanetary Launch Pad & Landing Pad**:
  - **Interplanetary Launch Pad (`interplanetary-launch-pad`, `5×5`)**: Breaks the vanilla single-planet launch pad restriction with a multi-planet sector selector supporting **any captured base on any planet** (Serpulo, Moon/Taiyin, Erekir, etc.). Launches `250`-item heavy cargo rockets every `20s` (`12.5/s`) using `720/s` power, with independent per-pad targeting and blueprint config copy.
  - **Interplanetary Landing Pad (`interplanetary-landing-pad`, `5×5`)**: Power-only electromagnetic deceleration deck capable of receiving any unlocked item from any other planet, featuring live incoming cargo quick-pick UI, high-speed 4-edge unloading, and a persistent cross-planet ledger (`InterplanetaryLogisticsSystem`) so in-transit payloads survive sector switches and restarts.
- **Planetary Gravity System (`PlanetaryGravitySystem`)**:
  - Earth and all vanilla/unregistered planets default to **`1g`** (`9.81 m/s²`) with zero gameplay impact.
  - **Moon (Taiyin)** is configured to **`1/6g`** (`~1.62 m/s²`); gameplay effects are currently pending, with planet registry API and live HUD display on Moon.
- **Planetary Atmospheric Pressure System (`PlanetaryAtmosphereSystem`)**:
  - Earth and all vanilla/unregistered planets default to **`1 atm`** (`101,325 Pa`) with zero gameplay impact.
  - **Moon (Taiyin)** uses real NASA / Apollo 17 lunar exosphere data (**`3e-15 atm`**, `~3×10⁻¹⁰ Pa`, ultra-high vacuum); gameplay effects are currently pending, with live HUD display on Moon.
- **High-Resolution Tech Tree Diagram (`tech-tree.png`)**:
  - Generated an HD tech tree diagram in the project root showcasing all 108 nodes with authentic in-game sprites, unlock prerequisites, and lunar environment specs.

### Changed
- **Unified Chinese Planet Name (`太阴星`)**:
  - Updated all Chinese localization entries (`planet.galaxy-moon.name`, `techtree.moon`, mod metadata, sector descriptions, in-game changelog) and documentation to consistently use **太阴星**.

---

## [V2.1.6] - 2026-12-10

### Changed
- **Vanilla-Style Tech Tree Layout (`GalaxyTechTree`)**:
  - Reorganized the Taiyin (Moon) tech tree from 25 scattered root children into **6 clean vanilla-style main trunks** radiating directly from the root:
    1. **Logistics, Storage & Cores** (`heavy-steel-conveyor` → bridges, vaults, cores, projectors)
    2. **Mining, Industry & Power** (`steel-drill` → drills/extractors, power generators, full smelting/ISRU/wafer crafting tree)
    3. **Defense & Turrets** (`charge-beam-small` → wall branch, energy/laser turret branch, ballistic turret branch)
    4. **Units & Factories** (`drone-factory` → T1–T5 drone chain + Taianer/Prasko platforms)
    5. **Campaign Sectors** (`crash-landing` → `lunar-rift` → `far-side-citadel`)
    6. **Resources** (`iron` → all Galaxy items & liquids under one unified resource branch)
- **All 3 Campaign Maps Contain Ilmenite**:
  - Added **Ilmenite (`ore-ilmenite`)** veins to Map 1 (`crash-landing.msav`) so all 3 Moon campaign sectors now feature Ilmenite deposits; bumped `MAP_PREVIEW_REV` to auto-refresh cached thumbnails.

---

## [V2.1.5] - 2026-12-10

### Added
- **Lunar Ambient Temperature System (Exclusive to Planet Moon)**:
  - Added real-time lunar ambient temperature simulation (`~ -175°C` freezing lunar night to `~ +135°C` hot lunar noon) exclusively on **Planet Moon** (Serpulo and Erekir remain untouched).
  - Integrated smooth per-day (`±26°C`) and sub-day (`±12°C`) randomized thermal drift so the same time of day never repeats the exact same fixed temperature across different days or playthroughs.
  - Displayed live ambient temperature (color-coded from icy blue to warm amber) and the live Water Extractor efficiency multiplier directly inside the top-left lunar HUD panel alongside the day-night clock.
  - Linked **Water Extractor (`water-extractor`)** efficiency on Moon to ambient temperature via `efficiencyScale()` (higher temperature → higher efficiency, smoothly spanning `15%` in extreme lunar cold up to `185%` in peak lunar heat; vanilla planets remain `100%`).

---

## [V2.1.4] - 2026-12-10

### Changed
- **Ilmenite Reduction Furnace (`ilmenite-reducer`) Continuous Overflow Operation**:
  - Updated `ilmenite-reducer` so it continues running even when any individual output (`Titanium`, `Iron`, or `Water`) reaches capacity, safely discarding overflow for the full output while continuing to produce the remaining outputs.
- **Replaced Iron Drill with Steel Drill (`steel-drill`)**:
  - Removed `iron-drill` and replaced it with `steel-drill` (identical stats: `size = 2`, `health = 400`, `tier = 3`, `drillTime = 200f`, water boost; build cost changed from `24 Iron` to `24 Steel`).
- **Campaign Map Ore Balance & Scarcity**:
  - Restricted native **Iron** and **Titanium** deposits across all 3 Moon campaign maps to strictly **2–3 veins** each (encouraging Ilmenite Reduction Furnace production).
  - Drastically reduced **Diamond** vein count and per-vein tile count (2–3 tiny veins of ~10 tiles each on campaign maps; scarcer threshold in procedural sectors).
- **Smooth Vanilla-Style Sprite Redraws & 4 Tin Ore Variants**:
  - Redrew `ilmenite`, `ore-ilmenite1..3`, lunar floors (`lunar-basalt`, `dark-regolith`, `lunar-ice`, `psionic-pool`), and 4 smooth native-32px **Tin Ore** variants (`ore-tin1..4`, `variants = 4`).
  - Redrew `ilmenite-reducer` (`96×96`) with 100% 4-way (`D4`) central symmetry.

### Fixed
- **Stale Campaign Map Previews**: Added automatic map preview cache invalidation & regeneration (`GalaxyMod.refreshStaleMapPreviews()`) on version upgrades so the 3 Moon campaign maps immediately display updated thumbnails instead of old cached previews.

---

## [V2.1.3] - 2026-12-10

### Added
- **New Lunar Mineral — Ilmenite (`ilmenite` & `ore-ilmenite`)**:
  - Hardness tier `4` (Laser Drill tier), custom `32×32` metallic crystal item sprite and 3 high-contrast ore variants (`ore-ilmenite1..3.png`).
  - Added to Moon campaign sectors (`Lunar Rift` Tier 2 and `Far Side Citadel` Tier 3) and procedural Moon sectors (`MoonPlanetGenerator`).
- **New 3×3 Factory — Ilmenite Reduction Furnace (`ilmenite-reducer`)**:
  - Reduces `2 Ilmenite` + `168/s Power` every `1.25s` into `1 Titanium`, `1 Iron`, and `15/s Water`.
  - Features pixel-exact `96×96` 3-state relief layered sprites (`-bottom`, live water tile, `-rotator`, main shell, and `-glow` additive thermal/condensation effect).
- **Multi-Recipe Vanilla Silicon Crafters (`MultiSandConsume`)**:
  - Upgraded vanilla `silicon-smelter`, `silicon-crucible`, and `silicon-arc-furnace` into dynamic multi-recipe factories accepting both standard `Sand` and `Moon Sand` interchangeably to produce Silicon.

### Changed
- **Lunar Aridity — 1% Water Extractor Efficiency**:
  - Set `Attribute.water = -0.99f` across dry lunar terrain (`moon-stone`, `moon-crater`, `moon-sand-floor`, `lunar-basalt`, `dark-regolith`) so Water Extractors operate at **1%** efficiency on dry moon rock (while `lunar-ice` remains a rich polar ice source and the new `ilmenite-reducer` produces `15/s` water from ilmenite anywhere). Added `Env.groundWater` to Moon's `defaultEnv` so Water Extractors remain buildable on Taiyin.

---

## [V2.1.2] - 2026-12-10

### Added
- **Dynamic Lunar Day-Night Cycle (Exclusive to Planet Moon / `LunarDayNightSystem`)**:
  - Added a smooth 8-minute day-night cycle (`Dawn` → `Lunar Day` → `Dusk` → `Lunar Night`) exclusively on **Planet Moon** (campaign sectors, procedural sectors, and Moon custom maps). Vanilla planets (**Serpulo** and **Erekir**) remain completely untouched.
  - Dynamically transitions `state.rules.ambientLight` through silver-violet twilight into deep starlit lunar night (max darkness `0.84`, keeping terrain readable while turrets, reactors, and energy beams glow vividly).
  - Dynamically scales solar generator efficiency from **160%** at peak Lunar Day smoothly down to **0%** during deep Lunar Night, making batteries and fuel/psionic power strategic for night survival.
  - Driven by `state.tick` so it pauses cleanly, persists across saves, and stays synced in multiplayer.
  - Added a compact bilingual HUD lunar clock below the wave panel (visible only on Moon) showing phase name, countdown timer, progress bar, and live solar percentage.

### Fixed
- **Serpulo Items & Liquids on Moon**: Added `Planets.moon` to `shownPlanets` for all 16 Serpulo items (`Items.serpuloItems`) and 4 Serpulo liquids (`water`, `slag`, `oil`, `cryofluid`), plus `illuminator`, logic blocks, and vanilla unit factories, so sorters and unloaders on Moon display both Serpulo and Galaxy items.

---

## [V2.1.1] - 2026-12-10

### Added
- **Complete English Localization Across Entire Mod**:
  - Added dynamic localization in `GalaxyMod.init()` for mod list metadata (`mod.galaxy.name`, `mod.galaxy.subtitle`, `mod.galaxy.author`, `mod.galaxy.description`), so English players see **Galaxy** and full English details in the Mods menu while Chinese players see **星系**.
  - Externalized all hardcoded Chinese entries in the in-game **Changelog Database** (`ChangelogBlock`) to `Core.bundle` with complete English & Chinese translations.
  - Added missing `techtree.moon` localization key (`Moon` / `太阴星`).
  - Added full English and Chinese `.description` entries for both status effects (`plasma-burn`, `electro-shock`) and all 14 lunar environment/ore blocks.
  - Added English project documentation ([README_en.md](README_en.md)) linked from [README.md](README.md).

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
  - Added Chinese (`太阴星`) and English (`Moon`) names/descriptions for the planet, 7 environment blocks, and 3 campaign sectors.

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
