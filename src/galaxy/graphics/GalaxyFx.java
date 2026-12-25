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
        resonanceBreakerShoot,
        fractureShellHit,
        forcedResonanceBurst,
        forcedResonanceTargetRing,
        psionicShieldWave,
        psionicShieldOverload;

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
            stroke(2.0f * e.fout());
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
        // Fracture / 裂谐 (resonance-breaker, 3x3)
        // ============================================================
        resonanceBreakerShoot = new Effect(18f, 96f, e -> {
            float fout = e.fout();
            float burst = Interp.pow3Out.apply(e.fin());
            Color outer = e.color != null ? e.color : Color.valueOf("bf92f9");

            Draw.z(Layer.effect + 1.0f);
            Draw.blend(Blending.additive);

            color(outer, 0.85f * fout);
            Drawf.tri(e.x, e.y, 7.2f * fout, 22f * fout, e.rotation);
            Drawf.tri(e.x, e.y, 4.2f * fout, 12f * fout, e.rotation + 90f);
            Drawf.tri(e.x, e.y, 4.2f * fout, 12f * fout, e.rotation - 90f);

            color(Color.white, 0.95f * fout);
            Drawf.tri(e.x, e.y, 3.4f * fout, 14f * fout, e.rotation);
            Fill.circle(e.x, e.y, 4.2f * fout);

            stroke(1.8f * fout);
            color(outer, 0.78f * fout);
            Lines.circle(e.x, e.y, 3.5f + 14f * burst);

            Draw.blend();
            Drawf.light(e.x, e.y, 36f * fout, outer, 0.75f * fout);
            color();
        });

        fractureShellHit = new Effect(24f, 120f, e -> {
            float fin = e.fin();
            float fout = e.fout();
            float burst = Interp.pow3Out.apply(fin);
            float rad = e.rotation > 8f ? e.rotation : 38f;
            Color primary = e.color != null ? e.color : Color.valueOf("bf92f9");

            Draw.z(Layer.effect + 1.15f);
            // Crisp dark-violet outer circle readable on bright lunar regolith
            color(Color.valueOf("5c5e9f"), primary, fout);
            stroke(2.4f * fout);
            Lines.circle(e.x, e.y, rad * burst);

            Draw.blend(Blending.additive);
            color(primary, 0.30f * fout);
            Fill.circle(e.x, e.y, rad * 0.62f * burst);

            color(Color.white, 0.90f * fout);
            Fill.circle(e.x, e.y, Math.max(2f, rad * 0.24f) * fout);

            stroke(1.5f * fout);
            color(primary, 0.85f * fout);
            Lines.circle(e.x, e.y, rad * 0.78f * burst);

            randLenVectors(e.id, 8, 3f + rad * 0.75f * burst, (x, y) -> {
                color(primary, 0.85f * fout);
                Fill.circle(e.x + x, e.y + y, 1.8f * fout);
            });

            Draw.blend();
            Drawf.light(e.x, e.y, rad * 1.1f, primary, 0.68f * fout);
            color();
        });

        forcedResonanceBurst = new Effect(42f, 320f, e -> {
            float fin = e.fin();
            float fout = e.fout();
            float wave = Interp.pow3Out.apply(fin);
            float rad = e.rotation > 12f ? e.rotation : 76f;
            float rOuter = Math.max(8f, rad * wave);

            // Starts thick and thins down to a visible non-zero residual thickness (never shrinks to 0)
            float bandStart = 18f + rad * 0.12f;
            float bandEnd = 6.5f + rad * 0.03f;
            float band = Math.min(Mathf.lerp(bandStart, bandEnd, Interp.pow2Out.apply(fin)), rOuter * 0.90f);
            float rMid = rOuter - band * 0.5f;
            int segs = Math.max(40, Lines.circleVertices(rOuter));

            // Color progressively dims from blazing bright crest to muted violet, then fades out smoothly
            float dim = Interp.pow2In.apply(fin);
            float glowFade = Mathf.pow(fout, 1.35f);
            float crestFade = Mathf.pow(fout, 1.9f);
            float baseFade = Mathf.pow(fout, 1.15f);

            Color primary = e.color != null ? e.color : Color.valueOf("bf92f9");
            Color muted = Color.valueOf("4a3285");
            Color deepRim = Color.valueOf("29195e");
            Color cyan = Color.valueOf("7ed4ff");

            Draw.z(Layer.effect + 1.45f);

            // 1. Single thick ring base (normal blend): shifts darker/dimmer as it expands, then dissolves
            color(primary, deepRim, 0.45f + 0.50f * dim);
            alpha(0.62f * baseFade);
            stroke(band);
            Lines.poly(e.x, e.y, segs, rMid);

            Draw.blend(Blending.additive);

            // 2. Single unified luminous ring body (dims toward muted violet before fading out)
            color(primary, muted, dim * 0.85f);
            alpha(0.78f * glowFade);
            stroke(band * 0.94f);
            Lines.poly(e.x, e.y, segs, rMid);

            // Brighter forward energy ridge inside the same single ring (cools & dims faster)
            color(cyan, primary, dim);
            alpha(0.76f * crestFade);
            stroke(band * 0.48f);
            Lines.poly(e.x, e.y, segs, rOuter - band * 0.25f);

            // White-hot leading edge inside the outer rim (dims down early so late ring feels cool & dim)
            color(Color.white, primary, dim * 0.75f);
            alpha(0.92f * crestFade);
            stroke(Math.max(1.2f, band * 0.18f));
            Lines.poly(e.x, e.y, segs, rOuter - band * 0.09f);

            Draw.blend();
            Drawf.light(e.x, e.y, rad * 1.4f, primary, 0.90f * glowFade);
            color();
        });

        forcedResonanceTargetRing = new Effect(24f, 96f, e -> {
            float fin = e.fin();
            float fout = e.fout();
            float burst = Interp.pow3Out.apply(fin);
            float rad = e.rotation > 4f ? e.rotation : 16f;
            float rOuter = Math.max(5f, 3f + rad * 1.15f * burst);

            float bandStart = 5.6f + rad * 0.12f;
            float bandEnd = 2.4f;
            float band = Math.min(Mathf.lerp(bandStart, bandEnd, Interp.pow2Out.apply(fin)), rOuter * 0.85f);
            float rMid = rOuter - band * 0.5f;
            int segs = Math.max(28, Lines.circleVertices(rOuter));

            float dim = Interp.pow2In.apply(fin);
            float glowFade = Mathf.pow(fout, 1.35f);
            float crestFade = Mathf.pow(fout, 1.85f);
            Color primary = e.color != null ? e.color : Color.valueOf("bf92f9");
            Color muted = Color.valueOf("4a3285");

            Draw.z(Layer.effect + 1.4f);
            color(primary, Color.valueOf("29195e"), 0.5f + 0.45f * dim);
            alpha(0.58f * Mathf.pow(fout, 1.15f));
            stroke(band);
            Lines.poly(e.x, e.y, segs, rMid);

            Draw.blend(Blending.additive);
            color(Color.valueOf("ffe866"), muted, dim * 0.85f);
            alpha(0.82f * glowFade);
            stroke(band * 0.88f);
            Lines.poly(e.x, e.y, segs, rMid);

            color(Color.white, primary, dim * 0.7f);
            alpha(0.88f * crestFade);
            stroke(Math.max(1.0f, band * 0.24f));
            Lines.poly(e.x, e.y, segs, rOuter - band * 0.12f);

            Draw.blend();
            Drawf.light(e.x, e.y, rOuter * 1.3f, primary, 0.70f * glowFade);
            color();
        });

        psionicShieldWave = new Effect(30f, 360f, e -> {
            float fin = e.fin();
            float fout = e.fout();
            float rad = e.rotation > 8f ? e.rotation : 120f;
            float r = Mathf.lerp(12f, rad, Interp.pow3Out.apply(fin));
            Color cyanCol = psionicBlue;
            Color violetCol = Color.valueOf("bf92f9");

            Draw.z(Layer.effect + 1.1f);
            Draw.blend(Blending.additive);

            // Soft violet-cyan expanding outer circular shockwave
            color(violetCol, cyanCol, 0.35f + 0.45f * fout);
            alpha(0.55f * Mathf.pow(fout, 1.3f));
            stroke(Mathf.lerp(5.2f, 1.0f, fin));
            circle(e.x, e.y, r);

            // Crisp rotating hexagonal harmonic pulse crest
            color(Color.white, cyanCol, fin * 0.8f);
            alpha(0.82f * Mathf.pow(fout, 1.5f));
            stroke(Mathf.lerp(3.2f, 0.8f, fin));
            Lines.poly(e.x, e.y, 6, r * 0.94f, fin * 18f);

            // Radial crystalline dissonance shards
            color(cyanCol, violetCol, fin);
            alpha(0.75f * fout);
            stroke(1.4f * fout);
            randLenVectors(e.id, 12, r * 0.25f + r * 0.72f * Interp.pow2Out.apply(fin), (x, y) -> {
                float ang = Mathf.angle(x, y);
                lineAngle(e.x + x, e.y + y, ang, 4f + 7f * fout);
            });

            Draw.blend();
            Drawf.light(e.x, e.y, r * 1.15f, violetCol, 0.65f * fout);
            color();
        });

        psionicShieldOverload = new Effect(42f, 440f, e -> {
            float fin = e.fin();
            float fout = e.fout();
            float rad = e.rotation > 8f ? e.rotation : 144f;
            float rOuter = Mathf.lerp(14f, rad, Interp.pow3Out.apply(fin));
            float rInner = Mathf.lerp(8f, rad * 0.76f, Interp.pow2Out.apply(fin));
            Color violetCol = Color.valueOf("c88eff");
            Color cyanCol = psionicBlue;

            Draw.z(Layer.effect + 1.3f);
            Draw.blend(Blending.additive);

            // Central overload flash
            e.scaled(14f, s -> {
                color(Color.white, violetCol, s.fin());
                alpha(0.85f * s.fout());
                Fill.poly(e.x, e.y, 6, 14f + 26f * s.fin(), 0f);
            });

            // Heavy outer hexagonal backlash wave
            color(violetCol, Color.valueOf("6d3fd4"), fin * 0.75f);
            alpha(0.72f * Mathf.pow(fout, 1.25f));
            stroke(Mathf.lerp(7.5f, 1.4f, fin));
            Lines.poly(e.x, e.y, 6, rOuter, 0f);

            // White-cyan leading shock ring
            color(Color.white, cyanCol, fin * 0.7f);
            alpha(0.92f * Mathf.pow(fout, 1.6f));
            stroke(Mathf.lerp(3.8f, 0.9f, fin));
            circle(e.x, e.y, rOuter * 0.96f);

            // Secondary harmonic echo hex
            color(cyanCol, violetCol, fin);
            alpha(0.55f * Mathf.pow(fout, 1.4f));
            stroke(Mathf.lerp(3.2f, 0.7f, fin));
            Lines.poly(e.x, e.y, 6, rInner, 30f + fin * 24f);

            // Shattered shield crystal fragments radiating outward
            color(Color.white, violetCol, fin * 0.85f);
            alpha(0.85f * fout);
            randLenVectors(e.id, 18, rad * 0.18f + rad * 0.80f * Interp.pow2Out.apply(fin), (x, y) -> {
                float ang = Mathf.angle(x, y);
                Fill.poly(e.x + x, e.y + y, 4, 1.2f + 2.8f * fout, ang);
            });

            Draw.blend();
            Drawf.light(e.x, e.y, rOuter * 1.25f, violetCol, 0.90f * fout);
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
