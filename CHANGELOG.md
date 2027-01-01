# Changelog — Galaxy Mod

[简体中文](CHANGELOG_zh_CN.md) | **English**

All notable changes to **Galaxy Mod** (native Java rewrite for Mindustry v8.0 / build `160.8`) are documented in this file.
Versioning follows `V2.x` for major updates and `V2.x.y` for minor fixes/updates.

---

## [V2.2.1] - 2027-01-01 — Aerobic Greenhouse, Hand-Edited Serpulo Maps & Polish

### 1. New Building & Balance Changes
- **New 2×2 Aerobic Greenhouse (`aerobic-greenhouse`)**:
  - Sealed pressurized oxygenated spore cultivation greenhouse (`320 HP`, costs `35` Metaglass, `30` Silicon, `25` Steel Plate, `15` Bronze Plate; draws `150/s` power, `24/s` Water, `2/s` Ozone). Operates without requiring `Env.spores` (works on Taiyin and other airless worlds while retaining spore-floor affinity on Serpulo).
  - Outputs **`3` Spore Pods per `3.33s` (`200` ticks)** (`0.9/s` base, `1.5×` vanilla Cultivator); accepts **Bio-Gel** for a `+240%` efficiency boost (`10s`).
  - Mounted under vanilla Cultivator on Serpulo's Tech Tree (requires Salt Flats + Electrolyzer), with two-layer sprites and procedural chamber visuals (pool, breathing spore buds, diagonal ozone plumes, bubbles).
- **Hand-Crank Generator (`hand-generator`) Build Cost**: changed from `36 Copper / 54 Lead` to **`30 Copper / 20 Iron / 40 Lead`**.
- **Renamed Smelter (`galaxy-steel-smelter`) to Metal Smelter**: updated recipe descriptions; internal ID and recipes unchanged (save-compatible).

### 2. Serpulo Hand-Edited Campaign Maps & Tutorial
- **Added 3 hand-edited Serpulo main campaign overrides (`assets/maps/serpulo/`)**: `groundZero.msav` (+24 hand-placed Iron), `frozenForest.msav` (+160 Iron and terrain edits), and `crateredBattleground.msav` (+131 Iron); bumped `MAP_PREVIEW_REV = "2.2.1-serpulo2"`.
- **Non-Destructive Hot-Refresh & Legacy Ore Cleanup (`SerpuloPresetSync`)**:
  - Disabled automatic Galaxy ore injection across all `29` named Serpulo main presets and cleaned up previously auto-generated Galaxy ores from the `27` unedited main presets (procedural and hidden community sectors retain companion ore generation).
  - Existing saves entering hand-edited presets sync floors, ores, static terrain, and unoccupied `Team.derelict` ruin buildings (preserving rotation, health, and configs) without touching player builds, cores, or capture state.
  - Skipped `Blocks.spawn` and enforced `EnemySpawnFilter.amount` so hot-refresh never restores discarded candidate spawns (affected Frozen Forest saves automatically trim back to `1` spawn).
- **Ground Zero Iron Tutorial**: chained `CoreItemObjective(galaxy-iron, 25)` and world marker `@galaxy.gz.iron` right after the vanilla Lead step in `SerpuloOreIntegration`, moving `mineOver` and downstream Duo guidance after Iron delivery.

### 3. Tech Tree, UI & Compatibility Fixes
- **Serpulo Tech Tree Updates**:
  - Mounted **Ozone, Hydrogen, and Nitrogen** under `Liquids.water` and added Serpulo/Taiyin `shownPlanets` visibility.
  - Gated **Coal-Boosted Steel Smelting (`recipe-coal-steel`)** behind completing **Cratered Battleground**.
  - Streamlined bilingual descriptions for Serpulo's Recipe Research branch root and Iron.
- **Interstellar Fleet HUD & Build Menu Planet Filter Gating**:
  - Hid the top-left Interstellar Fleet HUD in Campaign until Serpulo's Planetary Launch Terminal is captured (stays visible with active ships or inside Space View).
  - Filtered the build menu planet bar in Campaign to visited planets only (`"visited"` save field, cleared on Taiyin reset) and strictly classified blocks by their planet's Tech Tree.
- **Fixed Legacy Thrusters Turning Sideways (`+X`)**: added `"bv": 2` blueprint migration in `SpacecraftBlueprint` and `ThrusterBuild` (`version = 1`) to restore legacy `r=0` downward thrusters to `r=3` (`-Y`) while preserving new 4-way placements.
- **Updated Campaign Notice & Backup Dialog (`SerpuloMigrationBackup`)**: refreshed bilingual notice text, added `NOTICE_REV`, and switched to dynamic mod version lookup.

---

## [V2.2.0] - 2026-12-27 — Serpulo Integration, 8-Sector Taiyin Streamline & Psionic Resonance

### 1. Serpulo Integration, Ores & Tech Tree Overhaul
- **Iron, Tin & Aluminum Companion Ores on Serpulo**:
  - Aligned ore hardness to Serpulo tiers: Iron `hardness = 1` (Copper tier), Tin `hardness = 3` (Titanium tier), and Aluminum `hardness = 4` (Thorium tier).
  - Procedural Serpulo sectors, campaign preset maps, custom Serpulo maps, and legacy Serpulo saves now generate companion veins strictly on empty buildable surface tiles (Copper → Iron, Titanium → Tin, Thorium → Aluminum) without overwriting vanilla ores or buildings, and automatically update sector resource icons.
- **Full Non-Psionic Galaxy Tech Migration to Serpulo (109 nodes)**:
  - Migrated all non-psionic items (22), liquids (3), mining/power/thermal blocks, all non-psionic factories, heavy steel logistics/cores, advanced projectors, T1–T2 DIY spacecraft, non-psionic walls, all 20 non-psionic Galaxy turrets, and non-psionic units/factories into matching vanilla Serpulo Tech Tree branches and Core Database tab while remaining buildable on Taiyin.
  - Removed Heavy Steel Mech (`heavy-steel-mech`) from the Tech Tree to match vanilla core units — it now unlocks automatically with Heavy Steel Core and spawns on respawn.

### 2. Taiyin 8-Sector Campaign Streamline
- **Hardcore Lunar Geology**: removed Copper, Lead, Tin, Coal, native Titanium, Oil, Spores, and open water across all 92 procedural sectors and campaign maps on Taiyin, leaving Moon Sand, Ilmenite, highland Aluminum, rare meteoric Iron, polar Lunar Ice, far-side KREEP Thorium, and exclusive Psionic pools (with sparse natural Psionic Crystal Tree clusters along shores).
- **8-Sector Nonlinear Campaign & 7-Trunk Tech Tree**:
  - Streamlined the campaign into a `1 → 3 → 1 → 2 → 1` multi-branch DAG: `tranquil-landing` → 3 wings (`ilmenite-foundry-yard` / `shattered-watchtower` / `frost-ridge-outpost`) → tri-branch convergence `psionic-abyss` → far-side fork (`thorium-caldera` / `ringwall-bastion`) → finale `taiyin-apex-citadel` (difficulty `5 → 10`, starter beachhead supplies; 4 retired maps safely archived under hidden `legacy-archive` for old saves).
  - Rebuilt `psionic-abyss` central basin islands by converting `6,947` void `space` tiles into walkable layered lunar terrain with rock outcrops, `+52` paired harvestable crystal trees, `+149` boulders, mid-game ore veins, and 3 derelict precursor pumping-station ruins.
  - Reorganized Taiyin's Tech Tree into **7 functional trunks** (Defense, Industry & Power, Interstellar Spacecraft, Taiyin Recipe Research, Units, 8-Sector Campaign, and Materials), pacing all exclusive tech smoothly across 5 stages with the T3 Command Core as the finale reward.
- **Narrative & Core Database Lore**: rewrote Moon's overview and all 8 sector descriptions in austere automated-survey tone paired with gray tactical directives, and authored/harmonized **32+** bilingual Core Database `.details` entries.

### 3. New Buildings, Turrets & Resources
- **Resonant Crystal (`resonant-crystal`) & Field Dissonance (`field-dissonance`)**:
  - `resonant-crystal` (`hardness = 5`, `charge = 1.2`) added to endgame costs for Psionic Shield Amplifier, Psionic Thruster, and T3 Command Core, obtainable via natural harvesting or synthesis.
  - `field-dissonance`: lightweight resonance debuff (`0.75×` speed, `0.85×` damage).
- **2×2 Psionic Crystal Harvester (`psionic-crystal-harvester`)**: twin-beam laser harvester (unlocked after `shattered-watchtower`) targeting natural Psionic Crystal Trees with zero feedstock (`5`-tile range, `120/s` power, `0.40/s` per beam / `0.80/s` total, optional `3.6/s` Cryofluid `1.5×` boost to `1.20/s`), featuring layered violet/cyan beam VFX and a deep focused laser hum loop.
- **3×3 Regolith Electrolytic Smelter (`regolith-smelter`)**: coal-free MRE silicon smelter (unlocked post-`tranquil-landing` + Power Heater), consuming `6` Moon Sand + `450/s` power + `12` heat (up to `200%` overheat) to produce `2` Silicon per `2.0s` (no Slag), with side heat-input and glow layers.
- **3×3 Ambient Thermal Storage Generator (`ambient-thermal-generator`)**: zero-upkeep diurnal ΔT power generator on Taiyin (unlocked after `ilmenite-foundry-yard`, `780 HP`, `960/s` peak); stores heat above `+25°C` during lunar day and discharges steadily below `0°C` across lunar night (`260s` full-load endurance, standby on constant-temp worlds), with persistent stored heat.
- **4×4 Heavy Twin-Rail Turret Harmonic (`harmonic`)**: air/ground defense anchor (`3,520 HP`, `37.5`-tile range, `reload = 6.5` alternating rails, deep Spectre-class roar); fires high-impact dissonance bolts even unpowered (`145` Crystal / `175` Module + `36` splash). Optional `600/s` power activates bold yellow conductive chain lightning (every 4th Crystal: `4` hops / `9` tiles / `88` dmg; every 3rd Module: `6` hops / `11` tiles / `115` dmg, spreading dissonance with a `50%` solo overload burst). Supports Water (`+21%`) / Cryofluid (`+47.3%`) cooling.
- **3×3 High-Arc Resonance Artillery Fracture (`resonance-breaker`)**: mounted under Harmonic (unlocked via `thorium-caldera` & Psionic Module), single-shot air/ground homing lobber (`2,250 HP`, `42.5`-tile range, `450/s` power, `115`-tick reload, standard `15/s` Water/Cryofluid `1.6×` cooling). Prioritizes dissonant foes; catching any dissonant target triggers a circular thinning hollow **Forced Resonance** shockwave (Crystal `9.5` tiles / `230` pierce + `55` aftershock; Module `11.5` tiles / `320` pierce + `80` aftershock) that drops all caught enemies to **10% speed for `0.12s`**.
- **1×1 Undirected Mixed Pipe (`mixed-item-pipe`)** (custom/sandbox/editor only for now): powered undirected mixed-item conduit (`180 HP`, `3/s` power, `60/s` throughput, `12 tiles/s`, `10`-item buffer) with 6 auto-tiling shapes, per-side isolation toggle, adjacent automatic power conduction, 3-tier demand-driven shortest-path routing (consumers > storage/belts > disposal), Erekir-style glass channel sprites, welded tassel-stream ribbons, outer-wall electrophoresis wave, and elastic stalled bouncing.

### 4. Reworks & Balance Adjustments
- **3×3 Psionic Shield Wall (`psionic-shield-wall`) & 2×2 Psionic Shield Amplifier (`psionic-wall-upgrader`) Rework**:
  - **Psionic Shield Wall**: replaced the legacy bullet-shield projectile with a native `ExplosionShield` frontline capacitor bastion (`5,400 HP`, `180/s` power, `8`-tile / `2,400`-HP shield, `120/s` regen, `10s` shatter cooldown, intercepts bullets and explosions). Every `900` dmg absorbed unleashes a `15`-tile Resonance Dissonance Wave (`180` dmg + `5s` dissonance); shattering fires an `18`-tile Overload Backlash Wave (`220–460` dmg + `7s` dissonance + `0.35s` stagger). Optional Psionic Fluid (`4/s`) grants `+50%` shield (`3,600`), `+60%` regen, and `+35%` rebuild speed (save-compatible).
  - **Psionic Shield Amplifier** (renamed from Upgrader): reworked into a `16`-tile passive power relay tower (`300/s` power, new 64×64 + glow sprites) automatically tethering all allied Psionic Shield Walls in range (non-stacking) for `+35%` shield/regen/charge/wave damage and `+2`-tile wave radius (save-compatible).
- **Lithography Machine (`lithography-machine`) & Optional Materials Framework**:
  - Added pressure/gravity efficiency scaling: Serpulo (`1 atm`, `1g`) = `0.60×` (`-40%`), Taiyin (`3e-15 atm`, `1/6g`) = `4.20×` (`+320%` cap), shown live across preview, inspect bar, and Core Database.
  - Moved `10nm` & `1nm` process upgrades to Serpulo's Recipe Research branch (blueprint/eyedropper config copying supported); added `+1 / +2 / +3` Tin input across tiers.
  - Added reusable Optional Materials framework and collapsible build-panel selector: Lithography Machine accepts `20` optional Multilayer Insulation Plates for all-day operation (uninsulated units pause above `30°C`).
  - Renamed Polyethylene Insulation Plate / Heat Shield to **Multilayer Insulation Plate** / **Ceramic Thermal Heat Shield** (IDs preserved for full save compatibility).
- **Fuel Generator (`fuel-generator`) Multi-Fuel Upgrade**: base output doubled from `900/s` to **`1,800/s`** (`12/s` draw, `30` buffer), supporting 4 fuels scaled by flammability: Oil `60%` (`1,080/s`), Ethylene `70%` (`1,260/s`), Refined Fuel `100%` (`1,800/s`), Thermite Fuel `160%` (`2,880/s`), with dynamic fuel-tinted visuals, glow, sparks, and audio.
- **Atmospheric Concentrator (`lunar-atmospheric-concentrator`) Dual-Gas Serpulo Output**: outputs **Nitrogen (`16/s`)** and **Ozone (`4/s`)** simultaneously via rotatable opposite-side outlets on Serpulo (dual bars, color-coded ports, split chamber visuals, non-blocking buffers); Erekir stays `16/s` Nitrogen, Taiyin stays vacuum, vanilla Erekir original untouched.
- **Psionic Fluid (`psionic-fluid`) Ozone Combustion & Coolant Removal**: spontaneously ignites with vanilla fire/fireballs when leaking or ruptured on ozone-atmosphere worlds like Serpulo (manual deconstruction safe; inert in Taiyin vacuum); removed turret cooling boost across all vanilla and modded turrets.
- **Other Adjustments**: Ultimate Injector (`ultimate-injector`) upgraded to `MultiRecipeCrafter` with campaign-unlockable Resonant Crystal synthesis (`6` Moon Sand + `2` Microchip + `18/s` Psionic Fluid → `4` Crystal / `2.0s`, `1,800/s` power); Ilmenite Reducer (`ilmenite-reducer`) gains optional Hydrogen (`6/s`) `2.2×` speed boost; Psionic Extractor (`psionic-extractor`) restricted to `100%` on Taiyin only (`0%` elsewhere); Steel Drill (`steel-drill`) nerfed to `0.75×` mining speed (`1.20/s → 0.90/s` base).

### 5. Spacecraft, Core Systems & Save Backup Tools
- **Pure Launch Pad & 4-Way Rotatable Thrusters**: removed pad-side storage buffers (cargo/fuel ride inside hull storage, save-compatible); Chemical and Psionic Thrusters now rotate 4 ways with live `3`-tile dashed nozzle-clearance previews, directional assembly checks, and directional Space View exhaust plumes/sparks.
- **Automatic Migration Backup & Settings Restore Panel**: automatically backs up settings and top-level saves into `galaxy_backups/pre_serpulo_overhaul_*` on first load with existing Serpulo progress; added **Manual Backup (custom notes), retention limits (migration snapshot always protected), Serpulo/Taiyin sector & tech diffing, deletion, one-click restore (with pre-restore safety snapshot), and Open Backup Folder** in **Settings → Galaxy Mod**, plus Developer **Unlock All Serpulo Sectors & Tech Tree (`272` sectors)**.
- **Core Database "Last Updated" Stat**: injected accurate update dates and versions under General for all **193** Galaxy Mod entries only.
- **Game Version Compatibility**: lowered `minGameVersion` from `160.8` to **`160.0`** to support all Mindustry v8 Build `160.x` patch releases.

### 6. Visuals, Fixes & Removals
- **Sprites**: redrew layered sprites for Cinder (`cinder`) and Psionic Shield Amplifier (`psionic-wall-upgrader`), plus full layered sprites for all new blocks, turrets, items, and status effects.
- **Fixes**: fixed custom/sandbox Taiyin maps being misidentified as Serpulo (auto-detects lunar environment/gravity/pressure/lithography scaling); bumped `MAP_PREVIEW_REV = "2.1.17-moon5"`.
- **Removed / Deferred**: removed environment block Psionic Vent (`psionic-vent`); temporarily removed Item Sharing Core (`item-sharing-vault`) and Advanced Overdrive Projector (`advanced-overdrive-projector`) (sprites and bundle keys preserved).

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
