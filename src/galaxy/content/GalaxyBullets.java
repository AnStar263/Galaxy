package galaxy.content;

import arc.func.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.util.*;
import galaxy.entities.bullet.*;
import galaxy.graphics.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.entities.*;
import mindustry.entities.bullet.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.type.*;
import mindustry.world.*;

public class GalaxyBullets{
    // Turret bullets
    public static BulletType
        chargeBeamSmall,
        arcMk1,
        arcMk2,
        arcImpact,
        plasmaFrag,
        plasmaMain,
        particleProjectorMain,
        particleOscillator,
        particleEnergyMain,
        particleLaser,
        u5cBeam,
        polarisMain,
        tsunamiOrb,
        burstScatterCoal,
        burstScatterThorium,
        seagullMain,
        oryxMain,
        concentratedMain,
        thunderMissile,
        thunderMain,
        clusterLaserMain,
        duoIron,
        salvoIron,
        cinderFirePatch,
        cinderFuel,
        cinderThermitePatch,
        cinderThermiteFuel,
        cinderSlagPatch,
        cinderSlag,
        harmonicCrystal,
        harmonicModule,
        resonanceBreakerCrystal,
        resonanceBreakerModule;

    // Wall bullets
    public static BulletType
        counterMissile,
        psionicShield;

    // Unit / Mech bullets
    public static BulletType
        heavySteelMechBullet,
        taianerMechBullet,
        praskoLaserBullet,
        strikerBullet,
        artilleryAirshipBullet,
        spreaderBullet,
        laserDroneMissile,
        laserDroneBeam,
        eradicatorMissile,
        eradicatorBeam,
        psionicDaggerBullet,
        psionicFortressBullet,
        psionicReignBullet,
        magnetoHowlArc;

    public static void load(){
        // ============================================================
        // 1. 充能光束-小 (charge-beam-small)
        // ============================================================
        chargeBeamSmall = new LineLaserBulletType(10f){{
            length = 350f;
            lifetime = 60f;
            widthScale = 7f;
            colors = new Color[]{Color.valueOf("7b68ee55"), GalaxyFx.cyan, GalaxyFx.cornflower};
            tscales = new float[]{1.5f, 1f, 0.825f, 0.2f};
            lenscales = new float[]{1f, 1.25f, 1.4f, 1.45f};
            strokes = new float[]{1.5f, 1f, 0.25f};
            hitEffect = GalaxyFx.cyanHexHit;
            shootEffect = GalaxyFx.cyanSquareBurst;
        }};

        // ============================================================
        // 2. 电弧mark1 (arc-mk1 / 电弧lv2)
        // ============================================================
        arcMk1 = new BasicBulletType(0.001f, 95f){
            {
                lifetime = 60f;
                width = 15f;
                height = 15f;
                hitSize = 24f;
                drawSize = 250f;
                pierce = true;
                despawnEffect = Fx.none;
                hitEffect = GalaxyFx.arcMk1Hit;
                shootEffect = GalaxyFx.circlePop(60f, GalaxyFx.goldLight, Color.white);
            }

            @Override
            public void update(Bullet b){
                if(Mathf.chanceDelta(0.08f)){
                    Lightning.create(b.team, GalaxyFx.salmon, 75f, b.x, b.y, b.rotation(), Mathf.random(35, 65));
                }
            }

            @Override
            public void draw(Bullet b){
                // Lightning-only carrier
            }
        };

        // ============================================================
        // 3. 电弧mark2 (arc-mk2 / 电弧lv3)
        // ============================================================
        BulletType arcMk2Missile = new HomingTrailMissileBulletType(6f, 2f, "galaxy-split-missile"){{
            knockback = 0.2f;
            lifetime = 180f;
            width = 9f;
            height = 16f;
            backColor = GalaxyFx.tomato;
            frontColor = GalaxyFx.salmon;
            splashDamageRadius = 40f;
            splashDamage = 125f;
            emitLightning = true;
            arcColor = GalaxyFx.peach;
            arcDamage = 45f;
            arcLength = 3;
            customTrailEffect = GalaxyFx.hexTrailOrange;
            shootEffect = GalaxyFx.circlePop(12f, GalaxyFx.tomato, GalaxyFx.salmon);
            hitEffect = GalaxyFx.arcMk2MissileHit;
        }};

        arcMk2 = new BasicBulletType(0.001f, 390f){
            {
                lifetime = 60f;
                width = 15f;
                height = 15f;
                hitSize = 24f;
                drawSize = 250f;
                pierce = true;
                despawnEffect = Fx.none;
                hitEffect = GalaxyFx.arcMk2Hit;
                shootEffect = GalaxyFx.circlePop(60f, GalaxyFx.goldLight, Color.white);
            }

            @Override
            public void update(Bullet b){
                float ang = b.rotation();
                float trnx = Angles.trnsx(ang, 18f);
                float trny = Angles.trnsy(ang, 18f);
                float randSx = Angles.trnsx(ang + 80f, 18f);
                float randSy = Angles.trnsy(ang + 80f, 18f);
                float randSx2 = Angles.trnsx(ang - 80f, 18f);
                float randSy2 = Angles.trnsy(ang - 80f, 18f);
                if(b.timer(1, 14f)){
                    arcMk2Missile.create(b, b.team, b.x + trnx + randSx, b.y + trny + randSy, ang + Mathf.range(2f));
                    arcMk2Missile.create(b, b.team, b.x + trnx + randSx2, b.y + trny + randSy2, ang + Mathf.range(2f));
                }
                if(Mathf.chanceDelta(0.06f)){
                    Lightning.create(b.team, GalaxyFx.salmon, 75f, b.x, b.y, ang, Mathf.random(35, 65));
                    Lightning.create(b.team, GalaxyFx.salmon, 95f, b.x, b.y, ang, Mathf.random(35, 65));
                }
            }

            @Override
            public void draw(Bullet b){
                // Carrier projectile
            }
        };

        // ============================================================
        // 4. 电弧冲击炮 (arc-impact)
        // ============================================================
        arcImpact = new BasicBulletType(6f, 30f){
            {
                knockback = 0.2f;
                splashDamageRadius = 40f;
                splashDamage = 125f;
                width = 7f;
                height = 25f;
                lifetime = 45f;
                backColor = GalaxyFx.goldLight;
                frontColor = Color.white;
                shootEffect = GalaxyFx.whiteCircleShoot;
                hitEffect = GalaxyFx.yellowSquareHit;
            }

            @Override
            public void update(Bullet b){
                if(b.timer(1, 4f)){
                    Lightning.create(b.team, GalaxyFx.goldLight, 45f, b.x, b.y, b.rotation() - 20f, 8);
                    Lightning.create(b.team, GalaxyFx.goldLight, 45f, b.x, b.y, b.rotation() + 20f, 8);
                }
            }
        };

        // ============================================================
        // 5. 电浆炮 (plasma-cannon / 电圈投射器)
        // ============================================================
        plasmaFrag = new BasicBulletType(6f, 30f){
            {
                knockback = 0.2f;
                splashDamageRadius = 40f;
                splashDamage = 125f;
                width = 7f;
                height = 25f;
                lifetime = 35f;
                shootEffect = GalaxyFx.whiteCircleShoot;
                hitEffect = GalaxyFx.yellowSquareHit;
            }

            @Override
            public void draw(Bullet b){
                Draw.color(GalaxyFx.goldWarm);
                Fill.circle(b.x, b.y, 1.5f);
                Draw.reset();
            }

            @Override
            public void update(Bullet b){
                if(b.timer(1, 4f)){
                    Lightning.create(b.team, GalaxyFx.goldLight, 45f, b.x, b.y, b.rotation() + 20f, 8);
                    Lightning.create(b.team, GalaxyFx.goldLight, 45f, b.x, b.y, b.rotation() - 20f, 8);
                }
            }
        };

        plasmaMain = new FlakBulletType(6f, 30f){
            {
                knockback = 0.2f;
                splashDamageRadius = 40f;
                splashDamage = 125f;
                width = 7f;
                height = 25f;
                lifetime = 40f;
                fragBullets = 3;
                fragBullet = plasmaFrag;
                shootEffect = GalaxyFx.whiteCircleShoot;
                hitEffect = GalaxyFx.yellowSquareHit;
            }

            @Override
            public void draw(Bullet b){
                Draw.color(GalaxyFx.goldWarm);
                Fill.circle(b.x, b.y, 4f);
                Lines.stroke(3f);
                Lines.circle(b.x, b.y, 10f);
                Draw.reset();
            }

            @Override
            public void update(Bullet b){
                super.update(b);
                if(b.timer(1, 6f)){
                    plasmaFrag.create(b, b.team, b.x, b.y, Mathf.random(360f));
                }
            }
        };

        // ============================================================
        // 6. 粒子投射器 (particle-projector)
        // ============================================================
        BulletType particleSplitMissile = new HomingTrailMissileBulletType(6f, 2f, "galaxy-split-missile"){{
            knockback = 0.2f;
            lifetime = 180f;
            width = 9f;
            height = 16f;
            backColor = GalaxyFx.iceWhite;
            frontColor = GalaxyFx.iceBlue;
            splashDamageRadius = 40f;
            splashDamage = 125f;
            emitLightning = true;
            arcColor = GalaxyFx.iceWhite;
            arcDamage = 45f;
            arcLength = 4;
            customTrailEffect = GalaxyFx.hexTrailIce;
            shootEffect = GalaxyFx.iceCircleShoot;
            hitEffect = GalaxyFx.squareScatter(55f, GalaxyFx.iceBlue, GalaxyFx.iceWhite);
        }};

        particleProjectorMain = new BasicBulletType(5.86f, 15f, "galaxy-particle-bullet"){
            {
                lifetime = 98f;
                width = 18f;
                height = 32f;
                hitSize = 20f;
                drawSize = 250f;
                pierce = true;
                backColor = GalaxyFx.iceWhite;
                frontColor = GalaxyFx.iceBlue;
                hitEffect = GalaxyFx.particleHitIce;
                despawnEffect = GalaxyFx.particleHitIce;
                shootEffect = GalaxyFx.particleHitIce;
            }

            @Override
            public void update(Bullet b){
                if(b.timer(1, 4f)){
                    Lightning.create(b.team, GalaxyFx.iceBlue, 45f, b.x, b.y, b.rotation() + 20f, 8);
                    Lightning.create(b.team, GalaxyFx.iceBlue, 45f, b.x, b.y, b.rotation() - 20f, 8);
                    GalaxyFx.hexTrailIce.at(b.x, b.y, b.rotation());
                }
                if(b.timer(2, 6f)){
                    particleSplitMissile.create(b, b.team, b.x + Mathf.range(20f), b.y + Mathf.range(20f), Mathf.random(360f));
                }
            }
        };

        // ============================================================
        // 7. 粒子振荡器 (particle-oscillator / 测试炮)
        // ============================================================
        particleOscillator = new HomingTrailMissileBulletType(5.86f, 100f){{
            lifetime = 98f;
            width = 10f;
            height = 10f;
            hitSize = 24f;
            drawSize = 250f;
            pierce = true;
            homingDelay = 0f;
            customHomingRange = 1000f;
            customHomingSlerp = 0.6f;
            frontColor = GalaxyFx.crimson;
            backColor = GalaxyFx.iceWhite;
            drawPolySides = 6;
            drawPolyRadius = 10f;
            trailTick = 2f;
            customTrailEffect = GalaxyFx.oscillatorTrail;
            despawnEffect = Fx.none;
            hitEffect = GalaxyFx.oscillatorHit;
            shootEffect = GalaxyFx.circlePop(60f, GalaxyFx.iceWhite, GalaxyFx.crimson);
        }};

        // ============================================================
        // 8. 粒子能量抛射器 (particle-energy-launcher / 测试炮3)
        // ============================================================
        BulletType miniOscillator = new HomingTrailMissileBulletType(5.86f, 100f){{
            lifetime = 98f;
            width = 10f;
            height = 10f;
            hitSize = 18f;
            drawSize = 250f;
            pierce = true;
            homingDelay = 20f;
            customHomingRange = 720f;
            customHomingSlerp = 0.1f;
            frontColor = GalaxyFx.goldLight;
            backColor = Color.white;
            drawPolySides = 6;
            drawPolyRadius = 5f;
            trailTick = 2f;
            customTrailEffect = GalaxyFx.yellowSmallTrail;
            despawnEffect = Fx.none;
            hitEffect = GalaxyFx.arcMk2Hit;
            shootEffect = GalaxyFx.circlePop(60f, Color.white, GalaxyFx.goldLight);
        }};

        particleEnergyMain = new ArtilleryBulletType(6f, 30f){
            {
                knockback = 0.2f;
                splashDamageRadius = 40f;
                splashDamage = 125f;
                width = 7f;
                height = 25f;
                lifetime = 45f;
                collides = true;
                collidesAir = true;
                collidesTiles = true;
                backColor = GalaxyFx.goldLight;
                frontColor = Color.white;
                shootEffect = GalaxyFx.yellowCircleShoot;
                hitEffect = GalaxyFx.yellowSquareHit;
            }

            @Override
            public void update(Bullet b){
                super.update(b);
                if(b.timer(1, 5f)){
                    Lightning.create(b.team, Color.white, 45f, b.x, b.y, b.rotation() + 20f, 8);
                    Lightning.create(b.team, Color.white, 45f, b.x, b.y, b.rotation() - 20f, 8);
                    miniOscillator.create(b, b.team, b.x + Mathf.range(30f), b.y + Mathf.range(30f), Mathf.random(360f));
                }
            }
        };

        // ============================================================
        // 9. 粒子激射器 (particle-laser / 激光炮)
        // ============================================================
        particleLaser = new LineLaserBulletType(200f){{
            length = 380f;
            lifetime = 16f;
            widthScale = 9f;
            damageInterval = 9f;
            largeHit = true;
            shrinkWithFout = true;
            pulseWidth = true;
            continuousShake = 1f;
            colors = new Color[]{GalaxyFx.crimson, Color.valueOf("cc0033"), GalaxyFx.iceWhite, Color.white};
            tscales = new float[]{1f, 0.8f, 0.5f, 0.2f};
            strokes = new float[]{1f, 0.5f, 0.3f, 0.2f};
            lenscales = new float[]{1.0125f, 1.02f, 1.025f, 1.0275f};
            hitEffect = GalaxyFx.arcMk2Line;
        }};

        // ============================================================
        // 10. U5-C光束炮 (u5c-beam)
        // ============================================================
        u5cBeam = new BeamLockBulletType(){{
            hitEffect = GalaxyFx.u5cHit;
        }};

        // ============================================================
        // 11. 北极星 (polaris / U5轨道炮)
        // ============================================================
        BulletType polarisRail = new BasicBulletType(13f, 100f, "galaxy-polaris-bullet"){{
            knockback = 0.2f;
            width = 25f;
            height = 25f;
            lifetime = 50f;
            ammoMultiplier = 1f;
            backColor = GalaxyFx.snowWhite;
            trailColor = GalaxyFx.silver;
            frontColor = GalaxyFx.snowWhite;
            shootEffect = GalaxyFx.polarisSpark;
            smokeEffect = GalaxyFx.polarisSpark;
            despawnEffect = GalaxyFx.polarisSpark;
            hitEffect = GalaxyFx.polarisSpark;
        }};

        polarisMain = new BasicBulletType(0.001f, 100f){
            {
                lifetime = 98f;
                width = 0f;
                height = 0f;
                hitSize = 16f;
                drawSize = 250f;
                pierce = true;
                collides = false;
                hittable = false;
                absorbable = false;
                despawnEffect = Fx.none;
                shootEffect = GalaxyFx.circlePop(60f, GalaxyFx.silver, GalaxyFx.snowWhite);
                smokeEffect = GalaxyFx.polarisTrail;
            }

            @Override
            public void update(Bullet b){
                float ang = b.rotation();
                float trnx = Angles.trnsx(ang, 18f);
                float trny = Angles.trnsy(ang, 18f);
                float randSx = Angles.trnsx(ang + 160f, 18f);
                float randSy = Angles.trnsy(ang + 160f, 18f);
                float randSx2 = Angles.trnsx(ang - 160f, 18f);
                float randSy2 = Angles.trnsy(ang - 160f, 18f);
                if(b.timer(1, 10f)){
                    polarisRail.create(b, b.team, b.x + trnx, b.y + trny, ang + Mathf.range(2f));
                    Sounds.shootScatter.at(b);
                    GalaxyFx.polarisTrail.at(b.x + trnx, b.y + trny, ang);
                    GalaxyFx.polarisTrail.at(b.x + trnx + randSx, b.y + trny + randSy, ang);
                    GalaxyFx.polarisTrail.at(b.x + trnx + randSx2, b.y + trny + randSy2, ang);
                }
            }

            @Override
            public void draw(Bullet b){
                // Relay carrier
            }
        };

        // ============================================================
        // 12. 海啸 (tsunami)
        // ============================================================
        tsunamiOrb = new HomingTrailMissileBulletType(3f, 5.25f){{
            pierce = true;
            knockback = 0f;
            width = 8f;
            height = 8f;
            lifetime = 420f;
            homingDelay = 0f;
            customHomingRange = 500f;
            customHomingSlerp = 0.425f;
            drawOrb = true;
            orbOuterRadius = 7f;
            orbInnerRadius = 3.725f;
            backColor = GalaxyFx.goldWarm;
            frontColor = Color.white;
            trailTick = 2f;
            customTrailEffect = GalaxyFx.tsunamiTrail;
            smokeEffect = GalaxyFx.tsunamiSmoke;
            despawnEffect = Fx.flakExplosion;
        }};

        // ============================================================
        // 13. 爆散 (burst-scatter)
        // ============================================================
        BulletType scatterMissileCoal = new HomingTrailMissileBulletType(6f, 2f, "galaxy-split-missile"){{
            knockback = 0.2f;
            lifetime = 180f;
            width = 9f;
            height = 16f;
            backColor = GalaxyFx.orange;
            frontColor = GalaxyFx.peach;
            status = GalaxyStatusEffects.plasmaBurn;
            statusDuration = 300f;
            splashDamageRadius = 40f;
            splashDamage = 125f;
            emitLightning = true;
            arcColor = GalaxyFx.peach;
            arcDamage = 45f;
            arcLength = 3;
            customTrailEffect = GalaxyFx.hexTrailOrange;
            shootEffect = GalaxyFx.orangeCircleShoot;
            hitEffect = GalaxyFx.squareScatter(55f, GalaxyFx.orange, GalaxyFx.peach);
        }};

        burstScatterCoal = createSplitCarrier(scatterMissileCoal);

        BulletType scatterLightningFrag = new BasicBulletType(6f, 2f){
            {
                knockback = 0.2f;
                splashDamageRadius = 40f;
                splashDamage = 125f;
                width = 7f;
                height = 25f;
                lifetime = 35f;
                backColor = GalaxyFx.orange;
                frontColor = GalaxyFx.peach;
                shootEffect = GalaxyFx.orangeCircleShoot;
                hitEffect = GalaxyFx.squareScatter(55f, GalaxyFx.orange, GalaxyFx.peach);
            }

            @Override
            public void update(Bullet b){
                if(b.timer(1, 4f)){
                    Lightning.create(b.team, GalaxyFx.peach, 45f, b.x, b.y, b.rotation(), 8);
                }
            }
        };

        BulletType scatterMissileThorium = new HomingTrailMissileBulletType(6f, 5f, "galaxy-split-missile"){{
            knockback = 0.2f;
            lifetime = 180f;
            width = 9f;
            height = 16f;
            backColor = GalaxyFx.orange;
            frontColor = GalaxyFx.peach;
            splashDamageRadius = 40f;
            splashDamage = 125f;
            fragBullets = 2;
            fragBullet = scatterLightningFrag;
            emitLightning = true;
            arcColor = GalaxyFx.peach;
            arcDamage = 45f;
            arcLength = 3;
            customTrailEffect = GalaxyFx.hexTrailOrange;
            shootEffect = GalaxyFx.orangeCircleShoot;
            hitEffect = GalaxyFx.squareScatter(55f, GalaxyFx.orange, GalaxyFx.peach);
        }};

        burstScatterThorium = createSplitCarrier(scatterMissileThorium);

        // ============================================================
        // 14. 海鸥 (seagull / 物品炮) & 15. 蛮羚 (oryx / 充能光束大)
        // ============================================================
        BulletType focusedTitaniumLight = createFocusedTitanium(100f, GalaxyFx.seagullSpark);
        BulletType focusedTitaniumHeavy = createFocusedTitanium(500f, GalaxyFx.oryxBurst);

        seagullMain = new BasicBulletType(5.86f, 100f){
            {
                lifetime = 98f;
                width = 10f;
                height = 10f;
                hitSize = 20f;
                drawSize = 250f;
                pierce = true;
                backColor = GalaxyFx.indigo;
                frontColor = GalaxyFx.periwinkle;
                despawnEffect = Fx.none;
                shootEffect = GalaxyFx.indigoCircleShoot;
            }

            @Override
            public void update(Bullet b){
                float ang = b.rotation();
                if(b.timer(1, 98f)){
                    focusedTitaniumLight.create(b, b.team,
                        b.x + Angles.trnsx(ang, 18f), b.y + Angles.trnsy(ang, 18f), ang + Mathf.range(2f));
                }
            }
        };

        BulletType oryxIonLaser = new LineLaserBulletType(350f){{
            length = 310f;
            lifetime = 30f;
            widthScale = 14f;
            colors = new Color[]{GalaxyFx.periwinkle, GalaxyFx.indigo, Color.white};
            tscales = new float[]{0.7f, 0.5f, 0.2f, 0.1f};
            lenscales = new float[]{1f, 1.1f, 1.13f, 1.14f};
            strokes = new float[]{1.5f, 1f, 0.3f};
            hitEffect = GalaxyFx.oryxBurst;
            shootEffect = GalaxyFx.oryxBurst;
            smokeEffect = GalaxyFx.oryxBurst;
        }};

        oryxMain = new BasicBulletType(0.001f, 100f){
            {
                lifetime = 98f;
                width = 10f;
                height = 10f;
                hitSize = 24f;
                drawSize = 250f;
                pierce = true;
                collides = false;
                despawnEffect = Fx.none;
                shootEffect = GalaxyFx.indigoCircleShoot;
            }

            @Override
            public void update(Bullet b){
                float ang = b.rotation();
                float trnx = Angles.trnsx(ang, 18f);
                float trny = Angles.trnsy(ang, 18f);
                float randSx = Angles.trnsx(ang + 90f, 18f);
                float randSy = Angles.trnsy(ang + 90f, 18f);
                float randSx2 = Angles.trnsx(ang - 90f, 18f);
                float randSy2 = Angles.trnsy(ang - 90f, 18f);
                if(b.timer(1, 98f)){
                    focusedTitaniumHeavy.create(b, b.team, b.x + trnx, b.y + trny, ang + Mathf.range(2f));
                    focusedTitaniumHeavy.create(b, b.team, b.x + trnx + randSx, b.y + trny + randSy, ang + Mathf.range(2f));
                    focusedTitaniumHeavy.create(b, b.team, b.x + trnx + randSx2, b.y + trny + randSy2, ang + Mathf.range(2f));
                    GalaxyFx.oryxAppear.at(b.x + trnx + randSx, b.y + trny + randSy - 10f, ang - 10f);
                    GalaxyFx.oryxAppear.at(b.x + trnx + randSx2, b.y + trny + randSy2 - 10f, ang + 10f);
                    oryxIonLaser.create(b, b.team, b.x + trnx + randSx, b.y + trny + randSy, ang + Mathf.range(2f) - 10f);
                    oryxIonLaser.create(b, b.team, b.x + trnx + randSx2, b.y + trny + randSy2, ang + Mathf.range(2f) + 10f);
                }
            }

            @Override
            public void draw(Bullet b){
                // Carrier
            }
        };

        // ============================================================
        // 16. 集射炮 (concentrated-cannon)
        // ============================================================
        BulletType concentratedSub = new BasicBulletType(6f, 1f, "galaxy-taianer-bullet"){{
            knockback = 0.2f;
            splashDamageRadius = 40f;
            splashDamage = 125f;
            backColor = GalaxyFx.indigo;
            frontColor = GalaxyFx.periwinkle;
            width = 4f;
            height = 22f;
            lifetime = 45f;
            shootEffect = GalaxyFx.seagullSpark;
            hitEffect = GalaxyFx.starRing(55f, GalaxyFx.periwinkle, GalaxyFx.indigo, 6f);
        }};

        concentratedMain = new BasicBulletType(5.86f, 2f){
            {
                lifetime = 360f;
                width = 10f;
                height = 10f;
                hitSize = 20f;
                drawSize = 250f;
                pierce = true;
                backColor = GalaxyFx.indigo;
                frontColor = GalaxyFx.periwinkle;
                despawnEffect = Fx.none;
            }

            @Override
            public void update(Bullet b){
                float ang = b.rotation();
                float trnx = Angles.trnsx(ang, 18f);
                float trny = Angles.trnsy(ang, 18f);
                float randSx = Angles.trnsx(ang + 30f, 18f);
                float randSy = Angles.trnsy(ang + 30f, 18f);
                float randSx2 = Angles.trnsx(ang - 30f, 18f);
                float randSy2 = Angles.trnsy(ang - 30f, 18f);
                if(b.timer(1, 10f)){
                    concentratedSub.create(b, b.team, b.x + trnx, b.y + trny, ang + Mathf.range(2f));
                    concentratedSub.create(b, b.team, b.x + trnx + randSx, b.y + trny + randSy, ang + Mathf.range(2f));
                    concentratedSub.create(b, b.team, b.x + trnx + randSx2, b.y + trny + randSy2, ang + Mathf.range(2f));
                }
            }
        };

        // ============================================================
        // 17. 雷霆 (thunder) — 高能雷电球 + 沿途释放原版追踪电箭
        // ============================================================
        thunderMissile = new HomingTrailMissileBulletType(6f, 50f, "galaxy-split-missile"){{
            knockback = 0.2f;
            lifetime = 85f;
            homingDelay = 15f;
            customHomingRange = 180f;
            width = 18f;
            height = 32f;
            backColor = GalaxyFx.cornflower;
            frontColor = GalaxyFx.cyan;
            splashDamageRadius = 40f;
            splashDamage = 125f;
            emitLightning = true;
            arcColor = GalaxyFx.cornflower;
            arcDamage = 45f;
            arcLength = 8;
            customTrailEffect = GalaxyFx.hexTrailCyan;
            shootEffect = GalaxyFx.cyanCircleShoot;
            hitEffect = GalaxyFx.thunderHit;
            hitSound = Sounds.shockBullet;
            hitSoundVolume = 0.35f;
            hitSoundPitch = 1.25f;
            hitSoundPitchRange = 0.15f;
            despawnSound = Sounds.none;
        }};

        thunderMain = new BasicBulletType(3.2f, 160f){
            {
                lifetime = 95f;
                hitSize = 26f;
                drawSize = 180f;
                pierce = true;
                pierceBuilding = true;
                splashDamage = 120f;
                splashDamageRadius = 48f;
                status = GalaxyStatusEffects.electroShock;
                statusDuration = 120f;
                lightning = 5;
                lightningLength = 10;
                lightningDamage = 40f;
                lightningColor = GalaxyFx.cyan;
                backColor = GalaxyFx.cornflower;
                frontColor = GalaxyFx.cyan;
                shootEffect = GalaxyFx.circlePop(60f, GalaxyFx.cornflower, GalaxyFx.cyan);
                hitEffect = GalaxyFx.circlePop(55f, GalaxyFx.cyan, GalaxyFx.cornflower);
                despawnEffect = GalaxyFx.circlePop(75f, GalaxyFx.cornflower, GalaxyFx.cyan);
                hitSound = Sounds.shootArc;
                hitSoundVolume = 0.65f;
                hitSoundPitch = 1.2f;
                hitSoundPitchRange = 0.12f;
                despawnSound = Sounds.blockExplodeElectric;
            }

            @Override
            public void update(Bullet b){
                super.update(b);
                if(b.timer(1, 22f)){
                    float a1 = b.rotation() + Mathf.random(45f, 95f);
                    float a2 = b.rotation() - Mathf.random(45f, 95f);
                    thunderMissile.create(b, b.team, b.x, b.y, a1);
                    thunderMissile.create(b, b.team, b.x, b.y, a2);
                    GalaxyFx.thunderAppear.at(b.x, b.y, b.rotation());
                }
                if(b.timer(2, 15f)){
                    Lightning.create(b.team, GalaxyFx.cyan, 30f, b.x, b.y, Mathf.random(360f), 10);
                }
            }

            @Override
            public void draw(Bullet b){
                float pulse = Mathf.absin(Time.time + b.id * 7f, 4f, 2.5f);
                // Outer electric corona
                Draw.color(backColor, 0.28f);
                Fill.circle(b.x, b.y, 17f + pulse);
                // Dual counter-rotating electric rings
                Draw.color(frontColor, 0.78f);
                Lines.stroke(2.2f);
                Lines.poly(b.x, b.y, 6, 15f + pulse * 0.4f, Time.time * 4f);
                Lines.poly(b.x, b.y, 6, 12f, -Time.time * 5.2f);
                // Mid cyan plasma sphere
                Draw.color(frontColor);
                Fill.circle(b.x, b.y, 11f + pulse * 0.5f);
                // Blinding white core
                Draw.color(Color.white);
                Fill.circle(b.x, b.y, 6f);
                Draw.reset();
            }
        };

        // ============================================================
        // 18. 集束激光炮 (cluster-laser)
        // ============================================================
        BulletType clusterBeam = new LineLaserBulletType(950f){{
            length = 310f;
            lifetime = 30f;
            widthScale = 14f;
            colors = new Color[]{GalaxyFx.coral, GalaxyFx.goldLight, Color.white};
            tscales = new float[]{1f, 0.7f, 0.5f, 0.2f};
            lenscales = new float[]{1f, 1.1f, 1.13f, 1.14f};
            strokes = new float[]{1.5f, 1f, 0.3f};
            hitEffect = GalaxyFx.clusterLaserHit;
            shootEffect = GalaxyFx.clusterLaserHit;
            smokeEffect = GalaxyFx.clusterLaserHit;
        }};

        clusterLaserMain = new BasicBulletType(5.86f, 100f){
            {
                lifetime = 98f;
                width = 10f;
                height = 10f;
                hitSize = 24f;
                drawSize = 250f;
                pierce = true;
                backColor = GalaxyFx.coral;
                frontColor = GalaxyFx.goldLight;
                despawnEffect = Fx.none;
                shootEffect = GalaxyFx.coralCircleShoot;
            }

            @Override
            public void update(Bullet b){
                float ang = b.rotation();
                float trnx = Angles.trnsx(ang, 18f);
                float trny = Angles.trnsy(ang, 18f);
                float randSx = Angles.trnsx(ang + 90f, 18f);
                float randSy = Angles.trnsy(ang + 90f, 18f);
                float randSx2 = Angles.trnsx(ang - 90f, 18f);
                float randSy2 = Angles.trnsy(ang - 90f, 18f);
                if(b.timer(1, 98f)){
                    clusterBeam.create(b, b.team, b.x + trnx, b.y + trny, ang + Mathf.range(2f));
                    clusterBeam.create(b, b.team, b.x + trnx + randSx, b.y + trny + randSy, ang + Mathf.range(2f));
                    clusterBeam.create(b, b.team, b.x + trnx + randSx2, b.y + trny + randSy2, ang + Mathf.range(2f));
                }
                if(b.timer(2, 4f)){
                    GalaxyFx.clusterAppear.at(b.x + trnx, b.y + trny, ang);
                    GalaxyFx.clusterAppear.at(b.x + trnx + randSx, b.y + trny + randSy, ang);
                    GalaxyFx.clusterAppear.at(b.x + trnx + randSx2, b.y + trny + randSy2, ang);
                }
            }
        };

        // ============================================================
        // Wall Bullets: 闪电反击墙 & 灵能盾墙
        // ============================================================
        counterMissile = new HomingTrailMissileBulletType(4f, 1f, "galaxy-split-missile"){{
            knockback = 0.2f;
            lifetime = 180f;
            width = 9f;
            height = 16f;
            backColor = GalaxyFx.iceWhite;
            frontColor = GalaxyFx.iceBlue;
            splashDamageRadius = 40f;
            splashDamage = 125f;
            emitLightning = true;
            arcColor = GalaxyFx.iceWhite;
            arcDamage = 45f;
            arcLength = 4;
            customTrailEffect = GalaxyFx.hexTrailIce;
            shootEffect = GalaxyFx.iceCircleShoot;
            hitEffect = GalaxyFx.squareScatter(55f, GalaxyFx.iceBlue, GalaxyFx.iceWhite);
        }};

        psionicShield = new PsionicShieldBulletType(){{
            hitEffect = GalaxyFx.psionicAbsorb;
        }};

        // ============================================================
        // Unit / Mech Bullets
        // ============================================================
        // 重钢机甲 (heavy-steel-mech)
        BulletType heavyMechSubLightning = new BasicBulletType(6f, 30f){
            {
                knockback = 0.2f;
                splashDamageRadius = 40f;
                splashDamage = 125f;
                width = 7f;
                height = 25f;
                lifetime = 35f;
                shootEffect = GalaxyFx.whiteCircleShoot;
                hitEffect = GalaxyFx.yellowSquareHit;
            }

            @Override
            public void draw(Bullet b){
                Draw.color(GalaxyFx.goldWarm);
                Fill.circle(b.x, b.y, 1.5f);
                Draw.reset();
            }

            @Override
            public void update(Bullet b){
                if(b.timer(1, 4f)){
                    Lightning.create(b.team, GalaxyFx.goldLight, 45f, b.x, b.y, b.rotation(), 8);
                    Lightning.create(b.team, GalaxyFx.goldLight, 45f, b.x, b.y, b.rotation(), 8);
                }
            }
        };

        BulletType heavyMechField = new BombBulletType(50f, 40f){
            {
                lifetime = 160f;
                speed = 0f;
                knockback = 0.2f;
                splashDamageRadius = 40f;
                splashDamage = 5f;
                status = GalaxyStatusEffects.electroShock;
                statusDuration = 240f;
                pierce = true;
                collides = true;
                collidesAir = true;
                collidesTiles = true;
                shootEffect = GalaxyFx.whiteCircleShoot;
                hitEffect = GalaxyFx.yellowSquareHit;
            }

            @Override
            public void draw(Bullet b){
                Draw.color(GalaxyFx.goldLight);
                Lines.stroke(3f);
                Lines.circle(b.x, b.y, 50f);
                Draw.reset();
            }

            @Override
            public void update(Bullet b){
                if(b.timer(1, 10f)){
                    Lightning.create(b.team, GalaxyFx.goldLight, 90f, b.x, b.y, b.rotation() + 360f * b.fin(), 8);
                    heavyMechSubLightning.create(b, b.team, b.x, b.y, Mathf.random(360f));
                }
            }
        };

        heavySteelMechBullet = new FlakBulletType(6f, 50f){
            {
                knockback = 0.2f;
                splashDamageRadius = 40f;
                splashDamage = 125f;
                width = 7f;
                height = 25f;
                lifetime = 55f;
                fragBullets = 1;
                fragBullet = heavyMechField;
                shootEffect = GalaxyFx.whiteCircleShoot;
                hitEffect = GalaxyFx.yellowSquareHit;
            }

            @Override
            public void draw(Bullet b){
                Draw.color(GalaxyFx.goldLight);
                Fill.poly(b.x, b.y, 6, 10f);
                Draw.reset();
            }

            @Override
            public void update(Bullet b){
                super.update(b);
                if(b.timer(1, 4f)){
                    Lightning.create(b.team, Color.white, 45f, b.x, b.y, b.rotation() + 360f * b.fin(), 8);
                    Lightning.create(b.team, GalaxyFx.goldLight, 45f, b.x, b.y, b.rotation() - 360f * b.fin(), 8);
                    GalaxyFx.heavyMechTrail.at(b.x, b.y, b.rotation());
                }
            }
        };

        // 泰安尔机甲 (taianer-mech)
        taianerMechBullet = new BasicBulletType(6f, 50f, "galaxy-taianer-bullet"){
            {
                knockback = 0.2f;
                splashDamageRadius = 40f;
                splashDamage = 125f;
                backColor = GalaxyFx.cornflower;
                frontColor = GalaxyFx.cyan;
                width = 4f;
                height = 22f;
                lifetime = 55f;
                shootEffect = GalaxyFx.cyanCircleShoot;
                hitEffect = GalaxyFx.thunderHit;
            }

            @Override
            public void update(Bullet b){
                if(b.timer(1, 2f)){
                    GalaxyFx.taianerTrail.at(b.x, b.y, b.rotation());
                }
            }
        };

        // 普拉斯科飞艇 (prasko-airship)
        praskoLaserBullet = new LineLaserBulletType(20f){{
            length = 270f;
            autoAimRange = 300f;
            lifetime = 16f;
            widthScale = 2.25f;
            colors = new Color[]{GalaxyFx.springGreen, GalaxyFx.medSpring, GalaxyFx.paleGreen};
            tscales = new float[]{2f, 1.625f, 1.2725f, 1f};
            lenscales = new float[]{1f, 1.125f, 1.215f, 1.2625f};
            strokes = new float[]{1.5f, 1f, 0.25f};
            hitEffect = GalaxyFx.praskoHit;
        }};

        // 冲击者 (striker)
        strikerBullet = new BasicBulletType(10f, 280f, "galaxy-striker-bullet"){{
            lifetime = 45f;
            width = 40f;
            height = 80f;
            backColor = Color.valueOf("ea8878");
            frontColor = Color.valueOf("ffb380");
            trailColor = Color.valueOf("ea8878");
            hitEffect = Fx.blastExplosion;
            shootEffect = Fx.hitMeltdown;
            smokeEffect = Fx.shootBigSmoke;
            splashDamageRadius = 25f;
            splashDamage = 8f;
        }};

        // 火炮飞艇 (artillery-airship)
        artilleryAirshipBullet = new ArtilleryBulletType(6f, 280f, "galaxy-artillery-shell"){{
            lifetime = 90f;
            width = 29f;
            height = 29f;
            backColor = Color.valueOf("ea8878");
            frontColor = Color.valueOf("ffb380");
            trailColor = Color.valueOf("ea8878");
            hitEffect = Fx.blastExplosion;
            shootEffect = Fx.hitMeltdown;
            smokeEffect = Fx.shootBigSmoke;
            splashDamageRadius = 80f;
            splashDamage = 100f;
            collidesAir = false;
        }};

        // 散播者 (spreader)
        BulletType spreaderRail = new BasicBulletType(13f, 45f, "galaxy-split-missile"){{
            knockback = 0.2f;
            width = 25f;
            height = 25f;
            lifetime = 50f;
            backColor = GalaxyFx.snowWhite;
            trailColor = GalaxyFx.silver;
            frontColor = GalaxyFx.snowWhite;
            shootEffect = GalaxyFx.polarisSpark;
            smokeEffect = GalaxyFx.polarisSpark;
            despawnEffect = GalaxyFx.polarisSpark;
            hitEffect = GalaxyFx.polarisSpark;
        }};

        spreaderBullet = new HomingTrailMissileBulletType(10f, 10f){{
            knockback = 0.2f;
            width = 20f;
            height = 20f;
            drag = 0.08f;
            lifetime = 50f;
            homingDelay = 20f;
            customHomingRange = 720f;
            customHomingSlerp = 0.1f;
            backColor = GalaxyFx.snowWhite;
            trailColor = GalaxyFx.silver;
            frontColor = GalaxyFx.snowWhite;
            spawnBullet = spreaderRail;
            spawnInterval = 20f;
            spawnEffect = GalaxyFx.polarisTrail;
            shootEffect = Fx.none;
            smokeEffect = Fx.none;
            despawnEffect = Fx.none;
            hitEffect = Fx.none;
        }};

        // 激光浮游炮 (laser-drone)
        laserDroneMissile = new HomingTrailMissileBulletType(6f, 20f, "galaxy-split-missile"){{
            knockback = 0.2f;
            lifetime = 180f;
            width = 9f;
            height = 16f;
            backColor = GalaxyFx.coral;
            frontColor = GalaxyFx.goldLight;
            splashDamageRadius = 40f;
            splashDamage = 125f;
            emitLightning = true;
            arcColor = GalaxyFx.iceWhite;
            arcDamage = 45f;
            arcLength = 4;
            customTrailEffect = GalaxyFx.hexTrailCoral;
            shootEffect = GalaxyFx.coralCircleShoot;
            hitEffect = GalaxyFx.squareScatter(55f, GalaxyFx.coral, GalaxyFx.goldLight);
        }};

        laserDroneBeam = new LineLaserBulletType(150f){{
            length = 540f;
            lifetime = 45f;
            widthScale = 6f;
            damageInterval = 2f;
            pulseWidth = true;
            colors = new Color[]{GalaxyFx.coral, GalaxyFx.goldLight, Color.white};
            strokes = new float[]{1f, 0.5f, 0.3f};
            tscales = new float[]{2f, 1.75f, 1.4f, 1f, 0.75f, 0.4f};
            lenscales = new float[]{1f, 1.125f, 1.2f, 1.25f};
            hitEffect = GalaxyFx.laserHitCoral;
            smokeEffect = GalaxyFx.laserSmokeCoral;
            shootEffect = Fx.none;
        }};

        // 清除者 (eradicator)
        eradicatorMissile = new HomingTrailMissileBulletType(2f, 25f, "galaxy-split-missile"){{
            knockback = 0.2f;
            lifetime = 180f;
            width = 9f;
            height = 16f;
            backColor = GalaxyFx.coral;
            frontColor = GalaxyFx.goldLight;
            splashDamageRadius = 40f;
            splashDamage = 125f;
            emitLightning = true;
            arcColor = GalaxyFx.coral;
            arcDamage = 45f;
            arcLength = 12;
            customTrailEffect = GalaxyFx.hexTrailCoral;
            lockBeamMode = true;
            shootEffect = GalaxyFx.coralCircleShoot;
            hitEffect = GalaxyFx.squareScatter(55f, GalaxyFx.coral, GalaxyFx.goldLight);
        }};

        eradicatorBeam = new LineLaserBulletType(450f){{
            length = 640f;
            lifetime = 45f;
            widthScale = 6f;
            damageInterval = 2f;
            pulseWidth = true;
            colors = new Color[]{GalaxyFx.coral, GalaxyFx.goldLight, Color.white};
            strokes = new float[]{1f, 0.5f, 0.3f};
            tscales = new float[]{2f, 1.75f, 1.4f, 1f, 0.75f, 0.4f};
            lenscales = new float[]{1f, 1.125f, 1.2f, 1.25f};
            hitEffect = GalaxyFx.laserHitCoral;
            smokeEffect = GalaxyFx.laserSmokeCoral;
            shootEffect = Fx.none;
        }};

        // ============================================================
        // Vanilla Duo & Salvo Iron Ammo
        // ============================================================
        duoIron = new BasicBulletType(3f, 15f){{
            width = 8f;
            height = 10f;
            lifetime = 60f;
            ammoMultiplier = 2f;
            status = GalaxyStatusEffects.ironImpact;
            statusDuration = 180f;
            hitEffect = despawnEffect = Fx.hitBulletColor;
            hitColor = backColor = trailColor = Color.valueOf("b8c0c8");
            frontColor = Color.valueOf("f2f5f8");
        }};

        salvoIron = new BasicBulletType(3.2f, 25f){{
            width = 8.5f;
            height = 11f;
            lifetime = 60f;
            ammoMultiplier = 2f;
            status = GalaxyStatusEffects.ironImpact;
            statusDuration = 180f;
            hitEffect = despawnEffect = Fx.hitBulletColor;
            hitColor = backColor = trailColor = Color.valueOf("b8c0c8");
            frontColor = Color.valueOf("f2f5f8");
        }};

        // ============================================================
        // 焚烬 (cinder) — 精炼燃油（8 秒火海）与原版矿渣（7 伤害 / 4 秒火海）
        // ============================================================
        cinderFirePatch = createCinderFirePatch(
            480f, 12f, 8f, 180f, 90f,
            Color.valueOf("c94612"), Color.valueOf("ff8524"), Color.valueOf("ffe27a"), Color.valueOf("ff7b24")
        );
        cinderFuel = createCinderLiquidBullet(
            GalaxyLiquids.fuel, cinderFirePatch,
            14f, 0.45f, 9f, 4.6f, 60f * 6f,
            Color.valueOf("d94e14"), Color.valueOf("f09a28"), Color.valueOf("fff0a0"), Color.valueOf("ff8c28")
        );
        // 铝热燃油：在精炼燃油基础上全面提升约 +60%（直伤 22.5、击退 0.72、12.8s 火海、19.5/13 跳伤、9.6s 燃烧 + 2.4s 熔融）
        cinderThermitePatch = createCinderFirePatch(
            768f, 19.5f, 13f, 288f, 144f,
            Color.valueOf("b52212"), Color.valueOf("ff5e2e"), Color.valueOf("fff7d6"), Color.valueOf("ff6e38")
        );
        cinderThermiteFuel = createCinderLiquidBullet(
            GalaxyLiquids.thermiteFuel, cinderThermitePatch,
            22.5f, 0.72f, 11f, 5.2f, 60f * 9.6f,
            Color.valueOf("c92d14"), Color.valueOf("ff6f3c"), Color.valueOf("fffbe6"), Color.valueOf("ff7842")
        );

        cinderSlagPatch = createCinderFirePatch(
            240f, 7f, 5f, 180f, 60f,
            Color.valueOf("b8340e"), Color.valueOf("ff661a"), Color.valueOf("ffd166"), Color.valueOf("ff5e1a")
        );
        cinderSlag = createCinderLiquidBullet(
            Liquids.slag, cinderSlagPatch,
            7f, 0.30f, 8f, 4.3f, 60f * 3f,
            Color.valueOf("b8340e"), Color.valueOf("ff6e1a"), Color.valueOf("ffe082"), Color.valueOf("ff661a")
        );

        // ============================================================
        // 震弧 (harmonic) — 4x4 双联高频灵能脉冲 + 可选供电链式导电（电刀）
        // ============================================================
        harmonicCrystal = new ConductivePulseBulletType(9.5f, 104f){{
            width = 13f;
            height = 22f;
            shrinkY = 0.15f;
            hitSize = 6f;
            lifetime = 33f;
            pierce = true;
            pierceCap = 2;
            pierceBuilding = true;
            knockback = 0.6f;
            ammoMultiplier = 4f;
            backColor = Color.valueOf("bf92f9");
            frontColor = Color.valueOf("e5f7ff");
            trailColor = Color.valueOf("7ed4ff");
            trailWidth = 2.4f;
            trailLength = 4;
            hitColor = Color.valueOf("bf92f9");
            overchargeBackColor = Color.valueOf("ffd23f");
            overchargeFrontColor = Color.valueOf("fff9c4");
            overchargeTrailColor = Color.valueOf("ffe866");
            status = GalaxyStatusEffects.fieldDissonance;
            statusDuration = 240f;
            chargeShots = 4;
            chainJumps = 4;
            chainRange = 72f;
            chainDamage = 75f;
            chainDamageFalloff = 0.85f;
            soloOverloadMultiplier = 0.5f;
            chainHopDelay = 1.4f;
            chainStroke = 3.4f;
            chainColor = Color.valueOf("ffe866");
            chainSecondaryColor = Color.valueOf("ffaa2b");
            chainStatus = GalaxyStatusEffects.fieldDissonance;
            chainStatusDuration = 180f;
            chainSound = Sounds.shootArc;
            chainSoundVolume = 0.72f;
            shootEffect = GalaxyFx.harmonicShoot;
            hitEffect = despawnEffect = GalaxyFx.harmonicHit;
        }};

        harmonicModule = new ConductivePulseBulletType(10.5f, 122f){{
            width = 15f;
            height = 25f;
            shrinkY = 0.12f;
            hitSize = 6.5f;
            lifetime = 30f;
            pierce = true;
            pierceCap = 3;
            pierceBuilding = true;
            knockback = 0.75f;
            ammoMultiplier = 6f;
            reloadMultiplier = 1.05f;
            splashDamage = 24f;
            splashDamageRadius = 24f;
            backColor = Color.valueOf("7ed4ff");
            frontColor = Color.white;
            trailColor = Color.valueOf("bf92f9");
            trailWidth = 2.7f;
            trailLength = 5;
            hitColor = Color.valueOf("7ed4ff");
            overchargeBackColor = Color.valueOf("ffe047");
            overchargeFrontColor = Color.white;
            overchargeTrailColor = Color.valueOf("fff275");
            status = GalaxyStatusEffects.fieldDissonance;
            statusDuration = 300f;
            chargeShots = 3;
            chainJumps = 6;
            chainRange = 88f;
            chainDamage = 95f;
            chainDamageFalloff = 0.88f;
            soloOverloadMultiplier = 0.5f;
            chainHopDelay = 1.2f;
            chainStroke = 4.0f;
            chainColor = Color.valueOf("fff275");
            chainSecondaryColor = Color.valueOf("ffba38");
            chainStatus = GalaxyStatusEffects.fieldDissonance;
            chainStatusDuration = 240f;
            chainSound = Sounds.shootArc;
            chainSoundVolume = 0.78f;
            shootEffect = GalaxyFx.harmonicShoot;
            hitEffect = despawnEffect = GalaxyFx.harmonicHit;
        }};

        // ============================================================
        // 裂谐 (resonance-breaker) — 3x3 浪涌式单发空地高抛弹丸 + 强迫共振圆形冲击波
        // ============================================================
        resonanceBreakerCrystal = new ResonanceBreakerBulletType(5.4f, 260f){{
            lifetime = 68f;
            width = 16f;
            height = 18f;
            splashDamage = 260f;
            splashDamageRadius = 36f;
            ammoMultiplier = 3f;
            homingPower = 0.06f;
            homingRange = 72f;
            trailLength = 12;
            trailWidth = 3.8f;
            trailInterp = Interp.slope;
            backColor = hitColor = trailColor = waveColor = Color.valueOf("bf92f9");
            frontColor = Color.valueOf("e5f7ff");
            resonanceRadius = 76f;
            resonanceDamage = 230f;
            resonanceSplashDamage = 55f;
            splashDissonanceDuration = 120f;
            refreshDissonanceDuration = 210f;
        }};

        resonanceBreakerModule = new ResonanceBreakerBulletType(5.8f, 360f){{
            lifetime = 66f;
            width = 18f;
            height = 20f;
            splashDamage = 360f;
            splashDamageRadius = 44f;
            ammoMultiplier = 4f;
            reloadMultiplier = 1.10f;
            homingPower = 0.08f;
            homingRange = 88f;
            trailLength = 14;
            trailWidth = 4.4f;
            trailInterp = Interp.slope;
            backColor = hitColor = trailColor = waveColor = Color.valueOf("7ed4ff");
            frontColor = Color.white;
            resonanceRadius = 92f;
            resonanceDamage = 320f;
            resonanceSplashDamage = 80f;
            splashDissonanceDuration = 150f;
            refreshDissonanceDuration = 240f;
        }};

        // ============================================================
        // Psionic Ground Mech Bullets
        // ============================================================
        psionicDaggerBullet = new BasicBulletType(3.8f, 18f){{
            width = 8f;
            height = 11f;
            lifetime = 60f;
            backColor = Color.valueOf("5ea8d6");
            frontColor = Color.valueOf("cef2ff");
            trailColor = Color.valueOf("85bcea");
            trailWidth = 1.4f;
            trailLength = 5;
            shootEffect = GalaxyFx.psionicShootSmall;
            hitEffect = despawnEffect = GalaxyFx.psionicHitSmall;
        }};

        psionicFortressBullet = new ArtilleryBulletType(3.0f, 40f, "shell"){{
            hitEffect = despawnEffect = GalaxyFx.psionicBlast;
            knockback = 1.25f;
            lifetime = 112f;
            maxRange = 360f;
            width = height = 16f;
            collides = true;
            collidesTiles = true;
            splashDamageRadius = 54f;
            splashDamage = 152f;
            backColor = Color.valueOf("5ea8d6");
            frontColor = Color.valueOf("cef2ff");
            trailColor = Color.valueOf("85bcea");
        }};

        psionicReignBullet = new BasicBulletType(16.5f, 168f){{
            pierce = true;
            pierceCap = 15;
            width = 16f;
            height = 36f;
            lifetime = 18f;
            backColor = Color.valueOf("5ea8d6");
            frontColor = Color.valueOf("cef2ff");
            trailColor = Color.valueOf("85bcea");
            trailWidth = 2.8f;
            trailLength = 8;
            shootEffect = GalaxyFx.psionicShootBig;
            hitEffect = despawnEffect = GalaxyFx.psionicBlast;
            despawnSound = Sounds.explosion;
            fragVelocityMin = 0.45f;
            splashDamage = 40f;
            splashDamageRadius = 22f;
            fragBullets = 5;
            fragLifeMin = 0.1f;
            fragRandomSpread = 32f;

            fragBullet = new BasicBulletType(10.5f, 36f){{
                width = 11f;
                height = 11f;
                pierce = true;
                pierceBuilding = true;
                pierceCap = 5;
                lifetime = 22f;
                backColor = Color.valueOf("5ea8d6");
                frontColor = Color.valueOf("cef2ff");
                trailColor = Color.valueOf("85bcea");
                hitEffect = despawnEffect = GalaxyFx.psionicHitSmall;
                splashDamage = 28f;
                splashDamageRadius = 15f;
            }};
        }};

        // ============================================================
        // 磁啸 (magneto-howl / high-voltage railgun arc discharge)
        // ============================================================
        magnetoHowlArc = new LightningBulletType(){{
            damage = 55f;
            lightningLength = 25;
            lightningLengthRand = 6;
            lightningColor = Color.valueOf("98d8ff");
            status = StatusEffects.shocked;
            statusDuration = 60f * 2f;
            shootEffect = Fx.sparkShoot;
            hitEffect = Fx.hitLancer;
            rangeOverride = 168f;

            lightningType = new BulletType(0.0001f, 0f){{
                lifetime = 10f;
                splashDamage = 24f;
                splashDamageRadius = 22f;
                hitEffect = Fx.hitLancer;
                despawnEffect = Fx.none;
                hittable = false;
                collidesAir = true;
                collidesGround = true;
                status = StatusEffects.shocked;
                statusDuration = 60f;
                lightning = 2;
                lightningLength = 6;
                lightningDamage = 18f;
                lightningColor = Color.valueOf("bce8ff");
            }};
        }};
    }

    private static BulletType createCinderFirePatch(
        float patchLifetime, float unitTickDamage, float blockTickDamage,
        float burnDuration, float meltDuration,
        Color outerCol, Color midCol, Color coreCol, Color glowCol
    ){
        return new BulletType(0f, 0f){
            {
                lifetime = patchLifetime;
                collides = false;
                collidesAir = false;
                collidesGround = false;
                hittable = false;
                absorbable = false;
                reflectable = false;
                keepVelocity = false;
                despawnEffect = Fx.none;
                hitEffect = Fx.none;
                layer = Layer.debris + 1f;
                drawSize = 48f;
                lightRadius = 28f;
                lightColor = glowCol;
                lightOpacity = 0.65f;
            }

            @Override
            public void update(Bullet b){
                if(b.timer(0, 10f)){
                    Units.nearbyEnemies(b.team, b.x - 16f, b.y - 16f, 32f, 32f, u -> {
                        if(u.isGrounded() && u.within(b.x, b.y, 15f + u.hitSize * 0.5f)){
                            u.damage(unitTickDamage);
                            u.apply(StatusEffects.burning, burnDuration);
                            u.apply(StatusEffects.melting, meltDuration);
                        }
                    });
                    Vars.indexer.eachBlock(null, b.x, b.y, 13f, build -> build.team != b.team,
                        build -> build.damage(b.team, blockTickDamage));
                }

                if(Mathf.chanceDelta(0.28f)){
                    GalaxyFx.cinderFloorFlame.at(b.x + Mathf.range(9f), b.y + Mathf.range(9f));
                }
            }

            @Override
            public void draw(Bullet b){
                float fade = Mathf.clamp(b.time / 10f) * Mathf.clamp(b.fout() * 3.5f);
                if(fade <= 0.01f) return;

                float rBase = 9.5f + Mathf.sin(Time.time * 0.08f + b.id) * 0.8f;

                Draw.color(outerCol, 0.58f * fade);
                Fill.circle(b.x, b.y, rBase);

                for(int i = 0; i < 4; i++){
                    float ang = Mathf.randomSeed(b.id + i * 13L, 360f) + Time.time * (0.4f + i * 0.15f);
                    float dist = Mathf.randomSeed(b.id + i * 29L, 3.2f, 5.5f);
                    float ox = Angles.trnsx(ang, dist);
                    float oy = Angles.trnsy(ang, dist);
                    float pr = 3.8f + 1.4f * Mathf.sin(Time.time * 0.18f + i * 1.9f + b.id);

                    Draw.color(midCol, 0.68f * fade);
                    Fill.circle(b.x + ox, b.y + oy, pr);

                    Draw.color(coreCol, 0.72f * fade);
                    Fill.circle(b.x + ox * 0.65f, b.y + oy * 0.65f, pr * 0.48f);
                }

                Draw.color(coreCol, 0.80f * fade);
                Fill.circle(b.x, b.y, 3.4f + Mathf.sin(Time.time * 0.24f + b.id) * 0.7f);
                Draw.reset();
            }
        };
    }

    private static BulletType createCinderLiquidBullet(
        Liquid ammoLiquid, BulletType firePatch,
        float directDamage, float bulletKnockback, float puddleAmt, float orbRadius, float burnTime,
        Color haloCol, Color bodyCol, Color coreCol, Color landColor
    ){
        return new LiquidBulletType(ammoLiquid){
            {
                speed = 2.6f;
                drag = 0.002f;
                lifetime = 70f;
                damage = directDamage;
                knockback = bulletKnockback;
                puddleSize = puddleAmt;
                orbSize = orbRadius;
                ammoMultiplier = 0.5f;
                collidesAir = false;
                collidesGround = true;
                makeFire = true;
                status = StatusEffects.burning;
                statusDuration = burnTime;
                trailEffect = GalaxyFx.cinderTrail;
                trailInterval = 2.5f;
                hitEffect = GalaxyFx.cinderLand;
                despawnEffect = GalaxyFx.cinderLand;
                hitColor = landColor;
            }

            @Override
            public void draw(Bullet b){
                float ang = b.rotation();
                float fx = Angles.trnsx(ang, 1.8f);
                float fy = Angles.trnsy(ang, 1.8f);

                Draw.color(haloCol, 0.75f);
                Fill.circle(b.x - fx * 0.8f, b.y - fy * 0.8f, orbSize * 1.15f);

                Draw.color(bodyCol);
                Fill.circle(b.x, b.y, orbSize * 0.88f);

                Draw.color(coreCol);
                Fill.circle(b.x + fx * 0.7f, b.y + fy * 0.7f, orbSize * 0.46f);
                Draw.reset();
            }

            private void igniteFloor(Bullet b, float x, float y){
                if(b.data == Boolean.TRUE) return;
                b.data = Boolean.TRUE;

                Tile tile = Vars.world.tileWorld(x, y);
                if(tile != null){
                    Puddles.deposit(tile, ammoLiquid, puddleSize);
                    Fires.create(tile);
                }

                boolean found = Groups.bullet.intersect(x - 10f, y - 10f, 20f, 20f, (Boolf<Bullet>)(other -> {
                    if(other.type == firePatch && other.team == b.team && other.within(x, y, 10f)){
                        other.time = 0f;
                        return true;
                    }
                    return false;
                }));
                if(!found){
                    firePatch.create(b.owner, b.team, x, y, 0f);
                }
            }

            @Override
            public void hit(Bullet b, float hitx, float hity, boolean createFrags){
                hitEffect.at(hitx, hity, b.rotation(), hitColor);
                igniteFloor(b, hitx, hity);
            }

            @Override
            public void despawned(Bullet b){
                hitEffect.at(b.x, b.y, b.rotation(), hitColor);
                igniteFloor(b, b.x, b.y);
            }
        };
    }

    private static BulletType createSplitCarrier(BulletType child){
        return new BasicBulletType(5.86f, 1f){
            {
                lifetime = 98f;
                width = 10f;
                height = 10f;
                hitSize = 20f;
                drawSize = 250f;
                pierce = true;
                backColor = GalaxyFx.orange;
                frontColor = GalaxyFx.peach;
                despawnEffect = Fx.none;
                shootEffect = GalaxyFx.circlePop(60f, GalaxyFx.peach, GalaxyFx.orange);
            }

            @Override
            public void update(Bullet b){
                float ang = b.rotation();
                float trnx = Angles.trnsx(ang, 18f);
                float trny = Angles.trnsy(ang, 18f);
                float randSx = Angles.trnsx(ang + 145f, 20f);
                float randSy = Angles.trnsy(ang + 145f, 20f);
                float randSx2 = Angles.trnsx(ang - 145f, 20f);
                float randSy2 = Angles.trnsy(ang - 145f, 20f);
                if(b.timer(1, 98f)){
                    child.create(b, b.team, b.x + trnx, b.y + trny, ang + Mathf.range(2f));
                    child.create(b, b.team, b.x + trnx + randSx, b.y + trny + randSy, ang + 90f);
                    child.create(b, b.team, b.x + trnx + randSx2, b.y + trny + randSy2, ang - 90f);
                }
            }
        };
    }

    private static BulletType createFocusedTitanium(float damage, Effect fx){
        return new BasicBulletType(14f, damage){
            {
                knockback = 0.2f;
                width = 15f;
                height = 75f;
                lifetime = 50f;
                ammoMultiplier = 1f;
                backColor = GalaxyFx.indigo;
                trailColor = GalaxyFx.indigo;
                frontColor = GalaxyFx.periwinkle;
                shootEffect = fx;
                smokeEffect = fx;
                despawnEffect = fx;
                hitEffect = fx;
            }

            @Override
            public void update(Bullet b){
                if(b.timer(1, 2f)){
                    GalaxyFx.oryxTail.at(b.x, b.y, b.rotation());
                }
            }
        };
    }
}
