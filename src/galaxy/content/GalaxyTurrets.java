package galaxy.content;

import arc.graphics.*;
import galaxy.audio.*;
import galaxy.graphics.*;
import galaxy.world.blocks.defense.*;
import mindustry.content.*;
import mindustry.entities.part.*;
import mindustry.entities.pattern.*;
import mindustry.gen.*;
import mindustry.type.*;
import mindustry.world.*;
import mindustry.world.blocks.defense.turrets.*;
import mindustry.world.draw.*;

import static mindustry.type.ItemStack.*;

public class GalaxyTurrets{
    public static Block
        chargeBeamSmall,
        arcMk1,
        arcMk2,
        arcImpact,
        plasmaCannon,
        particleProjector,
        particleOscillator,
        particleEnergyLauncher,
        particleLaser,
        u5cBeam,
        polaris,
        tsunami,
        burstScatter,
        seagull,
        oryx,
        concentratedCannon,
        thunder,
        clusterLaser,
        prismTower,
        cinder,
        harmonic,
        resonanceBreaker;

    public static void load(){
        // 1. 充能光束-小 (charge-beam-small)
        chargeBeamSmall = new PowerTurret("charge-beam-small"){{
            requirements(Category.turret, with(
                GalaxyItems.steelPlate, 30,
                Items.copper, 45,
                GalaxyItems.wafer, 30
            ));
            targetAir = false;
            targetGround = true;
            health = 350;
            size = 2;
            reload = 180f;
            inaccuracy = 0.625f;
            recoil = 3f;
            rotateSpeed = 1.75f;
            range = 220f;
            shoot.firstShotDelay = 95f;
            chargeSound = Sounds.chargeLancer;
            shootSound = Sounds.shootLancer;
            consumePower(0.5f);
            shootType = GalaxyBullets.chargeBeamSmall;
            shootType.chargeEffect = GalaxyFx.cyanSquareBurst;
        }};

        // 2. 电弧mark1 (arc-mk1 / 电弧lv2)
        arcMk1 = new PowerTurret("arc-mk1"){{
            requirements(Category.turret, with(
                Items.copper, 55,
                Items.lead, 30,
                GalaxyItems.steelPlate, 15,
                GalaxyItems.wafer, 25
            ));
            targetAir = true;
            targetGround = true;
            health = 350;
            size = 2;
            reload = 180f;
            inaccuracy = 0.625f;
            recoil = 3f;
            rotateSpeed = 1.75f;
            range = 211f;
            shootSound = GalaxySounds.arcZap;
            shootEffect = Fx.lancerLaserCharge;
            smokeEffect = Fx.lancerLaserCharge;
            consumePower(1.2f);
            shootType = GalaxyBullets.arcMk1;
        }};

        // 3. 电弧mark2 (arc-mk2 / 电弧lv3)
        arcMk2 = new ItemTurret("arc-mk2"){{
            requirements(Category.turret, with(
                Items.copper, 55,
                Items.lead, 30,
                Items.plastanium, 25,
                GalaxyItems.wafer, 15,
                GalaxyItems.denseSteelPlate, 15
            ));
            targetAir = true;
            targetGround = true;
            health = 350;
            size = 4;
            reload = 180f;
            inaccuracy = 0.625f;
            recoil = 3f;
            rotateSpeed = 1.75f;
            range = 250f;
            shoot = new ShootAlternate(4f);
            shootSound = GalaxySounds.arcZap;
            shootEffect = GalaxyFx.arcMk2Line;
            smokeEffect = GalaxyFx.arcMk2Line;
            consumePower(0.5f);
            ammo(GalaxyItems.siliconBattery, GalaxyBullets.arcMk2);
        }};

        // 4. 电弧冲击炮 (arc-impact)
        arcImpact = new PowerTurret("arc-impact"){{
            requirements(Category.turret, with(
                Items.copper, 120,
                Items.silicon, 40,
                Items.graphite, 20
            ));
            targetAir = false;
            targetGround = true;
            health = 350;
            size = 2;
            reload = 180f;
            inaccuracy = 0.625f;
            recoil = 3f;
            rotateSpeed = 1.75f;
            range = 220f;
            shoot.firstShotDelay = 95f;
            chargeSound = Sounds.chargeLancer;
            shootSound = GalaxySounds.arcZap;
            consumePower(10f);
            shootType = GalaxyBullets.arcImpact;
            shootType.chargeEffect = GalaxyFx.circlePop(80f, Color.white, GalaxyFx.goldLight);
        }};

        // 5. 电浆炮 (plasma-cannon / 电圈投射器)
        plasmaCannon = new PowerTurret("plasma-cannon"){{
            requirements(Category.turret, with(
                Items.copper, 55,
                Items.lead, 30,
                GalaxyItems.steelPlate, 15,
                GalaxyItems.wafer, 25
            ));
            targetAir = true;
            targetGround = true;
            health = 650;
            size = 2;
            reload = 180f;
            inaccuracy = 0.625f;
            recoil = 3f;
            rotateSpeed = 1.75f;
            range = 211f;
            shake = 6f;
            shootSound = GalaxySounds.arcZap;
            shootEffect = GalaxyFx.plasmaShoot;
            smokeEffect = GalaxyFx.plasmaShoot;
            consumePower(1.2f);
            shootType = GalaxyBullets.plasmaMain;
        }};

        // 6. 粒子投射器 (particle-projector)
        particleProjector = new ItemTurret("particle-projector"){{
            requirements(Category.turret, with(
                Items.copper, 55,
                Items.lead, 30,
                Items.titanium, 20
            ));
            targetAir = true;
            targetGround = true;
            health = 650;
            size = 2;
            reload = 180f;
            inaccuracy = 0.625f;
            recoil = 3f;
            rotateSpeed = 1.75f;
            range = 211f;
            shake = 5f;
            shootSound = GalaxySounds.energyShot;
            shootEffect = GalaxyFx.particleBurstIce;
            smokeEffect = GalaxyFx.particleBurstIce;
            consumePower(1.2f);
            ammo(Items.titanium, GalaxyBullets.particleProjectorMain);
        }};

        // 7. 粒子振荡器 (particle-oscillator / 测试炮)
        particleOscillator = new ItemTurret("particle-oscillator"){{
            requirements(Category.turret, with(
                Items.copper, 55,
                Items.lead, 30,
                Items.plastanium, 25,
                GalaxyItems.wafer, 15,
                GalaxyItems.denseSteelPlate, 15
            ));
            targetAir = true;
            targetGround = true;
            health = 350;
            size = 3;
            reload = 180f;
            inaccuracy = 0.625f;
            recoil = 3f;
            rotateSpeed = 1.75f;
            range = 250f;
            shake = 2f;
            shootEffect = Fx.lancerLaserCharge;
            smokeEffect = Fx.lancerLaserCharge;
            consumePower(0.5f);
            ammo(Items.copper, GalaxyBullets.particleOscillator);
        }};

        // 8. 粒子能量抛射器 (particle-energy-launcher / 测试炮3)
        particleEnergyLauncher = new PowerTurret("particle-energy-launcher"){{
            requirements(Category.turret, with(
                Items.copper, 55,
                Items.lead, 30,
                GalaxyItems.steelPlate, 15,
                GalaxyItems.wafer, 25
            ));
            targetAir = true;
            targetGround = true;
            health = 650;
            size = 2;
            reload = 180f;
            inaccuracy = 0.625f;
            recoil = 3f;
            rotateSpeed = 1.75f;
            range = 211f;
            shake = 5f;
            shootSound = GalaxySounds.energyShot;
            shootEffect = GalaxyFx.yellowBurst;
            smokeEffect = GalaxyFx.yellowBurst;
            consumePower(1.2f);
            shootType = GalaxyBullets.particleEnergyMain;
        }};

        // 9. 粒子激射器 (particle-laser / 激光炮)
        particleLaser = new PowerTurret("particle-laser"){{
            requirements(Category.turret, with(
                GalaxyItems.denseSteelPlate, 55,
                GalaxyItems.wafer, 30,
                GalaxyItems.compositeFabric, 10
            ));
            targetAir = false;
            targetGround = true;
            health = 1350;
            size = 4;
            reload = 90f;
            inaccuracy = 0f;
            recoil = 3f;
            rotateSpeed = 1.75f;
            range = 320f;
            shootSound = Sounds.shootMeltdown;
            consumePower(20f);
            shootType = GalaxyBullets.particleLaser;
        }};

        // 10. U5-C光束炮 (u5c-beam)
        u5cBeam = new PowerTurret("u5c-beam"){{
            requirements(Category.turret, with(
                GalaxyItems.bronzePlate, 45,
                Items.silicon, 40,
                Items.thorium, 30,
                GalaxyItems.wafer, 20
            ));
            targetAir = true;
            targetGround = true;
            health = 1350;
            size = 3;
            reload = 35f;
            inaccuracy = 0.625f;
            recoil = 3f;
            rotateSpeed = 1.75f;
            range = 350f;
            shootSound = GalaxySounds.energyShot;
            consumePower(2f);
            shootType = GalaxyBullets.u5cBeam;
        }};

        // 11. 北极星 (polaris / U5轨道炮)
        polaris = new ItemTurret("polaris"){{
            requirements(Category.turret, with(
                Items.copper, 55,
                GalaxyItems.bronzePlate, 30,
                Items.plastanium, 25,
                GalaxyItems.wafer, 15
            ));
            targetAir = false;
            targetGround = true;
            health = 850;
            size = 4;
            reload = 360f;
            ammoPerShot = 10;
            maxAmmo = 20;
            inaccuracy = 0.5f;
            recoil = 3f;
            rotateSpeed = 1.75f;
            range = 290f;
            shootSound = Sounds.shootScatter;
            shootEffect = GalaxyFx.polarisShoot;
            smokeEffect = GalaxyFx.polarisShoot;
            ammoUseEffect = GalaxyFx.polarisTrail;
            ammo(Items.thorium, GalaxyBullets.polarisMain);
        }};

        // 12. 海啸 (tsunami)
        tsunami = new ItemTurret("tsunami"){{
            requirements(Category.turret, with(
                Items.silicon, 90,
                Items.graphite, 125,
                GalaxyItems.wafer, 150,
                GalaxyItems.bronzePlate, 60
            ));
            targetAir = true;
            targetGround = true;
            health = 810;
            size = 3;
            reload = 100f;
            shoot = new ShootPattern(){{
                shots = 5;
                shotDelay = 3f;
            }};
            range = 600f;
            inaccuracy = 35f;
            rotateSpeed = 5f;
            maxAmmo = 60;
            ammoUseEffect = Fx.shootBigSmoke;
            ammo(Items.thorium, GalaxyBullets.tsunamiOrb);
        }};

        // 13. 爆散 (burst-scatter)
        burstScatter = new ItemTurret("burst-scatter"){{
            requirements(Category.turret, with(
                GalaxyItems.steelPlate, 50,
                GalaxyItems.tinPlate, 30,
                Items.thorium, 15,
                GalaxyItems.wafer, 60
            ));
            targetAir = true;
            targetGround = true;
            health = 850;
            size = 2;
            reload = 45f;
            inaccuracy = 0.625f;
            recoil = 3f;
            rotateSpeed = 1.75f;
            range = 350f;
            shootSound = GalaxySounds.arcZap;
            shootEffect = GalaxyFx.scatterShoot;
            smokeEffect = GalaxyFx.scatterShoot;
            ammo(
                Items.coal, GalaxyBullets.burstScatterCoal,
                Items.thorium, GalaxyBullets.burstScatterThorium
            );
        }};

        // 14. 海鸥 (seagull / 物品炮)
        seagull = new ItemTurret("seagull"){{
            requirements(Category.turret, with(
                GalaxyItems.steelPlate, 50,
                Items.lead, 30,
                Items.plastanium, 25,
                GalaxyItems.wafer, 15
            ));
            targetAir = true;
            targetGround = true;
            health = 850;
            size = 2;
            reload = 120f;
            inaccuracy = 0.625f;
            recoil = 3f;
            rotateSpeed = 1.75f;
            range = 250f;
            shootSound = GalaxySounds.energyShot;
            shootEffect = GalaxyFx.starRing(80f, GalaxyFx.periwinkle, GalaxyFx.indigo, 6f);
            smokeEffect = GalaxyFx.starRing(80f, GalaxyFx.periwinkle, GalaxyFx.indigo, 6f);
            consumePower(1f);
            ammo(Items.titanium, GalaxyBullets.seagullMain);
        }};

        // 15. 蛮羚 (oryx / 充能光束大)
        oryx = new PowerTurret("oryx"){{
            requirements(Category.turret, with(
                GalaxyItems.steelPlate, 1500,
                GalaxyItems.wafer, 1200
            ));
            targetAir = true;
            targetGround = true;
            health = 1000;
            size = 5;
            reload = 180f;
            inaccuracy = 0.625f;
            recoil = 3f;
            rotateSpeed = 1.75f;
            range = 450f;
            shootSound = GalaxySounds.arcZap;
            shootEffect = GalaxyFx.oryxShoot;
            smokeEffect = GalaxyFx.oryxShoot;
            consumePower(30f);
            shootType = GalaxyBullets.oryxMain;
        }};

        // 16. 集射炮 (concentrated-cannon)
        concentratedCannon = new ItemTurret("concentrated-cannon"){{
            requirements(Category.turret, with(
                GalaxyItems.steelPlate, 1500,
                GalaxyItems.wafer, 1200
            ));
            targetAir = true;
            targetGround = true;
            health = 750;
            size = 3;
            reload = 90f;
            inaccuracy = 0.625f;
            recoil = 3f;
            rotateSpeed = 1.75f;
            range = 211f;
            shootSound = GalaxySounds.arcZap;
            shootEffect = GalaxyFx.concentratedShoot;
            ammo(Items.titanium, GalaxyBullets.concentratedMain);
        }};

        // 17. 雷霆 (thunder)
        thunder = new PowerTurret("thunder"){{
            requirements(Category.turret, with(
                GalaxyItems.steelPlate, 1500,
                GalaxyItems.wafer, 1200
            ));
            targetAir = true;
            targetGround = true;
            health = 1350;
            size = 3;
            reload = 120f;
            inaccuracy = 0.625f;
            recoil = 3f;
            rotateSpeed = 1.75f;
            range = 260f;
            shootSound = Sounds.shootSmite;
            shootSoundVolume = 1.0f;
            soundPitchMin = 1.12f;
            soundPitchMax = 1.26f;
            consumePower(100f);
            shootType = GalaxyBullets.thunderMain;
        }};

        // 18. 集束激光炮 (cluster-laser)
        clusterLaser = new PowerTurret("cluster-laser"){{
            requirements(Category.turret, with(
                GalaxyItems.steelPlate, 1500,
                GalaxyItems.wafer, 1200,
                GalaxyItems.compositeFabric, 10
            ));
            targetAir = true;
            targetGround = true;
            health = 1350;
            size = 4;
            reload = 140f;
            inaccuracy = 0.625f;
            recoil = 3f;
            rotateSpeed = 1.75f;
            range = 310f;
            shake = 20f;
            shootSound = GalaxySounds.arcZap;
            consumePower(100f);
            shootType = GalaxyBullets.clusterLaserMain;
        }};

        // 19. 光棱塔 (prism-tower / RA2 联动聚焦与分裂折射)
        prismTower = new PrismTower("prism-tower"){{
            requirements(Category.turret, with(
                GalaxyItems.steelPlate, 35,
                GalaxyItems.wafer, 25,
                GalaxyItems.circuitBoard, 15,
                Items.metaglass, 40
            ));
            health = 780;
            size = 2;
            range = 240f;
            reload = 105f;
            consumePower(6f);
            shootType = new mindustry.entities.bullet.BasicBulletType(0f, 220f){{
                lifetime = 1f;
                width = 0f;
                height = 0f;
                collides = false;
                hittable = false;
                absorbable = false;
            }};
        }};

        // 20. 焚烬 (cinder / 3x3 精炼燃油喷射炮塔)
        cinder = new LiquidTurret("cinder"){{
            requirements(Category.turret, with(
                Items.metaglass, 80,
                Items.plastanium, 65,
                GalaxyItems.steelPlate, 90,
                GalaxyItems.bronzePlate, 70,
                GalaxyItems.plastic, 50
            ));
            size = 3;
            health = 1650;
            range = 172f;
            reload = 4.5f;
            recoil = 1.2f;
            rotateSpeed = 4.2f;
            inaccuracy = 6f;
            velocityRnd = 0.14f;
            shootCone = 40f;
            shootY = 10f;
            liquidCapacity = 50f;
            extinguish = false;
            targetAir = false;
            targetGround = true;
            heatColor = Color.valueOf("ff7b24");
            shootEffect = GalaxyFx.cinderShoot;
            loopSound = Sounds.loopSpray;
            loopSoundVolume = 0.45f;
            shootSound = Sounds.shootFlame;
            shootSoundVolume = 0.55f;
            ammo(
                GalaxyLiquids.fuel, GalaxyBullets.cinderFuel,
                GalaxyLiquids.thermiteFuel, GalaxyBullets.cinderThermiteFuel,
                Liquids.slag, GalaxyBullets.cinderSlag
            );
        }};

        // 21. 震弧 (harmonic / 4x4 幽灵上位双联灵能脉冲炮塔，可选供电启用电刀链式导电)
        harmonic = new HarmonicTurret("harmonic"){{
            requirements(Category.turret, with(
                GalaxyItems.denseSteelPlate, 180,
                GalaxyItems.resonantCrystal, 120,
                GalaxyItems.microchip, 70,
                Items.surgeAlloy, 140,
                Items.plastanium, 120
            ));
            size = 4;
            health = 3520;
            range = 300f;
            reload = 6.5f;
            recoil = 2.4f;
            recoilTime = 13f;
            rotateSpeed = 4.6f;
            inaccuracy = 2f;
            shootCone = 24f;
            shake = 1.6f;
            shootY = 14.5f;
            maxAmmo = 50;
            liquidCapacity = 80f;
            targetAir = true;
            targetGround = true;
            shoot = new ShootAlternate(9f);
            recoils = 2;
            drawer = new DrawTurret(){{
                for(int i = 0; i < 2; i++){
                    int f = i;
                    parts.add(new RegionPart("-barrel-" + (i == 0 ? "l" : "r")){{
                        progress = PartProgress.recoil;
                        recoilIndex = f;
                        under = true;
                        moveY = -3.0f;
                    }});
                }
            }};
            heatColor = Color.valueOf("c996ff");
            chargeLowColor = Color.valueOf("7ed4ff");
            chargeReadyColor = Color.valueOf("bf92f9");
            shootSound = Sounds.shootSpectre;
            shootSoundVolume = 0.52f;
            soundPitchMin = 0.80f;
            soundPitchMax = 0.88f;
            conductivePowerUse = 10f;
            minPowerFraction = 0.5f;
            coolantMultiplier = 1.5f;
            coolant = consumeCoolant(0.35f);
            ammo(
                GalaxyItems.resonantCrystal, GalaxyBullets.harmonicCrystal,
                GalaxyItems.psionicModule, GalaxyBullets.harmonicModule
            );
            limitRange(8f);
        }};

        // 22. 裂谐 (resonance-breaker / 3x3 浪涌式单发高抛谐振炮塔，搭配震弧引爆圆形共振冲击波)
        resonanceBreaker = new ResonanceBreakerTurret("resonance-breaker"){{
            requirements(Category.turret, with(
                GalaxyItems.denseSteelPlate, 110,
                GalaxyItems.resonantCrystal, 75,
                GalaxyItems.psionicModule, 24,
                GalaxyItems.microchip, 45,
                Items.phaseFabric, 50
            ));
            size = 3;
            health = 2250;
            range = 340f;
            reload = 115f;
            recoil = 3.2f;
            recoilTime = 24f;
            rotateSpeed = 3.8f;
            inaccuracy = 0.5f;
            shootCone = 12f;
            shake = 2.4f;
            shootY = 10.25f;
            maxAmmo = 24;
            liquidCapacity = 48f;
            targetAir = true;
            targetGround = true;
            drawer = new DrawTurret(){{
                parts.add(new RegionPart("-wing-l"){{
                    progress = PartProgress.warmup;
                    under = true;
                    moveX = -1.4f;
                    moveY = 0.35f;
                    moveRot = 2.5f;
                    moves.add(new PartMove(PartProgress.recoil, -0.85f, -0.6f, 1.5f));
                }});
                parts.add(new RegionPart("-wing-r"){{
                    progress = PartProgress.warmup;
                    under = true;
                    moveX = 1.4f;
                    moveY = 0.35f;
                    moveRot = -2.5f;
                    moves.add(new PartMove(PartProgress.recoil, 0.85f, -0.6f, -1.5f));
                }});
            }};
            heatColor = Color.valueOf("c996ff");
            coreIdleColor = Color.valueOf("7ed4ff");
            coreFireColor = Color.valueOf("bf92f9");
            shootSound = Sounds.shootArtillery;
            shootSoundVolume = 0.72f;
            soundPitchMin = 1.08f;
            soundPitchMax = 1.20f;
            consumePower(7.5f);
            coolantMultiplier = 1.6f;
            coolant = consumeCoolant(0.25f);
            ammo(
                GalaxyItems.resonantCrystal, GalaxyBullets.resonanceBreakerCrystal,
                GalaxyItems.psionicModule, GalaxyBullets.resonanceBreakerModule
            );
            limitRange(8f);
        }};

        // Vanilla turret ammo additions: Iron rounds for Duo (15 dmg) & Salvo (25 dmg), 2x ammo, x0.9 target speed
        if(Blocks.duo instanceof ItemTurret duo){
            duo.ammoTypes.put(GalaxyItems.iron, GalaxyBullets.duoIron);
            duo.limitRange(GalaxyBullets.duoIron, 5f);
        }
        if(Blocks.salvo instanceof ItemTurret salvo){
            salvo.ammoTypes.put(GalaxyItems.iron, GalaxyBullets.salvoIron);
            salvo.limitRange(GalaxyBullets.salvoIron, 9f);
        }
    }
}
