package galaxy.content;

import arc.graphics.*;
import arc.math.geom.*;
import arc.struct.*;
import arc.util.*;
import galaxy.maps.planet.*;
import mindustry.content.*;
import mindustry.game.*;
import mindustry.graphics.g3d.*;
import mindustry.maps.generators.*;
import mindustry.type.*;
import mindustry.world.meta.*;

public class GalaxyPlanets{
    public static Planet moon, legacyArchive;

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
            // Airless, lifeless moon: no native oil or spores (must be imported via spacecraft)
            defaultEnv = Env.terrestrial | Env.space | Env.groundWater;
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

        // 独立隐藏归档星 — 仅保留旧版本三张遗留地图存档，完全脱离太阴星网格、科技树与机制
        legacyArchive = new Planet("legacy-archive", Planets.sun, 0.45f, 1){
            {
                generator = new BlankPlanetGenerator(){
                    @Override
                    public float getHeight(Vec3 position){
                        return 0.12f;
                    }

                    @Override
                    public void getColor(Vec3 position, Color out){
                        out.set(0.36f, 0.38f, 0.44f, 1f);
                    }

                    @Override
                    public boolean allowLanding(Sector sector){
                        return false;
                    }

                    @Override
                    public boolean allowAcceleratorLanding(Sector sector){
                        return false;
                    }

                    @Override
                    public @Nullable Sector findLaunchCandidate(Sector destination, @Nullable Sector selected){
                        return null;
                    }
                };
                meshLoader = () -> new HexMesh(this, 4);

                orbitRadius = 24f;
                orbitTime = 60f * 60f;
                drawOrbit = false;
                hasAtmosphere = false;
                iconColor = Color.valueOf("989aa4");

                accessible = false;
                alwaysUnlocked = false;
                visible = false;
                startSector = 0;
                defaultCore = Blocks.coreShard;
                defaultEnv = Env.terrestrial | Env.space | Env.groundWater | Env.spores | Env.groundOil;
                allowWaves = true;
                allowLaunchToNumbered = false;
                allowLaunchSchematics = false;
                allowLaunchLoadout = false;
                allowSectorInvasion = false;
                clearSectorOnLose = false;
                autoAssignPlanet = false;
                hideDatabase = true;

                ruleSetter = r -> {
                    r.waveTeam = Team.crux;
                    r.placeRangeCheck = false;
                    r.hideSpawns = false;
                };
            }

            @Override
            public boolean visible(){
                return sectors.contains(Sector::hasBase);
            }

            @Override
            public @Nullable Sector getStartSector(){
                for(Sector s : sectors){
                    if(s.hasBase()) return s;
                }
                return sectors.isEmpty() ? null : sectors.first();
            }
        };
    }
}
