package galaxy.graphics;

import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import mindustry.entities.*;
import mindustry.graphics.*;

import static arc.graphics.g2d.Draw.*;
import static arc.graphics.g2d.Lines.*;
import static arc.math.Angles.*;

public class GalaxyFx{
    private static final Rand fxRand = new Rand();

    public static final Color
        goldLight = Color.valueOf("fff98c"),
        goldWarm = Color.valueOf("ffd280"),
        coral = Color.valueOf("d3806a"),
        salmon = Color.valueOf("fa8072"),
        tomato = Color.valueOf("ff6347"),
        orange = Color.valueOf("e4743a"),
        peach = Color.valueOf("f99e76"),
        cyan = Color.valueOf("00ffff"),
        cornflower = Color.valueOf("6495ed"),
        springGreen = Color.valueOf("00ff7f"),
        medSpring = Color.valueOf("00fa9a"),
        paleGreen = Color.valueOf("98fb98"),
        iceBlue = Color.valueOf("bccee3"),
        iceWhite = Color.valueOf("deedff"),
        periwinkle = Color.valueOf("a5b8fa"),
        indigo = Color.valueOf("696aff"),
        psionicBlue = Color.valueOf("b1eaff"),
        psionicViolet = Color.valueOf("9400d3"),
        crimson = Color.valueOf("ff0033"),
        snowWhite = Color.valueOf("fffafa"),
        silver = Color.valueOf("dcdcdc");

    public static Effect
        plasmaBurnEffect,
        electroShockEffect,
        u5cHit,
        polarisSpark,
        polarisTrail,
        polarisShoot,
        scatterShoot,
        hexTrailOrange,
        hexTrailCyan,
        hexTrailIce,
        hexTrailCoral,
        particleHitIce,
        particleBurstIce,
        oscillatorTrail,
        oscillatorHit,
        yellowSmallTrail,
        yellowBurst,
        cyanHexHit,
        cyanSquareBurst,
        oryxAppear,
        oryxBurst,
        oryxTail,
        oryxShoot,
        seagullSpark,
        arcMk1Hit,
        arcMk2Line,
        arcMk2Hit,
        arcMk2MissileHit,
        plasmaShoot,
        tsunamiTrail,
        tsunamiSmoke,
        laserSmokeCoral,
        laserHitCoral,
        clusterAppear,
        clusterLaserHit,
        thunderAppear,
        thunderHit,
        concentratedShoot,
        psionicAbsorb,
        taianerTrail,
        taianerEject,
        praskoEject,
        praskoHit,
        heavyMechEject,
        heavyMechTrail,
        yellowSquareHit,
        whiteCircleShoot,
        yellowCircleShoot,
        coralCircleShoot,
        indigoCircleShoot,
        cyanCircleShoot,
        iceCircleShoot,
        orangeCircleShoot,
        refineryExhaust,
        refineryFlare,
        polymerHiss,
        polymerCompress,
        cinderShoot,
        cinderTrail,
        cinderLand,
        cinderFloorFlame,
        bioCultureBubble,
        bioCultureHarvest,
        bioGelBoost,
        psionicShootSmall,
        psionicHitSmall,
        psionicShootBig,
        psionicBlast,
        fieldDissonanceEffect,
        harmonicShoot,
        harmonicOverchargeShoot,
        harmonicHit,
        conductiveArcChain,
        conductiveNodeHit,
        conductiveSoloBurst,
        resonanceBreakerCharge,
        resonanceBreakerShoot,
        resonanceBreakerBeam,
        resonanceShieldFracture,
        forcedResonanceBurst,
        forcedResonanceLink,
        standingWaveAbsorb,
        standingWaveBreak,
        psionicOzoneFlame,
        psionicOzoneIgnite,
        psionicOzoneBurst;

    public static class ConductiveArcData{
        public final float toX, toY, stroke;
        public final Color secondaryColor;

        public ConductiveArcData(float toX, float toY, Color secondaryColor, float stroke){
            this.toX = toX;
            this.toY = toY;
            this.secondaryColor = secondaryColor;
            this.stroke = stroke;
        }
    }

    public static void load(){
        plasmaBurnEffect = squareScatter(55f, goldLight, Color.white);
        electroShockEffect = squareScatter(55f, goldLight, Color.white);

        u5cHit = new Effect(55f, e -> {
            color(coral, goldLight, e.fin());
            stroke(e.fout() * 3f);
            circle(e.x, e.y, e.fout() * 20f);
        });

        polarisSpark = starRing(16f, snowWhite, silver, 6f);
        polarisShoot = starRing(80f, silver, snowWhite, 6f);
        polarisTrail = new Effect(45f, e -> {
            stroke(e.fout() * 2.9725f);
            color(silver, snowWhite, e.fin());
            randLenVectors(e.id, 10, 220f * e.fin() + 230f, e.rotation, 0f, (x, y) ->
                lineAngle(e.x + x, e.y + y, Mathf.angle(x, y), e.fslope() * 17f + 2f));
        });

        scatterShoot = starRing(80f, orange, peach, 6f);
        hexTrailOrange = hexTrail(25f, peach, orange, 6);
        hexTrailCyan = hexTrail(25f, cyan, springGreen, 6);
        hexTrailIce = hexTrail(25f, iceBlue, iceWhite, 8);
        hexTrailCoral = hexTrail(25f, coral, goldLight, 8);

        particleHitIce = hexTrail(25f, iceBlue, iceWhite, 6);
        particleBurstIce = starPolyBurst(80f, iceBlue, iceWhite);

        oscillatorTrail = new Effect(25f, e -> {
            color(iceWhite, crimson, e.fin());
            randLenVectors(e.id, 4, 1f + 40f * e.fin(), e.rotation, 360f, (x, y) ->
                Fill.poly(e.x + x, e.y + y, 6, 10f * e.fout()));
        });
        oscillatorHit = circlePop(55f, iceWhite, crimson);

        yellowSmallTrail = new Effect(25f, e -> {
            color(Color.white, goldLight, e.fin());
            randLenVectors(e.id, 4, 1f + 40f * e.fin(), e.rotation, 360f, (x, y) ->
                Fill.poly(e.x + x, e.y + y, 6, 3f * e.fout()));
        });
        yellowBurst = starPolyBurst(80f, goldLight, Color.white);

        cyanHexHit = new Effect(55f, e -> {
            color(cyan, cornflower, e.fin());
            randLenVectors(e.id, 4, 1f + 40f * e.fin(), e.rotation, 360f, (x, y) ->
                Fill.poly(e.x + x, e.y + y, 6, 10f * e.fout()));
        });
        cyanSquareBurst = squareScatter(60f, cyan, cornflower);

        oryxAppear = new Effect(16f, e -> {
            color(periwinkle, indigo, e.fin());
            Fill.square(e.x, e.y, 10f * e.fout(), 90f);
            Fill.square(e.x, e.y, 10f * e.fout(), 135f);
            stroke(e.fout() * 5f);
            circle(e.x, e.y, e.fin() * 11f);
            randLenVectors(e.id, 28, 1f + 120f * e.fin(), e.rotation, 30f, (x, y) ->
                Fill.poly(e.x + x, e.y + y, 12, 10f * e.fout()));
        });

        oryxBurst = new Effect(16f, e -> {
            color(periwinkle, indigo, e.fin());
            randLenVectors(e.id, 28, 1f + 120f * e.fin(), e.rotation, 30f, (x, y) ->
                Fill.poly(e.x + x, e.y + y, 8, 6f * e.fout()));
        });

        oryxTail = new Effect(16f, e -> {
            color(periwinkle, indigo, e.fin());
            randLenVectors(e.id, 14, 1f + 10f * e.fin(), e.rotation, 30f, (x, y) ->
                Fill.poly(e.x + x, e.y + y, 8, 5f * e.fout()));
        });

        oryxShoot = starPolyBurst(80f, periwinkle, indigo);
        seagullSpark = starRing(16f, periwinkle, indigo, 6f);

        arcMk1Hit = circlePop(55f, goldLight, Color.white);
        arcMk2Line = new Effect(25f, e -> {
            color(salmon, tomato, e.fin());
            stroke(e.fout() * 2.725f);
            lineAngle(e.x, e.y, e.rotation, e.fslope() * 22f + 20f);
        });
        arcMk2Hit = circlePop(55f, Color.white, goldLight);
        arcMk2MissileHit = squareScatter(55f, tomato, salmon);

        plasmaShoot = new Effect(55f, e -> {
            color(goldLight, Color.white, e.fin());
            randLenVectors(e.id, 4, 1f + 40f * e.fin(), e.rotation, 360f, (x, y) ->
                Fill.square(e.x + x, e.y + y, 0.2f + e.fout() * 3.425f, 45f));
            Drawf.tri(e.x, e.y, 5f, 28f * e.fout(), e.rotation + 90f);
            Drawf.tri(e.x, e.y, 5f, 28f * e.fout(), e.rotation + 270f);
        });

        tsunamiTrail = new Effect(25f, e -> {
            color(goldWarm);
            Fill.circle(e.x, e.y, e.fout() * 4f);
            color(Color.white);
            Fill.circle(e.x, e.y, e.fout() * 2.25f);
        });

        tsunamiSmoke = new Effect(25f, e -> {
            color(goldWarm);
            randLenVectors(e.id, 3, 1f + e.fin() * 20f, (x, y) ->
                Fill.square(e.x + x, e.y + y, 0.2f + e.fout() * 2f, 45f));
        });

        laserSmokeCoral = new Effect(12f, e -> {
            color(coral);
            Fill.circle(e.x, e.y, 10f * e.fout());
            randLenVectors(e.id, 4, 1f + 40f * e.fin(), e.rotation, 360f, (x, y) ->
                Fill.poly(e.x + x, e.y + y, 6, 10f * e.fout()));
        });

        laserHitCoral = new Effect(55f, e -> {
            color(coral, goldLight, e.fin());
            randLenVectors(e.id, 4, 1f + 40f * e.fin(), e.rotation, 360f, (x, y) ->
                Fill.poly(e.x + x, e.y + y, 6, 10f * e.fout()));
        });

        clusterAppear = triFlare(16f, goldLight, coral, 5f);
        clusterLaserHit = starPolyBurst(80f, goldLight, coral);

        thunderAppear = triFlare(16f, cyan, cyan, 5f);
        thunderHit = squareScatter(55f, cornflower, cyan);

        concentratedShoot = triFlare(80f, periwinkle, indigo, 4f);
        psionicAbsorb = starRing(20f, psionicBlue, psionicViolet, 6f);

        taianerTrail = new Effect(25f, e -> {
            color(cyan, cornflower, e.fin());
            stroke(e.fout() * 2.725f);
            lineAngle(e.x, e.y, e.rotation, e.fslope() * 22f + 20f);
        });
        taianerEject = triFlare(16f, cornflower, cyan, 5f);
        praskoEject = triFlare(16f, paleGreen, medSpring, 5f);
        praskoHit = new Effect(55f, e -> {
            color(medSpring, springGreen, e.fin());
            randLenVectors(e.id, 4, 1f + 40f * e.fin(), e.rotation, 360f, (x, y) ->
                Fill.poly(e.x + x, e.y + y, 6, 10f * e.fout()));
        });

        heavyMechEject = new Effect(16f, e -> {
            color(goldLight, Color.white, e.fin());
            stroke(e.fin() * 1.25f);
            circle(e.x, e.y, e.fout() * 22f);
        });
        heavyMechTrail = hexTrail(25f, Color.white, goldLight, 6);

        yellowSquareHit = squareScatter(55f, goldLight, Color.white);
        whiteCircleShoot = circlePop(12f, Color.white, goldLight);
        yellowCircleShoot = circlePop(12f, goldLight, Color.white);
        coralCircleShoot = circlePop(12f, coral, goldLight);
        indigoCircleShoot = circlePop(12f, periwinkle, indigo);
        cyanCircleShoot = circlePop(12f, cyan, cornflower);
        iceCircleShoot = circlePop(12f, iceWhite, iceBlue);
        orangeCircleShoot = circlePop(12f, peach, orange);

        refineryExhaust = new Effect(58f, e -> {
            color(Color.valueOf("3c3a40"), Color.valueOf("66646b"), e.fin());
            alpha(0.55f * e.fout());
            randLenVectors(e.id, 3, 2f + 22f * e.fin(), 55f, 20f, (x, y) ->
                Fill.circle(e.x + x, e.y + y, 1.3f + 3.0f * e.fin()));

            color(Color.valueOf("c5e87a"), Color.valueOf("e8f2d5"), e.fin());
            alpha(0.32f * e.fout());
            randLenVectors(e.id + 11, 2, 2f + 22f * e.fin(), 55f, 20f, (x, y) ->
                Fill.circle(e.x + x, e.y + y, 1.0f + 2.2f * e.fin()));
        });

        refineryFlare = new Effect(36f, e -> {
            float[][] stacks = {{-8.75f, 8.75f}, {8.75f, 8.75f}, {-8.75f, -8.75f}, {8.75f, -8.75f}};
            int i0 = Mathf.mod(e.id, 4);
            int i1 = (i0 + 1 + Mathf.mod(e.id / 4, 3)) % 4;
            int[] chosen = {i0, i1};

            for(int k = 0; k < chosen.length; k++){
                int idx = chosen[k];
                float sx = e.x + stacks[idx][0];
                float sy = e.y + stacks[idx][1];

                e.scaled(16f, s -> {
                    float len = (4.5f + 2.5f * Mathf.sin(s.fin() * 14f + idx)) * s.fout();
                    color(Color.valueOf("ff6e24"), 0.85f * s.fout());
                    Drawf.tri(sx, sy, 2.4f * s.fout(), len, 60f);
                    color(Color.valueOf("ffd059"), 0.90f * s.fout());
                    Drawf.tri(sx, sy, 1.4f * s.fout(), len * 0.68f, 60f);
                    color(Color.valueOf("fff4bd"), 0.92f * s.fout());
                    Fill.circle(sx, sy, 0.85f * s.fout());
                });

                color(Color.valueOf("424046"));
                alpha(0.58f * e.fout());
                randLenVectors(e.id + idx * 17 + 3, 2, 1.5f + 16f * e.fin(), 55f, 18f, (x, y) ->
                    Fill.circle(sx + x, sy + y, 1.2f + 2.4f * e.fin()));

                color(Color.valueOf("e6ece8"));
                alpha(0.45f * e.fout());
                randLenVectors(e.id + idx * 29 + 5, 2, 2f + 20f * e.fin(), 55f, 22f, (x, y) ->
                    Fill.circle(sx + x, sy + y, 1.0f + 2.0f * e.fin()));
            }
            color();
        });

        polymerHiss = new Effect(26f, e -> {
            int dir = Mathf.mod(e.id, 4);
            float ang = 45f + dir * 90f;
            float r0 = 6.0f + 8.0f * e.fin();
            color(Color.valueOf("d8f5a8"), Color.white, e.fin());
            alpha(0.55f * e.fout());
            randLenVectors(e.id + 3, 2, 2.2f, ang, 18f, (rx, ry) -> {
                float px = e.x + Angles.trnsx(ang, r0) + rx;
                float py = e.y + Angles.trnsy(ang, r0) + ry;
                Fill.circle(px, py, 0.7f + 1.2f * e.fin());
            });
            color();
        });

        polymerCompress = new Effect(24f, e -> {
            e.scaled(8f, s -> {
                color(Color.valueOf("c8f27c"), 0.55f * s.fout());
                Fill.circle(e.x, e.y, 3.2f * s.fout());
                color(Color.white, 0.85f * s.fout());
                Fill.circle(e.x, e.y, 1.8f * s.fout());
            });

            for(int i = 0; i < 4; i++){
                float ang = 45f + i * 90f;
                float vx = Angles.trnsx(ang, 6.0f);
                float vy = Angles.trnsy(ang, 6.0f);

                e.scaled(12f, s -> {
                    color(Color.valueOf("e8fad0"), 0.85f * s.fout());
                    Drawf.tri(e.x + vx, e.y + vy, 1.8f * s.fout(), 8.5f * s.finpow() + 2f, ang);
                });

                color(Color.valueOf("dcf2be"), Color.white, e.fin());
                alpha(0.65f * e.fout());
                randLenVectors(e.id + i * 19 + 7, 2, 10f * e.fin(), ang, 16f, (rx, ry) -> {
                    float px = e.x + vx + rx;
                    float py = e.y + vy + ry;
                    Fill.circle(px, py, 0.9f + 1.4f * e.fin());
                });
            }
            color();
        });

        cinderShoot = new Effect(18f, e -> {
            color(Color.valueOf("fff5bd"), Color.valueOf("ffd56b"), Color.valueOf("ff681a"), e.fin());
            randLenVectors(e.id, 6, 3f + 16f * e.fin(), e.rotation, 14f, (x, y) -> {
                Fill.circle(e.x + x, e.y + y, 0.8f + 2.6f * e.fout());
            });
            stroke(1.1f * e.fout());
            color(Color.valueOf("ffd56b"), Color.valueOf("ff681a"), e.fin());
            randLenVectors(e.id + 5, 3, 4f + 18f * e.fin(), e.rotation, 12f, (x, y) ->
                lineAngle(e.x + x, e.y + y, Mathf.angle(x, y), 2.0f + 4.0f * e.fout()));
            color();
        });

        cinderTrail = new Effect(20f, e -> {
            color(Color.valueOf("ff9c2c"), Color.valueOf("d44d14"), Color.valueOf("3a3638"), e.fin());
            alpha(0.80f * e.fout());
            Fill.circle(e.x, e.y, 1.4f + 1.8f * e.fout());
            color();
        });

        cinderLand = new Effect(24f, e -> {
            e.scaled(10f, s -> {
                color(Color.valueOf("fff0a0"), 0.85f * s.fout());
                Fill.circle(e.x, e.y, 4.5f * s.fout());
            });
            color(Color.valueOf("ff9a2e"), Color.valueOf("ff5719"), e.fin());
            alpha(0.85f * e.fout());
            randLenVectors(e.id, 5, 2f + 11f * e.finpow(), (x, y) ->
                Fill.circle(e.x + x, e.y + y, 1.2f + 2.2f * e.fout()));
            color();
        });

        cinderFloorFlame = new Effect(28f, e -> {
            color(Color.valueOf("ffd56b"), Color.valueOf("ff681a"), Color.valueOf("4a3834"), e.fin());
            alpha(0.78f * e.fout());
            randLenVectors(e.id, 2, 1f + 10f * e.fin(), 90f, 24f, (x, y) ->
                Fill.circle(e.x + x, e.y + y, 0.9f + 1.7f * e.fout()));
            color();
        });

        bioCultureBubble = new Effect(36f, e -> {
            color(Color.valueOf("68dc86"), Color.valueOf("d6ffc2"), e.fin());
            alpha(0.65f * e.fout());
            randLenVectors(e.id, 2, 1.5f + 11f * e.fin(), 90f, 28f, (x, y) ->
                Fill.circle(e.x + x, e.y + y, 0.8f + 1.4f * e.fout()));

            color(Color.valueOf("8a66e4"), Color.valueOf("d6ffc2"), e.fin());
            alpha(0.70f * e.fout());
            randLenVectors(e.id + 7, 1, 1.5f + 9f * e.fin(), 90f, 24f, (x, y) ->
                Fill.circle(e.x + x, e.y + y, 0.65f + 0.9f * e.fout()));
            color();
        });

        bioCultureHarvest = new Effect(28f, e -> {
            color(Color.valueOf("68dc86"), Color.valueOf("d6ffc2"), e.fin());
            alpha(0.75f * e.fout());
            randLenVectors(e.id, 5, 3f + 8f * e.finpow(), (x, y) ->
                Fill.circle(e.x + x, e.y + y, 1.0f + 1.8f * e.fout()));

            color(Color.valueOf("8a66e4"), Color.valueOf("d6ffc2"), e.fin());
            alpha(0.82f * e.fout());
            randLenVectors(e.id + 13, 3, 2f + 7f * e.finpow(), (x, y) ->
                Fill.circle(e.x + x, e.y + y, 0.7f + 1.2f * e.fout()));
            color();
        });

        bioGelBoost = new Effect(26f, e -> {
            color(Color.valueOf("68dc86"), Color.valueOf("8a66e4"), e.fin());
            alpha(0.72f * e.fout());
            randLenVectors(e.id, 2, 1f + 8f * e.fin(), 90f, 20f, (x, y) ->
                Fill.circle(e.x + x, e.y + y, 0.7f + 0.7f * e.fout()));
            color();
        });

        psionicShootSmall = new Effect(10f, e -> {
            color(Color.valueOf("e8fbff"), psionicBlue, e.fin());
            Drawf.tri(e.x, e.y, 2.2f * e.fout(), 8f * e.fout(), e.rotation);
            stroke(1.0f * e.fout());
            lineAngle(e.x, e.y, e.rotation, 6f * e.fout());
            color();
        });

        psionicHitSmall = new Effect(16f, e -> {
            color(Color.valueOf("e8fbff"), psionicBlue, e.fin());
            Fill.square(e.x, e.y, 2.4f * e.fout(), 45f);
            stroke(1.1f * e.fout());
            randLenVectors(e.id, 3, 2f + 10f * e.fin(), e.rotation, 55f, (x, y) ->
                lineAngle(e.x + x, e.y + y, Mathf.angle(x, y), 2.5f * e.fout()));
            color();
        });

        psionicShootBig = new Effect(18f, e -> {
            e.scaled(9f, s -> {
                color(Color.valueOf("e8fbff"), psionicBlue, s.fin());
                stroke(2.2f * s.fout());
                circle(e.x, e.y, 3f + s.fin() * 14f);
            });
            color(psionicBlue, Color.valueOf("5ea8d6"), e.fin());
            Drawf.tri(e.x, e.y, 4.5f * e.fout(), 18f * e.fout(), e.rotation);
            randLenVectors(e.id, 6, 3f + 22f * e.fin(), e.rotation, 24f, (x, y) ->
                Fill.circle(e.x + x, e.y + y, 1.0f + 1.8f * e.fout()));
            color();
        });

        psionicBlast = new Effect(24f, e -> {
            e.scaled(12f, s -> {
                color(Color.valueOf("e8fbff"), psionicBlue, s.fin());
                stroke(2.6f * s.fout());
                circle(e.x, e.y, 4f + s.fin() * 26f);
            });
            color(psionicBlue, Color.valueOf("5ea8d6"), e.fin());
            Fill.square(e.x, e.y, 5f * e.fout(), 45f);
            randLenVectors(e.id, 8, 3f + 28f * e.finpow(), (x, y) ->
                Fill.circle(e.x + x, e.y + y, 1.1f + 2.2f * e.fout()));
            color();
        });

        fieldDissonanceEffect = new Effect(28f, e -> {
            color(Color.valueOf("dfbfff"), Color.valueOf("8a73c6"), e.fin());
            alpha(0.80f * e.fout());
            stroke(1.1f * e.fout());
            Lines.poly(e.x, e.y, 4, 3.2f + 4.5f * e.fin(), 45f);
            randLenVectors(e.id, 2, 2f + 7f * e.fin(), (x, y) ->
                Fill.poly(e.x + x, e.y + y, 4, 1.4f * e.fout(), 45f));
            color();
        });

        harmonicShoot = new Effect(14f, e -> {
            color(Color.valueOf("e5f7ff"), Color.valueOf("7ed4ff"), e.fin());
            Drawf.tri(e.x, e.y, 4.2f * e.fout(), 16f * e.fout(), e.rotation);
            color(Color.valueOf("dfbfff"), Color.valueOf("bf92f9"), e.fin());
            Drawf.tri(e.x, e.y, 2.4f * e.fout(), 11f * e.fout(), e.rotation);
            stroke(1.4f * e.fout());
            randLenVectors(e.id, 5, 3f + 16f * e.fin(), e.rotation, 26f, (x, y) ->
                lineAngle(e.x + x, e.y + y, Mathf.angle(x, y), 3.8f * e.fout()));
            color();
        });

        harmonicOverchargeShoot = new Effect(20f, e -> {
            Draw.z(Layer.effect + 0.5f);
            Draw.blend(Blending.additive);
            color(Color.valueOf("ffaa2b"), e.color, e.fout());
            Drawf.tri(e.x, e.y, 8.2f * e.fout(), 30f * e.fout(), e.rotation);
            color(Color.white, e.color, e.fin());
            Drawf.tri(e.x, e.y, 4.4f * e.fout(), 20f * e.fout(), e.rotation);
            stroke(2.2f * e.fout());
            Lines.poly(e.x, e.y, 4, 4f + 14f * e.fin(), e.rotation);
            randLenVectors(e.id, 8, 5f + 26f * e.fin(), e.rotation, 42f, (x, y) ->
                lineAngle(e.x + x, e.y + y, Mathf.angle(x, y), 6.5f * e.fout()));
            Draw.blend();
            color();
        });

        harmonicHit = new Effect(20f, e -> {
            e.scaled(10f, s -> {
                color(Color.valueOf("e5f7ff"), e.color, s.fin());
                stroke(2.0f * s.fout());
                Lines.poly(e.x, e.y, 4, 3f + 13f * s.fin(), 45f);
            });
            color(Color.valueOf("7ed4ff"), Color.valueOf("bf92f9"), e.fin());
            randLenVectors(e.id, 6, 3f + 18f * e.finpow(), (x, y) ->
                Fill.poly(e.x + x, e.y + y, 4, 2.3f * e.fout(), 45f));
            color();
        });

        // MOBA Statikk-Shiv style high-visibility yellow conductive chain lightning
        conductiveArcChain = new Effect(26f, 360f, e -> {
            if(!(e.data instanceof ConductiveArcData d)) return;
            float dx = d.toX - e.x, dy = d.toY - e.y;
            float dst = Mathf.dst(dx, dy);
            if(dst < 1f) return;

            float nx = dx / dst, ny = dy / dst;
            float px = -ny, py = nx;
            int links = Math.max(4, Mathf.ceil(dst / 9f));
            float spacing = dst / links;
            float jitter = Math.min(8.5f, Math.max(3.5f, dst * 0.19f));
            float vis = Mathf.pow(e.fout(), 0.65f);

            Draw.z(Layer.effect + 1.2f);

            // Pass 1 (Normal blend): Crisp amber-gold outer bolt body so lightning stays vivid on bright floors
            stroke((d.stroke * 1.9f) * vis);
            color(d.secondaryColor, 0.90f * vis);
            Lines.beginLine();
            Lines.linePoint(e.x, e.y);
            fxRand.setSeed(e.id * 31L + 7L);
            for(int i = 1; i < links; i++){
                float len = i * spacing;
                float off = fxRand.range(jitter);
                Lines.linePoint(e.x + nx * len + px * off, e.y + ny * len + py * off);
            }
            Lines.linePoint(d.toX, d.toY);
            Lines.endLine();

            // Pass 2 (Normal blend): Solid electric-yellow primary bolt following exact same path
            stroke((d.stroke * 1.25f) * vis);
            color(e.color, 0.96f * vis);
            Lines.beginLine();
            Lines.linePoint(e.x, e.y);
            fxRand.setSeed(e.id * 31L + 7L);
            for(int i = 1; i < links; i++){
                float len = i * spacing;
                float off = fxRand.range(jitter);
                Lines.linePoint(e.x + nx * len + px * off, e.y + ny * len + py * off);
            }
            Lines.linePoint(d.toX, d.toY);
            Lines.endLine();

            // Switch to additive for glowing electric halo, crackling fork filament, sub-sparks & white core
            Draw.blend(Blending.additive);

            // Pass 3: Wide golden-yellow outer electric bloom
            stroke((d.stroke * 3.4f) * vis);
            color(d.secondaryColor, 0.42f * vis);
            Lines.beginLine();
            Lines.linePoint(e.x, e.y);
            fxRand.setSeed(e.id * 31L + 7L);
            for(int i = 1; i < links; i++){
                float len = i * spacing;
                float off = fxRand.range(jitter);
                Lines.linePoint(e.x + nx * len + px * off, e.y + ny * len + py * off);
            }
            Lines.linePoint(d.toX, d.toY);
            Lines.endLine();

            // Pass 4: Secondary crackling phase-shifted yellow arc filament
            stroke((d.stroke * 1.1f) * vis);
            color(e.color, 0.85f * vis);
            Lines.beginLine();
            Lines.linePoint(e.x, e.y);
            fxRand.setSeed(e.id * 53L + 19L);
            for(int i = 1; i < links; i++){
                float len = i * spacing;
                float off = fxRand.range(jitter * 1.35f);
                Lines.linePoint(e.x + nx * len + px * off, e.y + ny * len + py * off);
            }
            Lines.linePoint(d.toX, d.toY);
            Lines.endLine();

            // Pass 5: Short jagged side-branch sparks jutting out from bolt vertices
            stroke(Math.max(1.2f, d.stroke * 0.65f * vis));
            color(e.color, 0.90f * vis);
            fxRand.setSeed(e.id * 31L + 7L);
            for(int i = 1; i < links; i++){
                float len = i * spacing;
                float off = fxRand.range(jitter);
                if(i % 2 == 1){
                    float vx = e.x + nx * len + px * off;
                    float vy = e.y + ny * len + py * off;
                    float sign = (i % 4 == 1) ? 1f : -1f;
                    float bx = vx + (nx * 4.5f + px * sign * 6.5f);
                    float by = vy + (ny * 4.5f + py * sign * 6.5f);
                    float tx = bx + (nx * 4f + px * sign * 4.5f);
                    float ty = by + (ny * 4f + py * sign * 4.5f);
                    Lines.line(vx, vy, bx, by);
                    Lines.line(bx, by, tx, ty);
                }
            }

            // Pass 6: Blinding white inner lightning core
            stroke(Math.max(1.3f, d.stroke * 0.72f * vis));
            color(Color.white, 0.98f * vis);
            Lines.beginLine();
            Lines.linePoint(e.x, e.y);
            fxRand.setSeed(e.id * 31L + 7L);
            for(int i = 1; i < links; i++){
                float len = i * spacing;
                float off = fxRand.range(jitter);
                Lines.linePoint(e.x + nx * len + px * off, e.y + ny * len + py * off);
            }
            Lines.linePoint(d.toX, d.toY);
            Lines.endLine();

            // Bright electric anchor flashes at both endpoints
            color(e.color, 0.80f * vis);
            Fill.circle(e.x, e.y, d.stroke * 1.45f * vis);
            Fill.circle(d.toX, d.toY, d.stroke * 1.75f * vis);
            color(Color.white, 0.95f * vis);
            Fill.circle(e.x, e.y, d.stroke * 0.70f * vis);
            Fill.circle(d.toX, d.toY, d.stroke * 0.85f * vis);

            Draw.blend();
            Drawf.light(e.x, e.y, d.toX, d.toY, d.stroke * 7.5f, e.color, 0.75f * vis);
            color();
        });

        conductiveNodeHit = new Effect(24f, e -> {
            float vis = Mathf.pow(e.fout(), 0.7f);
            Draw.z(Layer.effect + 1.3f);
            // Normal-blend golden ring for crisp contrast on bright lunar terrain
            color(Color.valueOf("ffaa2b"), e.color, e.fout());
            stroke(2.6f * vis);
            Lines.poly(e.x, e.y, 4, 4.5f + 16f * e.fin(), 45f);

            Draw.blend(Blending.additive);
            color(e.color, 0.75f * vis);
            Fill.circle(e.x, e.y, 8.5f * vis);
            color(Color.white, 0.95f * vis);
            Fill.circle(e.x, e.y, 4.4f * vis);
            stroke(2.0f * vis);
            color(Color.white, e.color, e.fin());
            randLenVectors(e.id, 8, 4f + 22f * e.finpow(), (x, y) ->
                lineAngle(e.x + x, e.y + y, Mathf.angle(x, y), 6.8f * vis));
            Draw.blend();
            Drawf.light(e.x, e.y, 28f * vis, e.color, 0.65f * vis);
            color();
        });

        conductiveSoloBurst = new Effect(26f, e -> {
            float vis = Mathf.pow(e.fout(), 0.7f);
            Draw.z(Layer.effect + 1.3f);

            // Normal-blend golden shockwave ring
            color(Color.valueOf("ffaa2b"), e.color, e.fout());
            stroke(3.2f * vis);
            Lines.circle(e.x, e.y, 6f + 24f * e.fin());

            Draw.blend(Blending.additive);
            color(e.color, 0.75f * vis);
            Fill.circle(e.x, e.y, 10f * vis);
            color(Color.white, 0.95f * vis);
            Fill.circle(e.x, e.y, 5f * vis);

            // Six bold jagged yellow-white lightning forks crackling outward
            for(int i = 0; i < 6; i++){
                float baseAng = e.id * 37f + i * 60f;
                float r1 = 4f + 8f * e.fin();
                float r2 = 14f + 22f * e.fin();
                float mx = e.x + Angles.trnsx(baseAng + 20f, (r1 + r2) * 0.5f);
                float my = e.y + Angles.trnsy(baseAng + 20f, (r1 + r2) * 0.5f);
                float x1 = e.x + Angles.trnsx(baseAng, r1);
                float y1 = e.y + Angles.trnsy(baseAng, r1);
                float x2 = e.x + Angles.trnsx(baseAng - 14f, r2);
                float y2 = e.y + Angles.trnsy(baseAng - 14f, r2);

                stroke(3.0f * vis);
                color(e.color, 0.88f * vis);
                Lines.line(x1, y1, mx, my);
                Lines.line(mx, my, x2, y2);

                stroke(1.4f * vis);
                color(Color.white, 0.98f * vis);
                Lines.line(x1, y1, mx, my);
                Lines.line(mx, my, x2, y2);
            }
            Draw.blend();
            Drawf.light(e.x, e.y, 38f * vis, e.color, 0.80f * vis);
            color();
        });

        // ============================================================
        // Resonance Breaker (3x3) & Standing-Wave Barrier Node (2x2)
        // ============================================================
        resonanceBreakerCharge = new Effect(38f, 96f, e -> {
            float fin = e.fin();
            float fout = e.fout();
            float pull = Interp.pow3In.apply(fin);
            Color outer = e.color != null ? e.color : Color.valueOf("bf92f9");
            Color inner = Color.valueOf("e5f7ff");

            Draw.z(Layer.effect + 0.8f);
            Draw.blend(Blending.additive);

            // Contracting dual octagonal resonance rings locking onto muzzle
            color(outer, 0.72f * fin);
            stroke(0.8f + 1.8f * fin);
            Lines.poly(e.x, e.y, 8, 22f * fout + 2.5f, e.rotation + fin * 45f);

            color(inner, 0.85f * pull);
            stroke(0.6f + 1.2f * pull);
            Lines.poly(e.x, e.y, 4, 14f * fout + 1.5f, e.rotation + 45f);

            // Inward converging tuning-fork resonance filaments
            for(int i = 0; i < 6; i++){
                float ang = e.rotation + i * 60f + fin * 30f;
                float rFar = 20f * fout + 3f;
                float rNear = Math.max(1f, rFar - 5.5f * fin);
                stroke(1.1f * fin);
                color(outer, 0.65f * fin);
                Lines.line(
                    e.x + Angles.trnsx(ang, rFar), e.y + Angles.trnsy(ang, rFar),
                    e.x + Angles.trnsx(ang, rNear), e.y + Angles.trnsy(ang, rNear)
                );
            }

            color(outer, 0.55f * pull);
            Fill.circle(e.x, e.y, 1.5f + 4.8f * pull);
            color(Color.white, 0.92f * pull);
            Fill.circle(e.x, e.y, 0.8f + 2.4f * pull);

            Draw.blend();
            Drawf.light(e.x, e.y, 28f * fin, outer, 0.65f * fin);
            color();
        });

        resonanceBreakerShoot = new Effect(18f, 96f, e -> {
            float fout = e.fout();
            float burst = Interp.pow3Out.apply(e.fin());
            Color outer = e.color != null ? e.color : Color.valueOf("bf92f9");

            Draw.z(Layer.effect + 1.0f);
            Draw.blend(Blending.additive);

            color(outer, 0.85f * fout);
            Drawf.tri(e.x, e.y, 7.5f * fout, 24f * fout, e.rotation);
            Drawf.tri(e.x, e.y, 4.5f * fout, 13f * fout, e.rotation + 90f);
            Drawf.tri(e.x, e.y, 4.5f * fout, 13f * fout, e.rotation - 90f);

            color(Color.white, 0.95f * fout);
            Drawf.tri(e.x, e.y, 3.6f * fout, 16f * fout, e.rotation);
            Fill.circle(e.x, e.y, 4.2f * fout);

            stroke(1.8f * fout);
            color(outer, 0.78f * fout);
            Lines.poly(e.x, e.y, 8, 4f + 16f * burst, e.rotation + 22.5f);

            Draw.blend();
            Drawf.light(e.x, e.y, 38f * fout, outer, 0.75f * fout);
            color();
        });

        resonanceBreakerBeam = new Effect(24f, 420f, e -> {
            if(!(e.data instanceof arc.math.geom.Vec2 end)) return;
            float fout = e.fout();
            float vis = Mathf.pow(fout, 0.65f);
            Color outer = e.color != null ? e.color : Color.valueOf("bf92f9");
            Color cyanTint = Color.valueOf("7ed4ff");

            float dx = end.x - e.x;
            float dy = end.y - e.y;
            float len = Mathf.len(dx, dy);
            if(len < 1f) return;
            float ux = dx / len;
            float uy = dy / len;
            float nx = -uy;
            float ny = ux;

            Draw.z(Layer.effect + 1.2f);
            Draw.blend(Blending.additive);

            // Outer resonant aura beam
            color(outer, 0.45f * vis);
            stroke(10.5f * vis);
            Lines.line(e.x, e.y, end.x, end.y, false);

            // Crisp mid beam
            color(outer, 0.88f * vis);
            stroke(4.8f * vis);
            Lines.line(e.x, e.y, end.x, end.y, false);

            // Blinding white-cyan inner core
            color(Color.white, 0.96f * vis);
            stroke(2.1f * vis);
            Lines.line(e.x, e.y, end.x, end.y, false);

            // Dual counter-phase standing-wave helices wrapping the beam
            int segs = Math.max(8, Math.min(44, Math.round(len / 9f)));
            float waves = Math.max(2f, len / 34f);
            float amp = (4.2f + 2.5f * e.fin()) * vis;
            float phase = e.fin() * Mathf.PI2 * 1.6f;

            for(int waveSign = -1; waveSign <= 1; waveSign += 2){
                color(waveSign > 0 ? cyanTint : outer, 0.85f * vis);
                stroke(1.45f * vis);
                float px = e.x, py = e.y;
                for(int i = 1; i <= segs; i++){
                    float t = (float)i / segs;
                    float env = Mathf.sin(t * Mathf.pi);
                    float off = Mathf.sin(t * waves * Mathf.PI2 + phase) * amp * env * waveSign;
                    float cx = e.x + dx * t + nx * off;
                    float cy = e.y + dy * t + ny * off;
                    Lines.line(px, py, cx, cy, false);
                    px = cx;
                    py = cy;
                }
            }

            // Periodic nodal diamond glints along the beam
            int nodes = Math.max(1, (int)(len / 44f));
            color(Color.white, 0.80f * vis);
            for(int i = 1; i <= nodes; i++){
                float t = (float)i / (nodes + 1);
                Fill.poly(e.x + dx * t, e.y + dy * t, 4, 3.0f * vis, e.rotation + 45f);
            }

            Draw.blend();
            Drawf.light(e.x, e.y, end.x, end.y, 18f * vis, outer, 0.72f * vis);
            color();
        });

        resonanceShieldFracture = new Effect(26f, 110f, e -> {
            float fin = e.fin();
            float fout = e.fout();
            float burst = Interp.pow3Out.apply(fin);
            Color c = e.color != null ? e.color : Color.valueOf("7ed4ff");

            Draw.z(Layer.effect + 1.3f);
            // Normal-blend crisp outer hex shatter for bright lunar readability
            color(Color.valueOf("5c5e9f"), c, fout);
            stroke(2.4f * fout);
            Lines.poly(e.x, e.y, 6, 5f + 22f * burst, e.rotation + fin * 18f);

            Draw.blend(Blending.additive);
            color(c, 0.82f * fout);
            stroke(1.6f * fout);
            Lines.poly(e.x, e.y, 6, 4f + 18f * burst, e.rotation - fin * 12f);

            // Shattered shield crystal shards flying outward
            randLenVectors(e.id, 9, 4f + 24f * burst, (x, y) -> {
                float ang = Mathf.angle(x, y);
                color(c, 0.90f * fout);
                Drawf.tri(e.x + x, e.y + y, 2.8f * fout, 7.5f * fout, ang);
                color(Color.white, 0.85f * fout);
                Fill.circle(e.x + x * 0.75f, e.y + y * 0.75f, 1.1f * fout);
            });

            Draw.blend();
            Drawf.light(e.x, e.y, 32f * fout, c, 0.70f * fout);
            color();
        });

        forcedResonanceBurst = new Effect(30f, 220f, e -> {
            float fin = e.fin();
            float fout = e.fout();
            float burst = Interp.pow4Out.apply(fin);
            float rad = e.rotation > 8f ? e.rotation : 76f;
            Color primary = e.color != null ? e.color : Color.valueOf("bf92f9");
            Color gold = Color.valueOf("ffe866");

            Draw.z(Layer.effect + 1.4f);

            // Normal-blend deep violet shock ring so detonation pops cleanly on white lunar regolith
            color(Color.valueOf("5c5e9f"), primary, fout);
            stroke(3.6f * fout);
            Lines.poly(e.x, e.y, 8, rad * burst, 22.5f);

            Draw.blend(Blending.additive);
            // Secondary counter-rotated golden-cyan resonance ring
            color(gold, 0.86f * fout);
            stroke(2.2f * fout);
            Lines.poly(e.x, e.y, 8, rad * 0.86f * burst, 0f);

            // Center flash diamond
            e.scaled(9f, s -> {
                color(primary, 0.75f * s.fout());
                Fill.poly(e.x, e.y, 8, 6f + 16f * s.fin(), 22.5f);
                color(Color.white, 0.95f * s.fout());
                Fill.circle(e.x, e.y, 8f * s.fout());
            });

            // Radial resonant shock streaks
            stroke(1.8f * fout);
            randLenVectors(e.id, 14, 6f + rad * 0.78f * burst, (x, y) -> {
                float ang = Mathf.angle(x, y);
                color(primary, 0.88f * fout);
                lineAngle(e.x + x, e.y + y, ang, 4f + 8f * fout);
                color(gold, 0.80f * fout);
                Fill.circle(e.x + x * 0.85f, e.y + y * 0.85f, 1.4f * fout);
            });

            Draw.blend();
            Drawf.light(e.x, e.y, rad * 1.15f, primary, 0.82f * fout);
            color();
        });

        forcedResonanceLink = new Effect(20f, 220f, e -> {
            if(!(e.data instanceof ConductiveArcData d)) return;
            float fout = e.fout();
            float vis = Mathf.pow(fout, 0.7f);
            Color primary = e.color != null ? e.color : Color.valueOf("bf92f9");
            Color secondary = d.secondaryColor != null ? d.secondaryColor : Color.valueOf("ffe866");

            float dx = d.toX - e.x;
            float dy = d.toY - e.y;
            float len = Mathf.len(dx, dy);
            if(len < 1f) return;
            float nx = -dy / len;
            float ny = dx / len;

            Draw.z(Layer.effect + 1.35f);
            Draw.blend(Blending.additive);

            // Harmonic sine wave filament connecting detonated dissonant enemies
            int segs = Math.max(6, Math.min(20, Math.round(len / 8f)));
            float amp = 3.8f * vis;
            float phase = e.id * 1.7f + e.fin() * Mathf.PI2;

            color(primary, 0.88f * vis);
            stroke(d.stroke * vis);
            float px = e.x, py = e.y;
            for(int i = 1; i <= segs; i++){
                float t = (float)i / segs;
                float env = Mathf.sin(t * Mathf.pi);
                float off = Mathf.sin(t * 2f * Mathf.PI2 + phase) * amp * env;
                float cx = e.x + dx * t + nx * off;
                float cy = e.y + dy * t + ny * off;
                Lines.line(px, py, cx, cy, false);
                px = cx;
                py = cy;
            }

            color(secondary, 0.92f * vis);
            stroke(Math.max(1f, d.stroke * 0.45f * vis));
            Lines.line(e.x, e.y, d.toX, d.toY, false);

            Fill.poly(d.toX, d.toY, 4, 5.5f * vis, 45f);
            Draw.blend();
            Drawf.light(e.x, e.y, d.toX, d.toY, 12f * vis, primary, 0.65f * vis);
            color();
        });

        standingWaveAbsorb = new Effect(14f, 48f, e -> {
            float fout = e.fout();
            float fin = e.fin();
            Color c = e.color != null ? e.color : Color.valueOf("bf92f9");

            Draw.z(Layer.shields + 0.5f);
            Draw.blend(Blending.additive);
            color(c, 0.85f * fout);
            stroke(1.8f * fout);
            Lines.poly(e.x, e.y, 4, 2.5f + 9.5f * fin, e.rotation + 45f);
            color(Color.white, 0.95f * fout);
            Fill.poly(e.x, e.y, 4, 3.2f * fout, e.rotation + 45f);
            Draw.blend();
            color();
        });

        standingWaveBreak = new Effect(26f, 120f, e -> {
            float fout = e.fout();
            float burst = Interp.pow3Out.apply(e.fin());
            Color c = e.color != null ? e.color : Color.valueOf("bf92f9");

            Draw.z(Layer.effect + 1.0f);
            color(Color.valueOf("5c5e9f"), c, fout);
            stroke(2.8f * fout);
            Lines.poly(e.x, e.y, 8, 6f + 24f * burst, 22.5f);

            Draw.blend(Blending.additive);
            randLenVectors(e.id, 10, 4f + 26f * burst, (x, y) -> {
                color(c, 0.85f * fout);
                lineAngle(e.x + x, e.y + y, Mathf.angle(x, y), 3f + 6f * fout);
            });
            Draw.blend();
            Drawf.light(e.x, e.y, 36f * fout, c, 0.72f * fout);
            color();
        });

        // ============================================================
        // Psionic Fluid + Ozone Hypergolic Combustion FX
        // ============================================================
        psionicOzoneFlame = new Effect(26f, e -> {
            float fin = e.fin();
            float fout = e.fout();
            float rise = fin * 10f;
            float sway = Mathf.sin(e.id * 17f + fin * 7f) * 2.2f;
            float fx = e.x + sway;
            float fy = e.y + rise;

            Draw.z(Layer.effect + 0.4f);
            // Warm orange-amber flame halo
            color(Color.valueOf("ff8c28"), Color.valueOf("fc81dd"), fin);
            alpha(0.82f * fout);
            Fill.circle(fx, fy, (2.2f + 2.0f * fout));

            Draw.blend(Blending.additive);
            // Bright cyan-white psionic ignition core
            color(Color.valueOf("b1eaff"), Color.valueOf("ffe27a"), fin);
            Fill.circle(e.x + sway * 0.5f, e.y + rise * 0.55f, 2.4f * fout);
            color(Color.white, 0.90f * fout);
            Fill.circle(e.x + sway * 0.35f, e.y + rise * 0.35f, 1.2f * fout);
            Draw.blend();
            color();
        });

        psionicOzoneIgnite = new Effect(22f, e -> {
            float fin = e.fin();
            float fout = e.fout();
            Draw.z(Layer.effect + 0.8f);
            Draw.blend(Blending.additive);

            color(Color.valueOf("ff8c28"), Color.valueOf("fc81dd"), fin);
            stroke(2.0f * fout);
            Lines.circle(e.x, e.y, 3f + 13f * fin);

            color(Color.valueOf("b1eaff"), Color.valueOf("ffe27a"), fin);
            Fill.circle(e.x, e.y, 4.5f * fout);
            stroke(1.4f * fout);
            randLenVectors(e.id, 6, 3f + 16f * e.finpow(), (x, y) ->
                lineAngle(e.x + x, e.y + y, Mathf.angle(x, y), 4.2f * fout));

            Draw.blend();
            Drawf.light(e.x, e.y, 26f * fout, Color.valueOf("ffb366"), 0.7f * fout);
            color();
        });

        psionicOzoneBurst = new Effect(32f, 160f, e -> {
            float fin = e.fin();
            float fout = e.fout();
            float scl = Mathf.clamp(e.rotation > 0.1f ? e.rotation : 1f, 0.85f, 2.6f);
            float burst = Interp.pow3Out.apply(fin);

            Draw.z(Layer.effect + 1.0f);
            // Crisp amber-magenta outer shock ring
            color(Color.valueOf("ff7b24"), Color.valueOf("fc81dd"), fin);
            stroke((2.8f * scl) * fout);
            Lines.circle(e.x, e.y, (5f + 22f * burst) * scl);

            Draw.blend(Blending.additive);
            color(Color.valueOf("b1eaff"), Color.valueOf("ff9e40"), fin);
            Fill.circle(e.x, e.y, 10f * scl * fout);
            color(Color.white, 0.95f * fout);
            Fill.circle(e.x, e.y, 5f * scl * fout);

            stroke(1.8f * fout);
            randLenVectors(e.id, 12, (4f + 28f * burst) * scl, (x, y) -> {
                color(Color.valueOf("ffe27a"), Color.valueOf("fc81dd"), fin);
                lineAngle(e.x + x, e.y + y, Mathf.angle(x, y), (3.5f + 6.5f * fout) * Math.min(scl, 1.6f));
            });

            Draw.blend();
            Drawf.light(e.x, e.y, 44f * scl * fout, Color.valueOf("ffaa44"), 0.85f * fout);
            color();
        });
    }

    public static Effect squareScatter(float lifetime, Color from, Color to){
        return new Effect(lifetime, e -> {
            color(from, to, e.fin());
            randLenVectors(e.id, 4, 1f + 40f * e.fin(), e.rotation, 360f, (x, y) ->
                Fill.square(e.x + x, e.y + y, 0.2f + e.fout() * 3.425f, 45f));
        });
    }

    public static Effect circlePop(float lifetime, Color outer, Color inner){
        return new Effect(lifetime, e -> {
            color(outer);
            Fill.circle(e.x, e.y, e.fout() * 5f);
            color(outer, inner, e.fin());
            Fill.circle(e.x, e.y, e.fout() * 2.725f);
        });
    }

    public static Effect starRing(float lifetime, Color from, Color to, float sqSize){
        return new Effect(lifetime, e -> {
            color(from, to, e.fin());
            Fill.square(e.x, e.y, sqSize * e.fout(), 90f);
            Fill.square(e.x, e.y, sqSize * e.fout(), 135f);
            stroke(e.fout() * 3f);
            circle(e.x, e.y, e.fin() * 11f);
        });
    }

    public static Effect starPolyBurst(float lifetime, Color from, Color to){
        return new Effect(lifetime, e -> {
            color(from, to, e.fin());
            Fill.square(e.x, e.y, 6f * e.fout(), 90f);
            Fill.square(e.x, e.y, 6f * e.fout(), 135f);
            stroke(e.fout() * 3f);
            circle(e.x, e.y, e.fin() * 11f);
            randLenVectors(e.id, 28, 1f + 120f * e.fin(), e.rotation, 30f, (x, y) ->
                Fill.poly(e.x + x, e.y + y, 8, 6f * e.fout()));
        });
    }

    public static Effect hexTrail(float lifetime, Color from, Color to, int sides){
        return new Effect(lifetime, e -> {
            color(from, to, e.fin());
            Fill.poly(e.x, e.y, sides, 6f * e.fout());
        });
    }

    public static Effect triFlare(float lifetime, Color from, Color to, float width){
        return new Effect(lifetime, e -> {
            color(from, to, e.fin());
            Drawf.tri(e.x, e.y, width, 28f * e.fout(), e.rotation + 90f);
            Drawf.tri(e.x, e.y, width, 28f * e.fout(), e.rotation + 270f);
        });
    }
}
