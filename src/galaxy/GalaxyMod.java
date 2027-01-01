package galaxy;

import arc.*;
import arc.files.*;
import arc.graphics.*;
import arc.struct.*;
import arc.util.*;
import galaxy.audio.*;
import galaxy.content.*;
import galaxy.graphics.*;
import galaxy.maps.planet.*;
import galaxy.spacecraft.entities.*;
import galaxy.spacecraft.system.*;
import galaxy.spacecraft.ui.*;
import galaxy.ui.*;
import galaxy.world.meta.*;
import galaxy.world.systems.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.ctype.*;
import mindustry.game.EventType.*;
import mindustry.io.*;
import mindustry.maps.*;
import mindustry.mod.*;

public class GalaxyMod extends Mod{
    public static final String MOD_NAME = "galaxy";
    private static final String MAP_PREVIEW_REV = "2.2.1-serpulo2";

    public GalaxyMod(){
        Log.info("Loaded GalaxyMod V2.2.1 for Mindustry v160.0+.");
    }

    @Override
    public void init(){
        // Localize mod list metadata (name, subtitle, author, description) based on active game language
        if(Vars.mods != null && Core.bundle != null){
            Mods.LoadedMod mod = Vars.mods.locateMod(MOD_NAME);
            if(mod != null && mod.meta != null){
                if(Core.bundle.has("mod.galaxy.name")){
                    mod.meta.displayName = Core.bundle.get("mod.galaxy.name");
                }
                if(Core.bundle.has("mod.galaxy.subtitle")){
                    mod.meta.subtitle = Core.bundle.get("mod.galaxy.subtitle");
                }
                if(Core.bundle.has("mod.galaxy.author")){
                    mod.meta.author = Core.bundle.get("mod.galaxy.author");
                }
                if(Core.bundle.has("mod.galaxy.description")){
                    mod.meta.description = Core.bundle.get("mod.galaxy.description");
                }
            }
        }

        // Start planetary environment & interplanetary logistics systems
        preloadSpacecraftClasses();
        galaxy.world.blocks.distribution.UndirectedMixedItemPipe.preloadClasses();
        PlanetaryEnvironment.init();
        PlanetaryGravitySystem.init();
        PlanetaryAtmosphereSystem.init();
        galaxy.world.blocks.production.PlanetaryAtmosphericConcentrator.registerDefaults();
        PsionicOzoneSystem.init();
        LunarDayNightSystem.init();
        OptionalBuildMaterials.init();
        SpacecraftFleetSystem.init();
        SpacecraftSpaceSceneSystem.init();
        SpacecraftTransitEffect.init();
        SpacecraftAssemblyEffect.init();
        SpacecraftLandingController.init();
        SpacecraftFleetDialog.installHud();

        // Register Galaxy item/liquid icons as PUA font emojis for sector landing banners & text
        GalaxyContentEmojis.register();

        // Grant cross-planet build compatibility AFTER Vars.content.init() so Core Database tabs stay clean,
        // and allow Serpulo, shared, and other planet mod content on Moon (excluding Erekir-exclusive content)
        GalaxyTechTree.applyCrossPlanetVisibility();
        allowAllPlanetContentOnMoon();
        hideLegacyArchiveFromDatabase();

        // Sync Heavy Steel Core's native core unit unlock for saves that already researched Heavy Steel Core
        if(GalaxyBlocks.heavySteelCore != null && GalaxyBlocks.heavySteelCore.unlocked()
            && GalaxyUnits.heavySteelMech != null && !GalaxyUnits.heavySteelMech.unlocked()){
            GalaxyUnits.heavySteelMech.quietUnlock();
        }

        // Sync hand-edited Serpulo main campaign presets & clear auto-generated Galaxy ores on unedited main presets
        SerpuloPresetSync.install();

        // Integrate Iron (Copper-tier), Tin (Titanium-tier), and Aluminum (Thorium-tier) ores into Serpulo
        SerpuloOreIntegration.install();

        // One-time automatic progress backup & migration notice for existing Serpulo saves
        SerpuloMigrationBackup.init();

        // Install enhanced Core Database item recipe viewer (Produced By / Consumed In)
        ItemRecipeInfoDialog.install();

        // Install custom build menu with per-planet filter bar
        GalaxyPlacementFragment.install();

        // Initialize in-game Galaxy developer settings & Galaxy-only unlock helpers
        GalaxyDevTools.init();

        // Crash Landing dynamic wave spacing: 2 min for Waves 1-20, 1 min from Wave 21+
        initCrashLandingWavePacing();

        // Automatically clear stale cached thumbnails for updated Galaxy campaign maps
        refreshStaleMapPreviews();
    }

    private static void preloadSpacecraftClasses(){
        // Eagerly link core spacecraft classes on mod load to prevent lazy ClassLoader misses
        // if files on disk are replaced later while the client is running.
        Class<?>[] preload = {
            galaxy.spacecraft.physics.SpacecraftAssembler.class,
            galaxy.spacecraft.physics.OrbitalMechanics.class,
            galaxy.spacecraft.blocks.SpacecraftLaunchPadBlock.class,
            SpacecraftFleetSystem.class,
            SpacecraftSpaceSceneSystem.class,
            SpacecraftConsoleDialog.class,
            SpacecraftLaunchPadDialog.class,
            SpacecraftFleetDialog.class,
            SpacecraftLandingController.class,
            SpacecraftTransitEffect.class,
            SpacecraftAssemblyEffect.class
        };
        if(preload.length == 0) Log.debug("No spacecraft classes preloaded");
    }

    private static void initCrashLandingWavePacing(){
        Events.on(WaveEvent.class, e -> applyCrashLandingWaveSpacing(true));
        Events.on(WorldLoadEvent.class, e -> applyCrashLandingWaveSpacing(false));
    }

    private static void applyCrashLandingWaveSpacing(boolean clampTimer){
        if(Vars.state == null || Vars.state.rules == null) return;
        if(Vars.state.rules.planet != GalaxyPlanets.moon) return;
        boolean isStarter = (Vars.state.isCampaign() && Vars.state.getSector() != null
            && Vars.state.getSector().preset == GalaxySectors.tranquilLanding)
            || (Vars.state.map != null && ("Tranquil Landing".equals(Vars.state.map.name()) || "Crash Landing".equals(Vars.state.map.name())));
        if(!isStarter) return;

        // Before Wave 20 spawns (wave <= 20), interval is 2 minutes; once Wave 20 spawns (wave >= 21), 1 minute
        float targetSpacing = Vars.state.wave >= 21 ? 60f * 60f : 60f * 120f;
        Vars.state.rules.waveSpacing = targetSpacing;
        if(clampTimer && Vars.state.wave >= 21){
            float mult = Vars.state.isCampaign() ? Vars.state.getPlanet().campaignRules.difficulty.waveTimeMultiplier : 1f;
            Vars.state.wavetime = Math.min(Vars.state.wavetime, targetSpacing * mult);
        }
    }

    private static void allowAllPlanetContentOnMoon(){
        if(Vars.content == null || GalaxyPlanets.moon == null) return;
        allowCollectionOnMoon(Vars.content.items());
        allowCollectionOnMoon(Vars.content.liquids());
        allowCollectionOnMoon(Vars.content.blocks());
        allowCollectionOnMoon(Vars.content.units());
    }

    private static void allowCollectionOnMoon(Seq<? extends UnlockableContent> list){
        for(UnlockableContent c : list){
            if(c == null || c.shownPlanets.isEmpty()) continue;
            // Exclude Erekir-exclusive items, liquids, blocks, and units from Taiyin's menu
            if(c.shownPlanets.size == 1 && c.shownPlanets.contains(Planets.erekir)) continue;
            c.shownPlanets.add(GalaxyPlanets.moon);
            if(GalaxyPlanets.legacyArchive != null){
                c.shownPlanets.add(GalaxyPlanets.legacyArchive);
            }
        }
    }

    private static void hideLegacyArchiveFromDatabase(){
        UnlockableContent[] archived = {
            GalaxyPlanets.legacyArchive,
            GalaxySectors.crashLanding,
            GalaxySectors.lunarRift,
            GalaxySectors.farSideCitadel,
            GalaxySectors.tinCraterBasin,
            GalaxySectors.mareTarFlats,
            GalaxySectors.sporeBiodomeRuins,
            GalaxySectors.titaniumGorge
        };
        for(UnlockableContent u : archived){
            if(u == null) continue;
            u.hideDatabase = true;
            u.databaseTabs.clear();
        }
        if(GalaxyPlanets.legacyArchive != null){
            GalaxyPlanets.legacyArchive.shownPlanets.clear();
        }
    }

    private static void refreshStaleMapPreviews(){
        if(Vars.headless || Vars.maps == null || Vars.mapPreviewDirectory == null || Core.settings == null) return;
        final String revKey = "galaxy-map-preview-rev";
        if(MAP_PREVIEW_REV.equals(Core.settings.getString(revKey, ""))) return;

        String[] staleNames = {
            "crash-landing", "lunar-rift", "far-side-citadel", "mare-tranquillitatis", "crater-outpost",
            "tranquil-landing", "tin-crater-basin", "frost-ridge-outpost", "mare-tar-flats",
            "spore-biodome-ruins", "ilmenite-foundry-yard", "titanium-gorge", "shattered-watchtower",
            "psionic-abyss", "thorium-caldera", "ringwall-bastion", "taiyin-apex-citadel"
        };
        ObjectSet<String> refreshSet = ObjectSet.with(staleNames);
        for(String n : staleNames){
            Fi pf = Vars.mapPreviewDirectory.child(n + "_v2.png");
            Fi cf = Vars.mapPreviewDirectory.child(n + "-cache_v2.dat");
            if(pf.exists()) pf.delete();
            if(cf.exists()) cf.delete();
        }

        Events.on(ClientLoadEvent.class, e -> {
            for(Map map : Vars.maps.all()){
                if(map.file == null) continue;
                String bn = map.file.nameWithoutExtension();
                if(refreshSet.contains(bn)){
                    try{
                        Pixmap pix = MapIO.generatePreview(map);
                        if(map.texture != null) map.texture.dispose();
                        map.texture = new Texture(pix);
                        map.previewFile().writePng(pix);
                        pix.dispose();
                    }catch(Throwable t){
                        Log.err("Failed to refresh map preview for " + bn, t);
                    }
                }
            }
            Core.settings.put(revKey, MAP_PREVIEW_REV);
        });
    }

    @Override
    public void loadContent(){
        GalaxySounds.load();
        GalaxyFx.load();
        GalaxyStatusEffects.load();
        GalaxyItems.load();
        GalaxyLiquids.load();
        GalaxyBullets.load();
        GalaxyUnits.load();
        GalaxyBlocks.load();
        GalaxySpacecraftBlocks.load();
        GalaxyRecipes.load();
        GalaxyTurrets.load();

        // 开发模式：注册调试工具（物品源 / 液体源 / 电力源 / 销毁器 / 测试墙）。
        // 未开启时不会创建任何实例，正常游玩中这些方块不存在。
        if(GalaxyDev.enabled()){
            Log.info("Galaxy dev mode enabled - loading developer blocks.");
            GalaxyDevBlocks.load();
        }

        GalaxyPlanets.load();
        GalaxySectors.load();
        GalaxyTechTree.load();
    }
}
