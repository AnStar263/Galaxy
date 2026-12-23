package galaxy.world.systems;

import arc.*;
import arc.struct.*;
import arc.util.*;
import galaxy.content.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.game.EventType.*;
import mindustry.type.*;
import mindustry.world.*;

/**
 * Canonical planetary environment resolver for both Campaign and Custom/Sandbox games.
 *
 * In Mindustry, outside Campaign mode `rules.sector` is null and custom maps whose JSON
 * rules omit `"planet"` default `rules.planet` to `Planets.serpulo` (or `Planets.sun` for
 * mixed tech). This resolver identifies Taiyin (Moon) maps by built-in map filename or
 * lunar terrain block sampling (>= 25%), ensuring lithography efficiency, gravity,
 * atmospheric pressure, day-night temperature, and atmospheric concentrators behave
 * accurately on custom Taiyin maps without affecting vanilla Serpulo or Erekir maps.
 */
public final class PlanetaryEnvironment{
    private static final ObjectSet<String> LUNAR_MAP_IDS = ObjectSet.with(
        "tranquil-landing",
        "ilmenite-foundry-yard",
        "frost-ridge-outpost",
        "mare-tar-flats",
        "spore-biodome-ruins",
        "tin-crater-basin",
        "titanium-gorge",
        "shattered-watchtower",
        "psionic-abyss",
        "thorium-caldera",
        "ringwall-bastion",
        "taiyin-apex-citadel"
    );

    private static boolean registered = false;
    private static boolean inferredMoon = false;
    private static @Nullable Tiles lastScannedTiles = null;

    private PlanetaryEnvironment(){
    }

    public static void init(){
        if(registered) return;
        registered = true;

        Events.on(WorldLoadEvent.class, e -> refresh());
        Events.on(ResetEvent.class, e -> reset());
    }

    public static void reset(){
        inferredMoon = false;
        lastScannedTiles = null;
    }

    public static void refresh(){
        lastScannedTiles = Vars.world != null ? Vars.world.tiles : null;
        inferredMoon = detectCustomMoonWorld();
    }

    private static boolean isLunarEnvBlock(@Nullable Block b){
        if(b == null) return false;
        return b == GalaxyBlocks.moonStone
            || b == GalaxyBlocks.moonCrater
            || b == GalaxyBlocks.moonSandFloor
            || b == GalaxyBlocks.lunarBasalt
            || b == GalaxyBlocks.darkRegolith
            || b == GalaxyBlocks.lunarIce
            || b == GalaxyBlocks.psionicPool
            || b == GalaxyBlocks.mareBasalt
            || b == GalaxyBlocks.lunarRegolith
            || b == GalaxyBlocks.psionicStone
            || b == GalaxyBlocks.psionicVent
            || b == GalaxyBlocks.moonStoneWall
            || b == GalaxyBlocks.lunarBasaltWall
            || b == GalaxyBlocks.mareBasaltWall
            || b == GalaxyBlocks.lunarRegolithWall
            || b == GalaxyBlocks.lunarIceWall
            || b == GalaxyBlocks.psionicWall;
    }

    private static boolean detectCustomMoonWorld(){
        if(GalaxyPlanets.moon == null || Vars.state == null || Vars.state.rules == null) return false;
        if(galaxy.spacecraft.system.SpacecraftSpaceSceneSystem.isInSpaceScene()) return false;
        if(Vars.state.rules.sector != null){
            return Vars.state.rules.sector.planet == GalaxyPlanets.moon;
        }

        // Respect explicit non-default planet overrides (e.g. Erekir, Moon, third-party planets)
        Planet explicit = Vars.state.rules.planet;
        if(explicit != null && explicit != Planets.serpulo && explicit != Planets.sun){
            return explicit == GalaxyPlanets.moon;
        }

        // Match built-in Taiyin campaign map filenames played in Custom Game / Sandbox
        if(Vars.state.map != null && Vars.state.map.file != null){
            String id = Vars.state.map.file.nameWithoutExtension();
            if(id != null && LUNAR_MAP_IDS.contains(id)){
                return true;
            }
        }

        // Uniform grid sample of world tiles for user-created / renamed Taiyin maps (>= 25% lunar terrain)
        if(Vars.world != null && Vars.world.tiles != null && Vars.world.width() > 0 && Vars.world.height() > 0){
            int w = Vars.world.width();
            int h = Vars.world.height();
            int sx = Math.max(1, w / 16);
            int sy = Math.max(1, h / 16);
            int total = 0;
            int lunar = 0;
            for(int y = 0; y < h; y += sy){
                for(int x = 0; x < w; x += sx){
                    Tile t = Vars.world.rawTile(x, y);
                    if(t == null) continue;
                    total++;
                    if(isLunarEnvBlock(t.floor()) || isLunarEnvBlock(t.block())){
                        lunar++;
                    }
                }
            }
            return total > 0 && lunar * 4 >= total;
        }

        return false;
    }

    public static @Nullable Planet getActivePlanet(){
        if(Vars.state == null || Vars.state.rules == null) return null;
        if(Vars.state.rules.sector != null){
            return Vars.state.rules.sector.planet;
        }

        Planet explicit = Vars.state.rules.planet;
        if(explicit != null && explicit != Planets.serpulo && explicit != Planets.sun){
            return explicit;
        }

        Tiles curTiles = Vars.world != null ? Vars.world.tiles : null;
        if(curTiles != lastScannedTiles){
            refresh();
        }

        if(inferredMoon && GalaxyPlanets.moon != null){
            return GalaxyPlanets.moon;
        }
        return explicit != null ? explicit : Planets.serpulo;
    }

    public static boolean isMoonWorld(){
        return GalaxyPlanets.moon != null && getActivePlanet() == GalaxyPlanets.moon;
    }
}
