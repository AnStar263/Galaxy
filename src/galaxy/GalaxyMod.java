package galaxy;

import arc.*;
import arc.files.*;
import arc.graphics.*;
import arc.struct.*;
import arc.util.*;
import galaxy.audio.*;
import galaxy.content.*;
import galaxy.graphics.*;
import galaxy.ui.*;
import galaxy.world.systems.*;
import mindustry.*;
import mindustry.ctype.*;
import mindustry.game.EventType.*;
import mindustry.io.*;
import mindustry.maps.*;
import mindustry.mod.*;

public class GalaxyMod extends Mod{
    public static final String MOD_NAME = "galaxy";
    private static final String MAP_PREVIEW_REV = "2.1.8";

    public GalaxyMod(){
        Log.info("Loaded GalaxyMod V2.1.14 for Mindustry v160.8.");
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
        PlanetaryGravitySystem.init();
        PlanetaryAtmosphereSystem.init();
        LunarDayNightSystem.init();
        InterplanetaryLogisticsSystem.init();

        // Allow all planet items, liquids, blocks, and units (including Erekir & mods) on Moon
        allowAllPlanetContentOnMoon();

        // Install enhanced Core Database item recipe viewer (Produced By / Consumed In)
        ItemRecipeInfoDialog.install();

        // Install custom build menu with per-planet filter bar
        GalaxyPlacementFragment.install();

        // Automatically clear stale cached thumbnails for updated Galaxy campaign maps
        refreshStaleMapPreviews();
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
            if(c != null && !c.shownPlanets.isEmpty()){
                c.shownPlanets.add(GalaxyPlanets.moon);
            }
        }
    }

    private static void refreshStaleMapPreviews(){
        if(Vars.headless || Vars.maps == null || Vars.mapPreviewDirectory == null || Core.settings == null) return;
        final String revKey = "galaxy-map-preview-rev";
        if(MAP_PREVIEW_REV.equals(Core.settings.getString(revKey, ""))) return;

        String[] staleNames = {"crash-landing", "lunar-rift", "far-side-citadel", "mare-tranquillitatis", "crater-outpost"};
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
                if(bn.equals("crash-landing") || bn.equals("lunar-rift") || bn.equals("far-side-citadel")){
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
