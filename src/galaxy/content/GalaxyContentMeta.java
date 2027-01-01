package galaxy.content;

import arc.struct.*;
import arc.util.*;
import galaxy.*;
import mindustry.ctype.*;
import mindustry.world.meta.*;

/**
 * Tracks the last-updated date and version for every Galaxy Mod Core Database entry
 * (Items, Liquids, Blocks/Turrets/Environment/Spacecraft/Dev blocks, Units, Status Effects,
 * Planets, Campaign Sectors, and RecipeUnlock nodes).
 * Displayed strictly on Galaxy Mod content inside the Core Database dialog.
 */
public final class GalaxyContentMeta{
    public static final Stat lastUpdatedStat = new Stat("galaxy-last-updated", StatCat.general);

    public static final String DEFAULT_LAST_UPDATED = "2027-01-01 (V2.2.1)";

    private static final String V2_2_1 = "2027-01-01 (V2.2.1)";

    private static final String V2_1_17_DEC25 = "2026-12-25 (V2.2.0)";
    private static final String V2_1_17_DEC24 = "2026-12-24 (V2.2.0)";
    private static final String V2_1_17_DEC23 = "2026-12-23 (V2.2.0)";
    private static final String V2_1_17_TODAY = "2026-12-22 (V2.2.0)";
    private static final String V2_1_17 = "2026-12-21 (V2.2.0)";
    private static final String V2_1_16 = "2026-12-21 (V2.1.16)";
    private static final String V2_1_15 = "2026-12-19 (V2.1.15)";
    private static final String V2_1_14 = "2026-12-17 (V2.1.14)";
    private static final String V2_1_13 = "2026-12-15 (V2.1.13)";
    private static final String V2_1_12 = "2026-12-14 (V2.1.12)";
    private static final String V2_1_10 = "2026-12-13 (V2.1.10)";
    private static final String V2_1_8  = "2026-12-11 (V2.1.8)";
    private static final String V2_1_4  = "2026-12-10 (V2.1.4)";
    private static final String V2_1_0  = "2026-12-10 (V2.1.0)";
    private static final String V2_0_1  = "2026-12-10 (V2.0.1)";
    private static final String V2_0    = "2026-12-09 (V2.0)";

    private static final ObjectMap<String, String> LAST_UPDATED = new ObjectMap<>();

    static{
        // Items (26)
        put("item.galaxy-aluminum", V2_1_17);
        put("item.galaxy-bio-gel", V2_2_1);
        put("item.galaxy-bronze", V2_0);
        put("item.galaxy-bronze-plate", V2_0);
        put("item.galaxy-circuit-board", V2_1_10);
        put("item.galaxy-composite-fabric", V2_0);
        put("item.galaxy-dense-steel-plate", V2_0);
        put("item.galaxy-high-end-processor", V2_1_17);
        put("item.galaxy-ilmenite", V2_1_17);
        put("item.galaxy-iron", V2_2_1);
        put("item.galaxy-microchip", V2_1_10);
        put("item.galaxy-moon-sand", V2_1_17);
        put("item.galaxy-paper", V2_0);
        put("item.galaxy-plastic", V2_1_13);
        put("item.galaxy-polyethylene-insulation-plate", V2_1_17);
        put("item.galaxy-psionic-module", V2_1_17);
        put("item.galaxy-resonant-crystal", V2_1_17_DEC24);
        put("item.galaxy-silicon-battery", V2_0);
        put("item.galaxy-silicon-battery-empty", V2_0);
        put("item.galaxy-steel", V2_1_4);
        put("item.galaxy-steel-cable", V2_0);
        put("item.galaxy-steel-plate", V2_0);
        put("item.galaxy-thread", V2_0);
        put("item.galaxy-tin", V2_1_17);
        put("item.galaxy-tin-plate", V2_0);
        put("item.galaxy-wafer", V2_1_10);

        // Liquids (4)
        put("liquid.galaxy-ethylene", V2_1_13);
        put("liquid.galaxy-fuel", V2_1_13);
        put("liquid.galaxy-psionic-fluid", V2_1_17_DEC25);
        put("liquid.galaxy-thermite-fuel", V2_1_17);

        // Blocks / Turrets / Environment / Spacecraft / Dev (117)
        put("block.galaxy-aerobic-greenhouse", V2_2_1);
        put("block.galaxy-adaptive-armor-wall", V2_1_17);
        put("block.galaxy-advanced-force-projector", V2_1_10);
        put("block.galaxy-advanced-mend-projector", V2_1_10);
        put("block.galaxy-alloy-recombiner", V2_1_10);
        put("block.galaxy-ambient-thermal-generator", V2_1_17_DEC24);
        put("block.galaxy-arc-impact", V2_0);
        put("block.galaxy-arc-mk1", V2_1_10);
        put("block.galaxy-arc-mk2", V2_1_10);
        put("block.galaxy-battery-manufacturer", V2_1_10);
        put("block.galaxy-biochemical-plant", V2_1_14);
        put("block.galaxy-burst-scatter", V2_1_10);
        put("block.galaxy-catalytic-refinery", V2_1_13);
        put("block.galaxy-changelog-database", V2_1_17);
        put("block.galaxy-charge-beam-small", V2_1_12);
        put("block.galaxy-cinder", V2_1_17_DEC25);
        put("block.galaxy-cluster-laser", V2_1_10);
        put("block.galaxy-coal-liquefaction-crucible", V2_1_14);
        put("block.galaxy-composite-fabric-weaver", V2_1_10);
        put("block.galaxy-concentrated-cannon", V2_1_10);
        put("block.galaxy-copper-heat-pipe", V2_1_16);
        put("block.galaxy-dark-regolith", V2_1_4);
        put("block.galaxy-dev-item-source", V2_1_10);
        put("block.galaxy-dev-item-void", V2_1_10);
        put("block.galaxy-dev-liquid-source", V2_1_10);
        put("block.galaxy-dev-liquid-void", V2_1_10);
        put("block.galaxy-dev-power-source", V2_1_10);
        put("block.galaxy-dev-power-void", V2_1_10);
        put("block.galaxy-dev-turret", V2_1_10);
        put("block.galaxy-dev-wall", V2_1_10);
        put("block.galaxy-drone-factory", V2_1_10);
        put("block.galaxy-energetic-fuel-blender", V2_1_14);
        put("block.galaxy-fuel-generator", V2_1_17_DEC24);
        put("block.galaxy-hand-generator", V2_2_1);
        put("block.galaxy-heavy-steel-battery", V2_1_10);
        put("block.galaxy-heavy-steel-bridge", V2_1_10);
        put("block.galaxy-heavy-steel-conveyor", V2_0);
        put("block.galaxy-heavy-steel-core", V2_1_17);
        put("block.galaxy-heavy-steel-drill", V2_0);
        put("block.galaxy-heavy-steel-vault", V2_1_10);
        put("block.galaxy-high-speed-stamping-press", V2_1_8);
        put("block.galaxy-ilmenite-reducer", V2_1_17_DEC23);
        put("block.galaxy-large-heavy-steel-wall", V2_0);
        put("block.galaxy-large-power-heater", V2_1_16);
        put("block.galaxy-lightning-counter-wall", V2_0);
        put("block.galaxy-liquid-distribution-tower", V2_1_13);
        put("block.galaxy-lithography-machine", V2_1_17_DEC24);
        put("block.galaxy-lunar-atmospheric-concentrator", V2_1_17_DEC24);
        put("block.galaxy-lunar-basalt", V2_1_4);
        put("block.galaxy-lunar-basalt-wall", V2_1_0);
        put("block.galaxy-lunar-boulder", V2_1_16);
        put("block.galaxy-lunar-electrolyzer", V2_1_16);
        put("block.galaxy-lunar-ice", V2_1_16);
        put("block.galaxy-lunar-ice-boulder", V2_1_16);
        put("block.galaxy-lunar-ice-wall", V2_1_16);
        put("block.galaxy-lunar-regolith", V2_1_16);
        put("block.galaxy-lunar-regolith-wall", V2_1_16);
        put("block.galaxy-mare-basalt", V2_1_16);
        put("block.galaxy-mare-basalt-boulder", V2_1_16);
        put("block.galaxy-mare-basalt-wall", V2_1_16);
        put("block.galaxy-mixed-item-pipe", V2_1_17_DEC24);
        put("block.galaxy-moon-boulder", V2_1_0);
        put("block.galaxy-moon-crater", V2_1_4);
        put("block.galaxy-moon-sand-floor", V2_1_16);
        put("block.galaxy-moon-stone", V2_1_4);
        put("block.galaxy-moon-stone-wall", V2_1_0);
        put("block.galaxy-ore-aluminum", V2_1_17);
        put("block.galaxy-ore-ilmenite", V2_1_4);
        put("block.galaxy-ore-iron", V2_1_17);
        put("block.galaxy-ore-tin", V2_1_17);
        put("block.galaxy-oryx", V2_1_10);
        put("block.galaxy-particle-energy-launcher", V2_1_10);
        put("block.galaxy-particle-laser", V2_1_10);
        put("block.galaxy-particle-oscillator", V2_1_10);
        put("block.galaxy-particle-projector", V2_0);
        put("block.galaxy-plasma-cannon", V2_1_10);
        put("block.galaxy-polaris", V2_1_10);
        put("block.galaxy-polymer-compressor", V2_1_14);
        put("block.galaxy-power-heater", V2_1_16);
        put("block.galaxy-prasko-pad", V2_1_10);
        put("block.galaxy-prism-tower", V2_1_10);
        put("block.galaxy-psionic-crystal-boulder", V2_1_16);
        put("block.galaxy-psionic-crystal-harvester", V2_1_17_DEC24);
        put("block.galaxy-psionic-crystal-tree", V2_1_17_DEC24);
        put("block.galaxy-psionic-extractor", V2_1_17_DEC24);
        put("block.galaxy-psionic-pool", V2_1_17);
        put("block.galaxy-psionic-reactor", V2_1_17);
        put("block.galaxy-psionic-shield-wall", V2_1_17_DEC25);
        put("block.galaxy-psionic-stone", V2_1_16);
        put("block.galaxy-psionic-wall", V2_1_16);
        put("block.galaxy-psionic-wall-upgrader", V2_1_17_DEC25);
        put("block.galaxy-regolith-smelter", V2_1_17_DEC24);
        put("block.galaxy-harmonic", V2_1_17_DEC25);
        put("block.galaxy-resonance-breaker", V2_1_17_DEC25);
        put("block.galaxy-rocket-launch-pad", V2_1_17_DEC23);
        put("block.galaxy-seagull", V2_1_10);
        put("block.galaxy-small-battery-charger", V2_1_10);
        put("block.galaxy-spacecraft-chem-thruster", V2_2_1);
        put("block.galaxy-spacecraft-command-t1", V2_1_17);
        put("block.galaxy-spacecraft-command-t2", V2_1_17);
        put("block.galaxy-spacecraft-command-t3", V2_1_17_DEC24);
        put("block.galaxy-spacecraft-dockyard", V2_1_17);
        put("block.galaxy-spacecraft-heat-shield", V2_1_17);
        put("block.galaxy-spacecraft-hull", V2_1_15);
        put("block.galaxy-spacecraft-landing-beacon", V2_1_15);
        put("block.galaxy-spacecraft-psionic-thruster", V2_2_1);
        put("block.galaxy-stamping-press", V2_1_8);
        put("block.galaxy-steel-cable-foundry", V2_0);
        put("block.galaxy-steel-drill", V2_1_17_DEC23);
        put("block.galaxy-steel-smelter", V2_2_1);
        put("block.galaxy-steel-wall", V2_0);
        put("block.galaxy-taianer-pad", V2_1_10);
        put("block.galaxy-thunder", V2_1_12);
        put("block.galaxy-tsunami", V2_1_10);
        put("block.galaxy-u5c-beam", V2_1_10);
        put("block.galaxy-ultimate-injector", V2_1_17_DEC24);
        put("block.galaxy-ultimate-solar-panel", V2_1_10);
        put("block.galaxy-wafer-slicer", V2_1_10);

        // Units (12)
        put("unit.galaxy-artillery-airship", V2_0);
        put("unit.galaxy-eradicator", V2_0);
        put("unit.galaxy-heavy-steel-mech", V2_0);
        put("unit.galaxy-laser-drone", V2_0);
        put("unit.galaxy-magneto-howl", V2_1_17);
        put("unit.galaxy-prasko-airship", V2_0);
        put("unit.galaxy-psionic-dagger", V2_1_17);
        put("unit.galaxy-psionic-fortress", V2_1_17);
        put("unit.galaxy-psionic-reign", V2_1_17);
        put("unit.galaxy-spreader", V2_0);
        put("unit.galaxy-striker", V2_0);
        put("unit.galaxy-taianer-mech", V2_0);

        // Status Effects (4)
        put("status.galaxy-plasma-burn", V2_0_1);
        put("status.galaxy-electro-shock", V2_0_1);
        put("status.galaxy-iron-impact", V2_1_12);
        put("status.galaxy-field-dissonance", V2_1_17_DEC25);

        // Planets (2)
        put("planet.galaxy-moon", V2_1_17_DEC23);
        put("planet.galaxy-legacy-archive", V2_1_17_DEC23);

        // Campaign Sectors (15)
        put("sector.galaxy-tranquil-landing", V2_1_17_DEC23);
        put("sector.galaxy-ilmenite-foundry-yard", V2_1_17_DEC23);
        put("sector.galaxy-frost-ridge-outpost", V2_1_17_DEC23);
        put("sector.galaxy-mare-tar-flats", V2_1_17);
        put("sector.galaxy-spore-biodome-ruins", V2_1_17);
        put("sector.galaxy-tin-crater-basin", V2_1_17);
        put("sector.galaxy-titanium-gorge", V2_1_17);
        put("sector.galaxy-shattered-watchtower", V2_1_17_DEC23);
        put("sector.galaxy-psionic-abyss", V2_1_17_DEC24);
        put("sector.galaxy-thorium-caldera", V2_1_17_DEC23);
        put("sector.galaxy-ringwall-bastion", V2_1_17_DEC23);
        put("sector.galaxy-taiyin-apex-citadel", V2_1_17_DEC23);
        put("sector.galaxy-crash-landing", V2_1_16);
        put("sector.galaxy-lunar-rift", V2_1_16);
        put("sector.galaxy-far-side-citadel", V2_1_16);

        // Recipe Unlock Nodes (13, ContentType.status)
        put("status.galaxy-recipe-branch-root", V2_2_1);
        put("status.galaxy-taiyin-recipe-branch-root", V2_1_17_DEC24);
        put("status.galaxy-recipe-coal-steel", V2_2_1);
        put("status.galaxy-recipe-bronze-smelting", V2_1_14);
        put("status.galaxy-recipe-tin-plate", V2_1_14);
        put("status.galaxy-recipe-bronze-plate", V2_1_14);
        put("status.galaxy-recipe-paper-making", V2_1_14);
        put("status.galaxy-recipe-bio-gel", V2_1_14);
        put("status.galaxy-recipe-plastic-synthesis", V2_1_14);
        put("status.galaxy-recipe-polyethylene-insulation", V2_1_17);
        put("status.galaxy-recipe-litho-10nm", V2_1_17_DEC24);
        put("status.galaxy-recipe-litho-1nm", V2_1_17_DEC24);
        put("status.galaxy-recipe-resonant-crystal", V2_1_17_DEC24);
    }

    private GalaxyContentMeta(){
    }

    private static void put(String key, String value){
        LAST_UPDATED.put(key, value);
    }

    public static boolean isGalaxyDatabaseEntry(@Nullable UnlockableContent content){
        if(content == null || content.name == null) return false;
        if(content.minfo != null && content.minfo.mod != null){
            return GalaxyMod.MOD_NAME.equals(content.minfo.mod.name);
        }
        return content.name.startsWith(GalaxyMod.MOD_NAME + "-");
    }

    public static @Nullable String getLastUpdated(@Nullable UnlockableContent content){
        if(!isGalaxyDatabaseEntry(content)) return null;
        return LAST_UPDATED.get(keyOf(content), DEFAULT_LAST_UPDATED);
    }

    public static boolean hasExplicitEntry(@Nullable UnlockableContent content){
        if(!isGalaxyDatabaseEntry(content)) return false;
        return LAST_UPDATED.containsKey(keyOf(content));
    }

    public static ObjectMap<String, String> entries(){
        return LAST_UPDATED;
    }

    private static String keyOf(UnlockableContent content){
        return content.getContentType().name() + "." + content.name;
    }
}
