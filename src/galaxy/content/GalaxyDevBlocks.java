package galaxy.content;

import arc.graphics.*;
import galaxy.world.blocks.dev.*;
import mindustry.entities.bullet.*;
import mindustry.type.*;
import mindustry.world.*;
import mindustry.world.blocks.defense.*;
import mindustry.world.blocks.sandbox.*;
import mindustry.world.meta.*;

/**
 * 开发调试用的工具：物品源、液体源、电力源、对应的三类销毁器、一块可瞬间拆除的测试墙，
 * 以及一座无限弹药的测试炮塔。
 *
 * <p>这些方块不走科技树、不需要资源、默认解锁，只由 {@code GalaxyMod.loadContent()}
 * 在 {@link GalaxyDev#enabled()} 为真时调用 {@link #load()} 注册。开发模式关闭时它们连
 * 实例都不会创建，因此在正常游玩中完全不存在。</p>
 */
public class GalaxyDevBlocks{
    public static Block
        devItemSource,
        devLiquidSource,
        devPowerSource,
        devItemVoid,
        devLiquidVoid,
        devPowerVoid,
        devWall,
        devTurret;

    public static BulletType devTurretBullet;

    public static void load(){
        // ---------------------------------------------------------------- 资源源
        devItemSource = new ItemSource("dev-item-source"){{
            category = Category.distribution;
            buildVisibility = BuildVisibility.shown;
            alwaysUnlocked = true;

            size = 1;
            health = 500;
            itemsPerSecond = 1000;
        }};

        devLiquidSource = new LiquidSource("dev-liquid-source"){{
            category = Category.liquid;
            buildVisibility = BuildVisibility.shown;
            alwaysUnlocked = true;

            size = 1;
            health = 500;
            liquidCapacity = 1000f;
        }};

        devPowerSource = new PowerSource("dev-power-source"){{
            category = Category.power;
            buildVisibility = BuildVisibility.shown;
            alwaysUnlocked = true;

            size = 1;
            health = 500;
            powerProduction = 100000f;
            laserRange = 12f;
        }};

        // ---------------------------------------------------------------- 销毁器
        devItemVoid = new ItemVoid("dev-item-void"){{
            category = Category.distribution;
            buildVisibility = BuildVisibility.shown;
            alwaysUnlocked = true;

            size = 1;
            health = 500;
        }};

        devLiquidVoid = new LiquidVoid("dev-liquid-void"){{
            category = Category.liquid;
            buildVisibility = BuildVisibility.shown;
            alwaysUnlocked = true;

            size = 1;
            health = 500;
        }};

        devPowerVoid = new PowerVoid("dev-power-void"){{
            category = Category.power;
            buildVisibility = BuildVisibility.shown;
            alwaysUnlocked = true;

            size = 1;
            health = 500;
        }};

        // ---------------------------------------------------------------- 测试墙
        devWall = new Wall("dev-wall"){{
            category = Category.defense;
            buildVisibility = BuildVisibility.shown;
            alwaysUnlocked = true;

            size = 1;
            health = 5000;
            // 高护甲让敌人的攻击几乎打不动，但玩家可以随时秒拆
            armor = 1000f;
            destructible = true;
            instantBuild = true;
            instantDeconstruct = true;
            flashHit = true;
        }};

        // ---------------------------------------------------------------- 测试炮塔
        devTurretBullet = new BasicBulletType(14f, 250f){{
            width = 9f;
            height = 12f;
            lifetime = 40f;
            frontColor = Color.valueOf("ffe9a8");
            backColor = Color.valueOf("f0a83a");
        }};

        devTurret = new DevTurret("dev-turret"){{
            category = Category.turret;
            buildVisibility = BuildVisibility.shown;
            alwaysUnlocked = true;

            size = 2;
            health = 2000;
            range = 30f * 8f;
            reload = 10f;
            inaccuracy = 0f;

            bullet = devTurretBullet;
        }};
    }
}
