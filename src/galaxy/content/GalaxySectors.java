package galaxy.content;

import mindustry.content.*;
import mindustry.content.TechTree.*;
import mindustry.type.*;

public class GalaxySectors{
    public static SectorPreset
        // Active 8-Sector Hardcore Interplanetary Taiyin Mainline
        // Tier 1: Beachhead & Lunar ISRU / Polar Water
        tranquilLanding,
        ilmeniteFoundryYard,
        frostRidgeOutpost,
        // Tier 2: Orbital Lithography Hub & Far-Side KREEP Thorium
        shatteredWatchtower,
        thoriumCaldera,
        // Tier 3: Psionic Convergence & Far-Side Siege
        psionicAbyss,
        ringwallBastion,
        // Tier 4: Final Precursor Fuel Synthesis Citadel
        taiyinApexCitadel,
        // Legacy Archive (detached from Taiyin; keeps old saves accessible in Sector List only if present)
        crashLanding,
        lunarRift,
        farSideCitadel,
        tinCraterBasin,
        mareTarFlats,
        sporeBiodomeRuins,
        titaniumGorge;

    public static void load(){
        // 1. 静海着陆场 — 首航滩头（月壤沙、钛铁矿、高地铝、极少量陨铁与微冰；后赛普罗起步防线）
        tranquilLanding = new SectorPreset("tranquil-landing", GalaxyPlanets.moon, 10){{
            alwaysUnlocked = false;
            addStartingItems = true;
            captureWave = 25;
            difficulty = 5f;
            overrideLaunchDefaults = true;
            startWaveTimeMultiplier = 2.5f;
        }};

        // 2. 蚀铁工业港 — 西线 1：广袤月海钛铁带（超高密度钛铁矿 + 月壤沙，主打钛铁还原与月壤熔融提硅）
        ilmeniteFoundryYard = new SectorPreset("ilmenite-foundry-yard", GalaxyPlanets.moon, 11){{
            captureWave = 30;
            difficulty = 6f;
            startWaveTimeMultiplier = 2.3f;
        }};

        // 3. 冰脊前哨 — 东线 1：极地永暗裂谷（大片寒月冰 + 高地铝，全月球水冰/冷冻液/电解氢生命线）
        frostRidgeOutpost = new SectorPreset("frost-ridge-outpost", GalaxyPlanets.moon, 14){{
            captureWave = 30;
            difficulty = 6f;
            startWaveTimeMultiplier = 2.2f;
        }};

        // 4. 碎星前哨站 — 东线 2（进攻图）：轨道中继高地（开阔平地 + 少量极冰，主打 4.2x 光刻芯片代工与自动班轮枢纽）
        shatteredWatchtower = new SectorPreset("shattered-watchtower", GalaxyPlanets.moon, 20){{
            difficulty = 7f;
            startWaveTimeMultiplier = 2.1f;
        }};

        // 5. 钍辉矿坑 — 西线 2：月背 KREEP 火山撞击坑（高品位钍矿 + 铝 + 钛铁，无冰极端环境）
        thoriumCaldera = new SectorPreset("thorium-caldera", GalaxyPlanets.moon, 30){{
            captureWave = 35;
            difficulty = 8f;
            startWaveTimeMultiplier = 2.0f;
        }};

        // 6. 灵泉深渊 — 双线汇合 1：幽暗玄武岩深渊裂谷（首次探明天然灵能月泉，解锁灵能外运与防线）
        psionicAbyss = new SectorPreset("psionic-abyss", GalaxyPlanets.moon, 27){{
            captureWave = 35;
            difficulty = 8f;
            startWaveTimeMultiplier = 2.0f;
        }};

        // 7. 环壁要塞 — 双线汇合 2（进攻图）：月背外围双层重钢环形山要塞
        ringwallBastion = new SectorPreset("ringwall-bastion", GalaxyPlanets.moon, 33){{
            difficulty = 9f;
            startWaveTimeMultiplier = 1.9f;
        }};

        // 8. 太阴终焉圣殿 — 终局决战进攻图（巨型复合环形山与月背先驱深空燃料基地）
        taiyinApexCitadel = new SectorPreset("taiyin-apex-citadel", GalaxyPlanets.moon, 38){{
            difficulty = 10f;
            isLastSector = true;
            startWaveTimeMultiplier = 1.8f;
        }};

        // 旧版本遗留地图（独立归档至 GalaxyPlanets.legacyArchive，仅老玩家存在旧档时可见）
        crashLanding = createLegacyPreset("crash-landing", 0, 40, 5f, 2.5f, true);
        lunarRift = createLegacyPreset("lunar-rift", 1, 35, 8f, 2.2f, false);
        farSideCitadel = createLegacyPreset("far-side-citadel", 2, 40, 10f, 2.0f, false);
        tinCraterBasin = createLegacyPreset("tin-crater-basin", 3, 35, 4f, 2.0f, false);
        mareTarFlats = createLegacyPreset("mare-tar-flats", 4, 30, 5f, 2.1f, false);
        sporeBiodomeRuins = createLegacyPreset("spore-biodome-ruins", 5, 0, 6f, 2.1f, false);
        titaniumGorge = createLegacyPreset("titanium-gorge", 6, 30, 5f, 2.1f, false);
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
