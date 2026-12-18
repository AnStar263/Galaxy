package galaxy.content;

import mindustry.type.*;

public class GalaxySectors{
    public static SectorPreset
        crashLanding,
        lunarRift,
        farSideCitadel;

    public static void load(){
        // 1. 迫降区 — 明亮月陆高地开阔盆地（基础六矿：铜、铅、煤、铁、铝、锡）
        crashLanding = new SectorPreset("crash-landing", GalaxyPlanets.moon, 10){{
            alwaysUnlocked = false;
            addStartingItems = true;
            captureWave = 40;
            difficulty = 5f;
            overrideLaunchDefaults = true;
            startWaveTimeMultiplier = 2.5f;
        }};

        // 2. 寒渊裂谷 — 深色玄武岩与冰封S形大裂谷（新增：钛、钛铁矿、灵能月泉）
        lunarRift = new SectorPreset("lunar-rift", GalaxyPlanets.moon, 22){{
            captureWave = 35;
            difficulty = 8f;
            startWaveTimeMultiplier = 2.2f;
        }};

        // 3. 月背圣殿 — 巨型复合环形山与中央峰灵能环湖终局双线决战（全矿种齐全，新增：钍与大片灵能湖）
        farSideCitadel = new SectorPreset("far-side-citadel", GalaxyPlanets.moon, 35){{
            captureWave = 40;
            difficulty = 10f;
            isLastSector = true;
            startWaveTimeMultiplier = 2f;
        }};
    }
}
