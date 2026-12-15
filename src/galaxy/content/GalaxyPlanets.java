package galaxy.content;

import arc.graphics.*;
import arc.struct.*;
import galaxy.maps.planet.*;
import mindustry.content.*;
import mindustry.game.*;
import mindustry.graphics.g3d.*;
import mindustry.type.*;
import mindustry.world.meta.*;

public class GalaxyPlanets{
    public static Planet moon;

    public static void load(){
        // 太阴星 (Moon) — Natural satellite orbiting Serpulo with Erekir-sized 42-sector grid (sectorSize = 2)
        moon = new Planet("moon", Planets.serpulo, 0.55f, 2){{
            generator = new MoonPlanetGenerator();
            meshLoader = () -> new HexMesh(this, 5);

            // Lunar orbital & visual characteristics
            orbitRadius = 2.65f;
            orbitTime = 60f * 18f;
            orbitSpacing = 1.6f;
            tidalLock = true;
            hasAtmosphere = true;
            atmosphereColor = Color.valueOf("c6d4e8");
            atmosphereRadIn = 0.01f;
            atmosphereRadOut = 0.12f;
            landCloudColor = Color.valueOf("d6dde8");
            iconColor = Color.valueOf("cfd6e6");

            // Playable campaign settings
            accessible = true;
            alwaysUnlocked = true;
            visible = true;
            startSector = 10;
            defaultCore = Blocks.coreShard;
            defaultEnv = Env.terrestrial | Env.space | Env.groundWater | Env.spores | Env.groundOil;
            allowWaves = true;
            allowLaunchToNumbered = true;
            allowLaunchSchematics = true;
            allowLaunchLoadout = true;
            allowSectorInvasion = false;
            clearSectorOnLose = false;
            // Lighting is driven dynamically by LunarDayNightSystem (Moon-only day-night cycle)
            updateLighting = false;

            unlockedOnLand = Seq.with(
                Blocks.coreShard,
                GalaxyBlocks.changelogDatabase
            );

            ruleSetter = r -> {
                r.waveTeam = Team.crux;
                r.placeRangeCheck = false;
                r.hideSpawns = false;
                r.lighting = true;
                r.ambientLight.set(0.03f, 0.05f, 0.11f, 0f);
                r.solarMultiplier = 1.6f;
            };
        }};
    }
}
