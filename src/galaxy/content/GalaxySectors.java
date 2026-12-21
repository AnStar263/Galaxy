package galaxy.content;

import mindustry.content.*;
import mindustry.content.TechTree.*;
import mindustry.type.*;

public class GalaxySectors{
    public static SectorPreset
        // Tier 1: Landing & Basic Metallurgy (Sectors 1-3)
        tranquilLanding,
        tinCraterBasin,
        frostRidgeOutpost,
        // Tier 2 Branch A: Petrochemical, Spore Bio-Polymers & Ilmenite (Sectors 4-6)
        mareTarFlats,
        sporeBiodomeRuins,
        ilmeniteFoundryYard,
        // Tier 2 Branch B: Titanium Canyon & Orbital Relay Assault (Sectors 7-8)
        titaniumGorge,
        shatteredWatchtower,
        // Tier 3: Psionic Convergence, Thorium & Fortress Assault (Sectors 9-11)
        psionicAbyss,
        thoriumCaldera,
        ringwallBastion,
        // Tier 4: Final Eradication Citadel (Sector 12)
        taiyinApexCitadel,
        // Legacy Archive (detached from Taiyin; keeps pre-V2.1.16 saves accessible in Sector List)
        crashLanding,
        lunarRift,
        farSideCitadel;

    public static void load(){
        // 1. 静海着陆场 — 起始高地盆地（铁、铜、铅、煤、月砂；双主干起点）
        tranquilLanding = new SectorPreset("tranquil-landing", GalaxyPlanets.moon, 10){{
            alwaysUnlocked = false;
            addStartingItems = true;
            captureWave = 15;
            difficulty = 1f;
            overrideLaunchDefaults = true;
            startWaveTimeMultiplier = 2.5f;
        }};

        // 2. 蚀铁工业港 — 西线工业主干起点（铁、铜、铅、煤、钛铁矿、矿渣，开启钛铁还原与锡/石化双分支）
        ilmeniteFoundryYard = new SectorPreset("ilmenite-foundry-yard", GalaxyPlanets.moon, 11){{
            captureWave = 20;
            difficulty = 2f;
            startWaveTimeMultiplier = 2.3f;
        }};

        // 3. 冰脊前哨 — 东线极地主干起点（铝矿、寒月冰/水资源，开启钛脉大峡谷与石化线）
        frostRidgeOutpost = new SectorPreset("frost-ridge-outpost", GalaxyPlanets.moon, 14){{
            captureWave = 25;
            difficulty = 3f;
            startWaveTimeMultiplier = 2.2f;
        }};

        // 4. 暗海焦油原 — 分支B1：暗色月海油田（焦油/石油，需蚀铁工业港 + 冰脊前哨）
        mareTarFlats = new SectorPreset("mare-tar-flats", GalaxyPlanets.moon, 18){{
            captureWave = 30;
            difficulty = 5f;
            startWaveTimeMultiplier = 2.1f;
        }};

        // 5. 孢子温室废墟 — 分支B2：进攻图（孢子苔藓与灵能池，需暗海焦油原 + 锡铜环谷）
        sporeBiodomeRuins = new SectorPreset("spore-biodome-ruins", GalaxyPlanets.moon, 21){{
            difficulty = 6f;
            startWaveTimeMultiplier = 2.1f;
        }};

        // 6. 锡铜环谷 — 分支A1：双环形山冶金盆地（集中解锁锡矿与青铜产线，紧接蚀铁工业港）
        tinCraterBasin = new SectorPreset("tin-crater-basin", GalaxyPlanets.moon, 24){{
            captureWave = 35;
            difficulty = 4f;
            startWaveTimeMultiplier = 2.0f;
        }};

        // 7. 钛脉大峡谷 — 分支C1：S形冰河玄武岩峡谷（页岩钛矿带与寒月冰）
        titaniumGorge = new SectorPreset("titanium-gorge", GalaxyPlanets.moon, 16){{
            captureWave = 30;
            difficulty = 5f;
            startWaveTimeMultiplier = 2.1f;
        }};

        // 8. 碎星前哨站 — 分支C2：进攻图（轨道中继废墟，需钛脉大峡谷 + 锡铜环谷）
        shatteredWatchtower = new SectorPreset("shattered-watchtower", GalaxyPlanets.moon, 20){{
            difficulty = 6f;
            startWaveTimeMultiplier = 2.0f;
        }};

        // 9. 灵泉深渊 — 中后期汇合点1（天然灵能月泉，需孢子温室废墟 + 碎星前哨站）
        psionicAbyss = new SectorPreset("psionic-abyss", GalaxyPlanets.moon, 27){{
            captureWave = 35;
            difficulty = 7f;
            startWaveTimeMultiplier = 2.0f;
        }};

        // 10. 钍辉矿坑 — 中后期汇合点2（熔渣火山口与钍矿，需锡铜环谷 + 钛脉大峡谷）
        thoriumCaldera = new SectorPreset("thorium-caldera", GalaxyPlanets.moon, 30){{
            captureWave = 40;
            difficulty = 8f;
            startWaveTimeMultiplier = 1.9f;
        }};

        // 11. 环壁要塞 — 终局双线汇合进攻图（需钍辉矿坑 + 灵泉深渊）
        ringwallBastion = new SectorPreset("ringwall-bastion", GalaxyPlanets.moon, 33){{
            difficulty = 9f;
            startWaveTimeMultiplier = 1.9f;
        }};

        // 12. 太阴终焉圣殿 — 终局决战进攻图（巨型复合环形山与中央峰灵能环湖）
        taiyinApexCitadel = new SectorPreset("taiyin-apex-citadel", GalaxyPlanets.moon, 38){{
            difficulty = 10f;
            isLastSector = true;
            startWaveTimeMultiplier = 1.8f;
        }};

        // 旧版本三张遗留地图（独立归档至 GalaxyPlanets.legacyArchive，与太阴星完全无关）
        crashLanding = createLegacyPreset("crash-landing", 0, 40, 5f, 2.5f, true);
        lunarRift = createLegacyPreset("lunar-rift", 1, 35, 8f, 2.2f, false);
        farSideCitadel = createLegacyPreset("far-side-citadel", 2, 40, 10f, 2.0f, false);
    }

    private static SectorPreset createLegacyPreset(String name, int sectorId, int captureWaveVal, float diff, float waveMult, boolean addStarting){
        SectorPreset preset = new SectorPreset(name, GalaxyPlanets.legacyArchive, sectorId){
            {
                alwaysUnlocked = false;
                requireUnlock = true;
                hideDatabase = true;
                addStartingItems = addStarting;
                captureWave = captureWaveVal;
                difficulty = diff;
                overrideLaunchDefaults = addStarting;
                startWaveTimeMultiplier = waveMult;
                isLastSector = false;
            }

            @Override
            public boolean unlocked(){
                return sector != null && sector.hasBase();
            }
        };
        // Detached lock node so PlanetDialog treats unsaved legacy sectors as locked without entering TechTree.all
        TechNode lockNode = new TechNode(null, preset, ItemStack.empty);
        TechTree.all.remove(lockNode, true);
        return preset;
    }
}
