package galaxy.content;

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
        taiyinApexCitadel;

    public static void load(){
        // 1. 静海着陆场 — 起始高地盆地（铁、铜、铅、煤、月砂；铜与铁同级共生）
        tranquilLanding = new SectorPreset("tranquil-landing", GalaxyPlanets.moon, 10){{
            alwaysUnlocked = false;
            addStartingItems = true;
            captureWave = 15;
            difficulty = 1f;
            overrideLaunchDefaults = true;
            startWaveTimeMultiplier = 2.5f;
        }};

        // 2. 蚀铁工业港 — 紧跟铁/铜后解锁钛铁矿（铁、铜、铅、煤、钛铁矿，开启早期钛铁还原）
        ilmeniteFoundryYard = new SectorPreset("ilmenite-foundry-yard", GalaxyPlanets.moon, 11){{
            captureWave = 20;
            difficulty = 2f;
            startWaveTimeMultiplier = 2.3f;
        }};

        // 3. 冰脊前哨 — 极地永暗冰峡谷（新增：铝矿、寒月冰/水资源，解锁电解与重钢物流）
        frostRidgeOutpost = new SectorPreset("frost-ridge-outpost", GalaxyPlanets.moon, 14){{
            captureWave = 25;
            difficulty = 3f;
            startWaveTimeMultiplier = 2.2f;
        }};

        // 4. 暗海焦油原 — 分支A1：暗色月海油田（新增：焦油/石油，解锁催化炼油与乙烯高分子）
        mareTarFlats = new SectorPreset("mare-tar-flats", GalaxyPlanets.moon, 18){{
            captureWave = 30;
            difficulty = 4f;
            startWaveTimeMultiplier = 2.1f;
        }};

        // 5. 孢子温室废墟 — 分支A2：进攻图（新增：孢子苔藓，解锁生化厂与复合织物）
        sporeBiodomeRuins = new SectorPreset("spore-biodome-ruins", GalaxyPlanets.moon, 21){{
            difficulty = 5f;
            startWaveTimeMultiplier = 2.1f;
        }};

        // 6. 锡铜环谷 — 分支A3：中后期双环形山冶金盆地（集中解锁：锡矿，配合铜矿展开青铜冶炼与高级产线）
        tinCraterBasin = new SectorPreset("tin-crater-basin", GalaxyPlanets.moon, 24){{
            captureWave = 35;
            difficulty = 6f;
            startWaveTimeMultiplier = 2.0f;
        }};

        // 7. 钛脉大峡谷 — 分支B1：S形冰河玄武岩峡谷（新增：页岩钛矿带、寒月冰与少量钛铁矿）
        titaniumGorge = new SectorPreset("titanium-gorge", GalaxyPlanets.moon, 16){{
            captureWave = 30;
            difficulty = 5f;
            startWaveTimeMultiplier = 2.1f;
        }};

        // 8. 碎星前哨站 — 分支B2：进攻图（高地轨道中继废墟，解锁T2飞船/高阶投影仪与中后期炮塔）
        shatteredWatchtower = new SectorPreset("shattered-watchtower", GalaxyPlanets.moon, 20){{
            difficulty = 6f;
            startWaveTimeMultiplier = 2.0f;
        }};

        // 9. 灵泉深渊 — 双线汇合点（新增：天然灵能月泉，解锁灵能提取/反应堆/灵能模块与灵能单位）
        psionicAbyss = new SectorPreset("psionic-abyss", GalaxyPlanets.moon, 27){{
            captureWave = 35;
            difficulty = 7f;
            startWaveTimeMultiplier = 2.0f;
        }};

        // 10. 钍辉矿坑 — 熔渣火山口遗迹（新增：钍矿簇与熔渣，解锁重钢核心/终极太阳能/T3飞船）
        thoriumCaldera = new SectorPreset("thorium-caldera", GalaxyPlanets.moon, 30){{
            captureWave = 40;
            difficulty = 8f;
            startWaveTimeMultiplier = 1.9f;
        }};

        // 11. 环壁要塞 — 终局前哨进攻图（双环重钢城墙要塞，全矿种齐全，检验T4/T5编队战力）
        ringwallBastion = new SectorPreset("ringwall-bastion", GalaxyPlanets.moon, 33){{
            difficulty = 9f;
            startWaveTimeMultiplier = 1.9f;
        }};

        // 12. 太阴终焉圣殿 — 终局进攻图（巨型复合环形山与中央峰灵能环湖，全资源与T5守护者决战）
        taiyinApexCitadel = new SectorPreset("taiyin-apex-citadel", GalaxyPlanets.moon, 38){{
            difficulty = 10f;
            isLastSector = true;
            startWaveTimeMultiplier = 1.8f;
        }};
    }
}
